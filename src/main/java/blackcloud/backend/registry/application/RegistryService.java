package blackcloud.backend.registry.application;

import static blackcloud.backend.registry.domain.Registry.FORESTS;
import static blackcloud.backend.registry.domain.Registry.PARCELS;
import static blackcloud.backend.registry.domain.Registry.PROTECTED_AREAS;
import static blackcloud.backend.registry.domain.Registry.ROADS;

import blackcloud.backend.registry.domain.ForestInfo;
import blackcloud.backend.registry.domain.Lookup;
import blackcloud.backend.registry.domain.ParcelInfo;
import blackcloud.backend.registry.domain.ProtectedAreas;
import blackcloud.backend.registry.domain.Registry;
import blackcloud.backend.registry.domain.RoadInfo;
import blackcloud.backend.registry.infrastructure.ForestRegistryPort;
import blackcloud.backend.registry.infrastructure.ParcelRegistryPort;
import blackcloud.backend.registry.infrastructure.ProtectedAreaRegistryPort;
import blackcloud.backend.registry.infrastructure.RegistryCachePort;
import blackcloud.backend.registry.infrastructure.RoadRegistryPort;
import blackcloud.backend.shared.domain.GeoPoint;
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
