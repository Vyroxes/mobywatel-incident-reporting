package blackcloud.backend.delegation.domain;

import blackcloud.backend.shared.domain.Category;

public record CategoryCorrectionPreview(
        Category previousCategory,
        Category category,
        String institutionId,
        String institutionName,
        boolean transfer
) {}
