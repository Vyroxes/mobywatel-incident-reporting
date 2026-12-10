package pl.mobywatel.incidentreporting.registry.infrastructure.http;

import static pl.mobywatel.incidentreporting.shared.infrastructure.HttpRequestFactories.withTimeout;
import static org.springframework.http.HttpHeaders.USER_AGENT;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
class RegistryConfig {

    static final String REGISTRY_CLIENT = "registryRestClient";

    @Bean(REGISTRY_CLIENT)
    RestClient registryRestClient(RestClient.Builder builder, RegistryProperties properties) {
        return builder.requestFactory(withTimeout(properties.timeout()))
                .defaultHeader(USER_AGENT, properties.userAgent())
                .build();
    }
}