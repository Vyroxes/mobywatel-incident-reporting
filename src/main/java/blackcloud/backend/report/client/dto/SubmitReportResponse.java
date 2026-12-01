package blackcloud.backend.report.client.dto;

import blackcloud.backend.report.application.SubmittedReport;
import blackcloud.backend.report.domain.ReportStatus;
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
