package com.craft.transformers.transformer;

import com.craft.transformers.TransformersMod;
import net.minecraft.resources.ResourceLocation;

public enum TransformerType {
    CLOUDTRAP("cloudtrap", MovementKind.JET, 140.0, 200.0, 50.0, 4, true, false, 0.0F, VehicleWeaponKind.MISSILE, true, false),
    SKYSTRIKE("skystrike", MovementKind.JET, 100.0, 140.0, 40.0, 4, false, true, 0.0F, VehicleWeaponKind.MISSILE, true, false),
    PURGE("purge", MovementKind.GROUND, 20.0, 30.0, 0.0, 2, false, false, 0.0F, VehicleWeaponKind.TANK_SHELL, true, false),
    SUBWOOFER("subwoofer", MovementKind.GROUND, 40.0, 60.0, 0.0, 8, false, false, 0.25F, VehicleWeaponKind.MISSILE, true, true),
    VURP("vurp", MovementKind.GROUND, 60.0, 100.0, 0.0, 16, false, false, 0.5F, VehicleWeaponKind.ENERGON_LASER, true, true),
    WARDEN("warden", MovementKind.JET, 150.0, 220.0, 45.0, 16, false, false, 0.0F, VehicleWeaponKind.ENERGON_LASER, false, false);

    public enum MovementKind {
        JET,
        GROUND
    }

    public enum VehicleWeaponKind {
        MISSILE,
        TANK_SHELL,
        ENERGON_LASER
    }

    private final String id;
    private final MovementKind movementKind;
    private final double cruiseKmph;
    private final double nitroKmph;
    private final double idleKmph;
    private final int maxSalvo;
    private final boolean jetpack;
    private final boolean highJump;
    private final float fallDamageMultiplier;
    private final VehicleWeaponKind weaponKind;
    private final boolean supportsDyeing;
    private final boolean stealthForce;
    private final ResourceLocation texture;
    private final ResourceLocation baseTexture;
    private final ResourceLocation primaryTexture;
    private final ResourceLocation secondaryTexture;

    TransformerType(
            String id,
            MovementKind movementKind,
            double cruiseKmph,
            double nitroKmph,
            double idleKmph,
            int maxSalvo,
            boolean jetpack,
            boolean highJump,
            float fallDamageMultiplier,
            VehicleWeaponKind weaponKind,
            boolean supportsDyeing,
            boolean stealthForce
    ) {
        this.id = id;
        this.movementKind = movementKind;
        this.cruiseKmph = cruiseKmph;
        this.nitroKmph = nitroKmph;
        this.idleKmph = idleKmph;
        this.maxSalvo = maxSalvo;
        this.jetpack = jetpack;
        this.highJump = highJump;
        this.fallDamageMultiplier = fallDamageMultiplier;
        this.weaponKind = weaponKind;
        this.supportsDyeing = supportsDyeing;
        this.stealthForce = stealthForce;
        this.texture = tex(id + "/" + id + ".png");
        this.baseTexture = tex(id + "/" + id + "_base.png");
        this.primaryTexture = tex(id + "/" + id + "_primary.png");
        this.secondaryTexture = tex(id + "/" + id + "_secondary.png");
    }

    private static ResourceLocation tex(String sub) {
        return ResourceLocation.fromNamespaceAndPath(TransformersMod.MOD_ID, "textures/models/" + sub);
    }

    public String getId() { return id; }
    public MovementKind getMovementKind() { return movementKind; }
    public boolean isJet() { return movementKind == MovementKind.JET; }
    public double getCruiseKmph() { return cruiseKmph; }
    public double getNitroKmph() { return nitroKmph; }
    public double getIdleKmph() { return idleKmph; }
    public int getMaxSalvo() { return maxSalvo; }
    public boolean hasJetpack() { return jetpack; }
    public boolean hasHighJump() { return highJump; }
    public float getFallDamageMultiplier() { return fallDamageMultiplier; }
    public VehicleWeaponKind getWeaponKind() { return weaponKind; }
    public boolean supportsDyeing() { return supportsDyeing; }
    public boolean hasStealthForce() { return stealthForce; }
    public ResourceLocation getTexture() { return texture; }
    public ResourceLocation getBaseTexture() { return baseTexture; }
    public ResourceLocation getPrimaryTexture() { return primaryTexture; }
    public ResourceLocation getSecondaryTexture() { return secondaryTexture; }
}
