package pl.mobywatel.incidentreporting.delegation.domain;

import pl.mobywatel.incidentreporting.report.domain.Report;

public record DelegationNotice(Delegation delegation, Report report, String link, Delegation previous) {

    public DelegationNotice via(DeliveryRoute route) {
        return new DelegationNotice(delegation.via(route), report, link, previous);
    }
}