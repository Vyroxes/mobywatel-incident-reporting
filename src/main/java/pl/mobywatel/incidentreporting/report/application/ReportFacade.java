package pl.mobywatel.incidentreporting.report.application;

import pl.mobywatel.incidentreporting.report.domain.Report;
import pl.mobywatel.incidentreporting.report.domain.ReportStatus;
import pl.mobywatel.incidentreporting.report.domain.UserRef;
import pl.mobywatel.incidentreporting.shared.domain.Category;
import pl.mobywatel.incidentreporting.shared.domain.Page;
import pl.mobywatel.incidentreporting.shared.domain.PageQuery;

public interface ReportFacade {

    SubmittedReport submit(SubmitReportCommand command);

    Report report(String reportId);

    Report reportOf(UserRef user, String reportId);

    Page<Report> reportsOf(UserRef user, PageQuery page);

    void classify(String reportId, Category category, Category suggestedCategory);

    void changeStatus(String reportId, ReportStatus status);

    void resolve(String reportId, String afterPhotoId);
}