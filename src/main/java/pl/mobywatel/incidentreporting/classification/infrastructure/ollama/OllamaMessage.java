package pl.mobywatel.incidentreporting.classification.infrastructure.ollama;

import static com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;

@JsonInclude(NON_NULL)
record OllamaMessage(String role, String content, List<String> images) {

    private static final String SYSTEM = "system";
    private static final String USER = "user";

    static OllamaMessage system(String content) {
        return new OllamaMessage(SYSTEM, content, null);
    }

    static OllamaMessage user(String content) {
        return new OllamaMessage(USER, content, null);
    }

    static OllamaMessage userWithImage(String content, String base64Image) {
        return new OllamaMessage(USER, content, List.of(base64Image));
    }
}