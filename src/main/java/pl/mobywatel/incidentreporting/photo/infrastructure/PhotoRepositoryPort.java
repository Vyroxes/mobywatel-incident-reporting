package pl.mobywatel.incidentreporting.photo.infrastructure;

import pl.mobywatel.incidentreporting.classification.domain.CategorySuggestion;
import pl.mobywatel.incidentreporting.photo.domain.Photo;

public interface PhotoRepositoryPort {

    void insert(Photo photo);

    void updateSuggestion(String photoId, CategorySuggestion suggestion);
}