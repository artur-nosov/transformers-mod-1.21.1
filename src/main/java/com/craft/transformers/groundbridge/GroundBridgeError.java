package com.craft.transformers.groundbridge;

public enum GroundBridgeError {
    NONE(""),
    NO_PORTAL_LINKED("ground_bridge.error.no_portal_linked"),
    PORTAL_OBSTRUCTED("ground_bridge.error.portal_obstructed"),
    INVALID_COORDS("ground_bridge.error.invalid_coords"),
    OUT_OF_BOUNDS("ground_bridge.error.out_of_bounds"),
    NOT_ENOUGH_SPACE("ground_bridge.error.not_enough_space"),
    NOT_ENOUGH_ENERGY("ground_bridge.error.not_enough_energy"),
    CROSS_DIM_LOCKED("ground_bridge.error.cross_dim_locked");

    private final String translationKey;

    GroundBridgeError(String translationKey) {
        this.translationKey = translationKey;
    }

    public String getTranslationKey() {
        return translationKey;
    }
}
