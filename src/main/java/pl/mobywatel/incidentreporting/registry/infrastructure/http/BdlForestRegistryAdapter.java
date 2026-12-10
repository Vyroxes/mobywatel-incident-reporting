package pl.mobywatel.incidentreporting.registry.infrastructure.http;

import static pl.mobywatel.incidentreporting.registry.domain.ForestOwnership.NOT_FOREST;
import static pl.mobywatel.incidentreporting.registry.domain.ForestOwnership.OTHER_FOREST;
import static pl.mobywatel.incidentreporting.registry.domain.ForestOwnership.STATE_FOREST;
import static pl.mobywatel.incidentreporting.registry.domain.Registry.FORESTS;
import static pl.mobywatel.incidentreporting.registry.infrastructure.http.RegistryHttp.text;
import static java.util.Locale.ROOT;

import pl.mobywatel.incidentreporting.registry.domain.ForestInfo;
import pl.mobywatel.incidentreporting.registry.domain.ForestOwnership;
import pl.mobywatel.incidentreporting.registry.infrastructure.ForestRegistryPort;
import pl.mobywatel.incidentreporting.shared.domain.GeoPoint;
import java.net.URI;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.util.MultiValueMap;
import org.springframework.web.util.UriComponentsBuilder;
import tools.jackson.databind.JsonNode;

@Component
@RequiredArgsConstructor
class BdlForestRegistryAdapter implements ForestRegistryPort {

    private static final int REGION_LAYER = 0;
    private static final int DISTRICT_LAYER = 1;
    private static final int RANGE_LAYER = 2;
    private static final Set<Integer> STATE_FOREST_LAYERS = Set.of(3, 5);
    private static final Set<Integer> OTHER_FOREST_LAYERS = Set.of(4, 6);
    private static final int STATE_SUBAREA_LAYER = 5;
    private static final int OTHER_SUBAREA_LAYER = 6;
    private static final double EXTENT_DEGREES = 0.002;
    private static final String POINT_FORMAT = "%.6f,%.6f";
    private static final String EXTENT_FORMAT = "%.6f,%.6f,%.6f,%.6f";
    private static final MultiValueMap<String, String> FIXED_PARAMS = MultiValueMap.fromSingleValue(Map.of(
            "geometryType", "esriGeometryPoint", "sr", "4326", "layers", "all:0,1,2,3,4,5,6", "tolerance", "2",
            "imageDisplay", "400,400,96", "returnGeometry", "false", "f", "json"));

    private final RegistryHttp http;
    private final RegistryProperties properties;

    @Override
    public ForestInfo forestAt(GeoPoint point) {
        return parse(http.getJson(FORESTS, uriFor(point)));
    }

    static ForestInfo parse(JsonNode answer) {
        var results = answer.path("results");
        return attributesOf(results, DISTRICT_LAYER)
                .map(district -> forestIn(results, district))
                .orElseGet(ForestInfo::outsideForestDistricts);
    }

    private URI uriFor(GeoPoint point) {
        return UriComponentsBuilder.fromUriString(properties.bdlUrl()).queryParams(FIXED_PARAMS)
                .queryParam("geometry", String.format(ROOT, POINT_FORMAT, point.longitude(), point.latitude()))
                .queryParam("mapExtent", extentAround(point))
                .build().toUri();
    }

    private static String extentAround(GeoPoint point) {
        return String.format(ROOT, EXTENT_FORMAT, point.longitude() - EXTENT_DEGREES,
                point.latitude() - EXTENT_DEGREES, point.longitude() + EXTENT_DEGREES,
                point.latitude() + EXTENT_DEGREES);
    }

    private static ForestInfo forestIn(JsonNode results, JsonNode district) {
        var ownership = ownershipOf(results);
        return new ForestInfo(ownership, text(district.path("adress_forest")),
                text(district.path("inspectorate_name")), attribute(results, REGION_LAYER, "region_name"),
                attribute(results, RANGE_LAYER, "forest_range_name"), forestAddress(results, ownership));
    }

    private static ForestOwnership ownershipOf(JsonNode results) {
        var layers = layersOf(results);
        if (layers.stream().anyMatch(STATE_FOREST_LAYERS::contains)) {
            return STATE_FOREST;
        }
        return layers.stream().anyMatch(OTHER_FOREST_LAYERS::contains) ? OTHER_FOREST : NOT_FOREST;
    }

    private static String forestAddress(JsonNode results, ForestOwnership ownership) {
        return attributesOf(results, subareaLayer(ownership))
                .map(subarea -> text(subarea.path("adress_forest")))
                .map(address -> address.replaceAll("\\s+", "").replaceAll("-+$", ""))
                .orElse(null);
    }

    private static int subareaLayer(ForestOwnership ownership) {
        return switch (ownership) {
            case STATE_FOREST -> STATE_SUBAREA_LAYER;
            default -> OTHER_SUBAREA_LAYER;
        };
    }

    private static String attribute(JsonNode results, int layerId, String name) {
        return attributesOf(results, layerId).map(attributes -> text(attributes.path(name))).orElse(null);
    }

    private static Optional<JsonNode> attributesOf(JsonNode results, int layerId) {
        return resultsOf(results)
                .filter(result -> layerOf(result) == layerId)
                .map(result -> result.path("attributes"))
                .findFirst();
    }

    private static List<Integer> layersOf(JsonNode results) {
        return resultsOf(results).map(BdlForestRegistryAdapter::layerOf).toList();
    }

    private static int layerOf(JsonNode result) {
        return result.path("layerId").asInt();
    }

    private static Stream<JsonNode> resultsOf(JsonNode results) {
        return StreamSupport.stream(results.spliterator(), false);
    }
}