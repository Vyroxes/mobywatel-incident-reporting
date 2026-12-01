package blackcloud.backend.routing.domain;

import blackcloud.backend.registry.domain.ForestInfo;
import blackcloud.backend.registry.domain.ParcelInfo;
import blackcloud.backend.registry.domain.ProtectedAreas;
import blackcloud.backend.registry.domain.Registry;
import blackcloud.backend.registry.domain.RoadInfo;
import blackcloud.backend.shared.domain.Category;
import java.util.Set;

public record RoutingFacts(
        Category category,
        ParcelInfo parcel,
        ForestInfo forest,
        ProtectedAreas protectedAreas,
        RoadInfo road,
        Set<Registry> unavailable,
        boolean problemVisible
) {

    public RoutingFacts {
        unavailable = Set.copyOf(unavailable);
        protectedAreas = protectedAreas == null ? new ProtectedAreas(null) : protectedAreas;
    }

    public RoutingFacts(Category category, ParcelInfo parcel, ForestInfo forest, ProtectedAreas protectedAreas,
            RoadInfo road, Set<Registry> unavailable) {
        this(category, parcel, forest, protectedAreas, road, unavailable, true);
    }

    public static RoutingFacts nothingVisible() {
        return new RoutingFacts(null, null, null, null, null, Set.of(), false);
    }

    public static RoutingFacts emergency(Category category) {
        return new RoutingFacts(category, null, null, null, null, Set.of());
    }

    public boolean answered(Registry registry) {
        return !unavailable.contains(registry);
    }
}
