package pl.mobywatel.incidentreporting.registry.application;

import pl.mobywatel.incidentreporting.registry.domain.ForestInfo;
import pl.mobywatel.incidentreporting.registry.domain.Lookup;
import pl.mobywatel.incidentreporting.registry.domain.ParcelInfo;
import pl.mobywatel.incidentreporting.registry.domain.ProtectedAreas;
import pl.mobywatel.incidentreporting.registry.domain.RoadInfo;
import pl.mobywatel.incidentreporting.shared.domain.GeoPoint;

public interface RegistryFacade {

    Lookup<ParcelInfo> parcel(GeoPoint point);

    Lookup<ForestInfo> forest(GeoPoint point);

    Lookup<ProtectedAreas> protectedAreas(GeoPoint point);

    Lookup<RoadInfo> road(GeoPoint point);
}