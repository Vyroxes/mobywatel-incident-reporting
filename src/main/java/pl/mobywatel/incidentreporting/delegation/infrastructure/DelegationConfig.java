package pl.mobywatel.incidentreporting.delegation.infrastructure;

import static pl.mobywatel.incidentreporting.shared.domain.Hashes.randomToken;
import static java.nio.charset.StandardCharsets.UTF_8;

import pl.mobywatel.incidentreporting.delegation.domain.DelegationLinkSigner;
import pl.mobywatel.incidentreporting.delegation.domain.DelegationLinks;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Slf4j
@Configuration
class DelegationConfig {

    private static final int MIN_SECRET_LENGTH = 32;
    private static final String RANDOM_SECRET_LOG =
            "DELEGATION_LINK_SECRET is missing or shorter than 32 characters: using a random secret, "
                    + "institution links stop working after a restart";

    @Bean
    DelegationLinks delegationLinks(DelegationProperties properties) {
        var signer = new DelegationLinkSigner(secretOf(properties).getBytes(UTF_8));
        return new DelegationLinks(signer, properties.linkBaseUrl(), properties.linkTtl());
    }

    private static String secretOf(DelegationProperties properties) {
        var secret = properties.linkSecret();
        return secret != null && secret.length() >= MIN_SECRET_LENGTH ? secret : randomSecret();
    }

    private static String randomSecret() {
        log.warn(RANDOM_SECRET_LOG);
        return randomToken() + randomToken();
    }
}