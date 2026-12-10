package pl.mobywatel.incidentreporting.registry.infrastructure.http;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.params.provider.Arguments.arguments;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.http.MediaType.TEXT_HTML;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withGatewayTimeout;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import pl.mobywatel.incidentreporting.registry.domain.Registry;
import pl.mobywatel.incidentreporting.registry.domain.RegistryUnavailableException;
import java.net.URI;
import java.net.http.HttpTimeoutException;
import java.util.stream.Stream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.client.ResponseCreator;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.json.JsonMapper;

class RegistryHttpTest {

    private static final URI OVERPASS = URI.create("https://overpass.test/api/interpreter");
    private static final String QUERY = "data=query";

    private final RestClient.Builder builder = RestClient.builder();
    private final MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
    private final RegistryHttp http = new RegistryHttp(builder.build(), JsonMapper.builder().build());

    @ParameterizedTest(name = "Case #{index}: {0}")
    @MethodSource("unusableAnswers")
    void unusableAnswerMeansRegistryIsUnavailable(String description, ResponseCreator answer) {
        // given
        server.expect(requestTo(OVERPASS)).andRespond(answer);

        // when / then
        assertThatThrownBy(() -> http.postFormJson(Registry.ROADS, OVERPASS, QUERY))
                .isInstanceOf(RegistryUnavailableException.class);
    }

    static Stream<Arguments> unusableAnswers() {
        return Stream.of(
                arguments("no answer within the time limit", withException(new HttpTimeoutException("timed out"))),
                arguments("overloaded server", withGatewayTimeout()),
                arguments("empty answer", withSuccess("", APPLICATION_JSON)),
                arguments("error page instead of JSON", withSuccess("<html>busy</html>", TEXT_HTML))
        );
    }
}