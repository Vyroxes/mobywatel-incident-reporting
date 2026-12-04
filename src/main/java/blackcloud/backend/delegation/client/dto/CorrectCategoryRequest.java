package blackcloud.backend.delegation.client.dto;

import blackcloud.backend.shared.domain.Category;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CorrectCategoryRequest(
        Category previousCategory,
        @NotNull Category category,
        @NotBlank String institutionId,
        @NotBlank @Size(max = 500) String reason
) {}
