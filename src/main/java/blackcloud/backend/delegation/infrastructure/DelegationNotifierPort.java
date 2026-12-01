package blackcloud.backend.delegation.infrastructure;

import blackcloud.backend.delegation.domain.DelegationNotice;

public interface DelegationNotifierPort {

    void notify(DelegationNotice notice);
}
