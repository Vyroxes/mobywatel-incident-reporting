package pl.mobywatel.incidentreporting.registry.infrastructure;

import pl.mobywatel.incidentreporting.registry.domain.RoadInfo;
import pl.mobywatel.incidentreporting.shared.domain.GeoPoint;

public interface RoadRegistryPort {

    RoadInfo nearestRoad(GeoPoint point);
}