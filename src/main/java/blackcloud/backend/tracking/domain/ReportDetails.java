package blackcloud.backend.tracking.domain;

import blackcloud.backend.delegation.domain.Delegation;
import blackcloud.backend.report.domain.Report;
import blackcloud.backend.routing.domain.StoredDecision;
import java.util.List;
import java.util.Optional;

public record ReportDetails(
        Report report,
        Optional<StoredDecision> decision,
        List<Delegation> delegations,
        ReportFindings findings
) {

    public ReportDetails {
        delegations = List.copyOf(delegations);
    }
}
