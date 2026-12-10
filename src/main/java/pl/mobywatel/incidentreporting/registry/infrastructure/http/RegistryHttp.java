package pl.mobywatel.incidentreporting.registry.infrastructure.http;

import static pl.mobywatel.incidentreporting.registry.domain.RegistryUnavailableException.noAnswer;
import static pl.mobywatel.incidentreporting.registry.infrastructure.http.RegistryConfig.REGISTRY_CLIENT;
import static java.nio.charset.StandardCharsets.UTF_8;
import static org.springframework.http.MediaType.APPLICATION_FORM_URLENCODED;

import pl.mobywatel.incidentreporting.registry.domain.Registry;
import java.net.URI;
import java.util.function.Supplier;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Component
@RequiredArgsConstructor
class RegistryHttp {

    private static final String EMPTY_ANSWER = "empty answer";
    private static final String NULL_TEXT = "Null";

    @Qualifier(REGISTRY_CLIENT)
    private final RestClient restClient;
    private final ObjectMapper objectMapper;

    static String text(JsonNode node) {
        if (node == null || node.isNull() || node.isMissingNode()) {
            return null;
        }
        var value = node.asString().strip();
        return value.isEmpty() || NULL_TEXT.equalsIgnoreCase(value) ? null : value;
    }

    String getText(Registry registry, URI uri) {
        return new String(call(registry, () -> restClient.get().uri(uri).retrieve().body(byte[].class)), UTF_8);
    }

    JsonNode getJson(Registry registry, URI uri) {
        return parse(registry, call(registry, () -> restClient.get().uri(uri).retrieve().body(byte[].class)));
    }

    JsonNode postFormJson(Registry registry, URI uri, String form) {
        return parse(registry, call(registry, () -> restClient.post().uri(uri)
                .contentType(APPLICATION_FORM_URLENCODED)
                .body(form)
                .retrieve()
                .body(byte[].class)));
    }

    private JsonNode parse(Registry registry, byte[] body) {
        try {
            return objectMapper.readTree(body);
        } catch (JacksonException e) {
            throw noAnswer(registry, e);
        }
    }

    private static byte[] call(Registry registry, Supplier<byte[]> request) {
        try {
            return nonEmpty(registry, request.get());
        } catch (RestClientException e) {
            throw noAnswer(registry, e);
        }
    }

    private static byte[] nonEmpty(Registry registry, byte[] body) {
        if (body == null || body.length == 0) {
            throw noAnswer(registry, EMPTY_ANSWER);
        }
        return body;
    }
}