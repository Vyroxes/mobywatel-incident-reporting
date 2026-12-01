package blackcloud.backend.tracking.application;

import blackcloud.backend.report.domain.UserRef;
import blackcloud.backend.shared.domain.Page;
import blackcloud.backend.shared.domain.PageQuery;
import blackcloud.backend.tracking.domain.ReportDetails;
import blackcloud.backend.tracking.domain.ReportOverview;
import org.springframework.core.io.Resource;

public interface TrackingFacade {

    Page<ReportOverview> reportsOf(UserRef user, PageQuery page);

    ReportDetails details(UserRef user, String reportId);

    Resource afterPhoto(UserRef user, String reportId);
}
