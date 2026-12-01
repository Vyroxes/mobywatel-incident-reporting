package blackcloud.backend.classification.infrastructure.ollama;

import static java.lang.Boolean.TRUE;

import blackcloud.backend.classification.domain.CategorySuggestion;
import blackcloud.backend.shared.domain.Category;
import java.util.Objects;

record CategoryAnswer(
        String category,
        Double confidence,
        String summary,
        Boolean hazard
) {

    static final String NO_PROBLEM = "NONE";

    boolean reportsNoProblem() {
        return NO_PROBLEM.equalsIgnoreCase(Objects.toString(category, "").strip());
    }

    CategorySuggestion toNoProblemSuggestion() {
        return CategorySuggestion.noProblem(confidence == null ? 0 : confidence, summary);
    }

    CategorySuggestion toSuggestion(Category resolved) {
        return new CategorySuggestion(
                resolved,
                confidence == null ? 0 : confidence,
                summary,
                TRUE.equals(hazard)
        );
    }
}
