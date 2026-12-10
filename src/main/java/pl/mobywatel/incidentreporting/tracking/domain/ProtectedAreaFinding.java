package pl.mobywatel.incidentreporting.tracking.domain;

import java.util.List;
import java.util.Map;
import java.util.Objects;

public record ProtectedAreaFinding(String type, String name) {

    static List<ProtectedAreaFinding> listOf(List<?> areas) {
        return areas.stream()
                .filter(Map.class::isInstance)
                .map(area -> fromDetails((Map<?, ?>) area))
                .toList();
    }

    private static ProtectedAreaFinding fromDetails(Map<?, ?> area) {
        return new ProtectedAreaFinding(Objects.toString(area.get("type"), null),
                Objects.toString(area.get("name"), null));
    }
}