package blackcloud.backend.classification.application;

import blackcloud.backend.classification.domain.CategorySuggestion;
import java.util.Optional;

public interface ClassificationFacade {

    Optional<CategorySuggestion> suggest(byte[] jpegPreview);
}
