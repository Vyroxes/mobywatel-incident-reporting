package pl.mobywatel.incidentreporting.delegation.domain;

import pl.mobywatel.incidentreporting.report.domain.Report;

public record DelegationView(Delegation delegation, Report report) {
}