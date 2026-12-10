package pl.mobywatel.incidentreporting.tracking.client.dto;

import pl.mobywatel.incidentreporting.report.domain.ReportStatus;
import pl.mobywatel.incidentreporting.shared.domain.Category;
import pl.mobywatel.incidentreporting.tracking.domain.ReportOverview;
import java.time.Instant;

public record ReportSummaryResponse(
        String id,
        String number,
        Category category,
        ReportStatus status,
        double latitude,
        double longitude,
        Instant createdAt,
        Instant updatedAt,
        boolean hasAfterPhoto,
        DelegationSummaryResponse mainDelegation
) {

    public static ReportSummaryResponse from(ReportOverview overview) {
        var report = overview.report();
        return new ReportSummaryResponse(
                report.id(),
                report.number(),
                report.category(),
                report.status(),
                report.location().latitude(),
                report.location().longitude(),
                report.createdAt(),
                report.updatedAt(),
                report.afterPhotoId() != null,
                overview.mainDelegation().map(DelegationSummaryResponse::from).orElse(null)
        );
    }
}