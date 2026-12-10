package pl.mobywatel.incidentreporting.delegation.domain;

import static pl.mobywatel.incidentreporting.shared.domain.Hashes.hmacSha256;
import static java.nio.charset.StandardCharsets.UTF_8;

import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;
import java.util.Optional;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class DelegationLinkSigner {

    private static final String SEPARATOR = ".";
    private static final String SEPARATOR_PATTERN = "\\.";
    private static final int TOKEN_PARTS = 2;
    private static final int PAYLOAD_PARTS = 2;
    private static final Base64.Encoder ENCODER = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder DECODER = Base64.getUrlDecoder();

    private final byte[] secret;

    public String sign(String delegationId, Instant expiresAt) {
        var payload = ENCODER.encodeToString((delegationId + SEPARATOR + expiresAt.getEpochSecond()).getBytes(UTF_8));
        return payload + SEPARATOR + ENCODER.encodeToString(hmacSha256(secret, payload));
    }

    public Optional<String> verify(String token, Instant now) {
        try {
            return Optional.ofNullable(token).flatMap(value -> verified(value.split(SEPARATOR_PATTERN), now));
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    private Optional<String> verified(String[] parts, Instant now) {
        return parts.length == TOKEN_PARTS && hasValidMac(parts[0], parts[1])
                ? unexpiredId(new String(DECODER.decode(parts[0]), UTF_8).split(SEPARATOR_PATTERN), now)
                : Optional.empty();
    }

    private boolean hasValidMac(String payload, String mac) {
        return MessageDigest.isEqual(hmacSha256(secret, payload), DECODER.decode(mac));
    }

    private static Optional<String> unexpiredId(String[] payload, Instant now) {
        return payload.length == PAYLOAD_PARTS && !Instant.ofEpochSecond(Long.parseLong(payload[1])).isBefore(now)
                ? Optional.of(payload[0])
                : Optional.empty();
    }
}