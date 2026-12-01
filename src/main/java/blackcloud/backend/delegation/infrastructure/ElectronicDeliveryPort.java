package blackcloud.backend.delegation.infrastructure;

import blackcloud.backend.delegation.domain.DelegationNotice;

public interface ElectronicDeliveryPort {

    String send(DelegationNotice notice);
}
