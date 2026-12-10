package pl.mobywatel.incidentreporting.institution.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.params.provider.Arguments.arguments;

import java.util.Optional;
import java.util.stream.Stream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class ElectronicDeliveryAddressTest {

    private static final String ADDRESS = "AE:PL-22750-91261-BRSFS-20";

    @ParameterizedTest(name = "Case #{index}: {0}")
    @MethodSource("directoryValues")
    void keepsOnlyAValidElectronicDeliveryAddress(String description, String directoryValue,
            Optional<String> expected) {
        // when
        var address = ElectronicDeliveryAddress.normalized(directoryValue);

        // then
        assertThat(address).isEqualTo(expected);
    }

    static Stream<Arguments> directoryValues() {
        return Stream.of(
                arguments("address in the strict form", ADDRESS, normalizedTo(ADDRESS)),
                arguments("space after the prefix", "AE: PL-22750-91261-BRSFS-20", normalizedTo(ADDRESS)),
                arguments("non-breaking spaces around", " " + ADDRESS + "  ", normalizedTo(ADDRESS)),
                arguments("lower-case letters", "AE:PL-22750-91261-brsfs-20", normalizedTo(ADDRESS)),
                arguments("the same address listed twice", ADDRESS + ", " + ADDRESS, normalizedTo(ADDRESS)),
                arguments("garbage before a valid address", "brak; " + ADDRESS, normalizedTo(ADDRESS)),
                arguments("ePUAP inbox", "/pgwwp-wr/zzwroclaw", noAddress()),
                arguments("ePUAP inbox of a road authority", "/GDDKiA_Lublin/SkrytkaESP", noAddress()),
                arguments("one digit missing in the checksum", "AE:PL-80710-97576-TFHWJ-4", noAddress()),
                arguments("dash missing between groups", "AE:PL-31301-35062RUIJT-31", noAddress()),
                arguments("blank value", " ", noAddress()),
                arguments("no value", null, noAddress())
        );
    }

    private static Optional<String> normalizedTo(String address) {
        return Optional.of(address);
    }

    private static Optional<String> noAddress() {
        return Optional.empty();
    }
}
