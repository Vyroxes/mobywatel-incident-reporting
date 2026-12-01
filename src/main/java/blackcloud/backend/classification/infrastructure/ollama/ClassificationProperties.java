package blackcloud.backend.classification.infrastructure.ollama;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(ClassificationProperties.PREFIX)
record ClassificationProperties(
        String baseUrl,
        String visionModel,
        String textModel,
        Duration timeout,
        String keepAlive
) {

    static final String PREFIX = "reports.classification";
}
