package pl.mobywatel.incidentreporting.security.client;

import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.security.config.http.SessionCreationPolicy.STATELESS;
import static org.springframework.security.oauth2.jose.jws.SignatureAlgorithm.ES256;
import static org.springframework.security.oauth2.jose.jws.SignatureAlgorithm.RS256;
import static org.springframework.security.oauth2.jwt.JwtClaimNames.AUD;
import static org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter.ReferrerPolicy.NO_REFERRER;

import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.annotation.web.configurers.AuthorizeHttpRequestsConfigurer;
import org.springframework.security.config.annotation.web.configurers.oauth2.server.resource.OAuth2ResourceServerConfigurer;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.header.writers.DelegatingRequestMatcherHeaderWriter;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;

@Configuration
class SecurityConfig {

    private static final String WRITE_SCOPE = "SCOPE_reports:write";
    private static final String READ_SCOPE = "SCOPE_reports:read";
    private static final String REPORTS_PATH = "/api/v1/reports";
    private static final String REPORT_PATHS = "/api/v1/reports/**";
    private static final String DELEGATION_PAGE = "/delegation.html";
    private static final String[] PUBLIC_PATHS = {
            "/api/delegations/**", "/actuator/health/**", "/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html",
            DELEGATION_PAGE, "/hedgehog.webp", "/error",
    };
    private static final String CONFIRMATION_CLAIM = "cnf";
    private static final String KEY_THUMBPRINT = "jkt";

    @Bean
    SecurityFilterChain apiSecurity(HttpSecurity http, JwtDecoder jwtDecoder) {
        return statelessApi(http)
                .headers(headers -> headers.addHeaderWriter(new DelegatingRequestMatcherHeaderWriter(
                        PathPatternRequestMatcher.withDefaults().matcher(DELEGATION_PAGE),
                        new ReferrerPolicyHeaderWriter(NO_REFERRER))))
                .oauth2ResourceServer(oauth2 -> dpopResourceServer(oauth2, jwtDecoder))
                .authorizeHttpRequests(SecurityConfig::authorizeEndpoints)
                .build();
    }

    @Bean
    JwtDecoder jwtDecoder(SecurityProperties properties) {
        var decoder = NimbusJwtDecoder.withJwkSetUri(properties.jwkSetUri())
                .jwsAlgorithms(SecurityConfig::acceptedAlgorithms)
                .build();
        decoder.setJwtValidator(tokenValidator(properties));
        return decoder;
    }

    @Bean
    UserDetailsService noUsers() {
        return new InMemoryUserDetailsManager();
    }

    private static HttpSecurity statelessApi(HttpSecurity http) {
        return http.csrf(AbstractHttpConfigurer::disable).formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable).logout(AbstractHttpConfigurer::disable)
                .requestCache(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(STATELESS));
    }

    private static void dpopResourceServer(OAuth2ResourceServerConfigurer<HttpSecurity> oauth2, JwtDecoder decoder) {
        oauth2.bearerTokenResolver(request -> null)
                .jwt(jwt -> jwt.decoder(decoder))
                .dPoP(Customizer.withDefaults());
    }

    private static void authorizeEndpoints(
            AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry auth
    ) {
        auth.requestMatchers(POST, REPORTS_PATH).hasAuthority(WRITE_SCOPE)
                .requestMatchers(GET, REPORTS_PATH, REPORT_PATHS).hasAuthority(READ_SCOPE)
                .requestMatchers(PUBLIC_PATHS).permitAll()
                .anyRequest().denyAll();
    }

    private static void acceptedAlgorithms(Set<SignatureAlgorithm> algorithms) {
        algorithms.add(RS256);
        algorithms.add(ES256);
    }

    private static OAuth2TokenValidator<Jwt> tokenValidator(SecurityProperties properties) {
        return new DelegatingOAuth2TokenValidator<>(
                JwtValidators.createDefaultWithIssuer(properties.issuerUri()),
                new JwtClaimValidator<List<String>>(AUD, audiences -> hasAudience(audiences, properties.audience())),
                new JwtClaimValidator<Map<String, Object>>(CONFIRMATION_CLAIM, SecurityConfig::hasKeyThumbprint));
    }

    private static boolean hasAudience(List<String> audiences, String expected) {
        return audiences != null && audiences.contains(expected);
    }

    private static boolean hasKeyThumbprint(Map<String, Object> confirmation) {
        return confirmation != null && confirmation.get(KEY_THUMBPRINT) != null;
    }
}