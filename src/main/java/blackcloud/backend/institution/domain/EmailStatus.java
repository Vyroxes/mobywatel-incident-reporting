package blackcloud.backend.institution.domain;

public enum EmailStatus {
    MISSING,
    UNCHECKED,
    DOMAIN_OK,
    INVALID,
    ;

    public boolean isDeliverable() {
        return this == UNCHECKED || this == DOMAIN_OK;
    }
}
