package pl.mobywatel.incidentreporting.routing.domain;

import static pl.mobywatel.incidentreporting.institution.domain.InstitutionKind.MUNICIPALITY;
import static pl.mobywatel.incidentreporting.institution.domain.InstitutionKind.NATIONAL_PARK;
import static pl.mobywatel.incidentreporting.institution.domain.InstitutionKind.ROAD_AUTHORITY;
import static pl.mobywatel.incidentreporting.institution.domain.InstitutionKind.WATER_AUTHORITY;
import static pl.mobywatel.incidentreporting.registry.domain.Registry.FORESTS;
import static pl.mobywatel.incidentreporting.registry.domain.Registry.ROADS;
import static pl.mobywatel.incidentreporting.shared.domain.RoutingReason.AIR_POLLUTION;
import static pl.mobywatel.incidentreporting.shared.domain.RoutingReason.CLASSIFICATION_UNCERTAIN;
import static pl.mobywatel.incidentreporting.shared.domain.RoutingReason.ENERGY_INFRASTRUCTURE;
import static pl.mobywatel.incidentreporting.shared.domain.RoutingReason.FALLBACK_REGISTRY_UNAVAILABLE;
import static pl.mobywatel.incidentreporting.shared.domain.RoutingReason.FALLBACK_ROAD_UNKNOWN;
import static pl.mobywatel.incidentreporting.shared.domain.RoutingReason.NATURE_DAMAGE;
import static pl.mobywatel.incidentreporting.shared.domain.RoutingReason.NATURE_DAMAGE_IN_NATIONAL_PARK;
import static pl.mobywatel.incidentreporting.shared.domain.RoutingReason.ROAD_CITY_WITH_COUNTY_RIGHTS;
import static pl.mobywatel.incidentreporting.shared.domain.RoutingReason.ROAD_COUNTY;
import static pl.mobywatel.incidentreporting.shared.domain.RoutingReason.ROAD_FOREST;
import static pl.mobywatel.incidentreporting.shared.domain.RoutingReason.ROAD_MUNICIPAL;
import static pl.mobywatel.incidentreporting.shared.domain.RoutingReason.ROAD_NATIONAL;
import static pl.mobywatel.incidentreporting.shared.domain.RoutingReason.ROAD_VOIVODESHIP;
import static pl.mobywatel.incidentreporting.shared.domain.RoutingReason.WASTE_IN_NATIONAL_PARK;
import static pl.mobywatel.incidentreporting.shared.domain.RoutingReason.WASTE_ON_OTHER_LAND;
import static pl.mobywatel.incidentreporting.shared.domain.RoutingReason.WASTE_ON_STATE_FOREST_LAND;
import static pl.mobywatel.incidentreporting.shared.domain.RoutingReason.WATER_POLLUTION;

import pl.mobywatel.incidentreporting.delegation.domain.DelegationTarget;
import pl.mobywatel.incidentreporting.institution.domain.InstitutionKey;
import pl.mobywatel.incidentreporting.institution.domain.InstitutionKind;
import pl.mobywatel.incidentreporting.institution.domain.InstitutionLookup;
import pl.mobywatel.incidentreporting.registry.domain.ForestInfo;
import pl.mobywatel.incidentreporting.registry.domain.ParcelInfo;
import pl.mobywatel.incidentreporting.registry.domain.ProtectedArea;
import pl.mobywatel.incidentreporting.registry.domain.RoadCategory;
import pl.mobywatel.incidentreporting.shared.domain.RoutingReason;
import java.util.List;

public class RoutingRules {

