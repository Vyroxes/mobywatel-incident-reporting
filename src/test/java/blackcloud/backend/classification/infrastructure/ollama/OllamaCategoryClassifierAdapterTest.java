package blackcloud.backend.classification.infrastructure.ollama;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import blackcloud.backend.classification.domain.CategorySuggestion;
import blackcloud.backend.shared.domain.Category;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.client.ClientHttpRequest;
import org.springframework.mock.http.client.MockClientHttpRequest;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.json.JsonMapper;

class OllamaCategoryClassifierAdapterTest {

    private static final String OLLAMA = "http://ollama";
    private static final String CHAT = OLLAMA + "/api/chat";
    private static final byte[] PREVIEW = {1, 2, 3};
    private static final JsonMapper JSON = JsonMapper.builder().build();

    private final RestClient.Builder client = RestClient.builder().baseUrl(OLLAMA);
    private final MockRestServiceServer ollama = MockRestServiceServer.bindTo(client).build();
    private final OllamaCategoryClassifierAdapter adapter = new OllamaCategoryClassifierAdapter(client.build(),
            new ClassificationProperties(OLLAMA, "vision", "text", Duration.ofSeconds(5), "5m"), JSON);

    @Test
    void photoWithoutAnyProblemComesBackWithoutCategory() {
        // given
        givenOllamaAnswers("A smiling person with dreadlocks in a plain room.", "NONE");

        // when
        var suggestion = adapter.classify(PREVIEW);

        // then
        assertThat(suggestion).map(CategorySuggestion::showsProblem).hasValue(false);
    }

    @Test
    void photoWithAProblemKeepsItsCategory() {
        // given
        givenOllamaAnswers("Car tyres and bags dumped between trees in a forest.", "WASTE");

        // when
        var suggestion = adapter.classify(PREVIEW);

        // then
        assertThat(suggestion).map(CategorySuggestion::category).hasValue(Category.WASTE);
    }

    @Test
    void asksForAnswerFieldsInTheSameOrderEveryTime() {
        // given
        var askedFields = new ArrayList<String>();
        ollama.expect(requestTo(CHAT)).andRespond(withSuccess(chat("Tyres in a forest."), APPLICATION_JSON));
        ollama.expect(requestTo(CHAT))
                .andExpect(request -> askedFields.addAll(answerFieldsOf(request)))
                .andRespond(withSuccess(chat(answer("WASTE")), APPLICATION_JSON));

        // when
        adapter.classify(PREVIEW);

        // then
        assertThat(askedFields).containsExactly("summary", "category", "confidence", "hazard");
    }

    private static Collection<String> answerFieldsOf(ClientHttpRequest request) {
        return JSON.readTree(((MockClientHttpRequest) request).getBodyAsString())
                .path("format").path("properties").propertyNames();
    }

    private void givenOllamaAnswers(String description, String category) {
        ollama.expect(requestTo(CHAT)).andRespond(withSuccess(chat(description), APPLICATION_JSON));
        ollama.expect(requestTo(CHAT))
                .andExpect(jsonPath("$.format.properties.category.enum", hasItem(CategoryAnswer.NO_PROBLEM)))
                .andRespond(withSuccess(chat(answer(category)), APPLICATION_JSON));
    }

    private static String answer(String category) {
        return JSON.writeValueAsString(Map.of("category", category, "confidence", 0.9, "summary", "Opis.",
                "hazard", false));
    }

    private static String chat(String content) {
        return JSON.writeValueAsString(Map.of("message", Map.of("role", "assistant", "content", content)));
    }
}
