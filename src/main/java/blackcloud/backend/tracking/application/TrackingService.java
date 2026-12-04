package blackcloud.backend.tracking.application;

import static blackcloud.backend.shared.domain.DomainException.notFound;

import blackcloud.backend.delegation.application.DelegationFacade;
import blackcloud.backend.photo.application.PhotoFacade;
import blackcloud.backend.report.application.ReportFacade;
import blackcloud.backend.report.domain.Report;
import blackcloud.backend.report.domain.ReportStatus;
import blackcloud.backend.report.domain.UserRef;
import blackcloud.backend.routing.application.RoutingFacade;
import blackcloud.backend.routing.domain.RoutingStep;
import blackcloud.backend.shared.domain.Category;
import blackcloud.backend.shared.domain.Page;
import blackcloud.backend.shared.domain.PageQuery;
import blackcloud.backend.tracking.domain.ReportDetails;
import blackcloud.backend.tracking.domain.ReportFindings;
import blackcloud.backend.tracking.domain.ReportOverview;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
class TrackingService implements TrackingFacade {

    private static final String PHOTO_NOT_FOUND_KEY = "photo.not-found";

    private final ReportFacade reports;
    private final DelegationFacade delegations;
    private final RoutingFacade routing;
    private final PhotoFacade photos;
    private final JdbcClient jdbc;

    @Override
    public Page<ReportOverview> reportsOf(UserRef user, PageQuery page) {
        var found = reports.reportsOf(user, page);
        var byReport = delegations.delegationsOf(found.items().stream().map(Report::id).toList());
        return found.map(report -> new ReportOverview(report, byReport.getOrDefault(report.id(), List.of())));
    }

    @Override
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public ReportDetails details(UserRef user, String reportId) {
        var report = reports.reportOf(user, reportId);
        var history = jdbc.sql("""
                select status, changed_at from report_status_history
                where report_id = :reportId order by changed_at, id
                """)
                .param("reportId", reportId)
                .query((row, index) -> new ReportDetails.StatusEvent(
                        ReportStatus.valueOf(row.getString("status")),
                        row.getObject("changed_at", OffsetDateTime.class).toInstant()))
                .list();
        var events = routing.events(reportId, 0);
        var corrections = events.stream()
                .filter(event -> event.step() == RoutingStep.CATEGORY_CORRECTION)
                .map(event -> new ReportDetails.CategoryChange(
                        category(event.details().get("previousCategory")), category(event.details().get("category")),
                        (String) event.details().get("institution"), (String) event.details().get("reason"),
                        event.occurredAt()))
                .toList();
        return new ReportDetails(report, routing.decision(reportId), delegations.delegationsOf(reportId),
                ReportFindings.from(events), history, corrections);
    }

    private static Category category(Object value) {
        return value == null ? null : Category.valueOf(value.toString());
    }

    @Override
    public Resource afterPhoto(UserRef user, String reportId) {
        return Optional.ofNullable(reports.reportOf(user, reportId).afterPhotoId())
                .map(photos::content)
                .orElseThrow(() -> notFound(PHOTO_NOT_FOUND_KEY));
    }
}