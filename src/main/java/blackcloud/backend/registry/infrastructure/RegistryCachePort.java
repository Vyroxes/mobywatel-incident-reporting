package blackcloud.backend.registry.infrastructure;

import blackcloud.backend.registry.domain.Registry;
import blackcloud.backend.shared.domain.GeoPoint;
import java.util.Optional;

public interface RegistryCachePort {

    <T> Optional<T> find(Registry registry, GeoPoint point, Class<T> type);

    void store(Registry registry, GeoPoint point, Object value);
}
