package pl.mobywatel.incidentreporting.delegation.infrastructure.persistence;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.JpaRepository;

interface DelegationJpaRepository extends JpaRepository<DelegationEntity, String> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<DelegationEntity> findLockedById(String id);

    List<DelegationEntity> findByReportIdInOrderByCreatedAtAscIdAsc(Collection<String> reportIds);
}