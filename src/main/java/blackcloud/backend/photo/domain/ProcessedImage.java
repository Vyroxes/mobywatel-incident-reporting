package blackcloud.backend.photo.domain;

import blackcloud.backend.shared.domain.GeoPoint;

public record ProcessedImage(byte[] jpeg, byte[] preview, int width, int height, GeoPoint embeddedLocation) {
}
