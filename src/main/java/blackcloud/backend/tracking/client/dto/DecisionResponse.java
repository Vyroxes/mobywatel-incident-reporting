package blackcloud.backend.tracking.client.dto;

import blackcloud.backend.routing.domain.DecisionOutcome;
import blackcloud.backend.routing.domain.StoredDecision;
import blackcloud.backend.shared.domain.RoutingReason;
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
