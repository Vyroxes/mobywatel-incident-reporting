package pl.mobywatel.incidentreporting.registry.infrastructure.http;

import static pl.mobywatel.incidentreporting.registry.domain.Registry.PARCELS;
import static pl.mobywatel.incidentreporting.registry.domain.RegistryUnavailableException.noAnswer;
import static java.util.Locale.ROOT;

import pl.mobywatel.incidentreporting.registry.domain.ParcelInfo;
import pl.mobywatel.incidentreporting.registry.infrastructure.ParcelRegistryPort;
import pl.mobywatel.incidentreporting.shared.domain.GeoPoint;
import java.net.URI;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;

@Component
@RequiredArgsConstructor
class UldkParcelRegistryAdapter implements ParcelRegistryPort {

    private static final String REQUEST = "request";
    private static final String GET_PARCEL_BY_XY = "GetParcelByXY";
    private static final String XY = "xy";
    private static final String XY_FORMAT = "%.6f,%.6f,4326";
    private static final String RESULT = "result";
    private static final String RESULT_FIELDS = "teryt,voivodeship,county,commune,parcel";
    private static final String OK_STATUS = "0";
    private static final String LINE_SEPARATOR = "\\R";
    private static final String FIELD_SEPARATOR = "\\|";
    private static final int FIELD_COUNT = 5;
    private static final String NO_PARCEL = "no parcel at this point";

    private final RegistryHttp http;
    private final RegistryProperties properties;

    @Override
    public ParcelInfo parcelAt(GeoPoint point) {
        return parse(http.getText(PARCELS, uriFor(point)));
    }

    static ParcelInfo parse(String answer) {
        var lines = answer.strip().split(LINE_SEPARATOR);
        requireParcel(lines.length >= 2 && OK_STATUS.equals(lines[0].strip()));
        var fields = lines[1].strip().split(FIELD_SEPARATOR, -1);
        requireParcel(fields.length >= FIELD_COUNT);
        return new ParcelInfo(fields[0], fields[4], fields[1], fields[2], fields[3]);
    }

    private URI uriFor(GeoPoint point) {
        return UriComponentsBuilder.fromUriString(properties.uldkUrl())
                .queryParam(REQUEST, GET_PARCEL_BY_XY)
                .queryParam(XY, String.format(ROOT, XY_FORMAT, point.longitude(), point.latitude()))
                .queryParam(RESULT, RESULT_FIELDS)
                .build().toUri();
    }

    private static void requireParcel(boolean found) {
        if (!found) {
            throw noAnswer(PARCELS, NO_PARCEL);
        }
    }
}