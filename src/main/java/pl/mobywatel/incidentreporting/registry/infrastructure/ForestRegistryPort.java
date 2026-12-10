package pl.mobywatel.incidentreporting.registry.infrastructure;

import pl.mobywatel.incidentreporting.registry.domain.ForestInfo;
import pl.mobywatel.incidentreporting.shared.domain.GeoPoint;

public interface ForestRegistryPort {

    ForestInfo forestAt(GeoPoint point);
}