    private static final String WASTE_LAW = "art. 26 ustawy o odpadach";
    private static final String FOREST_LAW = "art. 26 ustawy o odpadach, ustawa o lasach";
    private static final String NATURE_LAW = "ustawa o ochronie przyrody";
    private static final String WATER_LAW = "ustawa Prawo wodne";
    private static final String ROAD_LAW = "art. 19 ustawy o drogach publicznych";
    private static final String MUNICIPAL_TASKS_LAW = "art. 7 ustawy o samorządzie gminnym";
    private static final String NATIONAL_ROAD_KEY = "NATIONAL:%s";
    private static final String VOIVODESHIP_ROAD_KEY = "VOIVODESHIP:%s";
    private static final String COUNTY_ROAD_KEY = "COUNTY:%s";
    private static final String MUNICIPAL_ROAD_KEY = "MUNICIPAL:%s";

    public Decision decide(RoutingFacts facts) {
        return facts.problemVisible() ? visibleProblem(facts) : Decision.rejected();
    }

    private static Decision visibleProblem(RoutingFacts facts) {
        if (facts.category() == null) {
            return facts.parcel() == null ? Decision.needsReview()
                    : Decision.fallback(facts.parcel().voivodeshipCode(), CLASSIFICATION_UNCERTAIN);
        }
        return facts.parcel() == null ? Decision.needsReview(FALLBACK_REGISTRY_UNAVAILABLE) : byCategory(facts);
    }

    private static Decision byCategory(RoutingFacts facts) {
        return switch (facts.category()) {
            case WASTE -> waste(facts);
            case WATER -> water(facts.parcel());
            case NATURE -> nature(facts);
            case AIR -> Decision.delegate(municipality(facts.parcel(), AIR_POLLUTION), MUNICIPAL_TASKS_LAW);
            case ENERGY -> Decision.delegate(municipality(facts.parcel(), ENERGY_INFRASTRUCTURE), MUNICIPAL_TASKS_LAW);
            case ROAD_DAMAGE -> road(facts);
        };
    }

    private static Decision waste(RoutingFacts facts) {
        return facts.protectedAreas().nationalPark()
                .map(park -> Decision.delegate(nationalPark(park, WASTE_IN_NATIONAL_PARK), NATURE_LAW))
                .orElseGet(() -> wasteOutsideNationalPark(facts));
    }

    private static Decision wasteOutsideNationalPark(RoutingFacts facts) {
        if (!facts.answered(FORESTS)) {
            return Decision.fallback(facts.parcel().voivodeshipCode(), FALLBACK_REGISTRY_UNAVAILABLE);
        }
        return isStateForestDistrict(facts.forest()) ? stateForestWaste(facts) : otherLandWaste(facts);
    }

    private static Decision stateForestWaste(RoutingFacts facts) {
        return Decision.delegate(forestDistrict(facts.forest(), WASTE_ON_STATE_FOREST_LAND), FOREST_LAW);
    }

    private static Decision otherLandWaste(RoutingFacts facts) {
        return Decision.delegate(municipality(facts.parcel(), WASTE_ON_OTHER_LAND), WASTE_LAW);
    }

    private static Decision water(ParcelInfo parcel) {
        var waterAuthority = lookup(WATER_AUTHORITY, parcel.voivodeshipCode());
        return Decision.delegate(DelegationTarget.recipient(waterAuthority, WATER_POLLUTION), WATER_LAW);
    }

    private static Decision nature(RoutingFacts facts) {
        return facts.protectedAreas().nationalPark()
                .map(park -> Decision.delegate(nationalPark(park, NATURE_DAMAGE_IN_NATIONAL_PARK), NATURE_LAW))
                .orElseGet(() -> Decision.delegate(municipality(facts.parcel(), NATURE_DAMAGE), NATURE_LAW));
    }

    private static Decision road(RoutingFacts facts) {
        if (!facts.answered(ROADS) || facts.road() == null) {
            return Decision.fallback(facts.parcel().voivodeshipCode(), FALLBACK_REGISTRY_UNAVAILABLE);
        }
        return isManagedByCity(facts) ? cityRoad(facts.parcel()) : roadOfCategory(facts.road().category(), facts);
    }

