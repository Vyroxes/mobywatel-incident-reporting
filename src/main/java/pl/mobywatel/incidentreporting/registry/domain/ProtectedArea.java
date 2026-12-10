package pl.mobywatel.incidentreporting.registry.domain;

import static java.util.Locale.ROOT;

public record ProtectedArea(ProtectedAreaType type, String name, String code) {

    private static final String BUFFER_ZONE_SUFFIX = "otulina";

    boolean isBufferZone() {
        return name != null && name.strip().toLowerCase(ROOT).endsWith(BUFFER_ZONE_SUFFIX);
    }
}