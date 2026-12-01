package blackcloud.backend.institution.domain;

public enum InstitutionSource {
    PATTERN,
    JST_IMPORT,
    FILE,
    ;

    public boolean mayOverwrite(InstitutionSource existing) {
        return ordinal() >= existing.ordinal();
    }
}
