package pl.mobywatel.incidentreporting.tracking.application;

import pl.mobywatel.incidentreporting.report.domain.UserRef;
import pl.mobywatel.incidentreporting.shared.domain.Page;
import pl.mobywatel.incidentreporting.shared.domain.PageQuery;
import pl.mobywatel.incidentreporting.tracking.domain.ReportDetails;
import pl.mobywatel.incidentreporting.tracking.domain.ReportOverview;
import org.springframework.core.io.Resource;

public interface TrackingFacade {

    Page<ReportOverview> reportsOf(UserRef user, PageQuery page);

    ReportDetails details(UserRef user, String reportId);

    Resource afterPhoto(UserRef user, String reportId);
}