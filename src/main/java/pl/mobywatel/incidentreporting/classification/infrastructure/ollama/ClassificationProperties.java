package pl.mobywatel.incidentreporting.classification.infrastructure.ollama;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(ClassificationProperties.PREFIX)
record ClassificationProperties(
        String baseUrl,
        String model,
        String largeModel,
        String gpuMemoryFile,
        Duration timeout,
        String keepAlive
) {

    static final String PREFIX = "reports.classification";
}