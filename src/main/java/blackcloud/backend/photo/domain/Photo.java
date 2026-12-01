package blackcloud.backend.photo.domain;

import blackcloud.backend.shared.domain.GeoPoint;
import java.time.Instant;

public record Photo(
        String id,
        GeoPoint embeddedLocation,
        int width,
        int height,
        long sizeBytes,
        Instant uploadedAt
) {

    public static Photo create(String id, ProcessedImage image, Instant uploadedAt) {
        return new Photo(id, image.embeddedLocation(), image.width(), image.height(), image.jpeg().length,
                uploadedAt);
    }
}
