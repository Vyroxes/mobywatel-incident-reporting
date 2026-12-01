package blackcloud.backend.report.application;

import blackcloud.backend.report.domain.NewReport;
import blackcloud.backend.report.domain.UserRef;
import blackcloud.backend.shared.domain.GeoPoint;

public record SubmitReportCommand(
        UserRef user,
        String idempotencyKey,
        byte[] photo,
        GeoPoint location
) {

    NewReport toNewReport(String userIdHash, String photoId) {
        return new NewReport(
                user.clientId(),
                userIdHash,
                idempotencyKey,
                photoId,
                location
        );
    }
}
