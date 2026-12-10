package pl.mobywatel.incidentreporting.delegation.domain;

import static pl.mobywatel.incidentreporting.institution.domain.InstitutionKind.FALLBACK;

import pl.mobywatel.incidentreporting.institution.domain.InstitutionKey;
import pl.mobywatel.incidentreporting.institution.domain.InstitutionLookup;
import pl.mobywatel.incidentreporting.shared.domain.RoutingReason;

public record DelegationTarget(InstitutionLookup lookup, RoutingReason reason) {

    public static DelegationTarget recipient(InstitutionLookup lookup, RoutingReason reason) {
        return new DelegationTarget(lookup, reason);
    }

    public static DelegationTarget fallback(String voivodeshipCode, RoutingReason reason) {
        return recipient(InstitutionLookup.of(InstitutionKey.of(FALLBACK, voivodeshipCode)), reason);
    }

    public boolean isFallback() {
        return lookup.primary().kind() == FALLBACK;
    }
}