package pl.mobywatel.incidentreporting.registry.domain;

import static pl.mobywatel.incidentreporting.registry.domain.RoadCategory.COUNTY;
import static pl.mobywatel.incidentreporting.registry.domain.RoadCategory.FOREST;
import static pl.mobywatel.incidentreporting.registry.domain.RoadCategory.INTERNAL;
import static pl.mobywatel.incidentreporting.registry.domain.RoadCategory.MUNICIPAL;
import static pl.mobywatel.incidentreporting.registry.domain.RoadCategory.NATIONAL;
import static pl.mobywatel.incidentreporting.registry.domain.RoadCategory.UNKNOWN;
import static pl.mobywatel.incidentreporting.registry.domain.RoadCategory.VOIVODESHIP;
import static java.util.Locale.ROOT;

import java.util.Objects;
import java.util.regex.Pattern;

public record RoadInfo(RoadCategory category, String reference, String name) {

    private static final Pattern NATIONAL_REF = Pattern.compile("^(A|S)?\\d{1,2}$");
    private static final Pattern MOTORWAY_OR_EXPRESSWAY_REF = Pattern.compile("^[AS]\\d{1,2}$");
    private static final Pattern VOIVODESHIP_REF = Pattern.compile("^\\d{3}$");
    private static final Pattern COUNTY_REF = Pattern.compile("^\\d{4}[A-Z]$");
    private static final String REFERENCE_SEPARATOR = ";";

    public static RoadInfo none() {
        return new RoadInfo(UNKNOWN, null, null);
    }

    public static RoadInfo fromOsm(String highway, String reference, String name) {
        return new RoadInfo(categoryOf(highway, normalized(reference)), reference, name);
    }

    public boolean isMotorwayOrExpressway() {
        return MOTORWAY_OR_EXPRESSWAY_REF.matcher(normalized(reference)).matches();
    }

    private static RoadCategory categoryOf(String highway, String reference) {
        return switch (reference) {
            case String ref when NATIONAL_REF.matcher(ref).matches() -> NATIONAL;
            case String ref when VOIVODESHIP_REF.matcher(ref).matches() -> VOIVODESHIP;
            case String ref when COUNTY_REF.matcher(ref).matches() -> COUNTY;
            default -> categoryOfHighway(highway);
        };
    }

    private static RoadCategory categoryOfHighway(String highway) {
        return switch (Objects.toString(highway, "")) {
            case "track" -> FOREST;
            case "service", "living_street" -> INTERNAL;
            case "residential", "unclassified", "tertiary" -> MUNICIPAL;
            default -> UNKNOWN;
        };
    }

    private static String normalized(String reference) {
        return reference == null ? ""
                : reference.split(REFERENCE_SEPARATOR)[0].strip().replace(" ", "").toUpperCase(ROOT);
    }
}