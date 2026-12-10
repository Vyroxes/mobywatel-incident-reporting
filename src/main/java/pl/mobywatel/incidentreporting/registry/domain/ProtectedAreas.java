package pl.mobywatel.incidentreporting.registry.domain;

import static java.util.function.Predicate.not;

import java.util.List;
import java.util.Optional;

public record ProtectedAreas(List<ProtectedArea> areas) {

    public ProtectedAreas {
        areas = areas == null ? List.of() : areas.stream().filter(not(ProtectedArea::isBufferZone)).toList();
    }

    public Optional<ProtectedArea> nationalPark() {
        return areas.stream().filter(area -> area.type().isNationalPark()).findFirst();
    }

    public boolean isProtected() {
        return !areas.isEmpty();
    }
}