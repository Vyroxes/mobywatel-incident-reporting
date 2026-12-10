package pl.mobywatel.incidentreporting.institution.infrastructure.dns;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(EmailCheckProperties.PREFIX)
record EmailCheckProperties(boolean mxCheck) {

    static final String PREFIX = "reports.institution";
}