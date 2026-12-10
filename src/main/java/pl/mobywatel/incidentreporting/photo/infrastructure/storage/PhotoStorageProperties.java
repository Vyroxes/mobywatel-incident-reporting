package pl.mobywatel.incidentreporting.photo.infrastructure.storage;

import java.nio.file.Path;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(PhotoStorageProperties.PREFIX)
record PhotoStorageProperties(Path storageDirectory) {

    static final String PREFIX = "reports.photo";

    PhotoStorageProperties {
        storageDirectory = storageDirectory.toAbsolutePath().normalize();
    }
}