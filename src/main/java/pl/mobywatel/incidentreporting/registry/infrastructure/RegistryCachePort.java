package pl.mobywatel.incidentreporting.registry.infrastructure;

import pl.mobywatel.incidentreporting.registry.domain.Registry;
import pl.mobywatel.incidentreporting.shared.domain.GeoPoint;
import java.util.Optional;

public interface RegistryCachePort {

    <T> Optional<T> find(Registry registry, GeoPoint point, Class<T> type);

    void store(Registry registry, GeoPoint point, Object value);
}