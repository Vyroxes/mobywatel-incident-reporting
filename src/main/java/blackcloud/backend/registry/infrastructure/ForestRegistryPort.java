package blackcloud.backend.registry.infrastructure;

import blackcloud.backend.registry.domain.ForestInfo;
import blackcloud.backend.shared.domain.GeoPoint;

public interface ForestRegistryPort {

    ForestInfo forestAt(GeoPoint point);
}
