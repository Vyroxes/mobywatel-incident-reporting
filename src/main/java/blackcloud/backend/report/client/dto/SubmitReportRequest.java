package blackcloud.backend.report.client.dto;

import static blackcloud.backend.shared.client.MultipartFiles.bytesOf;

import blackcloud.backend.report.application.SubmitReportCommand;
import blackcloud.backend.report.domain.UserRef;
import blackcloud.backend.shared.domain.GeoPoint;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.web.multipart.MultipartFile;

public record SubmitReportRequest(
        @NotNull(message = PHOTO_REQUIRED) MultipartFile photo,
        @NotNull(message = LOCATION_REQUIRED)
        @DecimalMin(value = "-90", message = LOCATION_INVALID)
        @DecimalMax(value = "90", message = LOCATION_INVALID)
        Double latitude,
        @NotNull(message = LOCATION_REQUIRED)
        @DecimalMin(value = "-180", message = LOCATION_INVALID)
        @DecimalMax(value = "180", message = LOCATION_INVALID)
        Double longitude,
        @Size(max = 500) String address
) {

    private static final String PHOTO_REQUIRED = "{photo.file.required}";
    private static final String LOCATION_REQUIRED = "{report.location.required}";
    private static final String LOCATION_INVALID = "{report.location.invalid}";

    public SubmitReportCommand toCommand(
            String clientId,
            String userId,
            String idempotencyKey
    ) {
        return new SubmitReportCommand(
                UserRef.of(clientId, userId),
                idempotencyKey,
                bytesOf(photo),
                GeoPoint.of(latitude, longitude),
                address
        );
    }
}