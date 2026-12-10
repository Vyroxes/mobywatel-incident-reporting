package pl.mobywatel.incidentreporting.delegation.client.dto;

import pl.mobywatel.incidentreporting.shared.domain.Category;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CorrectCategoryRequest(
        Category previousCategory,
        @NotNull Category category,
        @NotBlank String institutionId,
        @NotBlank @Size(max = 500) String reason
) {}
