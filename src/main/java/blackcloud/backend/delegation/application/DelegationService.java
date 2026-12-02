package blackcloud.backend.delegation.application;

import static blackcloud.backend.report.domain.ReportStatus.ACCEPTED;
import static blackcloud.backend.report.domain.ReportStatus.CANCELLED;
import static blackcloud.backend.report.domain.ReportStatus.DELEGATED;
import static blackcloud.backend.report.domain.ReportStatus.NEEDS_REVIEW;
import static blackcloud.backend.shared.domain.DomainException.forbidden;
import static blackcloud.backend.shared.domain.DomainException.invalid;
import static blackcloud.backend.shared.domain.DomainException.notFound;
import static blackcloud.backend.shared.domain.RoutingReason.FALLBACK_NO_ADDRESS;
import static blackcloud.backend.shared.domain.RoutingReason.FALLBACK_REJECTED;

import blackcloud.backend.delegation.domain.Delegation;
import blackcloud.backend.delegation.domain.DelegationLinks;
import blackcloud.backend.delegation.domain.DelegationNotice;
import blackcloud.backend.delegation.domain.DelegationTarget;
import blackcloud.backend.delegation.domain.DelegationView;
import blackcloud.backend.delegation.domain.DeliveryRoute;
import blackcloud.backend.delegation.infrastructure.DelegationNotifierPort;
import blackcloud.backend.delegation.infrastructure.DelegationRepositoryPort;
import blackcloud.backend.delegation.infrastructure.ElectronicDeliveryPort;
import blackcloud.backend.institution.application.InstitutionFacade;
import blackcloud.backend.institution.domain.Institution;
import blackcloud.backend.photo.application.PhotoFacade;
import blackcloud.backend.photo.application.UploadPhotoCommand;
import blackcloud.backend.photo.domain.Photo;
import blackcloud.backend.report.application.ReportFacade;
import blackcloud.backend.report.domain.Report;
import blackcloud.backend.report.domain.ReportStatus;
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

    @Override
    public List<Delegation> delegate(String reportId, DelegationTarget target) {
        var report = reports.report(reportId);
        var delegations = withFallbackIfUnreachable(report, target, deliver(report, target, null));
        reports.changeStatus(reportId, statusAfterSending(delegations.getLast()));
        return delegations;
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
        return closedWith(lockedDelegationOf(token).close(Instant.now(clock)),
                photos.upload(new UploadPhotoCommand(afterPhoto)));
    }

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
        var forwarded = deliver(reports.report(rejected.reportId()),
                DelegationTarget.fallback(FALLBACK_REJECTED), rejected);
        reports.changeStatus(rejected.reportId(), statusAfterSending(forwarded));
    }

    private List<Delegation> withFallbackIfUnreachable(Report report, DelegationTarget target, Delegation delegation) {
        return delegation.isDelivered() || target.isFallback()
                ? List.of(delegation)
                : List.of(delegation, deliver(report, DelegationTarget.fallback(FALLBACK_NO_ADDRESS), delegation));
    }

    private Delegation deliver(Report report, DelegationTarget target, Delegation previous) {
        var institution = institutions.resolve(target.lookup());
        var created = created(report.id(), target, institution.orElse(null));
        repository.insert(created);
        var sent = sent(new DelegationNotice(created, report, links.linkFor(created), previous),
                institution.map(DeliveryRoute::routesTo).orElse(List.of()));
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