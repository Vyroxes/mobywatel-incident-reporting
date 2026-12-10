package pl.mobywatel.incidentreporting.tracking.client.dto;

import pl.mobywatel.incidentreporting.report.domain.ReportStatus;
import pl.mobywatel.incidentreporting.shared.domain.Category;
import pl.mobywatel.incidentreporting.tracking.domain.ReportDetails;
import pl.mobywatel.incidentreporting.tracking.domain.ReportFindings;
import java.time.Instant;
import java.util.List;

public record ReportDetailsResponse(
        String id,
        String number,
        Category category,
        ReportStatus status,
        double latitude,
        double longitude,
        String address,
        Instant createdAt,
        Instant updatedAt,
        boolean hasAfterPhoto,
        DecisionResponse decision,
        List<DelegationSummaryResponse> delegations,
        ReportFindings findings,
        List<ReportDetails.StatusEvent> statusHistory,
        List<ReportDetails.CategoryChange> categoryHistory
) {

    public static ReportDetailsResponse from(ReportDetails details) {
        var report = details.report();
        return new ReportDetailsResponse(
                report.id(),
                report.number(),
                report.category(),
                report.status(),
                report.location().latitude(),
                report.location().longitude(),
                report.address(),
                report.createdAt(),
                report.updatedAt(),
                report.afterPhotoId() != null,
                details.decision().map(DecisionResponse::from).orElse(null),
                details.delegations().stream().map(DelegationSummaryResponse::from).toList(),
                details.findings(),
                details.statusHistory(),
                details.categoryHistory()
        );
    }
}