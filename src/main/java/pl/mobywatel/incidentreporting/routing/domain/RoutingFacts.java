package pl.mobywatel.incidentreporting.routing.domain;

import pl.mobywatel.incidentreporting.registry.domain.ForestInfo;
import pl.mobywatel.incidentreporting.registry.domain.ParcelInfo;
import pl.mobywatel.incidentreporting.registry.domain.ProtectedAreas;
import pl.mobywatel.incidentreporting.registry.domain.Registry;
import pl.mobywatel.incidentreporting.registry.domain.RoadInfo;
import pl.mobywatel.incidentreporting.shared.domain.Category;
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


    public boolean answered(Registry registry) {
        return !unavailable.contains(registry);
    }
}