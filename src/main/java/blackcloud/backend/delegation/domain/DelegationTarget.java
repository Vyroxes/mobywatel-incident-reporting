package blackcloud.backend.delegation.domain;

import static blackcloud.backend.institution.domain.InstitutionKind.FALLBACK;

import blackcloud.backend.institution.domain.InstitutionKey;
import blackcloud.backend.institution.domain.InstitutionLookup;
import blackcloud.backend.shared.domain.RoutingReason;

public record DelegationTarget(InstitutionLookup lookup, RoutingReason reason) {

    private static final InstitutionKey FALLBACK_KEY = InstitutionKey.of(FALLBACK, "DEFAULT");

    public static DelegationTarget recipient(InstitutionLookup lookup, RoutingReason reason) {
        return new DelegationTarget(lookup, reason);
    }

    public static DelegationTarget fallback(RoutingReason reason) {
        return recipient(InstitutionLookup.of(FALLBACK_KEY), reason);
    }

    public boolean isFallback() {
        return FALLBACK_KEY.equals(lookup.primary());
    }
}
