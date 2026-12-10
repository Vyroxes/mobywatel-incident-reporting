package pl.mobywatel.incidentreporting.delegation.infrastructure.persistence;

import static java.util.stream.Collectors.groupingBy;
import static java.util.stream.Collectors.toList;

import pl.mobywatel.incidentreporting.delegation.domain.Delegation;
import pl.mobywatel.incidentreporting.delegation.infrastructure.DelegationRepositoryPort;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
class DelegationRepositoryAdapter implements DelegationRepositoryPort {

    private final DelegationJpaRepository repository;

    @Override
    @Transactional
    public void insert(Delegation delegation) {
        repository.save(toEntity(delegation));
    }

    @Override
    @Transactional
    public void update(Delegation delegation) {
        repository.save(existingEntity(delegation));
    }

    @Override
    public Optional<Delegation> findById(String delegationId) {
        return repository.findById(delegationId).map(DelegationRepositoryAdapter::toDelegation);
    }

    @Override
    public Optional<Delegation> findLockedById(String delegationId) {
        return repository.findLockedById(delegationId).map(DelegationRepositoryAdapter::toDelegation);
    }

    @Override
    public Map<String, List<Delegation>> findByReportIds(Collection<String> reportIds) {
        return repository.findByReportIdInOrderByCreatedAtAscIdAsc(reportIds).stream()
                .map(DelegationRepositoryAdapter::toDelegation)
                .collect(groupingBy(Delegation::reportId, LinkedHashMap::new, toList()));
    }

    private static DelegationEntity existingEntity(Delegation delegation) {
        var entity = toEntity(delegation);
        entity.markPersisted();
        return entity;
    }

    private static DelegationEntity toEntity(Delegation delegation) {
        return new DelegationEntity(
                delegation.id(),
                delegation.reportId(),
                delegation.institutionId(),
                delegation.institutionKind(),
                delegation.institutionName(),
                delegation.reason(),
                delegation.channel(),
                delegation.address(),
                delegation.deliveryReference(),
                delegation.status(),
                delegation.sentAt(),
                delegation.respondedAt(),
                delegation.rejectionReason(),
                delegation.expiresAt(),
                delegation.createdAt()
        );
    }

    private static Delegation toDelegation(DelegationEntity entity) {
        return new Delegation(
                entity.getId(),
                entity.getReportId(),
                entity.getInstitutionId(),
                entity.getInstitutionKind(),
                entity.getInstitutionName(),
                entity.getReason(),
                entity.getChannel(),
                entity.getAddress(),
                entity.getDeliveryReference(),
                entity.getStatus(),
                entity.getSentAt(),
                entity.getRespondedAt(),
                entity.getRejectionReason(),
                entity.getExpiresAt(),
                entity.getCreatedAt()
        );
    }
}