    private static boolean isManagedByCity(RoutingFacts facts) {
        return facts.parcel().isInCityWithCountyRights() && switch (facts.road().category()) {
            case NATIONAL -> !facts.road().isMotorwayOrExpressway();
            case VOIVODESHIP, COUNTY -> true;
            case MUNICIPAL, FOREST, INTERNAL, UNKNOWN -> false;
        };
    }

    private static Decision cityRoad(ParcelInfo parcel) {
        return roadAuthority(MUNICIPAL_ROAD_KEY, MUNICIPALITY, parcel.municipalityCode(),
                ROAD_CITY_WITH_COUNTY_RIGHTS);
    }

    private static Decision roadOfCategory(RoadCategory category, RoutingFacts facts) {
        var parcel = facts.parcel();
        return switch (category) {
            case NATIONAL -> roadAuthority(NATIONAL_ROAD_KEY.formatted(parcel.voivodeshipCode()), ROAD_NATIONAL);
            case VOIVODESHIP -> roadAuthority(VOIVODESHIP_ROAD_KEY, InstitutionKind.VOIVODESHIP, parcel.voivodeshipCode(), ROAD_VOIVODESHIP);
            case COUNTY -> roadAuthority(COUNTY_ROAD_KEY, InstitutionKind.COUNTY, parcel.countyCode(), ROAD_COUNTY);
            case MUNICIPAL -> roadAuthority(MUNICIPAL_ROAD_KEY, MUNICIPALITY, parcel.municipalityCode(), ROAD_MUNICIPAL);
            case FOREST -> forestRoad(facts);
            case INTERNAL -> Decision.notPublicRoad();
            case UNKNOWN -> Decision.fallback(parcel.voivodeshipCode(), FALLBACK_ROAD_UNKNOWN);
        };
    }

    private static Decision forestRoad(RoutingFacts facts) {
        var forest = facts.forest();
        if (forest == null || !forest.hasDistrict()) {
            return Decision.fallback(facts.parcel().voivodeshipCode(), FALLBACK_ROAD_UNKNOWN);
        }
        return Decision.delegate(forestDistrict(forest, ROAD_FOREST), ROAD_LAW);
    }

    private static Decision roadAuthority(String areaKey, RoutingReason reason) {
        var lookup = InstitutionLookup.of(InstitutionKey.of(ROAD_AUTHORITY, areaKey));
        return Decision.delegate(DelegationTarget.recipient(lookup, reason), ROAD_LAW);
    }

    private static Decision roadAuthority(String keyFormat, InstitutionKind fallbackKind, String code,
            RoutingReason reason) {
        var lookup = InstitutionLookup.withFallback(InstitutionKey.of(ROAD_AUTHORITY, keyFormat.formatted(code)),
                InstitutionKey.of(fallbackKind, code));
        return Decision.delegate(DelegationTarget.recipient(lookup, reason), ROAD_LAW);
    }

    private static boolean isStateForestDistrict(ForestInfo forest) {
        return forest != null && forest.isStateForest() && forest.hasDistrict();
    }

    private static DelegationTarget municipality(ParcelInfo parcel, RoutingReason reason) {
        return DelegationTarget.recipient(lookup(MUNICIPALITY, parcel.municipalityCode()), reason);
    }

    private static DelegationTarget forestDistrict(ForestInfo forest, RoutingReason reason) {
        return DelegationTarget.recipient(InstitutionLookup.forestDistrict(forest.districtCode(),
                forest.districtName(), forest.regionName()), reason);
    }

    private static DelegationTarget nationalPark(ProtectedArea park, RoutingReason reason) {
        var key = InstitutionKey.of(NATIONAL_PARK, park.code());
        return DelegationTarget.recipient(new InstitutionLookup(List.of(key), park.name(), null), reason);
    }

    private static InstitutionLookup lookup(InstitutionKind kind, String areaKey) {
        return InstitutionLookup.of(InstitutionKey.of(kind, areaKey));
    }
}