package blackcloud.backend.tracking.application;

import static blackcloud.backend.shared.domain.DomainException.notFound;

import blackcloud.backend.delegation.application.DelegationFacade;
import blackcloud.backend.photo.application.PhotoFacade;
import blackcloud.backend.report.application.ReportFacade;
import blackcloud.backend.report.domain.Report;
import blackcloud.backend.report.domain.UserRef;
import blackcloud.backend.routing.application.RoutingFacade;
import blackcloud.backend.shared.domain.Page;
import blackcloud.backend.shared.domain.PageQuery;
import blackcloud.backend.tracking.domain.ReportDetails;
import blackcloud.backend.tracking.domain.ReportFindings;
import blackcloud.backend.tracking.domain.ReportOverview;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
class TrackingService implements TrackingFacade {

    private static final String PHOTO_NOT_FOUND_KEY = "photo.not-found";

    private final ReportFacade reports;
    private final DelegationFacade delegations;
    private final RoutingFacade routing;
    private final PhotoFacade photos;

    @Override
    public Page<ReportOverview> reportsOf(UserRef user, PageQuery page) {
        var found = reports.reportsOf(user, page);
        var byReport = delegations.delegationsOf(found.items().stream().map(Report::id).toList());
        return found.map(report -> new ReportOverview(report, byReport.getOrDefault(report.id(), List.of())));
    }

    @Override
    public ReportDetails details(UserRef user, String reportId) {
        var report = reports.reportOf(user, reportId);
        return new ReportDetails(report, routing.decision(reportId), delegations.delegationsOf(reportId),
                ReportFindings.from(routing.events(reportId, 0)));
    }

    @Override
    public Resource afterPhoto(UserRef user, String reportId) {
        return Optional.ofNullable(reports.reportOf(user, reportId).afterPhotoId())
                .map(photos::content)
                .orElseThrow(() -> notFound(PHOTO_NOT_FOUND_KEY));
    }
}
