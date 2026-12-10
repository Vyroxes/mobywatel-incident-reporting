package pl.mobywatel.incidentreporting.report.application;

import pl.mobywatel.incidentreporting.report.domain.NewReport;
import pl.mobywatel.incidentreporting.report.domain.UserRef;
import pl.mobywatel.incidentreporting.shared.domain.GeoPoint;

public record SubmitReportCommand(
        UserRef user,
        String idempotencyKey,
        byte[] photo,
        GeoPoint location,
        String address
) {

    NewReport toNewReport(String userIdHash, String photoId) {
        return new NewReport(
                user.clientId(),
                userIdHash,
                idempotencyKey,
                photoId,
                location,
                normalizedAddress()
        );
    }
    private String normalizedAddress() {
        if (address == null || address.isBlank()) {
            return null;
        }
        return address.replaceAll("[\\p{Cntrl}]+", " ").strip();
    }
}
