package pl.mobywatel.incidentreporting.classification.infrastructure.ollama;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import pl.mobywatel.incidentreporting.classification.domain.CategorySuggestion;
import pl.mobywatel.incidentreporting.shared.domain.Category;
import java.time.Duration;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.json.JsonMapper;

class OllamaCategoryClassifierAdapterTest {

    private static final String OLLAMA = "http://ollama";
    private static final String MODEL = "qwen3.5:4b-q4_K_M";
    private static final byte[] PREVIEW = {1, 2, 3};
    private static final JsonMapper JSON = JsonMapper.builder().build();

    private final RestClient.Builder client = RestClient.builder().baseUrl(OLLAMA);
    private final MockRestServiceServer ollama = MockRestServiceServer.bindTo(client).build();
    private final OllamaCategoryClassifierAdapter adapter = new OllamaCategoryClassifierAdapter(client.build(),
            new ClassificationProperties(OLLAMA, MODEL, null, null, Duration.ofSeconds(5), "30m"), JSON);

    @Test
    void classifiesThePhotoInOneStructuredRequest() {
        ollama.expect(requestTo(OLLAMA + "/api/chat"))
                .andExpect(jsonPath("$.model").value(MODEL))
                .andExpect(jsonPath("$.messages[1].images[0]").value("AQID"))
                .andExpect(jsonPath("$.think").value(false))
                .andExpect(jsonPath("$.stream").value(false))
                .andExpect(jsonPath("$.options.num_ctx").value(4096))
                .andExpect(jsonPath("$.format.additionalProperties").value(false))
                .andRespond(withSuccess(chat("""
                        {"smoke_source":"UNKNOWN","category":"WASTE","summary":"W lesie leżą porzucone opony.","confidence":0.95}
                        """), APPLICATION_JSON));

        assertThat(adapter.classify(PREVIEW)).map(CategorySuggestion::category).hasValue(Category.WASTE);
        ollama.verify();
    }

    @Test
    void likelyNormalPhotoRequiresReview() {
        givenAnswer("""
                {"smoke_source":"UNKNOWN","category":"NONE","summary":"Na zdjęciu widać zwykłą ulicę.","confidence":0.94}
                """);

        assertThat(adapter.classify(PREVIEW)).isEmpty();
    }

    @Test
    void unrelatedPhotoIsRejectedOnlyAfterSecondConfirmation() {
        var answer = """
                {"smoke_source":"UNKNOWN","category":"NONE","summary":"Na zdjęciu widać dokument.","confidence":0.99}
                """;
        givenAnswer(answer.replace("0.99", "0.95"));
        givenAnswer(answer);

        assertThat(adapter.classify(PREVIEW)).map(CategorySuggestion::showsProblem).hasValue(false);
        ollama.verify();
    }

    @Test
    void secondLookCanPreventRejection() {
        givenAnswer("""
                {"smoke_source":"UNKNOWN","category":"NONE","summary":"Widać zwykłą ulicę.","confidence":0.95}
                """);
        ollama.expect(requestTo(OLLAMA + "/api/chat"))
                .andExpect(jsonPath("$.messages[1].content").value(
                        "Does any part show outdoors or a potentially relevant scene? If yes or unsure, return UNCERTAIN."))
                .andRespond(withSuccess(chat("""
                        {"smoke_source":"UNKNOWN","category":"UNCERTAIN","summary":"Zdjęcie przedstawia drogę.","confidence":0.99}
                        """), APPLICATION_JSON));
        assertThat(adapter.classify(PREVIEW)).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(ints = {4096, 8192, 12288})
    void largeModelNeedsEnoughMemoryAndMustFitEntirelyOnGpu(int freeMiB, @TempDir Path temp) throws Exception {
        var memory = Files.writeString(temp.resolve("free-mib"), Integer.toString(freeMiB));
        var large = "qwen3.5:9b-q4_K_M";
        var auto = new OllamaCategoryClassifierAdapter(client.build(),
                new ClassificationProperties(OLLAMA, MODEL, large, memory.toString(), Duration.ofSeconds(5), "30m"), JSON);
        var answer = """
                {"smoke_source":"UNKNOWN","category":"WASTE","summary":"W lesie leżą opony.","confidence":0.95}
                """;
        if (freeMiB >= 8192) {
            ollama.expect(requestTo(OLLAMA + "/api/chat"))
                    .andExpect(jsonPath("$.model").value(large))
                    .andRespond(withSuccess(chat(answer), APPLICATION_JSON));
            ollama.expect(requestTo(OLLAMA + "/api/ps"))
                    .andRespond(withSuccess(JSON.writeValueAsString(Map.of("models", java.util.List.of(
                            Map.of("name", large, "size", 6000, "size_vram", freeMiB == 8192 ? 3000 : 6000)))),
                            APPLICATION_JSON));
        }
        if (freeMiB <= 8192) {
            ollama.expect(requestTo(OLLAMA + "/api/chat"))
                    .andExpect(jsonPath("$.model").value(MODEL))
                    .andRespond(withSuccess(chat(answer), APPLICATION_JSON));
        }
        assertThat(auto.classify(PREVIEW)).map(CategorySuggestion::category).hasValue(Category.WASTE);
        ollama.verify();
    }

    @ParameterizedTest
    @ValueSource(strings = {
            """
            {"smoke_source":"UNKNOWN","category":"UNCERTAIN","summary":"Obraz jest niewyraźny.","confidence":0.5}
            """,
            """
            {"smoke_source":"UNKNOWN","category":"UNKNOWN","summary":"Brak rozpoznania.","confidence":0.5}
            """,
            """
            {"smoke_source":"UNKNOWN","category":"WASTE","summary":"Widać opony.","confidence":95}
            """,
            """
            {"smoke_source":"UNKNOWN","category":"WASTE","summary":"Widać opony.","confidence":"0.95"}
            """,
            """
            {"smoke_source":"UNKNOWN","category":"WASTE","summary":"   ","confidence":0.95}
            """,
            """
            {"smoke_source":"UNKNOWN","category":"WASTE","confidence":0.95}
            """,
            """
            {"smoke_source":"UNKNOWN","category":"AIR","summary":"Widać dym.","confidence":0.95}
            """,
            "not JSON"
    })
    void uncertainOrInvalidResponseProvidesNoSuggestion(String answer) {
        givenAnswer(answer);

        assertThat(adapter.classify(PREVIEW)).isEmpty();
    }

    private void givenAnswer(String answer) {
        ollama.expect(requestTo(OLLAMA + "/api/chat"))
                .andRespond(withSuccess(chat(answer), APPLICATION_JSON));
    }

    private static String chat(String answer) {
        return JSON.writeValueAsString(Map.of("message", Map.of("role", "assistant", "content", answer)));
    }
}
