package pl.mobywatel.incidentreporting.report.domain;

import static pl.mobywatel.incidentreporting.shared.domain.DomainException.forbidden;
import static pl.mobywatel.incidentreporting.shared.domain.DomainException.invalid;

import java.util.regex.Pattern;

public record UserRef(String clientId, String userId) {

    private static final String USER_ID_INVALID_KEY = "report.user-id.invalid";
    private static final String CLIENT_MISSING_KEY = "access.denied";
    private static final Pattern USER_ID = Pattern.compile("^[A-Za-z0-9._:\\-]{8,128}$");

    public UserRef {
        requireClient(clientId);
        userId = validUserId(userId);
    }

    public static UserRef of(String clientId, String userId) {
        return new UserRef(clientId, userId);
    }

    private static void requireClient(String clientId) {
        if (clientId == null || clientId.isBlank()) {
            throw forbidden(CLIENT_MISSING_KEY);
        }
    }

    private static String validUserId(String userId) {
        var stripped = userId == null ? "" : userId.strip();
        if (!USER_ID.matcher(stripped).matches()) {
            throw invalid(USER_ID_INVALID_KEY);
        }
        return stripped;
    }
}