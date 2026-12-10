package pl.mobywatel.incidentreporting.delegation.client.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RejectDelegationRequest(
        @NotBlank(message = REASON_REQUIRED) @Size(max = 500, message = REASON_REQUIRED) String reason
) {

    private static final String REASON_REQUIRED = "{delegation.reason.required}";
}