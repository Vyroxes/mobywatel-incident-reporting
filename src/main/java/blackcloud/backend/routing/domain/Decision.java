package blackcloud.backend.routing.domain;

import static blackcloud.backend.routing.domain.DecisionOutcome.DELEGATE;
import static blackcloud.backend.routing.domain.DecisionOutcome.EMERGENCY;
import static blackcloud.backend.shared.domain.RoutingReason.EMERGENCY_CALL_112;

import blackcloud.backend.delegation.domain.DelegationTarget;
import blackcloud.backend.shared.domain.RoutingReason;

public record Decision(DecisionOutcome outcome, RoutingReason reason, String legalBasis, DelegationTarget target) {

    public static Decision delegate(DelegationTarget target, String legalBasis) {
        return new Decision(DELEGATE, target.reason(), legalBasis, target);
    }

    public static Decision emergency() {
        return new Decision(EMERGENCY, EMERGENCY_CALL_112, null, null);
    }

    public static Decision notPublicRoad() {
        return new Decision(DecisionOutcome.NOT_PUBLIC_ROAD, RoutingReason.NOT_PUBLIC_ROAD, null, null);
    }

    public static Decision rejected() {
        return new Decision(DecisionOutcome.REJECTED, RoutingReason.NO_PROBLEM_VISIBLE, null, null);
    }

    public static Decision fallback(RoutingReason reason) {
        return delegate(DelegationTarget.fallback(reason), null);
    }
}
