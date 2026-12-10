package pl.mobywatel.incidentreporting.institution.infrastructure.persistence;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;
import static java.util.stream.Collectors.toSet;

import pl.mobywatel.incidentreporting.institution.domain.Institution;
import pl.mobywatel.incidentreporting.institution.domain.InstitutionKey;
import pl.mobywatel.incidentreporting.institution.domain.InstitutionSource;
import pl.mobywatel.incidentreporting.institution.infrastructure.InstitutionRepositoryPort;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class InstitutionRepositoryAdapter implements InstitutionRepositoryPort {

    private final InstitutionJpaRepository repository;

    @Override
    public Map<InstitutionKey, Institution> findByKeys(Collection<InstitutionKey> keys) {
        return keys.isEmpty() ? Map.of() : found(Set.copyOf(keys));
    }

    @Override
    public long countBySource(InstitutionSource source) {
        return repository.countBySource(source);
    }

    @Override
    public void insertAll(List<Institution> institutions) {
        repository.saveAll(institutions.stream().map(InstitutionRepositoryAdapter::toEntity).toList());
    }

    @Override
    public void updateAll(List<Institution> institutions) {
        repository.saveAll(institutions.stream().map(InstitutionRepositoryAdapter::existingEntity).toList());
    }

    private Map<InstitutionKey, Institution> found(Set<InstitutionKey> wanted) {
        return repository.findByAreaKeyIn(wanted.stream().map(InstitutionKey::areaKey).collect(toSet())).stream()
                .map(InstitutionRepositoryAdapter::toInstitution)
                .filter(institution -> wanted.contains(institution.key()))
                .collect(toMap(Institution::key, identity(), (first, second) -> first));
    }

    private static InstitutionEntity existingEntity(Institution institution) {
        var entity = toEntity(institution);
        entity.markPersisted();
        return entity;
    }

    private static InstitutionEntity toEntity(Institution institution) {
        return new InstitutionEntity(
                institution.id(),
                institution.key().kind(),
                institution.key().areaKey(),
                institution.name(),
                institution.email(),
                institution.electronicAddress(),
                institution.source(),
                institution.emailStatus(),
                institution.updatedAt()
        );
    }

    private static Institution toInstitution(InstitutionEntity entity) {
        return new Institution(
                entity.getId(),
                InstitutionKey.of(entity.getKind(), entity.getAreaKey()),
                entity.getName(),
                entity.getEmail(),
                entity.getElectronicAddress(),
                entity.getSource(),
                entity.getEmailStatus(),
                entity.getUpdatedAt()
        );
    }
}