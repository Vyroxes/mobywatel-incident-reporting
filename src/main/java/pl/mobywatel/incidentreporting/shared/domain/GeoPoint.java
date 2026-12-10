package pl.mobywatel.incidentreporting.shared.domain;

import static pl.mobywatel.incidentreporting.shared.domain.DomainException.invalid;
import static java.util.Locale.ROOT;

import java.util.List;
import java.util.stream.IntStream;

public record GeoPoint(double latitude, double longitude) {

    private static final String INVALID_KEY = "report.location.invalid";
    private static final double MAX_LATITUDE = 90;
    private static final double MAX_LONGITUDE = 180;
    private static final String ROUNDED_KEY_FORMAT = "%.5f,%.5f";
    private static final double METERS_PER_DEGREE = 111_320;

    public GeoPoint {
        if (!isWithin(latitude, MAX_LATITUDE) || !isWithin(longitude, MAX_LONGITUDE)) {
            throw invalid(INVALID_KEY);
        }
    }

    public static GeoPoint of(double latitude, double longitude) {
        return new GeoPoint(latitude, longitude);
    }

    public String roundedKey() {
        return String.format(ROOT, ROUNDED_KEY_FORMAT, latitude, longitude);
    }

    public double metersTo(List<GeoPoint> path) {
        return IntStream.range(1, path.size())
                .mapToDouble(end -> metersToSegment(path.get(end - 1), path.get(end)))
                .min()
                .orElse(Double.MAX_VALUE);
    }

    private double metersToSegment(GeoPoint start, GeoPoint end) {
        var metersPerLongitudeDegree = METERS_PER_DEGREE * Math.cos(Math.toRadians(latitude));
        var startX = (start.longitude - longitude) * metersPerLongitudeDegree;
        var startY = (start.latitude - latitude) * METERS_PER_DEGREE;
        var lengthX = (end.longitude - start.longitude) * metersPerLongitudeDegree;
        var lengthY = (end.latitude - start.latitude) * METERS_PER_DEGREE;
        var squaredLength = lengthX * lengthX + lengthY * lengthY;
        var closestPart = squaredLength == 0 ? 0
                : Math.clamp(-(startX * lengthX + startY * lengthY) / squaredLength, 0.0, 1.0);
        return Math.hypot(startX + closestPart * lengthX, startY + closestPart * lengthY);
    }

    private static boolean isWithin(double value, double limit) {
        return !Double.isNaN(value) && Math.abs(value) <= limit;
    }
}