package pl.mobywatel.incidentreporting.institution.domain;

import static pl.mobywatel.incidentreporting.institution.domain.InstitutionSource.PATTERN;
import static java.text.Normalizer.Form.NFD;
import static java.util.Locale.ROOT;

import java.text.Normalizer;
import java.util.Optional;
import lombok.experimental.UtilityClass;

@UtilityClass
public class ForestDistrictEmailPattern {

    private static final String DISTRICT_PREFIX = "nadleśnictwo";
    private static final String EMAIL_FORMAT = "%s@%s.lasy.gov.pl";
    private static final String NAME_FORMAT = "Nadleśnictwo %s";
    private static final String COMBINING_MARKS = "\\p{M}";
    private static final String NON_ALPHANUMERIC = "[^a-z0-9]";

    public static Optional<InstitutionDraft> draftFor(InstitutionKey key, String districtName, String regionName) {
        if (isBlank(districtName) || isBlank(regionName)) {
            return Optional.empty();
        }
        return Optional.of(draft(key, districtName.strip(), regionName));
    }

    static String slug(String name) {
        var withoutPrefix = withoutDistrictPrefix(name.strip().toLowerCase(ROOT));
        return Normalizer.normalize(withoutPrefix.replace('ł', 'l'), NFD)
                .replaceAll(COMBINING_MARKS, "")
                .replaceAll(NON_ALPHANUMERIC, "");
    }

    private static InstitutionDraft draft(InstitutionKey key, String district, String region) {
        var email = EMAIL_FORMAT.formatted(slug(district), slug(region));
        return new InstitutionDraft(key, NAME_FORMAT.formatted(district), email, null, PATTERN);
    }

    private static String withoutDistrictPrefix(String name) {
        return name.startsWith(DISTRICT_PREFIX) ? name.substring(DISTRICT_PREFIX.length()) : name;
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}