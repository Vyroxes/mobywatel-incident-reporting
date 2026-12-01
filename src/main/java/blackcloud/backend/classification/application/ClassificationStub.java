package blackcloud.backend.classification.application;

import static blackcloud.backend.shared.domain.Category.WASTE;

import blackcloud.backend.classification.domain.CategorySuggestion;
import java.util.Optional;
import org.springframework.stereotype.Service;

@Service
class ClassificationStub implements ClassificationFacade {

    private static final double CONFIDENCE = 1.0;
    private static final String SUMMARY = "Przykładowy opis zdjęcia.";

    @Override
    public Optional<CategorySuggestion> suggest(byte[] jpegPreview) {
        return Optional.of(new CategorySuggestion(WASTE, CONFIDENCE, SUMMARY, false));
    }
}
