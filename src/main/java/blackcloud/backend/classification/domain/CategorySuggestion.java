package blackcloud.backend.classification.domain;

import blackcloud.backend.shared.domain.Category;
import java.util.Objects;


public record CategorySuggestion(
        Category category,
        double confidence,
        String summary,
        boolean hazard
) {

    private static final int MAX_SUMMARY_LENGTH = 500;

    public CategorySuggestion {
        confidence = Math.clamp(confidence, 0.0, 1.0);
        summary = summary == null ? "" : truncated(summary.strip());
    }

    public static CategorySuggestion noProblem(double confidence, String summary) {
        return new CategorySuggestion(null, confidence, summary, false);
    }

    public boolean showsProblem() {
        return category != null;
    }

    private static String truncated(String text) {
        return text.length() > MAX_SUMMARY_LENGTH ? text.substring(0, MAX_SUMMARY_LENGTH) : text;
    }
}
