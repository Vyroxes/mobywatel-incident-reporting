package pl.mobywatel.incidentreporting.registry.domain;

import static pl.mobywatel.incidentreporting.registry.domain.ForestOwnership.NOT_FOREST;
import static pl.mobywatel.incidentreporting.registry.domain.ForestOwnership.STATE_FOREST;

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