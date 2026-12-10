package pl.mobywatel.incidentreporting.registry.infrastructure.http;

import static pl.mobywatel.incidentreporting.registry.domain.ProtectedAreaType.ECOLOGICAL_SITE;
import static pl.mobywatel.incidentreporting.registry.domain.ProtectedAreaType.LANDSCAPE_PARK;
import static pl.mobywatel.incidentreporting.registry.domain.ProtectedAreaType.NATIONAL_PARK;
import static pl.mobywatel.incidentreporting.registry.domain.ProtectedAreaType.NATURA_2000_BIRDS;
import static pl.mobywatel.incidentreporting.registry.domain.ProtectedAreaType.NATURA_2000_HABITATS;
import static pl.mobywatel.incidentreporting.registry.domain.ProtectedAreaType.NATURE_LANDSCAPE_COMPLEX;
import static pl.mobywatel.incidentreporting.registry.domain.ProtectedAreaType.NATURE_RESERVE;
import static pl.mobywatel.incidentreporting.registry.domain.ProtectedAreaType.PROTECTED_LANDSCAPE;
import static pl.mobywatel.incidentreporting.registry.domain.Registry.PROTECTED_AREAS;
import static pl.mobywatel.incidentreporting.registry.infrastructure.http.RegistryHttp.text;
import static java.util.Locale.ROOT;
import static java.util.Map.entry;
import static java.util.stream.Collectors.joining;

import pl.mobywatel.incidentreporting.registry.domain.ProtectedArea;
import pl.mobywatel.incidentreporting.registry.domain.ProtectedAreaType;
import pl.mobywatel.incidentreporting.registry.domain.ProtectedAreas;
import pl.mobywatel.incidentreporting.registry.infrastructure.ProtectedAreaRegistryPort;
import pl.mobywatel.incidentreporting.shared.domain.GeoPoint;
import java.net.URI;
import java.util.Map;
import java.util.Optional;
import java.util.stream.StreamSupport;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.util.MultiValueMap;
import org.springframework.web.util.UriComponentsBuilder;
import tools.jackson.databind.JsonNode;

@Component
@RequiredArgsConstructor
class GdosProtectedAreaRegistryAdapter implements ProtectedAreaRegistryPort {

    private static final Map<String, ProtectedAreaType> LAYERS = Map.of(
            "ParkiNarodowe", NATIONAL_PARK,
            "ParkiKrajobrazowe", LANDSCAPE_PARK,
            "Rezerwaty", NATURE_RESERVE,
            "SpecjalneObszaryOchrony", NATURA_2000_HABITATS,
            "ObszarySpecjalnejOchrony", NATURA_2000_BIRDS,
            "ObszaryChronionegoKrajobrazu", PROTECTED_LANDSCAPE,
            "UzytkiEkologiczne", ECOLOGICAL_SITE,
            "ZespolyPrzyrodniczoKrajobrazowe", NATURE_LANDSCAPE_COMPLEX);
    private static final String LAYER_NAMES = LAYERS.keySet().stream().map("GDOS:"::concat).collect(joining(","));
    private static final MultiValueMap<String, String> FIXED_PARAMS = MultiValueMap.fromSingleValue(Map.ofEntries(
            entry("SERVICE", "WMS"), entry("VERSION", "1.3.0"), entry("REQUEST", "GetFeatureInfo"),
            entry("LAYERS", LAYER_NAMES), entry("QUERY_LAYERS", LAYER_NAMES), entry("STYLES", ""),
            entry("CRS", "EPSG:4326"), entry("WIDTH", "101"), entry("HEIGHT", "101"), entry("I", "50"),
            entry("J", "50"), entry("INFO_FORMAT", "application/json"), entry("FEATURE_COUNT", "20")));
    private static final String FEATURE_ID_SEPARATOR = ".";
    private static final double HALF_BOX_DEGREES = 0.0005;
    private static final String BOX_FORMAT = "%.6f,%.6f,%.6f,%.6f";

    private final RegistryHttp http;
    private final RegistryProperties properties;

    @Override
    public ProtectedAreas protectedAreasAt(GeoPoint point) {
        return parse(http.getJson(PROTECTED_AREAS, uriFor(point)));
    }

    static ProtectedAreas parse(JsonNode answer) {
        return new ProtectedAreas(StreamSupport.stream(answer.path("features").spliterator(), false)
                .map(GdosProtectedAreaRegistryAdapter::areaOf)
                .flatMap(Optional::stream)
                .distinct()
                .toList());
    }

    private URI uriFor(GeoPoint point) {
        return UriComponentsBuilder.fromUriString(properties.gdosUrl()).queryParams(FIXED_PARAMS)
                .queryParam("BBOX", boxAround(point))
                .build().toUri();
    }

    private static String boxAround(GeoPoint point) {
        return String.format(ROOT, BOX_FORMAT, point.latitude() - HALF_BOX_DEGREES,
                point.longitude() - HALF_BOX_DEGREES, point.latitude() + HALF_BOX_DEGREES,
                point.longitude() + HALF_BOX_DEGREES);
    }

    private static Optional<ProtectedArea> areaOf(JsonNode feature) {
        var attributes = feature.path("properties");
        return Optional.ofNullable(LAYERS.get(layerOf(feature.path("id").asString())))
                .map(type -> new ProtectedArea(type, text(attributes.path("nazwa")), codeOf(attributes)));
    }

    private static String layerOf(String featureId) {
        var separator = featureId.indexOf(FEATURE_ID_SEPARATOR);
        return separator < 0 ? featureId : featureId.substring(0, separator);
    }

    private static String codeOf(JsonNode attributes) {
        return Optional.ofNullable(text(attributes.path("kodinspire"))).orElse(text(attributes.path("kod")));
    }
}