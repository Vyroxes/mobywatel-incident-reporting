package pl.mobywatel.incidentreporting.delegation.domain;

import static pl.mobywatel.incidentreporting.delegation.domain.DeliveryChannel.EMAIL;
import static pl.mobywatel.incidentreporting.delegation.domain.DeliveryChannel.E_DELIVERY;
import static pl.mobywatel.incidentreporting.institution.domain.EmailStatus.DOMAIN_OK;
import static pl.mobywatel.incidentreporting.institution.domain.EmailStatus.INVALID;
import static pl.mobywatel.incidentreporting.institution.domain.EmailStatus.MISSING;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.params.provider.Arguments.arguments;

import pl.mobywatel.incidentreporting.institution.domain.EmailStatus;
import pl.mobywatel.incidentreporting.institution.domain.Institution;
import pl.mobywatel.incidentreporting.institution.domain.InstitutionKey;
import pl.mobywatel.incidentreporting.institution.domain.InstitutionKind;
import pl.mobywatel.incidentreporting.institution.domain.InstitutionSource;
import java.time.Instant;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class DeliveryRouteTest {

    private static final String ELECTRONIC_ADDRESS = "AE:PL-22750-91261-BRSFS-20";
    private static final String EPUAP_INBOX = "/pgwwp-kr/zzkielce";
    private static final String EMAIL_ADDRESS = "sekretariat@suchedniow.pl";
    private static final String NO_ADDRESS = null;

    @ParameterizedTest(name = "Case #{index}: {0}")
    @MethodSource("institutions")
    void prefersEDeliveryAndKeepsTheEmailAsTheNextRoute(String description, Institution institution,
            List<DeliveryRoute> expected) {
        // when
        var routes = DeliveryRoute.routesTo(institution);

        // then
        assertThat(routes).isEqualTo(expected);
    }

    static Stream<Arguments> institutions() {
        return Stream.of(
                arguments("e-delivery address and e-mail",
                        institution(ELECTRONIC_ADDRESS, EMAIL_ADDRESS, DOMAIN_OK), routes(eDelivery(), email())),
                arguments("e-mail only",
                        institution(NO_ADDRESS, EMAIL_ADDRESS, DOMAIN_OK), routes(email())),
                arguments("e-delivery address and an e-mail with a dead domain",
                        institution(ELECTRONIC_ADDRESS, EMAIL_ADDRESS, INVALID), routes(eDelivery())),
                arguments("ePUAP inbox left in the register from before e-delivery",
                        institution(EPUAP_INBOX, EMAIL_ADDRESS, DOMAIN_OK), routes(email())),
                arguments("no address at all",
                        institution(NO_ADDRESS, NO_ADDRESS, MISSING), noRoutes())
        );
    }

    private static Institution institution(String electronicAddress, String email, EmailStatus emailStatus) {
        return new Institution("id", InstitutionKey.of(InstitutionKind.MUNICIPALITY, "261005"),
                "Urząd Miasta i Gminy w Suchedniowie", email, electronicAddress, InstitutionSource.JST_IMPORT,
                emailStatus, Instant.parse("2026-12-02T07:00:00Z"));
    }

    private static DeliveryRoute eDelivery() {
        return new DeliveryRoute(E_DELIVERY, ELECTRONIC_ADDRESS);
    }

    private static DeliveryRoute email() {
        return new DeliveryRoute(EMAIL, EMAIL_ADDRESS);
    }

    private static List<DeliveryRoute> routes(DeliveryRoute... routes) {
        return List.of(routes);
    }

    private static List<DeliveryRoute> noRoutes() {
        return List.of();
    }
}
