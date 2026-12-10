package pl.mobywatel.incidentreporting.delegation.domain;

import pl.mobywatel.incidentreporting.shared.domain.Category;

public record CategoryCorrectionPreview(
        Category previousCategory,
        Category category,
        String institutionId,
        String institutionName,
        boolean transfer
) {}
