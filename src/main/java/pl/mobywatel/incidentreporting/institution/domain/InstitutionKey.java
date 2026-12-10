package pl.mobywatel.incidentreporting.institution.domain;

import java.util.Objects;

public record InstitutionKey(InstitutionKind kind, String areaKey) {

    public InstitutionKey {
        Objects.requireNonNull(kind);
        Objects.requireNonNull(areaKey);
        areaKey = areaKey.strip();
    }

    public static InstitutionKey of(InstitutionKind kind, String areaKey) {
        return new InstitutionKey(kind, areaKey);
    }
}