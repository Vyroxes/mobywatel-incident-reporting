package pl.mobywatel.incidentreporting.report.client.dto;

import pl.mobywatel.incidentreporting.report.application.SubmittedReport;
import pl.mobywatel.incidentreporting.report.domain.ReportStatus;
import java.time.Instant;

public record SubmitReportResponse(String id, String number, ReportStatus status, Instant createdAt) {

    public static SubmitReportResponse from(SubmittedReport submitted) {
        var report = submitted.report();
        return new SubmitReportResponse(
                report.id(),
                report.number(),
                report.status(),
                report.createdAt()
        );
    }
}