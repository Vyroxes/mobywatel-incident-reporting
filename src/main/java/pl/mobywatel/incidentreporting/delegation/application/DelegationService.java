package pl.mobywatel.incidentreporting.delegation.application;

import static pl.mobywatel.incidentreporting.report.domain.ReportStatus.ACCEPTED;
import static pl.mobywatel.incidentreporting.report.domain.ReportStatus.CANCELLED;
import static pl.mobywatel.incidentreporting.report.domain.ReportStatus.DELEGATED;
import static pl.mobywatel.incidentreporting.report.domain.ReportStatus.NEEDS_REVIEW;
import static pl.mobywatel.incidentreporting.shared.domain.DomainException.conflict;
import static pl.mobywatel.incidentreporting.shared.domain.DomainException.unavailable;
import static pl.mobywatel.incidentreporting.shared.domain.DomainException.forbidden;
import static pl.mobywatel.incidentreporting.shared.domain.DomainException.invalid;
import static pl.mobywatel.incidentreporting.shared.domain.DomainException.notFound;
import static pl.mobywatel.incidentreporting.shared.domain.RoutingReason.CLASSIFICATION_UNCERTAIN;
import static pl.mobywatel.incidentreporting.shared.domain.RoutingReason.FALLBACK_NO_ADDRESS;
import static pl.mobywatel.incidentreporting.shared.domain.RoutingReason.FALLBACK_REJECTED;

import pl.mobywatel.incidentreporting.delegation.domain.CategoryCorrectionPreview;
import pl.mobywatel.incidentreporting.delegation.domain.Delegation;
import pl.mobywatel.incidentreporting.delegation.domain.DelegationLinks;
import pl.mobywatel.incidentreporting.delegation.domain.DelegationNotice;
import pl.mobywatel.incidentreporting.delegation.domain.DelegationStatus;
import pl.mobywatel.incidentreporting.delegation.domain.DelegationTarget;
import pl.mobywatel.incidentreporting.delegation.domain.DelegationView;
import pl.mobywatel.incidentreporting.delegation.domain.DeliveryRoute;
import pl.mobywatel.incidentreporting.delegation.infrastructure.DelegationNotifierPort;
import pl.mobywatel.incidentreporting.delegation.infrastructure.DelegationRepositoryPort;
import pl.mobywatel.incidentreporting.delegation.infrastructure.ElectronicDeliveryPort;
import pl.mobywatel.incidentreporting.institution.application.InstitutionFacade;
import pl.mobywatel.incidentreporting.institution.domain.Institution;
import pl.mobywatel.incidentreporting.photo.application.PhotoFacade;
import pl.mobywatel.incidentreporting.photo.application.UploadPhotoCommand;
import pl.mobywatel.incidentreporting.photo.domain.Photo;
import pl.mobywatel.incidentreporting.report.application.ReportFacade;
import pl.mobywatel.incidentreporting.report.domain.Report;
import pl.mobywatel.incidentreporting.report.domain.ReportStatus;
import pl.mobywatel.incidentreporting.routing.application.CategoryRouting;
import pl.mobywatel.incidentreporting.routing.domain.Decision;
import pl.mobywatel.incidentreporting.routing.domain.RoutingStep;
import pl.mobywatel.incidentreporting.routing.domain.StepOutcome;
import pl.mobywatel.incidentreporting.routing.infrastructure.RoutingEventRepositoryPort;
import pl.mobywatel.incidentreporting.shared.domain.Category;
import pl.mobywatel.incidentreporting.shared.domain.RoutingReason;
import java.time.Clock;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
class DelegationService implements DelegationFacade {

    private static final String NOT_FOUND_KEY = "delegation.not-found";
    private static final String LINK_INVALID_KEY = "delegation.link.invalid";
    private static final String REASON_REQUIRED_KEY = "delegation.reason.required";
    private static final String AFTER_PHOTO_REQUIRED_KEY = "delegation.after-photo.required";
    private static final String SEND_FAILED_LOG = "Delegation {} to {} could not be sent via {}: {}";
    private static final String SENT_LOG = "Delegation {} sent to {} via {} ({})";
    private static final String RESPONDED_LOG = "Delegation {} for report {} -> {}";

    private final DelegationRepositoryPort repository;
    private final DelegationNotifierPort notifier;
    private final ElectronicDeliveryPort electronicDelivery;
    private final DelegationLinks links;
    private final InstitutionFacade institutions;
    private final ReportFacade reports;
    private final PhotoFacade photos;
    private final Clock clock;
    private final CategoryRouting categoryRouting;
    private final RoutingEventRepositoryPort routingEvents;

    @Override
    public List<Delegation> delegate(String reportId, DelegationTarget target) {
        var report = reports.report(reportId);
        if (target.isFallback()) {
            return deliverFallback(report, target, null).stream().toList();
        }
        var primary = deliver(report, target, null);
        if (primary.isDelivered()) {
            reports.changeStatus(reportId, DELEGATED);
            return List.of(primary);
        }
        return regionalFallback(report, FALLBACK_NO_ADDRESS, primary)
                .map(fallback -> List.of(primary, fallback))
                .orElseGet(() -> List.of(primary));
    }

