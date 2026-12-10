package pl.mobywatel.incidentreporting.delegation.domain;

import static pl.mobywatel.incidentreporting.delegation.domain.DeliveryChannel.EMAIL;
import static pl.mobywatel.incidentreporting.delegation.domain.DeliveryChannel.E_DELIVERY;

import pl.mobywatel.incidentreporting.institution.domain.Institution;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

public record DeliveryRoute(DeliveryChannel channel, String address) {

    public static List<DeliveryRoute> routesTo(Institution institution) {
        return Stream.of(electronicDelivery(institution), email(institution))
                .flatMap(Optional::stream)
                .toList();
    }

    private static Optional<DeliveryRoute> electronicDelivery(Institution institution) {
        return institution.hasElectronicDelivery()
                ? Optional.of(new DeliveryRoute(E_DELIVERY, institution.electronicAddress()))
                : Optional.empty();
    }

    private static Optional<DeliveryRoute> email(Institution institution) {
        return institution.hasDeliverableEmail()
                ? Optional.of(new DeliveryRoute(EMAIL, institution.email()))
                : Optional.empty();
    }
}
