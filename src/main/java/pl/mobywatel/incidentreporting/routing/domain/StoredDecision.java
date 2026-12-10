package pl.mobywatel.incidentreporting.routing.domain;

import pl.mobywatel.incidentreporting.shared.domain.RoutingReason;
import java.time.Instant;

public record StoredDecision(
        String reportId,
        DecisionOutcome outcome,
        RoutingReason reason,
        String legalBasis,
        long elapsedMillis,
        Instant decidedAt
) {

    public static StoredDecision of(String reportId, Decision decision, long elapsedMillis, Instant decidedAt) {
        return new StoredDecision(reportId, decision.outcome(), decision.reason(), decision.legalBasis(),
                elapsedMillis, decidedAt);
    }
}