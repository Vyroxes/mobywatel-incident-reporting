package blackcloud.backend.report.domain;

import blackcloud.backend.shared.domain.GeoPoint;

public record NewReport(
        String clientId,
        String userIdHash,
        String idempotencyKey,
        String photoId,
        GeoPoint location,
        String address
) {
}