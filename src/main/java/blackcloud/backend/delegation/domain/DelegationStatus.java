package blackcloud.backend.delegation.domain;

public enum DelegationStatus {
    PENDING,
    NO_ADDRESS,
    SEND_FAILED,
    SENT,
    ACCEPTED,
    REJECTED,
    CANCELLED,
    CLOSED,
    ;

    public boolean isDelivered() {
        return this == SENT || this == ACCEPTED || this == CLOSED;
    }
}