package pl.mobywatel.incidentreporting.report.client;

import static org.springframework.http.HttpStatus.ACCEPTED;
import static org.springframework.http.HttpStatus.OK;
import static org.springframework.http.MediaType.MULTIPART_FORM_DATA_VALUE;

import pl.mobywatel.incidentreporting.report.application.ReportFacade;
import pl.mobywatel.incidentreporting.report.client.dto.SubmitReportRequest;
import pl.mobywatel.incidentreporting.report.client.dto.SubmitReportResponse;
import pl.mobywatel.incidentreporting.shared.client.CurrentClientId;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequiredArgsConstructor
class ReportController {

    private static final String REPORTS_PATH = "/api/v1/reports";
    private static final String USER_ID_HEADER = "X-User-Id";
    private static final String IDEMPOTENCY_KEY_HEADER = "Idempotency-Key";
    private static final int MAX_HEADER_LENGTH = 128;

    private final ReportFacade reports;

    @Operation(summary = "Submit a report: photo + coordinates",
            description = "Accepted with 202; the AI category, registry lookups, the decision and the "
                    + "e-mail to the institution happen asynchronously. A repeated Idempotency-Key returns the "
                    + "existing report with 200. Requires a DPoP-bound token with scope reports:write.")
    @PostMapping(path = REPORTS_PATH, consumes = MULTIPART_FORM_DATA_VALUE)
    ResponseEntity<SubmitReportResponse> submit(
            @CurrentClientId String clientId,
            @RequestHeader(USER_ID_HEADER) @Size(max = MAX_HEADER_LENGTH) String userId,
            @RequestHeader(IDEMPOTENCY_KEY_HEADER) @Size(min = 8, max = MAX_HEADER_LENGTH) String idempotencyKey,
            @Valid @ModelAttribute SubmitReportRequest request
    ) {
        var submitted = reports.submit(request.toCommand(clientId, userId, idempotencyKey));
        return ResponseEntity.status(submitted.created() ? ACCEPTED : OK).body(SubmitReportResponse.from(submitted));
    }
}