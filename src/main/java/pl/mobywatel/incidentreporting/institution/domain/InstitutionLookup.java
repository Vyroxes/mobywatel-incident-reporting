package pl.mobywatel.incidentreporting.institution.domain;

import static pl.mobywatel.incidentreporting.institution.domain.InstitutionKind.FOREST_DISTRICT;

import java.util.List;

public record InstitutionLookup(List<InstitutionKey> candidates, String nameHint, String regionHint) {

    public InstitutionLookup {
        candidates = List.copyOf(candidates);
    }

    public static InstitutionLookup of(InstitutionKey key) {
        return new InstitutionLookup(List.of(key), null, null);
    }

    public static InstitutionLookup withFallback(InstitutionKey key, InstitutionKey fallback) {
        return new InstitutionLookup(List.of(key, fallback), null, null);
    }

    public static InstitutionLookup forestDistrict(String districtCode, String districtName, String regionName) {
        return new InstitutionLookup(List.of(InstitutionKey.of(FOREST_DISTRICT, districtCode)), districtName,
                regionName);
    }

    public InstitutionKey primary() {
        return candidates.getFirst();
    }
}