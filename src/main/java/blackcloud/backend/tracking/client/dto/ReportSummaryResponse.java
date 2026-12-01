package blackcloud.backend.tracking.client.dto;

import blackcloud.backend.report.domain.ReportStatus;
import blackcloud.backend.shared.domain.Category;
import blackcloud.backend.tracking.domain.ReportOverview;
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
