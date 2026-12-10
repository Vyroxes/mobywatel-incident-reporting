package pl.mobywatel.incidentreporting.shared.domain;

import org.assertj.core.api.AbstractAssert;

public class GeoPointAssert extends AbstractAssert<GeoPointAssert, GeoPoint> {

    private static final double PRECISION = 0.0001;
    private static final String LATITUDE_MESSAGE = "Expected latitude %s but was %s";
    private static final String LONGITUDE_MESSAGE = "Expected longitude %s but was %s";

    private GeoPointAssert(GeoPoint actual) {
        super(actual, GeoPointAssert.class);
    }

    public static GeoPointAssert assertThat(GeoPoint actual) {
        return new GeoPointAssert(actual);
    }

    public GeoPointAssert hasLatitude(double expected) {
        isNotNull();
        if (Math.abs(actual.latitude() - expected) > PRECISION) {
            failWithMessage(LATITUDE_MESSAGE, expected, actual.latitude());
        }
        return this;
    }

    public GeoPointAssert hasLongitude(double expected) {
        isNotNull();
        if (Math.abs(actual.longitude() - expected) > PRECISION) {
            failWithMessage(LONGITUDE_MESSAGE, expected, actual.longitude());
        }
        return this;
    }
}