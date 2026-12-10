package pl.mobywatel.incidentreporting.delegation.domain;

public enum DelegationStatus {
    PENDING,
    NO_ADDRESS,
    SEND_FAILED,
    SENT,
    ACCEPTED,
    REJECTED,
    TRANSFERRED,
    CANCELLED,
    CLOSED,
    ;

    public boolean isDelivered() {
        return this == SENT || this == ACCEPTED || this == CLOSED;
    }
}