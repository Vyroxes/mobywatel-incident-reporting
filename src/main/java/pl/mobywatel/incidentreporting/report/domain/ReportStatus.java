package pl.mobywatel.incidentreporting.report.domain;

public enum ReportStatus {
    RECEIVED,
    PROCESSING,
    DELEGATED,
    ACCEPTED,
    RESOLVED,
    NEEDS_REVIEW,
    NOT_PUBLIC_ROAD,
    REJECTED,
    CANCELLED,
}