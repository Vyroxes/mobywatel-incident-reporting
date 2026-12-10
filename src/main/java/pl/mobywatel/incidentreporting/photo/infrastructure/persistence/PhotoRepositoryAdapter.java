package pl.mobywatel.incidentreporting.photo.infrastructure.persistence;

import pl.mobywatel.incidentreporting.classification.domain.CategorySuggestion;
import pl.mobywatel.incidentreporting.photo.domain.Photo;
import pl.mobywatel.incidentreporting.photo.infrastructure.PhotoRepositoryPort;
import pl.mobywatel.incidentreporting.shared.domain.GeoPoint;
import java.util.Optional;
import java.util.function.Function;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
class PhotoRepositoryAdapter implements PhotoRepositoryPort {

    private final PhotoJpaRepository repository;

    @Override
    public void insert(Photo photo) {
        repository.save(toEntity(photo));
    }

    @Override
    @Transactional
    public void updateSuggestion(String photoId, CategorySuggestion suggestion) {
        repository.updateSuggestion(photoId, suggestion.category(), suggestion.confidence(), suggestion.summary());
    }

    private static PhotoEntity toEntity(Photo photo) {
        return PhotoEntity.builder()
                .id(photo.id())
                .latitude(coordinate(photo, GeoPoint::latitude))
                .longitude(coordinate(photo, GeoPoint::longitude))
                .width(photo.width()).height(photo.height())
                .sizeBytes(photo.sizeBytes())
                .uploadedAt(photo.uploadedAt())
                .build();
    }

    private static Double coordinate(Photo photo, Function<GeoPoint, Double> axis) {
        return Optional.ofNullable(photo.embeddedLocation()).map(axis).orElse(null);
    }
}