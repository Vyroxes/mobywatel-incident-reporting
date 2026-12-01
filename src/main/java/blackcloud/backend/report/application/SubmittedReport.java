package blackcloud.backend.report.application;

import blackcloud.backend.report.domain.Report;

public record SubmittedReport(Report report, boolean created) {

    static SubmittedReport fresh(Report report) {
        return new SubmittedReport(report, true);
    }

    static SubmittedReport replayed(Report report) {
        return new SubmittedReport(report, false);
    }
}
