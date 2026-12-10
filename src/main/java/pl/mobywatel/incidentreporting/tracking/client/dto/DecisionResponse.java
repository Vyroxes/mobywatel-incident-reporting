package pl.mobywatel.incidentreporting.tracking.client.dto;

import pl.mobywatel.incidentreporting.routing.domain.DecisionOutcome;
import pl.mobywatel.incidentreporting.routing.domain.StoredDecision;
import pl.mobywatel.incidentreporting.shared.domain.RoutingReason;
import java.time.Instant;

public record DecisionResponse(
        DecisionOutcome outcome,
        RoutingReason reason,
        String legalBasis,
        long elapsedMillis,
        Instant decidedAt
) {

    static DecisionResponse from(StoredDecision decision) {
        return new DecisionResponse(decision.outcome(), decision.reason(), decision.legalBasis(),
                decision.elapsedMillis(), decision.decidedAt());
    }
}