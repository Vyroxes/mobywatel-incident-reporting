package pl.mobywatel.incidentreporting.delegation.infrastructure.mail;

import static java.util.Locale.ROOT;

import pl.mobywatel.incidentreporting.delegation.domain.Delegation;
import pl.mobywatel.incidentreporting.delegation.domain.DelegationNotice;
import pl.mobywatel.incidentreporting.delegation.domain.DelegationStatus;
import pl.mobywatel.incidentreporting.report.domain.Report;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class DelegationMailValues {

    private static final String MAP_LINK = "https://www.openstreetmap.org/?mlat=%1$.6f&mlon=%2$.6f#map=17/%1$.6f/%2$.6f";
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm", ROOT)
            .withZone(ZoneId.of("Europe/Warsaw"));
    private static final String COORDINATE = "%.6f";
    private static final String UNKNOWN = "UNKNOWN";
    private static final String CONTEXT_REJECTED = "context.rejected";
    private static final String CONTEXT_UNREACHABLE = "context.unreachable";

    private final DelegationMailTemplate template;

    Map<String, String> valuesOf(DelegationNotice notice) {
        var values = new HashMap<>(delegationValues(notice.delegation()));
        values.putAll(reportValues(notice.report()));
        values.putAll(Map.of("context", context(notice.previous()), "link", notice.link()));
        return values;
    }

    private Map<String, String> delegationValues(Delegation delegation) {
        return Map.of("institution", delegation.institutionName(),
                "reason", template.label("reason." + delegation.reason()),
                "expiresAt", TIME.format(delegation.expiresAt()), "recipient", delegation.address());
    }

    private Map<String, String> reportValues(Report report) {
        var location = report.location();
        var coordinates = coordinate(location.latitude()) + ", " + coordinate(location.longitude());
        var place = report.address() == null ? coordinates : report.address() + " (" + coordinates + ")";
        return Map.of("category", template.label("category." + Objects.toString(report.category(), UNKNOWN)),
                "number", report.number(), "submittedAt", TIME.format(report.createdAt()),
                "place", place,
                "map", String.format(ROOT, MAP_LINK, location.latitude(), location.longitude()));
    }

    private String context(Delegation previous) {
        return previous == null ? "" : template.label(contextKey(previous.status()))
                .replace("{previousInstitution}", previous.institutionName())
                .replace("{previousReason}", Objects.toString(previous.rejectionReason(), ""));
    }

    private static String contextKey(DelegationStatus status) {
        return switch (status) {
            case REJECTED -> CONTEXT_REJECTED;
            case TRANSFERRED -> "context.category-correction";
            default -> CONTEXT_UNREACHABLE;
        };
    }

    private static String coordinate(double value) {
        return String.format(ROOT, COORDINATE, value);
    }
}