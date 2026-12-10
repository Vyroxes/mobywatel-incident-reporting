package pl.mobywatel.incidentreporting.registry.domain;

import static pl.mobywatel.incidentreporting.registry.domain.RoadCategory.INTERNAL;
import static pl.mobywatel.incidentreporting.registry.domain.RoadCategory.UNKNOWN;

import java.util.Comparator;
import java.util.List;

public record NearbyRoad(RoadInfo road, double meters) {

    private static final Comparator<NearbyRoad> NOT_INTERNAL_THEN_CLOSEST = Comparator
            .comparing(NearbyRoad::isInternal)
            .thenComparingDouble(NearbyRoad::meters)
            .thenComparing(nearby -> nearby.road().category());

    public static RoadInfo closest(List<NearbyRoad> roads) {
        return roads.stream()
                .min(NOT_INTERNAL_THEN_CLOSEST)
                .map(NearbyRoad::road)
                .filter(road -> road.category() != UNKNOWN)
                .orElseGet(RoadInfo::none);
    }

    private boolean isInternal() {
        return road.category() == INTERNAL;
    }
}