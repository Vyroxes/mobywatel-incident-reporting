package pl.mobywatel.incidentreporting.report.domain;

import static pl.mobywatel.incidentreporting.report.domain.ReportStatus.RECEIVED;
import static pl.mobywatel.incidentreporting.report.domain.ReportStatus.RESOLVED;
import static java.time.ZoneOffset.UTC;

import pl.mobywatel.incidentreporting.shared.domain.Category;
import pl.mobywatel.incidentreporting.shared.domain.GeoPoint;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.HexFormat;
import java.util.random.RandomGenerator;

public record Report(
        String id,
        String number,
        String clientId,
        String userIdHash,
        String idempotencyKey,
        String photoId,
        String afterPhotoId,
        GeoPoint location,
        String address,
        Category category,
        Category suggestedCategory,
        ReportStatus status,
        Instant createdAt,
        Instant updatedAt
) {

    private static final String NUMBER_FORMAT = "ZGL-%s-%s";
    private static final DateTimeFormatter NUMBER_DATE = DateTimeFormatter.ofPattern("yyyyMMdd").withZone(UTC);
    private static final int NUMBER_SUFFIX_BYTES = 3;

    public static Report submit(
            String id,
            NewReport draft,
            RandomGenerator random,
            Instant now
    ) {
        return new Report(
                id,
                numberOf(now, random),
                draft.clientId(),
                draft.userIdHash(),
                draft.idempotencyKey(),
                draft.photoId(),
                null,
                draft.location(),
                draft.address(),
                null,
                null,
                RECEIVED,
                now,
                now
        );
    }

    public Report withCategory(Category corrected) {
        return new Report(id, number, clientId, userIdHash, idempotencyKey, photoId, afterPhotoId, location,
                address, corrected, suggestedCategory, status, createdAt, updatedAt);
    }

    public boolean belongsTo(String otherClientId, String otherUserIdHash) {
        return clientId.equals(otherClientId) && userIdHash.equals(otherUserIdHash);
    }

    public boolean canMoveTo(ReportStatus target) {
        return status != RESOLVED && status != ReportStatus.CANCELLED && status != target;
    }

    private static String numberOf(Instant now, RandomGenerator random) {
        var suffix = new byte[NUMBER_SUFFIX_BYTES];
        random.nextBytes(suffix);
        return NUMBER_FORMAT.formatted(NUMBER_DATE.format(now), HexFormat.of().withUpperCase().formatHex(suffix));
    }
}