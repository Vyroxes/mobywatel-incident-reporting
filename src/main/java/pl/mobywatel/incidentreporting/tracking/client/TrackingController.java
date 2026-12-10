package pl.mobywatel.incidentreporting.tracking.client;

import static pl.mobywatel.incidentreporting.shared.domain.PageQuery.MAX_SIZE;
import static org.springframework.http.MediaType.IMAGE_JPEG;

import pl.mobywatel.incidentreporting.report.domain.UserRef;
import pl.mobywatel.incidentreporting.shared.client.CurrentClientId;
import pl.mobywatel.incidentreporting.shared.client.dto.PageResponse;
import pl.mobywatel.incidentreporting.shared.domain.PageQuery;
import pl.mobywatel.incidentreporting.tracking.application.TrackingFacade;
import pl.mobywatel.incidentreporting.tracking.client.dto.ReportDetailsResponse;
import pl.mobywatel.incidentreporting.tracking.client.dto.ReportSummaryResponse;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping(TrackingController.REPORTS_PATH)
@RequiredArgsConstructor
class TrackingController {

    static final String REPORTS_PATH = "/api/v1/reports";

    private static final String REPORT_PATH = "/{reportId}";
    private static final String AFTER_PHOTO_PATH = "/{reportId}/after-photo";
    private static final String USER_ID_HEADER = "X-User-Id";
    private static final int MAX_USER_ID_LENGTH = 128;

    private final TrackingFacade tracking;

    @Operation(summary = "Reports of the user, newest first, with status and the institution handling them",
            description = "Requires a DPoP-bound token with scope reports:read.")
    @GetMapping
    PageResponse<ReportSummaryResponse> reports(
            @CurrentClientId String clientId,
            @RequestHeader(USER_ID_HEADER) @Size(max = MAX_USER_ID_LENGTH) String userId,
            @RequestParam(required = false) @Min(0) Integer page,
            @RequestParam(required = false) @Min(1) @Max(MAX_SIZE) Integer size
    ) {
        return PageResponse.from(tracking.reportsOf(UserRef.of(clientId, userId), PageQuery.of(page, size)),
                ReportSummaryResponse::from);
    }

    @Operation(summary = "Report status, institutions it was delegated to and why, registry findings")
    @GetMapping(REPORT_PATH)
    ReportDetailsResponse report(
            @CurrentClientId String clientId,
            @RequestHeader(USER_ID_HEADER) @Size(max = MAX_USER_ID_LENGTH) String userId,
            @PathVariable String reportId
    ) {
        return ReportDetailsResponse.from(tracking.details(UserRef.of(clientId, userId), reportId));
    }

    @Operation(summary = "Photo of the cleaned-up place sent by the institution when closing the case")
    @GetMapping(AFTER_PHOTO_PATH)
    ResponseEntity<Resource> afterPhoto(
            @CurrentClientId String clientId,
            @RequestHeader(USER_ID_HEADER) @Size(max = MAX_USER_ID_LENGTH) String userId,
            @PathVariable String reportId
    ) {
        return ResponseEntity.ok()
                .contentType(IMAGE_JPEG)
                .cacheControl(CacheControl.noStore())
                .body(tracking.afterPhoto(UserRef.of(clientId, userId), reportId));
    }
}