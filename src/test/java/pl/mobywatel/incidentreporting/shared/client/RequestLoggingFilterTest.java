package pl.mobywatel.incidentreporting.shared.client;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

@ExtendWith(OutputCaptureExtension.class)
class RequestLoggingFilterTest {

    @ParameterizedTest
    @ValueSource(strings = {"/api/delegations/test-secret/accept", "/api/%64elegations/test-secret/photo"})
    void redactsDelegationTokenFromRequestLogs(String path, CapturedOutput output) throws Exception {
        var request = new MockHttpServletRequest("POST", "/test" + path);
        request.setContextPath("/test");

        new RequestLoggingFilter().doFilter(request, new MockHttpServletResponse(), (req, res) -> {});

        assertThat(output.getOut()).contains("/api/delegations/[redacted]").doesNotContain("test-secret");
    }
}