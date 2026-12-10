package pl.mobywatel.incidentreporting.registry.domain;

public enum ProtectedAreaType {
    NATIONAL_PARK,
    LANDSCAPE_PARK,
    NATURE_RESERVE,
    NATURA_2000_HABITATS,
    NATURA_2000_BIRDS,
    PROTECTED_LANDSCAPE,
    ECOLOGICAL_SITE,
    NATURE_LANDSCAPE_COMPLEX,
    ;

    public boolean isNationalPark() {
        return this == NATIONAL_PARK;
    }
}