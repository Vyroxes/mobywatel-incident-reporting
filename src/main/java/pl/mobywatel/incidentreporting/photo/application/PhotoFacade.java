package pl.mobywatel.incidentreporting.photo.application;

import pl.mobywatel.incidentreporting.classification.domain.CategorySuggestion;
import pl.mobywatel.incidentreporting.photo.domain.Photo;
import java.util.Optional;
import org.springframework.core.io.Resource;

public interface PhotoFacade {

    Photo upload(UploadPhotoCommand command);

    Resource content(String photoId);

    Optional<CategorySuggestion> suggestCategory(String photoId);
}