package pl.mobywatel.incidentreporting.delegation.infrastructure;

import pl.mobywatel.incidentreporting.delegation.domain.Delegation;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface DelegationRepositoryPort {

    void insert(Delegation delegation);

    void update(Delegation delegation);

    Optional<Delegation> findById(String delegationId);
    Optional<Delegation> findLockedById(String delegationId);

    Map<String, List<Delegation>> findByReportIds(Collection<String> reportIds);
}