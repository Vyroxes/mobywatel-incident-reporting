package blackcloud.backend.routing.infrastructure;

import blackcloud.backend.routing.domain.RoutingRules;
import blackcloud.backend.routing.domain.RoutingTimeout;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class RoutingConfig {

    private static final String LOOKUP_TIMEOUT = "${reports.routing.lookup-timeout:6s}";

    @Bean
    RoutingRules routingRules() {
        return new RoutingRules();
    }

    @Bean
    RoutingTimeout routingTimeout(@Value(LOOKUP_TIMEOUT) Duration timeout) {
        return new RoutingTimeout(timeout);
    }
}
