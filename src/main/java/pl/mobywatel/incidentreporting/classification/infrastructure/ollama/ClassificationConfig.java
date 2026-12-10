package pl.mobywatel.incidentreporting.classification.infrastructure.ollama;

import static pl.mobywatel.incidentreporting.shared.infrastructure.HttpRequestFactories.withTimeout;

import pl.mobywatel.incidentreporting.classification.domain.ClassificationTimeout;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
class ClassificationConfig {

    static final String OLLAMA_CLIENT = "ollamaRestClient";

    @Bean
    ClassificationTimeout classificationTimeout(ClassificationProperties properties) {
        return new ClassificationTimeout(properties.timeout());
    }

    @Bean(OLLAMA_CLIENT)
    RestClient ollamaRestClient(RestClient.Builder builder, ClassificationProperties properties) {
        return builder.baseUrl(properties.baseUrl()).requestFactory(withTimeout(properties.timeout())).build();
    }
}