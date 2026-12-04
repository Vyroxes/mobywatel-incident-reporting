package blackcloud.backend.delegation.domain;

import static blackcloud.backend.institution.domain.InstitutionKind.FALLBACK;

import blackcloud.backend.institution.domain.InstitutionKey;
import blackcloud.backend.institution.domain.InstitutionLookup;
import blackcloud.backend.shared.domain.RoutingReason;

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