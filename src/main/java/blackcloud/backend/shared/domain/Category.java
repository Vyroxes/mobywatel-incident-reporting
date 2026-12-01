package blackcloud.backend.shared.domain;

public enum Category {
    WASTE,
    WATER,
    NATURE,
    AIR,
    ENERGY,
    ROAD_DAMAGE,
    FIRE,
    ;

    public boolean isEmergency() {
        return this == FIRE;
    }
}
