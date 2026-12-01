package blackcloud.backend.routing.infrastructure;

import blackcloud.backend.routing.domain.RoutingEvent;
import java.util.List;

public interface RoutingEventRepositoryPort {

    void insert(RoutingEvent event);

    List<RoutingEvent> findAfter(String reportId, int afterSequence);
}
