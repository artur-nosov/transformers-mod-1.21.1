package com.craft.transformers.cloudtrap;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.common.util.INBTSerializable;

import java.util.ArrayList;
import java.util.List;

public class TFPlayerData implements INBTSerializable<CompoundTag> {
    public static final int MAX_TRANSFORM_TICKS = 20;

    private boolean vehicleMode = false;
    private int transformTicks = 0;
    private int prevTransformTicks = 0;

    private float nitro = 1.0F;
    private float prevNitro = 1.0F;

    private double forwardKmph = 0.0;
    private double prevForwardKmph = 0.0;

    private boolean jetpacking = false;
    private boolean nitroBoosting = false;
    private boolean stealthForce = false;

    private int shootCooldown = 0;
    private int shotsLeft = 4;
    private int groundBridgeCooldown = 0;
    private int abilityCooldown = 0;
    private int abilityMaxCooldown = 200;

    public static final int OVERCHARGE_NONE = 0;
    public static final int OVERCHARGE_CANISTER = 1;
    public static final int OVERCHARGE_COLUMN = 2;
    private int overchargeTicks = 0;
    private int overchargeSource = OVERCHARGE_NONE;

    public static final int MAX_GESTALT_TICKS = 30;
    public static final int GESTALT_NONE = 0;
    public static final int GESTALT_CORE = 1;
    public static final int GESTALT_MOB_MERGE = 2;
    private boolean gestaltMode = false;
    private int gestaltTicks = 0;
    private int prevGestaltTicks = 0;
    private int gestaltSource = GESTALT_NONE;
    private final List<CompoundTag> mergedMobs = new ArrayList<>();
    private int clientMergedMobCount = 0;

    public float getTransformProgress(float partialTick) {
        return Mth.clamp(Mth.lerp(partialTick, prevTransformTicks, transformTicks) / (float) MAX_TRANSFORM_TICKS, 0.0F, 1.0F);
    }

    public boolean isFullyVehicle() {
        return vehicleMode && transformTicks >= MAX_TRANSFORM_TICKS;
    }

    public boolean isFullyRobot() {
        return !vehicleMode && transformTicks <= 0;
    }

    public void stepTimers() {
        stepTimers(4);
    }

    public void stepTimers(int maxSalvo) {
        prevTransformTicks = transformTicks;
        prevNitro = nitro;
        prevForwardKmph = forwardKmph;
        prevGestaltTicks = gestaltTicks;

        if (vehicleMode) {
            if (transformTicks < MAX_TRANSFORM_TICKS) transformTicks++;
        } else {
            if (transformTicks > 0) transformTicks--;
        }

        if (groundBridgeCooldown > 0) {
            groundBridgeCooldown--;
        }

        if (abilityCooldown > 0) {
            abilityCooldown--;
        }

        if (overchargeTicks > 0) {
            overchargeTicks--;
            if (overchargeTicks == 0) {
                overchargeSource = OVERCHARGE_NONE;
            }
        }

        if (gestaltMode) {
            if (gestaltTicks < MAX_GESTALT_TICKS) gestaltTicks++;
        } else {
            if (gestaltTicks > 0) {
                gestaltTicks--;
                if (gestaltTicks == 0) {
                    gestaltSource = GESTALT_NONE;
                }
            }
        }

        if (shootCooldown > 0) {
            shootCooldown--;
            if (shootCooldown == 0 && shotsLeft < maxSalvo) {
                shotsLeft = maxSalvo;
            }
        }
    }

    public boolean isVehicleMode() { return vehicleMode; }
    public void setVehicleMode(boolean vehicleMode) { this.vehicleMode = vehicleMode; }

    public int getTransformTicks() { return transformTicks; }
    public void setTransformTicks(int ticks) {
        this.transformTicks = Mth.clamp(ticks, 0, MAX_TRANSFORM_TICKS);
        this.prevTransformTicks = this.transformTicks;
    }

    public float getNitro() { return nitro; }
    public float getInterpolatedNitro(float partialTick) { return Mth.lerp(partialTick, prevNitro, nitro); }
    public void setNitro(float nitro) { this.nitro = Mth.clamp(nitro, 0.0F, 1.0F); }

    public double getForwardKmph() { return forwardKmph; }
    public double getInterpolatedKmph(float partialTick) { return Mth.lerp(partialTick, prevForwardKmph, forwardKmph); }
    public void setForwardKmph(double kmph) { this.forwardKmph = Math.max(0.0, kmph); }

    public boolean isJetpacking() { return jetpacking; }
    public void setJetpacking(boolean jetpacking) { this.jetpacking = jetpacking; }

    public boolean isNitroBoosting() { return nitroBoosting; }
    public void setNitroBoosting(boolean nitroBoosting) { this.nitroBoosting = nitroBoosting; }

    public boolean isStealthForce() { return stealthForce; }
    public void setStealthForce(boolean stealthForce) { this.stealthForce = stealthForce; }

    public int getShootCooldown() { return shootCooldown; }
    public void setShootCooldown(int shootCooldown) { this.shootCooldown = Math.max(0, shootCooldown); }

    public int getShotsLeft() { return shotsLeft; }
    public void setShotsLeft(int shotsLeft) { this.shotsLeft = Mth.clamp(shotsLeft, 0, 16); }

    public int getGroundBridgeCooldown() { return groundBridgeCooldown; }
    public void setGroundBridgeCooldown(int cd) { this.groundBridgeCooldown = Math.max(0, cd); }

