package blackcloud.backend.routing.application;

import blackcloud.backend.routing.domain.RoutingEvent;
import blackcloud.backend.routing.domain.StoredDecision;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;

@Service
class RoutingStub implements RoutingFacade {

    @Override
    public void route(String reportId) {
    }

    @Override
    public List<RoutingEvent> events(String reportId, int afterSequence) {
        return List.of();
    }

    @Override
    public Optional<StoredDecision> decision(String reportId) {
        return Optional.empty();
    }
}
