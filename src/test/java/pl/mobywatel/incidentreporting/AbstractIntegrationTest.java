package pl.mobywatel.incidentreporting;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;

import java.util.Arrays;
import java.util.UUID;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.testcontainers.postgresql.PostgreSQLContainer;

@SpringBootTest(properties = {
        "spring.docker.compose.enabled=false",
        "reports.photo.storage-directory=target/test-photos",
        "reports.institution.file=target/no-institutions-file.yaml",
        "reports.institution.jst-file=target/no-jst-file.yaml",
        "reports.institution.jst-import-on-startup=false",
        "reports.institution.jst-import-cron=-",
        "reports.security.issuer-uri=http://keycloak.test/realms/mobywatel-incident-reporting",
        "reports.security.jwk-set-uri=http://keycloak.test/realms/mobywatel-incident-reporting/protocol/openid-connect/certs",
        "reports.report.user-id-pepper=integration-test-pepper-of-at-least-32-chars",
        "reports.report.submission-limit=1000",
        "reports.delegation.link-secret=integration-test-secret-of-at-least-32-chars",
        "reports.delegation.link-base-url=http://localhost/delegation.html?token="
})
@AutoConfigureMockMvc
@ExtendWith(DockerAvailableCondition.class)
public abstract class AbstractIntegrationTest {

    protected static final String MOBYWATEL = "mobywatel-backend";
    protected static final String WRITE = "reports:write";
    protected static final String READ = "reports:read";

    private static final String SCOPE_PREFIX = "SCOPE_";

    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:18-alpine");

    @Autowired
    protected MockMvc mvc;

    protected static RequestPostProcessor asMobywatel(String... scopes) {
        return jwt()
                .jwt(token -> token.subject(MOBYWATEL).claim("azp", MOBYWATEL))
                .authorities(Arrays.stream(scopes)
                        .map(scope -> (GrantedAuthority) new SimpleGrantedAuthority(SCOPE_PREFIX + scope))
                        .toList());
    }

    protected static String pseudonym() {
        return "user-" + UUID.randomUUID();
    }
}