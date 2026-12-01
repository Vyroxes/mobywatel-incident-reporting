package blackcloud.backend.institution.infrastructure.jst;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(JstProperties.PREFIX)
record JstProperties(String jstDirectoryUrl, String jstImportCron, boolean jstImportOnStartup) {

    static final String PREFIX = "reports.institution";
}
