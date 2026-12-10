package pl.mobywatel.incidentreporting.delegation.client;

import static org.springframework.http.MediaType.IMAGE_JPEG;
import static org.springframework.http.MediaType.MULTIPART_FORM_DATA_VALUE;

import pl.mobywatel.incidentreporting.delegation.application.DelegationFacade;
import pl.mobywatel.incidentreporting.delegation.client.dto.CloseDelegationRequest;
import pl.mobywatel.incidentreporting.delegation.client.dto.CorrectCategoryRequest;
import pl.mobywatel.incidentreporting.delegation.domain.CategoryCorrectionPreview;
import pl.mobywatel.incidentreporting.shared.domain.Category;
import pl.mobywatel.incidentreporting.delegation.client.dto.DelegationResponse;
import pl.mobywatel.incidentreporting.delegation.client.dto.DelegationViewResponse;
import pl.mobywatel.incidentreporting.delegation.client.dto.RejectDelegationRequest;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(DelegationController.DELEGATION_PATH)
@RequiredArgsConstructor
class DelegationController {

    static final String DELEGATION_PATH = "/api/delegations/{token}";

    private static final String PHOTO_PATH = "/photo";
    private static final String ACCEPT_PATH = "/accept";
    private static final String REJECT_PATH = "/reject";
    private static final String CANCEL_PATH = "/cancel";
    private static final String CLOSE_PATH = "/close";

    private final DelegationFacade delegations;

    @Operation(summary = "Delegation for the institution (signed link)", description = "A changed or expired token returns 403.")
    @GetMapping
    DelegationViewResponse view(@PathVariable String token) {
        return DelegationViewResponse.from(delegations.view(token));
    }

    @GetMapping(PHOTO_PATH)
    ResponseEntity<Resource> photo(@PathVariable String token, @RequestParam(defaultValue = "false") boolean after) {
        return ResponseEntity.ok()
                .contentType(IMAGE_JPEG)
                .cacheControl(CacheControl.noStore())
                .body(delegations.photo(token, after));
    }

    @Operation(summary = "Institution accepts the case")
    @PostMapping(ACCEPT_PATH)
    DelegationResponse accept(@PathVariable String token) {
        return DelegationResponse.from(delegations.accept(token));
    }

    @Operation(summary = "\"Not ours\" with a reason — the case goes to the fallback recipient",
            description = "When the fallback recipient itself answers \"not ours\", the report becomes NEEDS_REVIEW.")
    @PostMapping(REJECT_PATH)
    DelegationResponse reject(@PathVariable String token, @Valid @RequestBody RejectDelegationRequest request) {
        return DelegationResponse.from(delegations.reject(token, request.reason()));
    }

    @Operation(summary = "Institution cancels the entire report with a reason")
    @PostMapping(CANCEL_PATH)
    DelegationResponse cancel(@PathVariable String token, @Valid @RequestBody RejectDelegationRequest request) {
        return DelegationResponse.from(delegations.cancel(token, request.reason()));
    }

    @GetMapping("/category")
    CategoryCorrectionPreview previewCategory(@PathVariable String token, @RequestParam Category category) {
        return delegations.previewCategory(token, category);
    }

    @PostMapping("/category")
    DelegationResponse correctCategory(@PathVariable String token, @Valid @RequestBody CorrectCategoryRequest request) {
        return DelegationResponse.from(delegations.correctCategory(token, request.previousCategory(), request.category(),
                request.institutionId(), request.reason()));
    }

    @Operation(summary = "Close the case with an \"after\" photo (required)")
    @PostMapping(path = CLOSE_PATH, consumes = MULTIPART_FORM_DATA_VALUE)
    DelegationResponse close(@PathVariable String token, @Valid @ModelAttribute CloseDelegationRequest request) {
        return DelegationResponse.from(delegations.close(token, request.content()));
    }
}