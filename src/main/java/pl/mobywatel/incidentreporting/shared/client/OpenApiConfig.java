package pl.mobywatel.incidentreporting.shared.client;

import static io.swagger.v3.oas.models.security.SecurityScheme.Type.OAUTH2;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.OAuthFlow;
import io.swagger.v3.oas.models.security.OAuthFlows;
import io.swagger.v3.oas.models.security.Scopes;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class OpenApiConfig {

    private static final String OAUTH = "mobywatel-client-credentials";
    private static final String TITLE = "Citizen reports API";
    private static final String VERSION = "v1";
    private static final String ISSUER_URI = "${reports.security.issuer-uri}";
    private static final String TOKEN_URL = "%s/protocol/openid-connect/token";
    private static final String DESCRIPTION = """
            Contract for mObywatel: submit a report (photo + coordinates) and read its status.
            Authorization: OAuth 2.0 client credentials, client authentication private_key_jwt (RFC 7523),
            sender-constrained DPoP access tokens (RFC 9449): send `Authorization: DPoP <token>` and a `DPoP` proof
            on every request. Plain Bearer tokens are rejected. Scopes: reports:write, reports:read.
            The user is identified by a pseudonymous `X-User-Id` assigned by mObywatel (never PESEL).
            Institutions answer through the signed link from the e-mail (/api/delegations/{token}).
            """;

    @Bean
    OpenAPI openApi(@Value(ISSUER_URI) String issuerUri) {
        return new OpenAPI()
                .info(new Info().title(TITLE).version(VERSION).description(DESCRIPTION))
                .components(new Components().addSecuritySchemes(OAUTH, securityScheme(issuerUri)))
                .addSecurityItem(new SecurityRequirement().addList(OAUTH));
    }

    private static SecurityScheme securityScheme(String issuerUri) {
        var flow = new OAuthFlow().tokenUrl(TOKEN_URL.formatted(issuerUri)).scopes(scopes());
        return new SecurityScheme().type(OAUTH2).flows(new OAuthFlows().clientCredentials(flow));
    }

    private static Scopes scopes() {
        return new Scopes()
                .addString("reports:write", "Submit reports")
                .addString("reports:read", "Read report status");
    }
}