    @Override
    public void delegateToRegionalFallback(String reportId, RoutingReason reason) {
        regionalFallback(reports.report(reportId), reason, null);
    }

    @Override
    public List<Delegation> delegationsOf(String reportId) {
        return repository.findByReportIds(List.of(reportId)).getOrDefault(reportId, List.of());
    }

    @Override
    public Map<String, List<Delegation>> delegationsOf(Collection<String> reportIds) {
        return reportIds.isEmpty() ? Map.of() : repository.findByReportIds(reportIds);
    }

    @Override
    public DelegationView view(String token) {
        var delegation = delegationOf(token);
        return new DelegationView(delegation, reports.report(delegation.reportId()));
    }

    @Override
    public Resource photo(String token, boolean after) {
        var report = reports.report(delegationOf(token).reportId());
        return Optional.ofNullable(after ? report.afterPhotoId() : report.photoId())
                .map(photos::content)
                .orElseThrow(() -> notFound(NOT_FOUND_KEY));
    }

    @Override
    @Transactional
    public Delegation accept(String token) {
        var accepted = lockedDelegationOf(token).accept(Instant.now(clock));
        saveResponse(accepted);
        reports.changeStatus(accepted.reportId(), ACCEPTED);
        return accepted;
    }

    @Override
    @Transactional
    public Delegation reject(String token, String reason) {
        requireReason(reason);
        var rejected = lockedDelegationOf(token).reject(reason, Instant.now(clock));
        saveResponse(rejected);
        handOver(rejected);
        return rejected;
    }

    @Override
    @Transactional
    public Delegation cancel(String token, String reason) {
        requireReason(reason);
        var cancelled = lockedDelegationOf(token).cancel(reason.strip(), Instant.now(clock));
        saveResponse(cancelled);
        reports.changeStatus(cancelled.reportId(), CANCELLED);
        return cancelled;
    }

    @Override
    @Transactional
    public Delegation close(String token, byte[] afterPhoto) {
        requireAfterPhoto(afterPhoto);
        var delegation = lockedDelegationOf(token);
        var closed = delegation.close(Instant.now(clock));
        var photo = photos.upload(new UploadPhotoCommand(afterPhoto));
        if (delegation.status() == DelegationStatus.SENT) {
            reports.changeStatus(delegation.reportId(), ACCEPTED);
            closed = delegation.close(Instant.now(clock));
        }
        return closedWith(closed, photo);
    }

    @Override
    public CategoryCorrectionPreview previewCategory(String token, Category category) {
        var delegation = delegationOf(token);
        var report = reports.report(delegation.reportId());
        var correction = correction(delegation, report, category);
        return new CategoryCorrectionPreview(report.category(), category, correction.recipient().id(),
                correction.recipient().name(), !correction.recipient().id().equals(delegation.institutionId()));
    }

    @Override
    @Transactional
    public Delegation correctCategory(String token, Category previous, Category category, String institutionId,
            String reason) {
        requireReason(reason);
        var delegation = lockedDelegationOf(token);
        var report = reports.report(delegation.reportId());
        if (previous != report.category()) {
            throw conflict("delegation.category.stale");
        }
        var correction = correction(delegation, report, category);
        if (!correction.recipient().id().equals(institutionId)) {
            throw conflict("delegation.category.stale");
        }
        var corrected = delegation.withRoutingReason(correction.decision().reason());
        if (!institutionId.equals(delegation.institutionId())) {
            corrected = delegation.transfer(reason, clock.instant());
            var sent = deliverResolved(report.withCategory(category), correction.decision().target(),
                    correction.recipient(), corrected);
            if (!sent.isDelivered()) {
                throw unavailable("delegation.category.delivery");
            }
            reports.changeStatus(report.id(), DELEGATED);
        }
        saveResponse(corrected);
        reports.classify(report.id(), category, report.suggestedCategory());
        categoryRouting.record(report, category, delegation.institutionName(), reason.strip(), correction.decision());
        return corrected;
    }

    private Correction correction(Delegation delegation, Report report, Category category) {
        boolean review = report.status() == NEEDS_REVIEW && delegation.isFallback();
        if (!delegation.isOpen() || (!review && report.status() != DELEGATED && report.status() != ACCEPTED)) {
            throw conflict("delegation.transition.invalid");
        }
        if (category == report.category()) {
            throw invalid("delegation.category.same");
        }
        var decision = categoryRouting.preview(report, category);
        var target = decision.target();
        if (target == null || target.isFallback()) {
            throw conflict("delegation.category.recipient");
        }
        var recipient = institutions.resolve(target.lookup())
                .filter(institution -> institution.id().equals(delegation.institutionId()) || institution.isDeliverable())
                .orElseThrow(() -> conflict("delegation.category.recipient"));
        return new Correction(decision, recipient);
    }

    private record Correction(Decision decision, Institution recipient) {}

    private Delegation closedWith(Delegation closed, Photo afterPhoto) {
        saveResponse(closed);
        reports.resolve(closed.reportId(), afterPhoto.id());
        return closed;
    }

