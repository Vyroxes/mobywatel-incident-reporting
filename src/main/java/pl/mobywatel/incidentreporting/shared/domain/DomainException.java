package pl.mobywatel.incidentreporting.shared.domain;

import static pl.mobywatel.incidentreporting.shared.domain.ErrorReason.CONFLICT;
import static pl.mobywatel.incidentreporting.shared.domain.ErrorReason.FORBIDDEN;
import static pl.mobywatel.incidentreporting.shared.domain.ErrorReason.INVALID;
import static pl.mobywatel.incidentreporting.shared.domain.ErrorReason.NOT_FOUND;
import static pl.mobywatel.incidentreporting.shared.domain.ErrorReason.TOO_MANY_REQUESTS;
import static pl.mobywatel.incidentreporting.shared.domain.ErrorReason.UNAVAILABLE;
import static lombok.AccessLevel.PRIVATE;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.Accessors;

@Getter
@Accessors(fluent = true)
@RequiredArgsConstructor(access = PRIVATE)
public class DomainException extends RuntimeException {

    private final ErrorReason reason;
    private final String messageKey;

    public static DomainException notFound(String messageKey) {
        return new DomainException(NOT_FOUND, messageKey);
    }

    public static DomainException conflict(String messageKey) {
        return new DomainException(CONFLICT, messageKey);
    }

    public static DomainException invalid(String messageKey) {
        return new DomainException(INVALID, messageKey);
    }

    public static DomainException forbidden(String messageKey) {
        return new DomainException(FORBIDDEN, messageKey);
    }

    public static DomainException tooManyRequests(String messageKey) {
        return new DomainException(TOO_MANY_REQUESTS, messageKey);
    }

    public static DomainException unavailable(String messageKey) {
        return new DomainException(UNAVAILABLE, messageKey);
    }

    @Override
    public String getMessage() {
        return messageKey;
    }
}