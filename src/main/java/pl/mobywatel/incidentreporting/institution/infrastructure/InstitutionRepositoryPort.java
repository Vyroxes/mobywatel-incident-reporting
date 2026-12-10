package pl.mobywatel.incidentreporting.institution.infrastructure;

import pl.mobywatel.incidentreporting.institution.domain.Institution;
import pl.mobywatel.incidentreporting.institution.domain.InstitutionKey;
import pl.mobywatel.incidentreporting.institution.domain.InstitutionSource;
import java.util.Collection;
import java.util.List;
import java.util.Map;

public interface InstitutionRepositoryPort {

    Map<InstitutionKey, Institution> findByKeys(Collection<InstitutionKey> keys);

    long countBySource(InstitutionSource source);

    void insertAll(List<Institution> institutions);

    void updateAll(List<Institution> institutions);
}