    public int getAbilityCooldown() { return abilityCooldown; }
    public void setAbilityCooldown(int cd) { this.abilityCooldown = Math.max(0, cd); }

    public int getAbilityMaxCooldown() { return abilityMaxCooldown; }
    public void setAbilityMaxCooldown(int maxCd) { this.abilityMaxCooldown = Math.max(1, maxCd); }

    public boolean isOvercharged() { return overchargeTicks > 0; }
    public int getOverchargeTicks() { return overchargeTicks; }
    public int getOverchargeSource() { return overchargeSource; }
    public void setOvercharge(int ticks, int source) {
        this.overchargeTicks = Math.max(0, ticks);
        this.overchargeSource = this.overchargeTicks > 0 ? source : OVERCHARGE_NONE;
    }

    public boolean isGestaltMode() { return gestaltMode; }
    public void setGestaltMode(boolean gestaltMode) { this.gestaltMode = gestaltMode; }

    public int getGestaltTicks() { return gestaltTicks; }
    public void setGestaltTicks(int ticks) {
        this.gestaltTicks = Mth.clamp(ticks, 0, MAX_GESTALT_TICKS);
        this.prevGestaltTicks = this.gestaltTicks;
    }

    public float getGestaltProgress(float partialTick) {
        return Mth.clamp(Mth.lerp(partialTick, prevGestaltTicks, gestaltTicks) / (float) MAX_GESTALT_TICKS, 0.0F, 1.0F);
    }

    public boolean isFullyGestalt() { return gestaltMode && gestaltTicks >= MAX_GESTALT_TICKS; }
    public int getGestaltSource() { return gestaltSource; }
    public void setGestaltSource(int source) { this.gestaltSource = source; }

    public void addMergedMob(CompoundTag mobTag) {
        mergedMobs.add(mobTag.copy());
        clientMergedMobCount = mergedMobs.size();
    }

    public List<CompoundTag> drainMergedMobs() {
        List<CompoundTag> out = new ArrayList<>(mergedMobs);
        mergedMobs.clear();
        clientMergedMobCount = 0;
        return out;
    }

    public int getMergedMobCount() {
        return !mergedMobs.isEmpty() ? mergedMobs.size() : clientMergedMobCount;
    }

    public void setClientMergedMobCount(int count) {
        this.clientMergedMobCount = Math.max(0, count);
    }

    @Override
    public CompoundTag serializeNBT(HolderLookup.Provider provider) {
        CompoundTag tag = new CompoundTag();
        tag.putBoolean("VehicleMode", vehicleMode);
        tag.putInt("TransformTicks", transformTicks);
        tag.putFloat("Nitro", nitro);
        tag.putDouble("ForwardKmph", forwardKmph);
        tag.putInt("ShotsLeft", shotsLeft);
        tag.putBoolean("StealthForce", stealthForce);
        tag.putInt("AbilityCooldown", abilityCooldown);
        tag.putInt("AbilityMaxCooldown", abilityMaxCooldown);
        tag.putInt("OverchargeTicks", overchargeTicks);
        tag.putInt("OverchargeSource", overchargeSource);
        tag.putBoolean("GestaltMode", gestaltMode);
        tag.putInt("GestaltTicks", gestaltTicks);
        tag.putInt("GestaltSource", gestaltSource);
        ListTag mobList = new ListTag();
        for (CompoundTag m : mergedMobs) {
            mobList.add(m.copy());
        }
        tag.put("MergedMobs", mobList);
        return tag;
    }

    @Override
    public void deserializeNBT(HolderLookup.Provider provider, CompoundTag tag) {
        this.vehicleMode = tag.getBoolean("VehicleMode");
        this.transformTicks = tag.getInt("TransformTicks");
        this.prevTransformTicks = this.transformTicks;
        this.nitro = tag.contains("Nitro") ? tag.getFloat("Nitro") : 1.0F;
        this.prevNitro = this.nitro;
        this.forwardKmph = tag.getDouble("ForwardKmph");
        this.prevForwardKmph = this.forwardKmph;
        this.shotsLeft = tag.contains("ShotsLeft") ? tag.getInt("ShotsLeft") : 4;
        this.stealthForce = tag.getBoolean("StealthForce");
        this.abilityCooldown = tag.getInt("AbilityCooldown");
        this.abilityMaxCooldown = tag.contains("AbilityMaxCooldown") ? Math.max(1, tag.getInt("AbilityMaxCooldown")) : 200;
        this.overchargeTicks = Math.max(0, tag.getInt("OverchargeTicks"));
        this.overchargeSource = this.overchargeTicks > 0 ? tag.getInt("OverchargeSource") : OVERCHARGE_NONE;
        this.gestaltMode = tag.getBoolean("GestaltMode");
        this.gestaltTicks = Mth.clamp(tag.getInt("GestaltTicks"), 0, MAX_GESTALT_TICKS);
        this.prevGestaltTicks = this.gestaltTicks;
        this.gestaltSource = this.gestaltTicks > 0 ? tag.getInt("GestaltSource") : GESTALT_NONE;
        this.mergedMobs.clear();
        ListTag mobList = tag.getList("MergedMobs", Tag.TAG_COMPOUND);
        for (int i = 0; i < mobList.size(); i++) {
            this.mergedMobs.add(mobList.getCompound(i).copy());
        }
        this.clientMergedMobCount = this.mergedMobs.size();
    }
}
