package pl.mobywatel.incidentreporting.registry.application;

import static pl.mobywatel.incidentreporting.registry.domain.Registry.FORESTS;
import static pl.mobywatel.incidentreporting.registry.domain.Registry.PARCELS;
import static pl.mobywatel.incidentreporting.registry.domain.Registry.PROTECTED_AREAS;
import static pl.mobywatel.incidentreporting.registry.domain.Registry.ROADS;

import pl.mobywatel.incidentreporting.registry.domain.ForestInfo;
import pl.mobywatel.incidentreporting.registry.domain.Lookup;
import pl.mobywatel.incidentreporting.registry.domain.ParcelInfo;
import pl.mobywatel.incidentreporting.registry.domain.ProtectedAreas;
import pl.mobywatel.incidentreporting.registry.domain.Registry;
import pl.mobywatel.incidentreporting.registry.domain.RoadInfo;
import pl.mobywatel.incidentreporting.registry.infrastructure.ForestRegistryPort;
import pl.mobywatel.incidentreporting.registry.infrastructure.ParcelRegistryPort;
import pl.mobywatel.incidentreporting.registry.infrastructure.ProtectedAreaRegistryPort;
import pl.mobywatel.incidentreporting.registry.infrastructure.RegistryCachePort;
import pl.mobywatel.incidentreporting.registry.infrastructure.RoadRegistryPort;
import pl.mobywatel.incidentreporting.shared.domain.GeoPoint;
import java.util.function.Function;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
class RegistryService implements RegistryFacade {

    private final ParcelRegistryPort parcels;
    private final ForestRegistryPort forests;
    private final ProtectedAreaRegistryPort protectedAreas;
    private final RoadRegistryPort roads;
    private final RegistryCachePort cache;

    @Override
    public Lookup<ParcelInfo> parcel(GeoPoint point) {
        return lookup(PARCELS, point, ParcelInfo.class, parcels::parcelAt);
    }

    @Override
    public Lookup<ForestInfo> forest(GeoPoint point) {
        return lookup(FORESTS, point, ForestInfo.class, forests::forestAt);
    }

    @Override
    public Lookup<ProtectedAreas> protectedAreas(GeoPoint point) {
        return lookup(PROTECTED_AREAS, point, ProtectedAreas.class, protectedAreas::protectedAreasAt);
    }

    @Override
    public Lookup<RoadInfo> road(GeoPoint point) {
        return lookup(ROADS, point, RoadInfo.class, roads::nearestRoad);
    }

    private <T> Lookup<T> lookup(Registry registry, GeoPoint point, Class<T> type, Function<GeoPoint, T> remote) {
        return cache.find(registry, point, type)
                .map(Lookup::cached)
                .orElseGet(() -> live(registry, point, remote));
    }

    private <T> Lookup<T> live(Registry registry, GeoPoint point, Function<GeoPoint, T> remote) {
        var value = remote.apply(point);
        cache.store(registry, point, value);
        return Lookup.live(value);
    }
}