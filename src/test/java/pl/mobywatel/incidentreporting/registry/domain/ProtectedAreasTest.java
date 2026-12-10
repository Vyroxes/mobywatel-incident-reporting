package pl.mobywatel.incidentreporting.registry.domain;

import static pl.mobywatel.incidentreporting.registry.domain.ProtectedAreaType.LANDSCAPE_PARK;
import static pl.mobywatel.incidentreporting.registry.domain.ProtectedAreaType.NATIONAL_PARK;
import static pl.mobywatel.incidentreporting.registry.domain.ProtectedAreaType.NATURE_RESERVE;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.params.provider.Arguments.arguments;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class ProtectedAreasTest {

    @ParameterizedTest(name = "Case #{index}: {0}")
    @MethodSource("reportedAreas")
    void skipsBufferZones(String description, List<ProtectedArea> reported, List<ProtectedArea> expected) {
        // when
        var areas = new ProtectedAreas(reported);

        // then
        assertThat(areas.areas()).isEqualTo(expected);
    }

    static Stream<Arguments> reportedAreas() {
        return Stream.of(
                arguments("buffer zone of a national park",
                        reported(area(NATIONAL_PARK, "Świętokrzyski Park Narodowy - otulina")),
                        nothingProtected()),
                arguments("buffer zone of a landscape park",
                        reported(area(LANDSCAPE_PARK, "Cisowsko-Orłowiński Park Krajobrazowy - otulina")),
                        nothingProtected()),
                arguments("buffer zone of a nature reserve",
                        reported(area(NATURE_RESERVE, "Wolica - otulina")),
                        nothingProtected()),
                arguments("national park next to the buffer zone of a landscape park",
                        reported(area(NATIONAL_PARK, "Świętokrzyski Park Narodowy"),
                                area(LANDSCAPE_PARK, "Jeleniowski Park Krajobrazowy - otulina")),
                        protectedBy(area(NATIONAL_PARK, "Świętokrzyski Park Narodowy"))),
                arguments("area without a name",
                        reported(area(NATURE_RESERVE, null)),
                        protectedBy(area(NATURE_RESERVE, null))),
                arguments("no areas in the answer", null, nothingProtected())
        );
    }

    private static ProtectedArea area(ProtectedAreaType type, String name) {
        return new ProtectedArea(type, name, null);
    }

    private static List<ProtectedArea> reported(ProtectedArea... areas) {
        return Arrays.asList(areas);
    }

    private static List<ProtectedArea> protectedBy(ProtectedArea... areas) {
        return Arrays.asList(areas);
    }

    private static List<ProtectedArea> nothingProtected() {
        return List.of();
    }
}