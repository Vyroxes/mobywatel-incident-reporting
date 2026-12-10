package pl.mobywatel.incidentreporting.institution.infrastructure.jst;

import static pl.mobywatel.incidentreporting.shared.infrastructure.HttpRequestFactories.withTimeout;

import java.time.Duration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
class JstConfig {

    static final String JST_DIRECTORY_CLIENT = "jstDirectoryRestClient";

    private static final Duration JST_DIRECTORY_TIMEOUT = Duration.ofSeconds(60);

    @Bean(JST_DIRECTORY_CLIENT)
    RestClient jstDirectoryRestClient(RestClient.Builder builder) {
        return builder.requestFactory(withTimeout(JST_DIRECTORY_TIMEOUT)).build();
    }
}