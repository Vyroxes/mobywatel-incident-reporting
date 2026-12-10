package pl.mobywatel.incidentreporting.routing.infrastructure.persistence;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

interface RoutingEventJpaRepository extends JpaRepository<RoutingEventEntity, String> {

    List<RoutingEventEntity> findByReportIdAndSequenceGreaterThanOrderBySequenceAsc(String reportId, int sequence);
}