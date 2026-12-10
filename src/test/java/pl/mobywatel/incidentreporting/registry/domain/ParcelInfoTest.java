package pl.mobywatel.incidentreporting.registry.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.params.provider.Arguments.arguments;

import java.util.stream.Stream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class ParcelInfoTest {

    @ParameterizedTest(name = "Case #{index}: {0}")
    @MethodSource("municipalities")
    void findsMunicipalityOfParcel(String description, ParcelInfo parcel, String expectedCode) {
        // when
        var code = parcel.municipalityCode();

        // then
        assertThat(code).isEqualTo(expectedCode);
    }

    static Stream<Arguments> municipalities() {
        return Stream.of(
                arguments("urban municipality", parcel("266101_1.0016.549/2"), municipality("266101")),
                arguments("rural municipality", parcel("261002_2.0021.1932"), municipality("261002")),
                arguments("town in an urban-rural municipality", parcel("260413_4.0001.2028"), municipality("260413")),
                arguments("Warsaw district belongs to the whole city", parcel("146510_8.0309.24/35"),
                        municipality("146501")),
                arguments("Cracow cadastral district belongs to the whole city", parcel("126105_9.0001.311"),
                        municipality("126101")),
                arguments("Łódź cadastral district belongs to the whole city", parcel("106105_9.0006.109/1"),
                        municipality("106101"))
        );
    }

    @ParameterizedTest(name = "Case #{index}: {0}")
    @MethodSource("counties")
    void recognisesCitiesWithCountyRights(String description, ParcelInfo parcel, boolean expected) {
        // when
        var inCityWithCountyRights = parcel.isInCityWithCountyRights();

        // then
        assertThat(inCityWithCountyRights).isEqualTo(expected);
    }

    static Stream<Arguments> counties() {
        return Stream.of(
                arguments("Kielce", parcel("266101_1.0016.549/2"), shouldBeRecognised()),
                arguments("Warsaw", parcel("146510_8.0309.24/35"), shouldBeRecognised()),
                arguments("Cracow", parcel("126105_9.0001.311"), shouldBeRecognised()),
                arguments("Kielce county around the city", parcel("260405_4.0001.1"), shouldNotBeRecognised()),
                arguments("Poznań county around the city", parcel("302105_2.0001.1"), shouldNotBeRecognised())
        );
    }

    private static ParcelInfo parcel(String parcelId) {
        return new ParcelInfo(parcelId, null, null, null, null);
    }

    private static String municipality(String code) {
        return code;
    }

    private static boolean shouldBeRecognised() {
        return true;
    }

    private static boolean shouldNotBeRecognised() {
        return false;
    }
}