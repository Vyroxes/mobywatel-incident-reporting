package pl.mobywatel.incidentreporting.delegation.infrastructure;

import pl.mobywatel.incidentreporting.delegation.domain.DelegationNotice;

public interface ElectronicDeliveryPort {

    String send(DelegationNotice notice);
}