    private void handOver(Delegation rejected) {
        if (rejected.isFallback()) {
            reports.changeStatus(rejected.reportId(), NEEDS_REVIEW);
        } else {
            forwardToFallback(rejected);
        }
    }

    private void forwardToFallback(Delegation rejected) {
        regionalFallback(reports.report(rejected.reportId()), FALLBACK_REJECTED, rejected);
    }

    private Optional<Delegation> regionalFallback(Report report, RoutingReason reason, Delegation previous) {
        var region = routingEvents.findAfter(report.id(), 0).reversed().stream()
                .filter(event -> event.step() == RoutingStep.PARCEL && event.outcome() == StepOutcome.DONE)
                .map(event -> event.details().get("parcelId"))
                .filter(value -> value instanceof String parcelId && parcelId.matches("[0-9]{6}_.+"))
                .map(value -> value.toString().substring(0, 2))
                .findFirst();
        if (region.isEmpty()) {
            reports.changeStatus(report.id(), NEEDS_REVIEW);
            return Optional.empty();
        }
        return deliverFallback(report, DelegationTarget.fallback(region.get(), reason), previous);
    }

    private Optional<Delegation> deliverFallback(Report report, DelegationTarget target, Delegation previous) {
        var result = institutions.resolve(target.lookup()).filter(Institution::isDeliverable)
                .map(institution -> deliverResolved(report, target, institution, previous));
        var status = target.reason() == CLASSIFICATION_UNCERTAIN ? NEEDS_REVIEW
                : result.map(DelegationService::statusAfterSending).orElse(NEEDS_REVIEW);
        reports.changeStatus(report.id(), status);
        return result;
    }

    private Delegation deliver(Report report, DelegationTarget target, Delegation previous) {
        return deliverResolved(report, target, institutions.resolve(target.lookup()).orElse(null), previous);
    }

    private Delegation deliverResolved(Report report, DelegationTarget target, Institution institution,
            Delegation previous) {
        var created = created(report.id(), target, institution);
        repository.insert(created);
        var sent = sent(new DelegationNotice(created, report, links.linkFor(created), previous),
                institution == null ? List.of() : DeliveryRoute.routesTo(institution));
        repository.update(sent);
        return sent;
    }

    private Delegation created(String reportId, DelegationTarget target, Institution institution) {
        var now = Instant.now(clock);
        return Delegation.create(UUID.randomUUID().toString(), reportId, target, institution,
                links.expiryFrom(now), now);
    }

    private Delegation sent(DelegationNotice notice, List<DeliveryRoute> routes) {
        return routes.stream()
                .map(notice::via)
                .map(this::notified)
                .filter(Delegation::isDelivered)
                .findFirst()
                .orElseGet(() -> unsent(notice.delegation(), routes));
    }

    private Delegation notified(DelegationNotice notice) {
        try {
            return notifiedNow(notice);
        } catch (RuntimeException e) {
            return sendFailed(notice.delegation(), e);
        }
    }

    private Delegation notifiedNow(DelegationNotice notice) {
        var delegation = notice.delegation();
        var reference = sentVia(notice);
        log.info(SENT_LOG, delegation.id(), delegation.institutionName(), delegation.channel(), delegation.reason());
        return delegation.sent(reference, Instant.now(clock));
    }

    private String sentVia(DelegationNotice notice) {
        return switch (notice.delegation().channel()) {
            case E_DELIVERY -> electronicDelivery.send(notice);
            case EMAIL -> emailed(notice);
        };
    }

    private String emailed(DelegationNotice notice) {
        notifier.notify(notice);
        return null;
    }

    private Delegation delegationOf(String token) {
        return links.signer().verify(token, Instant.now(clock))
                .flatMap(repository::findById)
                .orElseThrow(() -> forbidden(LINK_INVALID_KEY));
    }

    private Delegation lockedDelegationOf(String token) {
        return links.signer().verify(token, Instant.now(clock))
                .flatMap(repository::findLockedById)
                .orElseThrow(() -> forbidden(LINK_INVALID_KEY));
    }

    private void saveResponse(Delegation delegation) {
        repository.update(delegation);
        log.info(RESPONDED_LOG, delegation.id(), delegation.reportId(), delegation.status());
    }

    private static Delegation sendFailed(Delegation delegation, RuntimeException e) {
        log.warn(SEND_FAILED_LOG, delegation.id(), delegation.institutionName(), delegation.channel(),
                e.getMessage());
        return delegation.sendFailed();
    }

    private static Delegation unsent(Delegation created, List<DeliveryRoute> routes) {
        return routes.isEmpty() ? created : created.via(routes.getLast()).sendFailed();
    }

    private static ReportStatus statusAfterSending(Delegation delegation) {
        return delegation.isDelivered() ? DELEGATED : NEEDS_REVIEW;
    }

    private static void requireReason(String reason) {
        if (reason == null || reason.isBlank()) {
            throw invalid(REASON_REQUIRED_KEY);
        }
    }

    private static void requireAfterPhoto(byte[] afterPhoto) {
        if (afterPhoto == null || afterPhoto.length == 0) {
            throw invalid(AFTER_PHOTO_REQUIRED_KEY);
        }
    }
}