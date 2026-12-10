package pl.mobywatel.incidentreporting.registry.infrastructure;

import pl.mobywatel.incidentreporting.registry.domain.ParcelInfo;
import pl.mobywatel.incidentreporting.shared.domain.GeoPoint;

public interface ParcelRegistryPort {

    ParcelInfo parcelAt(GeoPoint point);
}