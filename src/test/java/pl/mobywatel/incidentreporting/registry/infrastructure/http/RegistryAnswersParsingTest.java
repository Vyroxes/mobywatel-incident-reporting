package pl.mobywatel.incidentreporting.registry.infrastructure.http;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import pl.mobywatel.incidentreporting.registry.domain.ForestInfo;
import pl.mobywatel.incidentreporting.registry.domain.ForestOwnership;
import pl.mobywatel.incidentreporting.registry.domain.ParcelInfo;
import pl.mobywatel.incidentreporting.registry.domain.ProtectedArea;
import pl.mobywatel.incidentreporting.registry.domain.ProtectedAreaType;
import pl.mobywatel.incidentreporting.registry.domain.RegistryUnavailableException;
import pl.mobywatel.incidentreporting.registry.domain.RoadCategory;
import pl.mobywatel.incidentreporting.registry.domain.RoadInfo;
import pl.mobywatel.incidentreporting.shared.domain.GeoPoint;
import java.util.List;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

class RegistryAnswersParsingTest {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    private static final String BDL_STATE_FOREST = """
            {"results":[
              {"layerId":0,"attributes":{"region_name":"Radom                         "}},
              {"layerId":1,"attributes":{"adress_forest":"16-15","inspectorate_name":"Suchedniów                    "}},
              {"layerId":2,"attributes":{"forest_range_name":"Kruk                          "}},
              {"layerId":3,"attributes":{"adress_forest":"16-15-1-13-198   -    -"}},
              {"layerId":5,"attributes":{"adress_forest":"16-15-1-13-198   -j   -00"}}
            ]}""";

    private static final String BDL_OUTSIDE_FOREST = """
            {"results":[
              {"layerId":0,"attributes":{"region_name":"Radom"}},
              {"layerId":1,"attributes":{"adress_forest":"16-15","inspectorate_name":"Suchedniów"}}
            ]}""";

    private static final String GDOS_PARK = """
            {"type":"FeatureCollection","features":[
              {"id":"ParkiNarodowe.fid--7f5d373d_1","properties":{"nazwa":"Świętokrzyski Park Narodowy","kodinspire":"PL.ZIPOP.1393.PN.6"}},
              {"id":"SpecjalneObszaryOchrony.fid--7f5d373d_2","properties":{"nazwa":"Łysogóry","kod":"PLH260002","kodinspire":"PL.ZIPOP.1393.N2K.PLH260002.H"}}
            ]}""";

    private static final String OVERPASS_STREET_NEXT_TO_EXPRESSWAY = """
            {"elements":[
              {"type":"way","id":1,"geometry":[{"lat":50.88319,"lon":20.6420},{"lat":50.88319,"lon":20.6437}],
               "tags":{"highway":"motorway","ref":"S74","name":"Świętokrzyska"}},
              {"type":"way","id":2,"geometry":[{"lat":50.88301,"lon":20.6420},{"lat":50.88301,"lon":20.6437}],
               "tags":{"highway":"residential","name":"Józefa Szermentowskiego"}}
            ]}""";

    @Test
    void parsesParcelAnswer() {
        // given
        var answer = "0\n261005_4.0001.34/2|świętokrzyskie|skarżyski|Suchedniów|34/2\n";

        // when
        var parcel = UldkParcelRegistryAdapter.parse(answer);

        // then
        assertThat(parcel).isEqualTo(new ParcelInfo("261005_4.0001.34/2", "34/2", "świętokrzyskie", "skarżyski",
                "Suchedniów"));
    }

    @Test
    void parcelOutsidePolandIsUnavailable() {
        // when / then
        assertThatThrownBy(() -> UldkParcelRegistryAdapter.parse("-1 brak wyników\n"))
                .isInstanceOf(RegistryUnavailableException.class);
    }

    @Test
    void recognisesStateForestWithForestAddress() {
        // when
        var forest = BdlForestRegistryAdapter.parse(JSON.readTree(BDL_STATE_FOREST));

        // then
        assertThat(forest).isEqualTo(new ForestInfo(ForestOwnership.STATE_FOREST, "16-15", "Suchedniów", "Radom",
                "Kruk", "16-15-1-13-198-j-00"));
    }

    @Test
    void pointOutsideForestKeepsTheDistrict() {
        // when
        var forest = BdlForestRegistryAdapter.parse(JSON.readTree(BDL_OUTSIDE_FOREST));

        // then
        assertThat(forest).isEqualTo(new ForestInfo(ForestOwnership.NOT_FOREST, "16-15", "Suchedniów", "Radom",
                null, null));
    }

    @Test
    void readsProtectedAreasByLayer() {
        // when
        var areas = GdosProtectedAreaRegistryAdapter.parse(JSON.readTree(GDOS_PARK));

        // then
        assertThat(areas.areas()).isEqualTo(List.of(
                new ProtectedArea(ProtectedAreaType.NATIONAL_PARK, "Świętokrzyski Park Narodowy",
                        "PL.ZIPOP.1393.PN.6"),
                new ProtectedArea(ProtectedAreaType.NATURA_2000_HABITATS, "Łysogóry",
                        "PL.ZIPOP.1393.N2K.PLH260002.H")));
    }

    @Test
    void readsClosestRoadFromGeometry() {
        // given
        var point = GeoPoint.of(50.88301, 20.64284);

        // when
        var road = OverpassRoadRegistryAdapter.parse(JSON.readTree(OVERPASS_STREET_NEXT_TO_EXPRESSWAY), point);

        // then
        assertThat(road).isEqualTo(new RoadInfo(RoadCategory.MUNICIPAL, null, "Józefa Szermentowskiego"));
    }

    @Test
    void answerWithoutRoadsMeansNoRoad() {
        // when
        var road = OverpassRoadRegistryAdapter.parse(JSON.readTree("{\"elements\":[]}"), GeoPoint.of(50.9, 20.6));

        // then
        assertThat(road).isEqualTo(RoadInfo.none());
    }
}