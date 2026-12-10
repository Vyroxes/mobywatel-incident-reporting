package pl.mobywatel.incidentreporting.report.domain;

import pl.mobywatel.incidentreporting.shared.domain.GeoPoint;

public record NewReport(
        String clientId,
        String userIdHash,
        String idempotencyKey,
        String photoId,
        GeoPoint location,
        String address
) {
}