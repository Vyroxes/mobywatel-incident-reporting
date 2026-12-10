package pl.mobywatel.incidentreporting.delegation.infrastructure.mail;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class DelegationMailConfig {

    @Bean
    DelegationMailTemplate delegationMailTemplate() {
        return DelegationMailTemplate.load();
    }
}