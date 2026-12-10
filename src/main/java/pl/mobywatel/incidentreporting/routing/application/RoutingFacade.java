package pl.mobywatel.incidentreporting.routing.application;

import pl.mobywatel.incidentreporting.routing.domain.RoutingEvent;
import pl.mobywatel.incidentreporting.routing.domain.StoredDecision;
import java.util.List;
import java.util.Optional;

public interface RoutingFacade {

    void route(String reportId);

    List<RoutingEvent> events(String reportId, int afterSequence);

    Optional<StoredDecision> decision(String reportId);
}