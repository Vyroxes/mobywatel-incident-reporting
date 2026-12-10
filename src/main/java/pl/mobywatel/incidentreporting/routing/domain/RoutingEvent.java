package pl.mobywatel.incidentreporting.routing.domain;

import java.time.Instant;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public record RoutingEvent(
        String reportId,
        int sequence,
        RoutingStep step,
        StepOutcome outcome,
        Map<String, Object> details,
        long durationMillis,
        Instant occurredAt
) {

    public RoutingEvent {
        details = details == null ? Map.of() : Collections.unmodifiableMap(new LinkedHashMap<>(details));
    }
}