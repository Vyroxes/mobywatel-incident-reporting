package pl.mobywatel.incidentreporting.routing.infrastructure;

import pl.mobywatel.incidentreporting.routing.domain.RoutingEvent;
import java.util.List;

public interface RoutingEventRepositoryPort {

    void insert(RoutingEvent event);

    List<RoutingEvent> findAfter(String reportId, int afterSequence);
}