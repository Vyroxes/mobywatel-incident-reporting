package pl.mobywatel.incidentreporting.report.infrastructure;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(ReportProperties.PREFIX)
record ReportProperties(String userIdPepper, int submissionLimit, Duration submissionWindow) {

    static final String PREFIX = "reports.report";
}