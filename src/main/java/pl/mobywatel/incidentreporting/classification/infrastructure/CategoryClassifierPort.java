package pl.mobywatel.incidentreporting.classification.infrastructure;

import pl.mobywatel.incidentreporting.classification.domain.CategorySuggestion;
import java.util.Optional;

public interface CategoryClassifierPort {

    Optional<CategorySuggestion> classify(byte[] jpegPreview);
}