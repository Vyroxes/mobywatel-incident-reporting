package blackcloud.backend.classification.infrastructure.ollama;

import static com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
import java.util.Map;

@JsonInclude(NON_NULL)
record OllamaChatRequest(
        String model,
        List<OllamaMessage> messages,
        boolean stream,
        Object format,
        @JsonProperty("keep_alive") String keepAlive,
        Map<String, Object> options
) {

    private static final Map<String, Object> DETERMINISTIC = Map.of("temperature", 0);

    static OllamaChatRequest of(String model, String keepAlive, List<OllamaMessage> messages, Object format) {
        return new OllamaChatRequest(model, messages, false, format, keepAlive, DETERMINISTIC);
    }
}
