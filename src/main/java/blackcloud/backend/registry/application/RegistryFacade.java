package blackcloud.backend.registry.application;

import blackcloud.backend.registry.domain.ForestInfo;
import blackcloud.backend.registry.domain.Lookup;
import blackcloud.backend.registry.domain.ParcelInfo;
import blackcloud.backend.registry.domain.ProtectedAreas;
import blackcloud.backend.registry.domain.RoadInfo;
import blackcloud.backend.shared.domain.GeoPoint;

public interface RegistryFacade {

    Lookup<ParcelInfo> parcel(GeoPoint point);

    Lookup<ForestInfo> forest(GeoPoint point);

    Lookup<ProtectedAreas> protectedAreas(GeoPoint point);

    Lookup<RoadInfo> road(GeoPoint point);
}
