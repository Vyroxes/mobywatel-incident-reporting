package blackcloud.backend.registry.infrastructure;

import blackcloud.backend.registry.domain.ParcelInfo;
import blackcloud.backend.shared.domain.GeoPoint;

public interface ParcelRegistryPort {

    ParcelInfo parcelAt(GeoPoint point);
}
