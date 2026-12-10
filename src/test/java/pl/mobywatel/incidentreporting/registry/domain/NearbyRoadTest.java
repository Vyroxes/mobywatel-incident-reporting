package pl.mobywatel.incidentreporting.registry.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.params.provider.Arguments.arguments;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class NearbyRoadTest {

    private static final RoadInfo STREET = RoadInfo.fromOsm("residential", null, "Józefa Szermentowskiego");
    private static final RoadInfo EXPRESSWAY = RoadInfo.fromOsm("motorway", "S74", null);
    private static final RoadInfo CAR_PARK = RoadInfo.fromOsm("service", null, null);
    private static final RoadInfo ROAD_WITHOUT_NUMBER = RoadInfo.fromOsm("secondary", null, "Tadeusza Kościuszki");

    @ParameterizedTest(name = "Case #{index}: {0}")
    @MethodSource("roads")
    void choosesRoadOfReport(String description, List<NearbyRoad> roads, RoadInfo expected) {
        // when
        var road = NearbyRoad.closest(roads);

        // then
        assertThat(road).isEqualTo(expected);
    }

    static Stream<Arguments> roads() {
        return Stream.of(
                arguments("street under the point wins over an expressway 20 m away",
                        nearby(away(20, EXPRESSWAY), away(0, STREET)), chosen(STREET)),
                arguments("expressway under the point wins over a street 20 m away",
                        nearby(away(20, STREET), away(0, EXPRESSWAY)), chosen(EXPRESSWAY)),
                arguments("more important road wins at a junction",
                        nearby(away(0, STREET), away(0, EXPRESSWAY)), chosen(EXPRESSWAY)),
                arguments("street wins over a closer car park",
                        nearby(away(2, CAR_PARK), away(10, STREET)), chosen(STREET)),
                arguments("internal road is chosen when there is no other road",
                        nearby(away(5, CAR_PARK)), chosen(CAR_PARK)),
                arguments("closest road without a known category is not replaced by a farther one",
                        nearby(away(0, ROAD_WITHOUT_NUMBER), away(15, STREET)), noRoad()),
                arguments("no roads nearby", nearby(), noRoad())
        );
    }

    private static List<NearbyRoad> nearby(NearbyRoad... roads) {
        return Arrays.asList(roads);
    }

    private static NearbyRoad away(double meters, RoadInfo road) {
        return new NearbyRoad(road, meters);
    }

    private static RoadInfo chosen(RoadInfo road) {
        return road;
    }

    private static RoadInfo noRoad() {
        return RoadInfo.none();
    }
}