package blackcloud.backend.institution.infrastructure;

import blackcloud.backend.institution.domain.Institution;
import blackcloud.backend.institution.domain.InstitutionKey;
import blackcloud.backend.institution.domain.InstitutionSource;
import java.util.Collection;
import java.util.List;
import java.util.Map;

public interface InstitutionRepositoryPort {

    Map<InstitutionKey, Institution> findByKeys(Collection<InstitutionKey> keys);

    long countBySource(InstitutionSource source);

    void insertAll(List<Institution> institutions);

    void updateAll(List<Institution> institutions);
}
