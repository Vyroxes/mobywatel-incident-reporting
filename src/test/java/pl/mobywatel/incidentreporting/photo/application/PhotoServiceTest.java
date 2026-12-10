package pl.mobywatel.incidentreporting.photo.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import pl.mobywatel.incidentreporting.AbstractOfflineIntegrationTest;
import pl.mobywatel.incidentreporting.classification.domain.CategorySuggestion;
import pl.mobywatel.incidentreporting.photo.infrastructure.image.ExifJpegFixture;
import pl.mobywatel.incidentreporting.shared.domain.Category;
import com.drew.imaging.ImageMetadataReader;
import com.drew.metadata.exif.ExifDirectoryBase;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class PhotoServiceTest extends AbstractOfflineIntegrationTest {

    @Autowired
    private PhotoFacade photos;

    @Test
    void storedPhotoHasNoMetadata() throws Exception {
        // given
        var photo = photos.upload(photoTakenInTheForest());

        // when
        var stored = photos.content(photo.id());

        // then
        try (var input = stored.getInputStream()) {
            assertThat(ImageMetadataReader.readMetadata(input).getDirectoriesOfType(ExifDirectoryBase.class))
                    .isEmpty();
        }
    }

    @Test
    void suggestsCategoryOfStoredPhoto() {
        // given
        when(classifier.classify(any()))
                .thenReturn(Optional.of(new CategorySuggestion(Category.WASTE, 0.9, "Opony w lesie.")));
        var photo = photos.upload(photoTakenInTheForest());

        // when
        var suggestion = photos.suggestCategory(photo.id());

        // then
        assertThat(suggestion).map(CategorySuggestion::category).contains(Category.WASTE);
    }

    private static UploadPhotoCommand photoTakenInTheForest() {
        return new UploadPhotoCommand(ExifJpegFixture.jpegWithGps(51.08, 20.78, 64, 48));
    }
}