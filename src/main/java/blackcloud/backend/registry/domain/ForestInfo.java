package blackcloud.backend.registry.domain;

import static blackcloud.backend.registry.domain.ForestOwnership.NOT_FOREST;
import static blackcloud.backend.registry.domain.ForestOwnership.STATE_FOREST;

public record ForestInfo(
        ForestOwnership ownership,
        String districtCode,
        String districtName,
        String regionName,
        String rangeName,
        String forestAddress
) {

    public static ForestInfo outsideForestDistricts() {
        return new ForestInfo(NOT_FOREST, null, null, null, null, null);
    }

    public boolean isStateForest() {
        return ownership == STATE_FOREST;
    }

    public boolean hasDistrict() {
        return districtCode != null;
    }
}
