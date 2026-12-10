package pl.mobywatel.incidentreporting.classification.domain;

import pl.mobywatel.incidentreporting.shared.domain.Category;

public record CategorySuggestion(
        Category category,
        double confidence,
        String summary
) {

    private static final int MAX_SUMMARY_LENGTH = 500;

    public CategorySuggestion {
        confidence = Math.clamp(confidence, 0.0, 1.0);
        summary = summary == null ? "" : truncated(summary.strip());
    }

    public static CategorySuggestion noProblem(double confidence, String summary) {
        return new CategorySuggestion(null, confidence, summary);
    }

    public boolean showsProblem() {
        return category != null;
    }

    private static String truncated(String text) {
        return text.length() > MAX_SUMMARY_LENGTH ? text.substring(0, MAX_SUMMARY_LENGTH) : text;
    }
}