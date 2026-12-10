package pl.mobywatel.incidentreporting.delegation.infrastructure.mail;

import java.util.Optional;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(DelegationMailProperties.PREFIX)
record DelegationMailProperties(String mailFrom, String mailRedirectTo, String electronicDeliveryMailbox) {

    static final String PREFIX = "reports.delegation";

    Optional<String> redirect() {
        return Optional.ofNullable(mailRedirectTo).filter(address -> !address.isBlank());
    }
}