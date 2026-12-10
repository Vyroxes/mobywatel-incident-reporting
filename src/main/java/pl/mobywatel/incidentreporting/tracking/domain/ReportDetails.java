package pl.mobywatel.incidentreporting.tracking.domain;

import pl.mobywatel.incidentreporting.delegation.domain.Delegation;
import pl.mobywatel.incidentreporting.report.domain.Report;
import pl.mobywatel.incidentreporting.report.domain.ReportStatus;
import java.time.Instant;
import pl.mobywatel.incidentreporting.routing.domain.StoredDecision;
import pl.mobywatel.incidentreporting.shared.domain.Category;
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