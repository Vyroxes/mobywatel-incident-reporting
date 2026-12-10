package pl.mobywatel.incidentreporting.institution.domain;

import static pl.mobywatel.incidentreporting.institution.domain.EmailAddress.isValidSyntax;
import static pl.mobywatel.incidentreporting.institution.domain.EmailAddress.normalized;
import static pl.mobywatel.incidentreporting.institution.domain.EmailStatus.INVALID;
import static pl.mobywatel.incidentreporting.institution.domain.EmailStatus.MISSING;
import static pl.mobywatel.incidentreporting.institution.domain.EmailStatus.UNCHECKED;

import java.util.Objects;

public record InstitutionDraft(
        InstitutionKey key,
        String name,
        String email,
        String electronicAddress,
        InstitutionSource source
) {

    private static final int MAX_NAME_LENGTH = 300;

    public InstitutionDraft {
        Objects.requireNonNull(key);
        Objects.requireNonNull(source);
        name = isBlank(name) ? key.kind() + " " + key.areaKey() : truncated(name.strip());
        email = normalized(email).orElse(null);
        electronicAddress = ElectronicDeliveryAddress.normalized(electronicAddress).orElse(null);
    }

    public EmailStatus initialEmailStatus() {
        if (email == null) {
            return MISSING;
        }
        return isValidSyntax(email) ? UNCHECKED : INVALID;
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private static String truncated(String value) {
        return value.length() > MAX_NAME_LENGTH ? value.substring(0, MAX_NAME_LENGTH) : value;
    }
}