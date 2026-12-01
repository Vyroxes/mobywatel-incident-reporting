package blackcloud.backend.registry.infrastructure;

import blackcloud.backend.registry.domain.RoadInfo;
import blackcloud.backend.shared.domain.GeoPoint;

public interface RoadRegistryPort {

    RoadInfo nearestRoad(GeoPoint point);
}
