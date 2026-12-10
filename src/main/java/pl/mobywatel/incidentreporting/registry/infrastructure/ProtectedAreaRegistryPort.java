package pl.mobywatel.incidentreporting.registry.infrastructure;

import pl.mobywatel.incidentreporting.registry.domain.ProtectedAreas;
import pl.mobywatel.incidentreporting.shared.domain.GeoPoint;

public interface ProtectedAreaRegistryPort {

    ProtectedAreas protectedAreasAt(GeoPoint point);
}