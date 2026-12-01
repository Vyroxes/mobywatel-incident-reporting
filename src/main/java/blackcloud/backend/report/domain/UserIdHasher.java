package blackcloud.backend.report.domain;

import static blackcloud.backend.shared.domain.Hashes.hmacSha256;

import java.util.HexFormat;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class UserIdHasher {

    private static final String SEPARATOR = "\n";

    private final byte[] pepper;

    public String hash(UserRef user) {
        return HexFormat.of().formatHex(hmacSha256(pepper, user.clientId() + SEPARATOR + user.userId()));
    }
}
