package blackcloud.backend.delegation.application;

import static blackcloud.backend.report.domain.ReportStatus.ACCEPTED;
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
import blackcloud.backend.delegation.infrastructure.DelegationNotifierPort;
import blackcloud.backend.delegation.infrastructure.DelegationRepositoryPort;
import blackcloud.backend.institution.application.InstitutionFacade;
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

@Slf4j
@Service
@RequiredArgsConstructor
class DelegationService implements DelegationFacade {

    private static final String NOT_FOUND_KEY = "delegation.not-found";
    private static final String LINK_INVALID_KEY = "delegation.link.invalid";
    private static final String REASON_REQUIRED_KEY = "delegation.reason.required";
    private static final String AFTER_PHOTO_REQUIRED_KEY = "delegation.after-photo.required";
    private static final String SEND_FAILED_LOG = "Delegation {} to {} could not be sent: {}";
    private static final String SENT_LOG = "Delegation {} sent to {} ({})";
    private static final String RESPONDED_LOG = "Delegation {} for report {} -> {}";

    private final DelegationRepositoryPort repository;
    private final DelegationNotifierPort notifier;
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
    public Delegation accept(String token) {
        var accepted = delegationOf(token).accept(Instant.now(clock));
        saveResponse(accepted);
        reports.changeStatus(accepted.reportId(), ACCEPTED);
        return accepted;
    }

    @Override
    public Delegation reject(String token, String reason) {
        requireReason(reason);
        var rejected = delegationOf(token).reject(reason, Instant.now(clock));
        saveResponse(rejected);
        handOver(rejected);
        return rejected;
    }

    @Override
    public Delegation close(String token, byte[] afterPhoto) {
        requireAfterPhoto(afterPhoto);
        return closedWith(delegationOf(token).close(Instant.now(clock)),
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
        var created = created(report.id(), target, Instant.now(clock));
        repository.insert(created);
        var sent = sent(created, report, previous);
        repository.update(sent);
        return sent;
    }

    private Delegation created(String reportId, DelegationTarget target, Instant now) {
        return Delegation.create(UUID.randomUUID().toString(), reportId, target,
                institutions.resolve(target.lookup()).orElse(null), links.expiryFrom(now), now);
    }

    private Delegation sent(Delegation delegation, Report report, Delegation previous) {
        return delegation.isDeliverable()
                ? notified(new DelegationNotice(delegation, report, links.linkFor(delegation), previous))
                : delegation;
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
        notifier.notify(notice);
        log.info(SENT_LOG, delegation.id(), delegation.institutionName(), delegation.reason());
        return delegation.sent(Instant.now(clock));
    }

    private Delegation delegationOf(String token) {
        return links.signer().verify(token, Instant.now(clock))
                .flatMap(repository::findById)
                .orElseThrow(() -> forbidden(LINK_INVALID_KEY));
    }

    private void saveResponse(Delegation delegation) {
        repository.update(delegation);
        log.info(RESPONDED_LOG, delegation.id(), delegation.reportId(), delegation.status());
    }

    private static Delegation sendFailed(Delegation delegation, RuntimeException e) {
        log.warn(SEND_FAILED_LOG, delegation.id(), delegation.institutionName(), e.getMessage());
        return delegation.sendFailed();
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
