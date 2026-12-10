package pl.mobywatel.incidentreporting.photo.domain;

import pl.mobywatel.incidentreporting.shared.domain.GeoPoint;

public record ProcessedImage(byte[] jpeg, byte[] preview, int width, int height, GeoPoint embeddedLocation) {
}