package blackcloud.backend.tracking.domain;

import blackcloud.backend.delegation.domain.Delegation;
import blackcloud.backend.report.domain.Report;
import blackcloud.backend.report.domain.ReportStatus;
import java.time.Instant;
import blackcloud.backend.routing.domain.StoredDecision;
import blackcloud.backend.shared.domain.Category;
import java.util.List;
import java.util.Optional;

public record ReportDetails(
        Report report,
        Optional<StoredDecision> decision,
        List<Delegation> delegations,
        ReportFindings findings,
        List<StatusEvent> statusHistory,
        List<CategoryChange> categoryHistory
) {

    public record StatusEvent(ReportStatus status, Instant at) {}

    public record CategoryChange(Category previousCategory, Category category, String institution, String reason, Instant at) {}

    public ReportDetails {
        delegations = List.copyOf(delegations);
        statusHistory = List.copyOf(statusHistory);
        categoryHistory = List.copyOf(categoryHistory);
    }
}