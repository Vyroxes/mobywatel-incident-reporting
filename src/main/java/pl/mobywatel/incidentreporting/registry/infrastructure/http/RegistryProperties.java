package pl.mobywatel.incidentreporting.registry.infrastructure.http;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(RegistryProperties.PREFIX)
record RegistryProperties(
        String uldkUrl,
        String bdlUrl,
        String gdosUrl,
        String overpassUrl,
        Duration timeout,
        String userAgent
) {

    static final String PREFIX = "reports.registry";
}