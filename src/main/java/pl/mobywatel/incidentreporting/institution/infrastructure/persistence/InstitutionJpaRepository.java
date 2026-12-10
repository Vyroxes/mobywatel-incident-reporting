package pl.mobywatel.incidentreporting.institution.infrastructure.persistence;

import pl.mobywatel.incidentreporting.institution.domain.InstitutionSource;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

interface InstitutionJpaRepository extends JpaRepository<InstitutionEntity, String> {

    List<InstitutionEntity> findByAreaKeyIn(Collection<String> areaKeys);

    long countBySource(InstitutionSource source);
}