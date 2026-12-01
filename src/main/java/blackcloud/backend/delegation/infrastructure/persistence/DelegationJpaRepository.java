package blackcloud.backend.delegation.infrastructure.persistence;

import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

interface DelegationJpaRepository extends JpaRepository<DelegationEntity, String> {

    List<DelegationEntity> findByReportIdInOrderByCreatedAtAscIdAsc(Collection<String> reportIds);
}
