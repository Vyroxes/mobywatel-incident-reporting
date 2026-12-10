package pl.mobywatel.incidentreporting.security.client;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(SecurityProperties.PREFIX)
record SecurityProperties(String issuerUri, String jwkSetUri, String audience) {

    static final String PREFIX = "reports.security";
}