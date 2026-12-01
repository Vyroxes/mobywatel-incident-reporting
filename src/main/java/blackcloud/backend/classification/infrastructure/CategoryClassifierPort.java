package blackcloud.backend.classification.infrastructure;

import blackcloud.backend.classification.domain.CategorySuggestion;
import java.util.Optional;

public interface CategoryClassifierPort {

    Optional<CategorySuggestion> classify(byte[] jpegPreview);
}
