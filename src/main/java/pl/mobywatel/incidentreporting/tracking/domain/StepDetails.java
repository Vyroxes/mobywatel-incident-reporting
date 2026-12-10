package pl.mobywatel.incidentreporting.tracking.domain;

import static pl.mobywatel.incidentreporting.routing.domain.StepOutcome.DONE;

import pl.mobywatel.incidentreporting.routing.domain.RoutingEvent;
import pl.mobywatel.incidentreporting.routing.domain.RoutingStep;
import java.util.List;
import java.util.Map;
import java.util.Optional;

record StepDetails(Map<String, Object> values) {

    static StepDetails of(List<RoutingEvent> events, RoutingStep step) {
        return new StepDetails(events.stream()
                .filter(event -> event.step() == step && event.outcome() == DONE)
                .map(RoutingEvent::details)
                .reduce((first, second) -> second)
                .orElse(Map.of()));
    }

    String text(String key) {
        return Optional.ofNullable(values.get(key)).map(Object::toString).orElse(null);
    }

    List<ProtectedAreaFinding> protectedAreas() {
        return values.get("areas") instanceof List<?> areas ? ProtectedAreaFinding.listOf(areas) : List.of();
    }
}