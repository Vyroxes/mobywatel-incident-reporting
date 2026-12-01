package blackcloud.backend.photo.application;

import blackcloud.backend.classification.domain.CategorySuggestion;
import blackcloud.backend.photo.domain.Photo;
import java.util.Optional;
import org.springframework.core.io.Resource;

public interface PhotoFacade {

    Photo upload(UploadPhotoCommand command);

    Resource content(String photoId);

    Optional<CategorySuggestion> suggestCategory(String photoId);
}
