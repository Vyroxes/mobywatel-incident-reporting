package blackcloud.backend.routing.application;

import blackcloud.backend.routing.domain.RoutingEvent;
import blackcloud.backend.routing.domain.StoredDecision;
import java.util.List;
import java.util.Optional;

public interface RoutingFacade {

    void route(String reportId);

    List<RoutingEvent> events(String reportId, int afterSequence);

    Optional<StoredDecision> decision(String reportId);
}
