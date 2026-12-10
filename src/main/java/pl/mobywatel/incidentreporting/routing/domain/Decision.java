package pl.mobywatel.incidentreporting.routing.domain;

import static pl.mobywatel.incidentreporting.routing.domain.DecisionOutcome.DELEGATE;
import static pl.mobywatel.incidentreporting.routing.domain.DecisionOutcome.NEEDS_REVIEW;
import static pl.mobywatel.incidentreporting.shared.domain.RoutingReason.CLASSIFICATION_UNCERTAIN;

import pl.mobywatel.incidentreporting.delegation.domain.DelegationTarget;
import pl.mobywatel.incidentreporting.shared.domain.RoutingReason;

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