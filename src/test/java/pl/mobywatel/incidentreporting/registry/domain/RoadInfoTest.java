package pl.mobywatel.incidentreporting.registry.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.params.provider.Arguments.arguments;

import java.util.stream.Stream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class RoadInfoTest {

    @ParameterizedTest(name = "Case #{index}: {0}")
    @MethodSource("roads")
    void infersRoadCategory(String description, String highway, String reference, RoadCategory expected) {
        // when
        var road = RoadInfo.fromOsm(highway, reference, null);

        // then
        assertThat(road.category()).isEqualTo(expected);
    }

    static Stream<Arguments> roads() {
        return Stream.of(
                arguments("expressway", "trunk", "S7", RoadCategory.NATIONAL),
                arguments("national road", "primary", "74", RoadCategory.NATIONAL),
                arguments("voivodeship road", "secondary", "752", RoadCategory.VOIVODESHIP),
                arguments("county road", "tertiary", "0563T", RoadCategory.COUNTY),
                arguments("residential street", "residential", null, RoadCategory.MUNICIPAL),
                arguments("forest track", "track", null, RoadCategory.FOREST),
                arguments("parking access", "service", null, RoadCategory.INTERNAL),
                arguments("primary road without reference", "primary", null, RoadCategory.UNKNOWN)
        );
    }

    @ParameterizedTest(name = "Case #{index}: {0}")
    @MethodSource("references")
    void recognisesMotorwaysAndExpressways(String description, String reference, boolean expected) {
        // given
        var road = RoadInfo.fromOsm("trunk", reference, null);

        // when
        var motorwayOrExpressway = road.isMotorwayOrExpressway();

        // then
        assertThat(motorwayOrExpressway).isEqualTo(expected);
    }

    static Stream<Arguments> references() {
        return Stream.of(
                arguments("motorway", "A4", shouldBeRecognised()),
                arguments("expressway", "S74", shouldBeRecognised()),
                arguments("expressway written with a space", "S 7", shouldBeRecognised()),
                arguments("two expressways on one road", "S7;S74", shouldBeRecognised()),
                arguments("national road", "73", shouldNotBeRecognised()),
                arguments("road without reference", null, shouldNotBeRecognised())
        );
    }

    private static boolean shouldBeRecognised() {
        return true;
    }

    private static boolean shouldNotBeRecognised() {
        return false;
    }
}