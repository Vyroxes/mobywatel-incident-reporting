package blackcloud.backend.registry.infrastructure;

import blackcloud.backend.registry.domain.ProtectedAreas;
import blackcloud.backend.shared.domain.GeoPoint;

public interface ProtectedAreaRegistryPort {

    ProtectedAreas protectedAreasAt(GeoPoint point);
}
