package pl.mobywatel.incidentreporting.security.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.HttpHeaders.AUTHORIZATION;
import static org.springframework.http.HttpStatus.FORBIDDEN;
import static org.springframework.http.HttpStatus.UNAUTHORIZED;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import pl.mobywatel.incidentreporting.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;

class SecurityConfigTest extends AbstractIntegrationTest {

    private static final String REPORTS = "/api/v1/reports";
    private static final String PLAIN_BEARER = "Bearer eyJhbGciOiJub25lIn0.eyJzdWIiOiJ4In0.";

    @Test
    void requestWithoutTokenIsRejected() throws Exception {
        // when / then
        mvc.perform(get(REPORTS)).andExpect(status().isUnauthorized());
    }

    @Test
    void plainBearerTokenIsIgnored() throws Exception {
        // when / then
        mvc.perform(get(REPORTS).header(AUTHORIZATION, PLAIN_BEARER)).andExpect(status().isUnauthorized());
    }

    @Test
    void submittingRequiresTheWriteScope() throws Exception {
        // when / then
        mvc.perform(post(REPORTS).with(asMobywatel(READ))).andExpect(status().isForbidden());
    }

    @Test
    void readingRequiresTheReadScope() throws Exception {
        // when / then
        mvc.perform(get(REPORTS).with(asMobywatel(WRITE))).andExpect(status().isForbidden());
    }

    @Test
    void readScopeGrantsAccessToReports() throws Exception {
        // when
        var result = mvc.perform(get(REPORTS).with(asMobywatel(READ))).andReturn();

        // then
        assertThat(result.getResponse().getStatus()).isNotIn(UNAUTHORIZED.value(), FORBIDDEN.value());
    }
}