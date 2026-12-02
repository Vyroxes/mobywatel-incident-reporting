package blackcloud.backend.report.domain;

public enum ReportStatus {
    RECEIVED,
    PROCESSING,
    DELEGATED,
    ACCEPTED,
    RESOLVED,
    NEEDS_REVIEW,
    EMERGENCY,
    NOT_PUBLIC_ROAD,
    REJECTED,
    CANCELLED,
}