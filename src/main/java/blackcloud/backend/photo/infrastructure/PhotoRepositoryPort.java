package blackcloud.backend.photo.infrastructure;

import blackcloud.backend.classification.domain.CategorySuggestion;
import blackcloud.backend.photo.domain.Photo;

public interface PhotoRepositoryPort {

    void insert(Photo photo);

    void updateSuggestion(String photoId, CategorySuggestion suggestion);
}
