package blackcloud.backend.routing.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.params.provider.Arguments.arguments;

import blackcloud.backend.delegation.domain.DelegationTarget;
import blackcloud.backend.institution.domain.InstitutionKind;
import blackcloud.backend.registry.domain.ForestInfo;
import blackcloud.backend.registry.domain.ForestOwnership;
import blackcloud.backend.registry.domain.ParcelInfo;
import blackcloud.backend.registry.domain.ProtectedArea;
import blackcloud.backend.registry.domain.ProtectedAreaType;
import blackcloud.backend.registry.domain.ProtectedAreas;
import blackcloud.backend.registry.domain.Registry;
import blackcloud.backend.registry.domain.RoadCategory;
import blackcloud.backend.registry.domain.RoadInfo;
import blackcloud.backend.shared.domain.Category;
import blackcloud.backend.shared.domain.RoutingReason;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class RoutingRulesTest {

    private static final ParcelInfo SUCHEDNIOW_PARCEL = new ParcelInfo("261005_4.0001.34/2", "34/2",
            "świętokrzyskie", "skarżyski", "Suchedniów");
    private static final ParcelInfo KIELCE_PARCEL = new ParcelInfo("266101_1.0016.549/2", "549/2",
            "świętokrzyskie", "powiat Kielce", "Kielce (miasto)");
    private static final ParcelInfo CRACOW_DISTRICT_PARCEL = new ParcelInfo("126105_9.0001.311", "311",
            "małopolskie", "powiat Kraków", "Kraków (miasto)");
    private static final String MUNICIPALITY = "261005";
    private static final String COUNTY = "2610";
    private static final String VOIVODESHIP = "26";
    private static final String FOREST_DISTRICT = "16-15";
    private static final String NATIONAL_PARK_CODE = "PL.ZIPOP.1393.PN.6";
    private static final String FALLBACK_AREA = "DEFAULT";

    private final RoutingRules rules = new RoutingRules();

    @ParameterizedTest(name = "Case #{index}: {0}")
    @MethodSource("rows")
    void decidesWhoMustAct(String description, RoutingFacts facts, Expected expected) {
        // when
        var decision = rules.decide(facts);

        // then
        assertThat(Expected.of(decision)).isEqualTo(expected);
    }

    static Stream<Arguments> rows() {
        return Stream.of(
                arguments("waste on state forest land goes to the forest district",
                        facts(Category.WASTE, stateForest(), unprotected(), noRoad()),
                        delegatesTo(RoutingReason.WASTE_ON_STATE_FOREST_LAND,
                                recipient(InstitutionKind.FOREST_DISTRICT, FOREST_DISTRICT))),
                arguments("waste on state forest land in a landscape park goes only to the forest district",
                        facts(Category.WASTE, stateForest(), inside(ProtectedAreaType.LANDSCAPE_PARK), noRoad()),
                        delegatesTo(RoutingReason.WASTE_ON_STATE_FOREST_LAND,
                                recipient(InstitutionKind.FOREST_DISTRICT, FOREST_DISTRICT))),
                arguments("waste in a national park goes to the park",
                        facts(Category.WASTE, stateForest(), inside(ProtectedAreaType.NATIONAL_PARK), noRoad()),
                        delegatesTo(RoutingReason.WASTE_IN_NATIONAL_PARK,
                                recipient(InstitutionKind.NATIONAL_PARK, NATIONAL_PARK_CODE))),
                arguments("waste in the buffer zone of a national park does not go to the park",
                        facts(Category.WASTE, noForest(), bufferZoneOfNationalPark(), noRoad()),
                        delegatesTo(RoutingReason.WASTE_ON_OTHER_LAND,
                                recipient(InstitutionKind.MUNICIPALITY, MUNICIPALITY))),
                arguments("waste in a private forest goes to the municipality",
                        facts(Category.WASTE, otherForest(), unprotected(), noRoad()),
                        delegatesTo(RoutingReason.WASTE_ON_OTHER_LAND,
                                recipient(InstitutionKind.MUNICIPALITY, MUNICIPALITY))),
                arguments("waste in Natura 2000 outside forests goes only to the municipality",
                        facts(Category.WASTE, noForest(), inside(ProtectedAreaType.NATURA_2000_HABITATS), noRoad()),
                        delegatesTo(RoutingReason.WASTE_ON_OTHER_LAND,
                                recipient(InstitutionKind.MUNICIPALITY, MUNICIPALITY))),
                arguments("waste without an answer from the forest registry goes to the fallback recipient",
                        factsWithout(Category.WASTE, Registry.FORESTS),
                        fallbackFor(RoutingReason.FALLBACK_REGISTRY_UNAVAILABLE)),
                arguments("water pollution goes only to the water authority",
                        facts(Category.WATER, noForest(), unprotected(), noRoad()),
                        delegatesTo(RoutingReason.WATER_POLLUTION,
                                recipient(InstitutionKind.WATER_AUTHORITY, VOIVODESHIP))),
                arguments("nature damage in a national park goes to the park",
                        facts(Category.NATURE, stateForest(), inside(ProtectedAreaType.NATIONAL_PARK), noRoad()),
                        delegatesTo(RoutingReason.NATURE_DAMAGE_IN_NATIONAL_PARK,
                                recipient(InstitutionKind.NATIONAL_PARK, NATIONAL_PARK_CODE))),
                arguments("nature damage in the buffer zone of a national park does not go to the park",
                        facts(Category.NATURE, noForest(), bufferZoneOfNationalPark(), noRoad()),
                        delegatesTo(RoutingReason.NATURE_DAMAGE,
                                recipient(InstitutionKind.MUNICIPALITY, MUNICIPALITY))),
                arguments("nature damage elsewhere goes to the municipality",
                        facts(Category.NATURE, noForest(), unprotected(), noRoad()),
                        delegatesTo(RoutingReason.NATURE_DAMAGE,
                                recipient(InstitutionKind.MUNICIPALITY, MUNICIPALITY))),
                arguments("nature damage in a landscape park goes only to the municipality",
                        facts(Category.NATURE, noForest(), inside(ProtectedAreaType.LANDSCAPE_PARK), noRoad()),
                        delegatesTo(RoutingReason.NATURE_DAMAGE,
                                recipient(InstitutionKind.MUNICIPALITY, MUNICIPALITY))),
                arguments("air pollution goes to the municipality",
                        facts(Category.AIR, noForest(), unprotected(), noRoad()),
                        delegatesTo(RoutingReason.AIR_POLLUTION,
                                recipient(InstitutionKind.MUNICIPALITY, MUNICIPALITY))),
                arguments("air pollution in a district of Cracow goes to the whole city",
                        factsAt(CRACOW_DISTRICT_PARCEL, Category.AIR, noRoad()),
                        delegatesTo(RoutingReason.AIR_POLLUTION,
                                recipient(InstitutionKind.MUNICIPALITY, "126101"))),
                arguments("energy infrastructure goes to the municipality",
                        facts(Category.ENERGY, noForest(), unprotected(), noRoad()),
                        delegatesTo(RoutingReason.ENERGY_INFRASTRUCTURE,
                                recipient(InstitutionKind.MUNICIPALITY, MUNICIPALITY))),
                arguments("pothole on a national road goes to the national road authority",
                        facts(Category.ROAD_DAMAGE, noForest(), unprotected(), road(RoadCategory.NATIONAL)),
                        delegatesTo(RoutingReason.ROAD_NATIONAL,
                                recipient(InstitutionKind.ROAD_AUTHORITY, "NATIONAL:26"))),
                arguments("pothole on a voivodeship road goes to the voivodeship road authority",
                        facts(Category.ROAD_DAMAGE, noForest(), unprotected(), road(RoadCategory.VOIVODESHIP)),
                        delegatesTo(RoutingReason.ROAD_VOIVODESHIP,
                                recipient(InstitutionKind.ROAD_AUTHORITY, "VOIVODESHIP:26"))),
                arguments("pothole on a county road goes to the county road authority",
                        facts(Category.ROAD_DAMAGE, noForest(), unprotected(), road(RoadCategory.COUNTY)),
                        delegatesTo(RoutingReason.ROAD_COUNTY,
                                recipient(InstitutionKind.ROAD_AUTHORITY, "COUNTY:" + COUNTY))),
                arguments("pothole on a municipal road goes to the municipal road authority",
                        facts(Category.ROAD_DAMAGE, noForest(), unprotected(), road(RoadCategory.MUNICIPAL)),
                        delegatesTo(RoutingReason.ROAD_MUNICIPAL,
                                recipient(InstitutionKind.ROAD_AUTHORITY, "MUNICIPAL:" + MUNICIPALITY))),
                arguments("pothole on a national road in a city with county rights goes to the city",
                        factsAt(KIELCE_PARCEL, Category.ROAD_DAMAGE, numberedRoad("73")),
                        cityRoad()),
                arguments("pothole on a voivodeship road in a city with county rights goes to the city",
                        factsAt(KIELCE_PARCEL, Category.ROAD_DAMAGE, numberedRoad("762")),
                        cityRoad()),
                arguments("pothole on a county road in a city with county rights goes to the city",
                        factsAt(KIELCE_PARCEL, Category.ROAD_DAMAGE, numberedRoad("0563T")),
                        cityRoad()),
                arguments("pothole on an expressway in a city with county rights goes to the national road authority",
                        factsAt(KIELCE_PARCEL, Category.ROAD_DAMAGE, numberedRoad("S74")),
                        delegatesTo(RoutingReason.ROAD_NATIONAL,
                                recipient(InstitutionKind.ROAD_AUTHORITY, "NATIONAL:26"))),
                arguments("pothole on a national road outside a city with county rights goes to its authority",
                        factsAt(SUCHEDNIOW_PARCEL, Category.ROAD_DAMAGE, numberedRoad("73")),
                        delegatesTo(RoutingReason.ROAD_NATIONAL,
                                recipient(InstitutionKind.ROAD_AUTHORITY, "NATIONAL:26"))),
                arguments("pothole on a forest road goes to the forest district",
                        facts(Category.ROAD_DAMAGE, stateForest(), unprotected(), road(RoadCategory.FOREST)),
                        delegatesTo(RoutingReason.ROAD_FOREST,
                                recipient(InstitutionKind.FOREST_DISTRICT, FOREST_DISTRICT))),
                arguments("pothole on an internal road is not a public road",
                        facts(Category.ROAD_DAMAGE, noForest(), unprotected(), road(RoadCategory.INTERNAL)),
                        notPublicRoad()),
                arguments("pothole without a road nearby goes to the fallback recipient",
                        facts(Category.ROAD_DAMAGE, noForest(), unprotected(), road(RoadCategory.UNKNOWN)),
                        fallbackFor(RoutingReason.FALLBACK_ROAD_UNKNOWN)),
                arguments("fire is a 112 emergency without delegation",
                        facts(Category.FIRE, noForest(), unprotected(), noRoad()),
                        emergency()),
                arguments("no parcel answer goes to the fallback recipient",
                        factsWithout(Category.AIR, Registry.PARCELS),
                        fallbackFor(RoutingReason.FALLBACK_REGISTRY_UNAVAILABLE)),
                arguments("photo the AI could not recognise goes to the fallback recipient",
                        facts(null, noForest(), unprotected(), noRoad()),
                        fallbackFor(RoutingReason.FALLBACK_NO_CATEGORY)),
                arguments("photo without any environmental or road problem is rejected without delegation",
                        RoutingFacts.nothingVisible(),
                        rejected())
        );
    }

    private static RoutingFacts facts(Category category, ForestInfo forest, ProtectedAreas areas, RoadInfo road) {
        return new RoutingFacts(category, SUCHEDNIOW_PARCEL, forest, areas, road, Set.of());
    }

    private static RoutingFacts factsAt(ParcelInfo parcel, Category category, RoadInfo road) {
        return new RoutingFacts(category, parcel, noForest(), unprotected(), road, Set.of());
    }

    private static RoutingFacts factsWithout(Category category, Registry unavailable) {
        var parcel = unavailable == Registry.PARCELS ? null : SUCHEDNIOW_PARCEL;
        return new RoutingFacts(category, parcel, null, unprotected(), null, Set.of(unavailable));
    }

    private static ForestInfo stateForest() {
        return forest(ForestOwnership.STATE_FOREST);
    }

    private static ForestInfo otherForest() {
        return forest(ForestOwnership.OTHER_FOREST);
    }

    private static ForestInfo noForest() {
        return forest(ForestOwnership.NOT_FOREST);
    }

    private static ForestInfo forest(ForestOwnership ownership) {
        return new ForestInfo(ownership, FOREST_DISTRICT, "Suchedniów", "Radom", "Kruk", "16-15-1-13-198-j-00");
    }

    private static ProtectedAreas unprotected() {
        return new ProtectedAreas(List.of());
    }

    private static ProtectedAreas inside(ProtectedAreaType type) {
        var code = type == ProtectedAreaType.NATIONAL_PARK ? NATIONAL_PARK_CODE : "PLH260002";
        return new ProtectedAreas(List.of(new ProtectedArea(type, "Obszar", code)));
    }

    private static ProtectedAreas bufferZoneOfNationalPark() {
        return new ProtectedAreas(List.of(new ProtectedArea(ProtectedAreaType.NATIONAL_PARK,
                "Świętokrzyski Park Narodowy - otulina", NATIONAL_PARK_CODE)));
    }

    private static RoadInfo road(RoadCategory category) {
        return new RoadInfo(category, null, null);
    }

    private static RoadInfo numberedRoad(String reference) {
        return RoadInfo.fromOsm("primary", reference, null);
    }

    private static RoadInfo noRoad() {
        return null;
    }

    private static Expected cityRoad() {
        return delegatesTo(RoutingReason.ROAD_CITY_WITH_COUNTY_RIGHTS,
                recipient(InstitutionKind.ROAD_AUTHORITY, "MUNICIPAL:266101"));
    }

    private static Expected delegatesTo(RoutingReason reason, Target target) {
        return new Expected(DecisionOutcome.DELEGATE, reason, target);
    }

    private static Expected fallbackFor(RoutingReason reason) {
        return delegatesTo(reason, recipient(InstitutionKind.FALLBACK, FALLBACK_AREA));
    }

    private static Expected emergency() {
        return new Expected(DecisionOutcome.EMERGENCY, RoutingReason.EMERGENCY_CALL_112, null);
    }

    private static Expected rejected() {
        return new Expected(DecisionOutcome.REJECTED, RoutingReason.NO_PROBLEM_VISIBLE, null);
    }

    private static Expected notPublicRoad() {
        return new Expected(DecisionOutcome.NOT_PUBLIC_ROAD, RoutingReason.NOT_PUBLIC_ROAD, null);
    }

    private static Target recipient(InstitutionKind kind, String areaKey) {
        return new Target(kind, areaKey);
    }

    record Target(InstitutionKind kind, String areaKey) {

        static Target of(DelegationTarget target) {
            return target == null ? null : recipient(target.lookup().primary().kind(), target.lookup().primary().areaKey());
        }
    }

    record Expected(DecisionOutcome outcome, RoutingReason reason, Target target) {

        static Expected of(Decision decision) {
            return new Expected(decision.outcome(), decision.reason(), Target.of(decision.target()));
        }
    }
}
