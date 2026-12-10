package pl.mobywatel.incidentreporting.delegation.infrastructure;

import pl.mobywatel.incidentreporting.delegation.domain.DelegationNotice;

public interface DelegationNotifierPort {

    void notify(DelegationNotice notice);
}