package pl.mobywatel.incidentreporting.tracking.domain;

import pl.mobywatel.incidentreporting.delegation.domain.Delegation;
import pl.mobywatel.incidentreporting.report.domain.Report;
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