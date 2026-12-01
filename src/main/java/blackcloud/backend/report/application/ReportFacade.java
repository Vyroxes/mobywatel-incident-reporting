package blackcloud.backend.report.application;

import blackcloud.backend.report.domain.Report;
import blackcloud.backend.report.domain.ReportStatus;
import blackcloud.backend.report.domain.UserRef;
import blackcloud.backend.shared.domain.Category;
import blackcloud.backend.shared.domain.Page;
import blackcloud.backend.shared.domain.PageQuery;

public interface ReportFacade {

    SubmittedReport submit(SubmitReportCommand command);

    Report report(String reportId);

    Report reportOf(UserRef user, String reportId);

    Page<Report> reportsOf(UserRef user, PageQuery page);

    void classify(String reportId, Category category, Category suggestedCategory);

    void changeStatus(String reportId, ReportStatus status);

    void resolve(String reportId, String afterPhotoId);
}
