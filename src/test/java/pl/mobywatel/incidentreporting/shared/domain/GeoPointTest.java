package pl.mobywatel.incidentreporting.shared.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.junit.jupiter.params.provider.Arguments.arguments;

import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class GeoPointTest {

    private static final double TOLERANCE_IN_METERS = 0.5;

    @ParameterizedTest(name = "Case #{index}: {0}")
    @MethodSource("paths")
    void measuresMetersToPath(String description, GeoPoint point, List<GeoPoint> path, double expectedMeters) {
        // when
        var meters = point.metersTo(path);

        // then
        assertThat(meters).isCloseTo(expectedMeters, within(TOLERANCE_IN_METERS));
    }

    static Stream<Arguments> paths() {
        return Stream.of(
                arguments("point on the path", at(50.0, 20.005), westToEast(), meters(0)),
                arguments("point beside the middle of the path", at(50.0001, 20.005), westToEast(), meters(11.1)),
                arguments("point beyond the end of the path", at(50.0, 20.011), westToEast(), meters(71.6)),
                arguments("second segment is closer", at(50.005, 20.0101), withTurnToNorth(), meters(7.2)),
                arguments("path of repeated points", at(50.0001, 20.0), List.of(at(50.0, 20.0), at(50.0, 20.0)),
                        meters(11.1))
        );
    }

    @ParameterizedTest(name = "Case #{index}: {0}")
    @MethodSource("pathsWithoutSegments")
    void pathWithoutSegmentsIsFarAway(String description, List<GeoPoint> path) {
        // when
        var meters = at(50.0, 20.0).metersTo(path);

        // then
        assertThat(meters).isEqualTo(Double.MAX_VALUE);
    }

    static Stream<Arguments> pathsWithoutSegments() {
        return Stream.of(
                arguments("no points", List.of()),
                arguments("single point", List.of(at(50.0, 20.0)))
        );
    }

    private static GeoPoint at(double latitude, double longitude) {
        return GeoPoint.of(latitude, longitude);
    }

    private static List<GeoPoint> westToEast() {
        return List.of(at(50.0, 20.0), at(50.0, 20.01));
    }

    private static List<GeoPoint> withTurnToNorth() {
        return List.of(at(50.0, 20.0), at(50.0, 20.01), at(50.01, 20.01));
    }

    private static double meters(double value) {
        return value;
    }
}