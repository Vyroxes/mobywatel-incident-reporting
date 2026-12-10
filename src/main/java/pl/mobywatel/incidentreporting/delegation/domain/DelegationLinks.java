package pl.mobywatel.incidentreporting.delegation.domain;

import java.time.Duration;
import java.time.Instant;

public record DelegationLinks(DelegationLinkSigner signer, String baseUrl, Duration ttl) {

    public Instant expiryFrom(Instant now) {
        return now.plus(ttl);
    }

    public String tokenFor(Delegation delegation) {
        return signer.sign(delegation.id(), delegation.expiresAt());
    }

    public String linkFor(Delegation delegation) {
        return baseUrl + tokenFor(delegation);
    }
}