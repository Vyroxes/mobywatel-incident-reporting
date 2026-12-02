package blackcloud.backend.tracking.domain;

import blackcloud.backend.delegation.domain.Delegation;
import blackcloud.backend.report.domain.Report;
import blackcloud.backend.report.domain.ReportStatus;
import java.time.Instant;
import blackcloud.backend.routing.domain.StoredDecision;
import java.util.List;
import java.util.Optional;

public record ReportDetails(
        Report report,
        Optional<StoredDecision> decision,
        List<Delegation> delegations,
        ReportFindings findings,
        List<StatusEvent> statusHistory
) {

    public record StatusEvent(ReportStatus status, Instant at) {}

    public ReportDetails {
        delegations = List.copyOf(delegations);
        statusHistory = List.copyOf(statusHistory);
    }
}