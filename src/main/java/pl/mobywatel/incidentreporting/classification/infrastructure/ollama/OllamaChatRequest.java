package pl.mobywatel.incidentreporting.classification.infrastructure.ollama;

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
        boolean think,
        Object format,
        @JsonProperty("keep_alive") String keepAlive,
        Map<String, Object> options
) {

}
