package pl.mobywatel.incidentreporting.classification.application;

import pl.mobywatel.incidentreporting.classification.domain.CategorySuggestion;
import java.util.Optional;

public interface ClassificationFacade {

    Optional<CategorySuggestion> suggest(byte[] jpegPreview);
}