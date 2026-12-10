package pl.mobywatel.incidentreporting.delegation.domain;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import org.junit.jupiter.api.Test;

class DelegationLinkSignerTest {

    private static final String DELEGATION_ID = "0b6f1d2e-6a7c-4f0e-9b9d-2f8a1c3e5d70";
    private static final Instant NOW = Instant.parse("2026-12-02T07:00:00Z");
    private static final Instant EXPIRES_AT = Instant.parse("2026-12-16T07:00:00Z");

    private final DelegationLinkSigner signer = new DelegationLinkSigner("a-secret-of-at-least-32-characters!!".getBytes(UTF_8));

    @Test
    void acceptsTheTokenItSigned() {
        // given
        var token = signer.sign(DELEGATION_ID, EXPIRES_AT);

        // when
        var verified = signer.verify(token, NOW);

        // then
        assertThat(verified).contains(DELEGATION_ID);
    }

    @Test
    void rejectsATokenWithOneCharacterChanged() {
        // given
        var token = signer.sign(DELEGATION_ID, EXPIRES_AT);
        var firstCharacter = token.charAt(0);
        var tampered = (firstCharacter == 'A' ? 'B' : 'A') + token.substring(1);

        // when
        var verified = signer.verify(tampered, NOW);

        // then
        assertThat(verified).isEmpty();
    }

    @Test
    void rejectsAnExpiredToken() {
        // given
        var token = signer.sign(DELEGATION_ID, EXPIRES_AT);

        // when
        var verified = signer.verify(token, EXPIRES_AT.plusSeconds(1));

        // then
        assertThat(verified).isEmpty();
    }

    @Test
    void rejectsATokenSignedWithAnotherSecret() {
        // given
        var otherSigner = new DelegationLinkSigner("another-secret-of-at-least-32-chars!!".getBytes(UTF_8));
        var token = otherSigner.sign(DELEGATION_ID, EXPIRES_AT);

        // when
        var verified = signer.verify(token, NOW);

        // then
        assertThat(verified).isEmpty();
    }

    @Test
    void rejectsGarbage() {
        // when
        var verified = signer.verify("not-a-token", NOW);

        // then
        assertThat(verified).isEmpty();
    }
}