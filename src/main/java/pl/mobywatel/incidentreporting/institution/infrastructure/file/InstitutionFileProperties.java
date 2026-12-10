package pl.mobywatel.incidentreporting.institution.infrastructure.file;

import java.nio.file.Path;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(InstitutionFileProperties.PREFIX)
record InstitutionFileProperties(Path file, Path jstFile) {

    static final String PREFIX = "reports.institution";

    InstitutionFileProperties {
        file = file.toAbsolutePath().normalize();
        jstFile = jstFile.toAbsolutePath().normalize();
    }
}