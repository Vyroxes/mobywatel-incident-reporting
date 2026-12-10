package pl.mobywatel.incidentreporting.registry.infrastructure.http;

import static pl.mobywatel.incidentreporting.registry.domain.Registry.ROADS;
import static pl.mobywatel.incidentreporting.registry.infrastructure.http.RegistryHttp.text;
import static java.nio.charset.StandardCharsets.UTF_8;
import static java.util.Locale.ROOT;

import pl.mobywatel.incidentreporting.registry.domain.NearbyRoad;
import pl.mobywatel.incidentreporting.registry.domain.RoadInfo;
import pl.mobywatel.incidentreporting.registry.infrastructure.RoadRegistryPort;
import pl.mobywatel.incidentreporting.shared.domain.GeoPoint;
import java.net.URI;
import java.net.URLEncoder;
import java.util.List;
import java.util.stream.StreamSupport;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

@Component
@RequiredArgsConstructor
class OverpassRoadRegistryAdapter implements RoadRegistryPort {

    private static final String QUERY = """
            [out:json][timeout:5];
            way(around:30,%.6f,%.6f)[highway~"^(motorway|trunk|primary|secondary|tertiary|unclassified|residential|living_street|service|track)$"];
            out tags geom;""";
    private static final String DATA_PARAM = "data=";

    private final RegistryHttp http;
    private final RegistryProperties properties;

    @Override
    public RoadInfo nearestRoad(GeoPoint point) {
        var query = String.format(ROOT, QUERY, point.latitude(), point.longitude());
        return parse(http.postFormJson(ROADS, URI.create(properties.overpassUrl()),
                DATA_PARAM + URLEncoder.encode(query, UTF_8)), point);
    }

    static RoadInfo parse(JsonNode answer, GeoPoint point) {
        return NearbyRoad.closest(StreamSupport.stream(answer.path("elements").spliterator(), false)
                .map(element -> new NearbyRoad(roadOf(element.path("tags")),
                        point.metersTo(pathOf(element.path("geometry")))))
                .toList());
    }

    private static RoadInfo roadOf(JsonNode tags) {
        return RoadInfo.fromOsm(text(tags.path("highway")), text(tags.path("ref")), text(tags.path("name")));
    }

    private static List<GeoPoint> pathOf(JsonNode geometry) {
        return StreamSupport.stream(geometry.spliterator(), false)
                .map(node -> GeoPoint.of(node.path("lat").asDouble(), node.path("lon").asDouble()))
                .toList();
    }
}