package blackcloud.backend.tracking.domain;

import blackcloud.backend.delegation.domain.Delegation;
import blackcloud.backend.report.domain.Report;
import java.util.List;
import java.util.Optional;

public record ReportOverview(Report report, List<Delegation> delegations) {

    public ReportOverview {
        delegations = List.copyOf(delegations);
    }

    public Optional<Delegation> mainDelegation() {
        return delegations.stream().reduce((first, second) -> second);
    }
}
