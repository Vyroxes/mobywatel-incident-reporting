package blackcloud.backend.routing.domain;

import static blackcloud.backend.routing.domain.DecisionOutcome.DELEGATE;
import static blackcloud.backend.routing.domain.DecisionOutcome.NEEDS_REVIEW;
import static blackcloud.backend.shared.domain.RoutingReason.CLASSIFICATION_UNCERTAIN;

import blackcloud.backend.delegation.domain.DelegationTarget;
import blackcloud.backend.shared.domain.RoutingReason;

public record Decision(DecisionOutcome outcome, RoutingReason reason, String legalBasis, DelegationTarget target) {

    public static Decision delegate(DelegationTarget target, String legalBasis) {
        return new Decision(DELEGATE, target.reason(), legalBasis, target);
    }

    public static Decision needsReview() {
        return needsReview(CLASSIFICATION_UNCERTAIN);
    }

    public static Decision needsReview(RoutingReason reason) {
        return new Decision(NEEDS_REVIEW, reason, null, null);
    }

    public static Decision notPublicRoad() {
        return new Decision(DecisionOutcome.NOT_PUBLIC_ROAD, RoutingReason.NOT_PUBLIC_ROAD, null, null);
    }

    public static Decision rejected() {
        return new Decision(DecisionOutcome.REJECTED, RoutingReason.NO_PROBLEM_VISIBLE, null, null);
    }

    public static Decision fallback(String voivodeshipCode, RoutingReason reason) {
        return delegate(DelegationTarget.fallback(voivodeshipCode, reason), null);
    }
}