package pl.mobywatel.incidentreporting.delegation.infrastructure;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(DelegationProperties.PREFIX)
record DelegationProperties(String linkSecret, String linkBaseUrl, Duration linkTtl) {

    static final String PREFIX = "reports.delegation";
}