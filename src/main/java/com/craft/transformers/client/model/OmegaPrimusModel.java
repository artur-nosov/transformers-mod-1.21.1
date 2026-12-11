package com.craft.transformers.client.model;

import com.craft.transformers.client.model.legacy.LegacyModelBase;
import com.craft.transformers.client.model.legacy.LegacyModelRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.util.Mth;

/**
 * High-detail articulated 3D Omega Primus Gestalt Combiner model (~130 voxel parts)
 * sculpted from the 3-view reference blueprint with layered plating, pistons, vents,
 * tread rollers, radiator grilles, faceted limbs, 3-stage plasma blade & articulated hands.
 */
public class OmegaPrimusModel extends LegacyModelBase {
    public final LegacyModelRenderer pelvis;
    public final LegacyModelRenderer torso;
    public final LegacyModelRenderer head;
    public final LegacyModelRenderer rightArm;
    public final LegacyModelRenderer rightForearm;
    public final LegacyModelRenderer leftArm;
    public final LegacyModelRenderer leftForearm;
    public final LegacyModelRenderer rightLeg;
    public final LegacyModelRenderer rightShin;
    public final LegacyModelRenderer leftLeg;
    public final LegacyModelRenderer leftShin;

    // 16-tile 256x256 material atlas UV origins (64x64 per tile)
    private static final int U_DARK = 0,     V_DARK = 0;
    private static final int U_TAN = 64,     V_TAN = 0;
    private static final int U_RED = 128,    V_RED = 0;
    private static final int U_TREAD = 192,  V_TREAD = 0;

    private static final int U_GOLD = 0,     V_GOLD = 64;
    private static final int U_BLUE = 64,    V_BLUE = 64;
    private static final int U_GREY = 128,   V_GREY = 64;
    private static final int U_OLIVE = 192,  V_OLIVE = 64;

    private static final int U_PURPLE = 0,   V_PURPLE = 128;
    private static final int U_CYAN = 64,    V_CYAN = 128;
    private static final int U_GREEN = 128,  V_GREEN = 128;
    private static final int U_BLADE = 192,  V_BLADE = 128;

    private static final int U_WHEEL = 0,    V_WHEEL = 192;
    private static final int U_GRILLE = 64,  V_GRILLE = 192;
    private static final int U_NAVY = 128,   V_NAVY = 192;
    private static final int U_RGLOW = 192,  V_RGLOW = 192;

    public OmegaPrimusModel() {
        textureWidth = 256;
        textureHeight = 256;

        // ===== PELVIS & WAIST SKIRT (y=5.5 => legs span 18.5px to exact y=24.0 ground) =====
        pelvis = part(U_TAN, V_TAN, 0.0F, 5.5F, 0.0F);
        pelvis.addBox(-2.0F, -1.5F, -2.2F, 4, 3, 4);

        pelvis.addChild(box(U_TAN, V_TAN, 0.0F, -0.3F, -2.4F, -1.2F, -1.1F, -0.4F, 2, 2, 1)); // raised codpiece ridge
        pelvis.addChild(box(U_DARK, V_DARK, 0.0F, 1.3F, -0.4F, -1.5F, -0.5F, -1.4F, 3, 1, 3)); // lower groin hinge
        pelvis.addChild(box(U_DARK, V_DARK, 0.0F, 0.0F, 0.0F, -4.5F, -1.0F, -1.5F, 9, 2, 3)); // hip axle
        pelvis.addChild(box(U_TAN, V_TAN, 0.0F, -0.4F, 2.3F, -2.2F, -1.2F, -0.4F, 4, 2, 1));  // rear pelvis armor

        LegacyModelRenderer beltR = box(U_RED, V_RED, -3.5F, -0.5F, 0.0F, -1.8F, -1.1F, -2.3F, 3, 2, 4);
        beltR.addChild(box(U_DARK, V_DARK, -0.3F, -0.8F, -2.45F, -1.3F, -0.3F, -0.2F, 3, 1, 1));
        pelvis.addChild(beltR);

        LegacyModelRenderer beltL = box(U_RED, V_RED, 3.5F, -0.5F, 0.0F, -1.2F, -1.1F, -2.3F, 3, 2, 4);
        beltL.addChild(box(U_DARK, V_DARK, 0.3F, -0.8F, -2.45F, -1.7F, -0.3F, -0.2F, 3, 1, 1));
        pelvis.addChild(beltL);

        // Angled front hip-skirt flaps
        LegacyModelRenderer hipFlapR = box(U_TAN, V_TAN, -3.6F, 0.5F, -2.4F, -1.4F, -0.4F, -0.4F, 3, 2, 1);
        setRotateAngle(hipFlapR, -0.18F, 0.0F, 0.08F);
        pelvis.addChild(hipFlapR);

        LegacyModelRenderer hipFlapL = box(U_TAN, V_TAN, 3.6F, 0.5F, -2.4F, -1.6F, -0.4F, -0.4F, 3, 2, 1);
        setRotateAngle(hipFlapL, -0.18F, 0.0F, -0.08F);
        pelvis.addChild(hipFlapL);

        // ===== LAYERED TORSO & TWIN DETAILED TANK TREADS =====
        torso = part(U_DARK, V_DARK, 0.0F, -1.0F, 0.0F);
        torso.addBox(-2.5F, -3.0F, -1.9F, 5, 3, 4); // abdomen chassis
        pelvis.addChild(torso);

        // Abdomen ribs, radiator grille & side pistons
        torso.addChild(box(U_GRILLE, V_GRILLE, 0.0F, -1.7F, -2.05F, -1.6F, -1.0F, -0.2F, 3, 2, 1));
        torso.addChild(box(U_DARK, V_DARK, 0.0F, -2.6F, -2.1F, -2.3F, -0.4F, -0.2F, 5, 1, 1));
        torso.addChild(box(U_GREY, V_GREY, -2.7F, -1.6F, -0.5F, -0.4F, -1.2F, -0.6F, 1, 3, 1));
        torso.addChild(box(U_GREY, V_GREY, 2.7F, -1.6F, -0.5F, -0.6F, -1.2F, -0.6F, 1, 3, 1));

        // Wide chest chassis + mechanical sternum grille
        torso.addChild(box(U_DARK, V_DARK, 0.0F, -5.5F, 0.0F, -6.0F, -2.5F, -2.5F, 12, 5, 5));
        torso.addChild(box(U_GRILLE, V_GRILLE, 0.0F, -4.8F, -2.65F, -1.2F, -1.3F, -0.2F, 2, 3, 1));

        // Multi-layered Tan pectoral armor blocks + top shoulder straps
        LegacyModelRenderer chestPlateR = box(U_TAN, V_TAN, -3.2F, -5.8F, -2.3F, -2.5F, -2.0F, -2.0F, 5, 4, 3);
        setRotateAngle(chestPlateR, 0.12F, 0.14F, -0.04F);
        chestPlateR.addChild(box(U_TAN, V_TAN, -0.1F, 0.0F, -2.1F, -1.8F, -1.4F, -0.4F, 4, 3, 1));
        chestPlateR.addChild(box(U_TAN, V_TAN, 0.2F, -2.3F, 0.4F, -1.4F, -0.7F, -1.2F, 3, 1, 3));
        torso.addChild(chestPlateR);

        LegacyModelRenderer chestPlateL = box(U_TAN, V_TAN, 3.2F, -5.8F, -2.3F, -2.5F, -2.0F, -2.0F, 5, 4, 3);
        setRotateAngle(chestPlateL, 0.12F, -0.14F, 0.04F);
        chestPlateL.addChild(box(U_TAN, V_TAN, 0.1F, 0.0F, -2.1F, -2.2F, -1.4F, -0.4F, 4, 3, 1));
        chestPlateL.addChild(box(U_TAN, V_TAN, -0.2F, -2.3F, 0.4F, -1.6F, -0.7F, -1.2F, 3, 1, 3));
        torso.addChild(chestPlateL);

        // Framed crimson side chest vents with glowing red indicator slit
        LegacyModelRenderer chestVentR = box(U_RED, V_RED, -5.3F, -5.5F, -2.75F, -1.4F, -1.9F, -0.9F, 3, 4, 2);
        chestVentR.addChild(box(U_TAN, V_TAN, 0.0F, -2.1F, -0.3F, -1.5F, -0.4F, -0.8F, 3, 1, 2));
        chestVentR.addChild(box(U_TAN, V_TAN, 0.0F, 2.0F, -0.3F, -1.5F, -0.4F, -0.8F, 3, 1, 2));
        chestVentR.addChild(box(U_RGLOW, V_RGLOW, 0.0F, -0.2F, -1.05F, -0.9F, -0.4F, -0.15F, 2, 1, 1));
        torso.addChild(chestVentR);

        LegacyModelRenderer chestVentL = box(U_RED, V_RED, 5.3F, -5.5F, -2.75F, -1.6F, -1.9F, -0.9F, 3, 4, 2);
        chestVentL.addChild(box(U_TAN, V_TAN, 0.0F, -2.1F, -0.3F, -1.5F, -0.4F, -0.8F, 3, 1, 2));
        chestVentL.addChild(box(U_TAN, V_TAN, 0.0F, 2.0F, -0.3F, -1.5F, -0.4F, -0.8F, 3, 1, 2));
        chestVentL.addChild(box(U_RGLOW, V_RGLOW, 0.0F, -0.2F, -1.05F, -1.1F, -0.4F, -0.15F, 2, 1, 1));
        torso.addChild(chestVentL);

        // Collar, purple shoulder hydraulic sockets & back spine assembly
        torso.addChild(box(U_TAN, V_TAN, 0.0F, -8.2F, 0.0F, -3.5F, -1.0F, -2.1F, 7, 2, 4));
        torso.addChild(box(U_DARK, V_DARK, 0.0F, -8.8F, -0.2F, -2.0F, -0.5F, -1.6F, 4, 1, 3));
        torso.addChild(box(U_PURPLE, V_PURPLE, -6.2F, -7.2F, 0.0F, -1.0F, -1.0F, -1.5F, 2, 2, 3));
        torso.addChild(box(U_PURPLE, V_PURPLE, 6.2F, -7.2F, 0.0F, -1.0F, -1.0F, -1.5F, 2, 2, 3));

        LegacyModelRenderer backPack = box(U_TAN, V_TAN, 0.0F, -5.3F, 2.8F, -4.5F, -2.5F, -0.8F, 9, 5, 3);
        backPack.addChild(box(U_GRILLE, V_GRILLE, 0.0F, -0.2F, 2.25F, -2.0F, -1.8F, -0.3F, 4, 4, 1));
        backPack.addChild(box(U_GREY, V_GREY, -3.4F, -1.6F, 2.25F, -0.6F, -0.6F, -0.3F, 1, 1, 1));
        backPack.addChild(box(U_GREY, V_GREY, 3.4F, -1.6F, 2.25F, -0.4F, -0.6F, -0.3F, 1, 1, 1));
        torso.addChild(backPack);

        torso.addChild(buildBackTread(-4.4F));
        torso.addChild(buildBackTread(4.4F));

        // ===== HEAD (Purge Helmet + Ear Fins + Twin Green Eyes + Stepped Gold Crown) =====
        head = part(U_DARK, V_DARK, 0.0F, -9.0F, 0.0F);
        head.addBox(-2.2F, -4.0F, -2.2F, 4, 4, 4);
        torso.addChild(head);

        head.addChild(box(U_DARK, V_DARK, -2.1F, -2.1F, -1.4F, -0.6F, -1.5F, -1.0F, 1, 3, 3));
        head.addChild(box(U_DARK, V_DARK, 2.1F, -2.1F, -1.4F, -0.4F, -1.5F, -1.0F, 1, 3, 3));
        head.addChild(box(U_GREY, V_GREY, -2.65F, -2.8F, 0.0F, -0.4F, -1.4F, -0.8F, 1, 3, 2)); // left ear-fin
        head.addChild(box(U_GREY, V_GREY, 2.65F, -2.8F, 0.0F, -0.6F, -1.4F, -0.8F, 1, 3, 2));  // right ear-fin
        head.addChild(box(U_DARK, V_DARK, 0.0F, -3.5F, -2.35F, -2.1F, -0.5F, -0.4F, 4, 1, 1)); // brow guard

        // Faceplate & Chin
        head.addChild(box(U_GREY, V_GREY, 0.0F, -1.2F, -2.38F, -1.4F, -1.0F, -0.3F, 3, 2, 1));
        head.addChild(box(U_GREY, V_GREY, 0.0F, -0.3F, -2.42F, -0.8F, -0.4F, -0.3F, 2, 1, 1));
        head.addChild(box(U_DARK, V_DARK, 0.0F, -2.6F, -2.40F, -0.35F, -0.5F, -0.3F, 1, 1, 1)); // nose bridge

        // Twin glowing neon green eyes
        head.addChild(box(U_GREEN, V_GREEN, -0.95F, -2.65F, -2.48F, -0.65F, -0.45F, -0.2F, 1, 1, 1));
        head.addChild(box(U_GREEN, V_GREEN, 0.95F, -2.65F, -2.48F, -0.35F, -0.45F, -0.2F, 1, 1, 1));

        // 3-Prong Gold Crown
        head.addChild(box(U_GOLD, V_GOLD, 0.0F, -4.0F, -2.25F, -2.1F, -0.9F, -0.4F, 4, 1, 1));
        head.addChild(box(U_GOLD, V_GOLD, 0.0F, -5.4F, -1.7F, -0.7F, -2.0F, -0.6F, 1, 3, 2));
        head.addChild(box(U_GOLD, V_GOLD, 0.0F, -7.2F, -1.6F, -0.45F, -0.8F, -0.5F, 1, 1, 1));

        LegacyModelRenderer crownHornR = box(U_GOLD, V_GOLD, -1.6F, -4.9F, -1.8F, -0.55F, -1.8F, -0.5F, 1, 2, 2);
        setRotateAngle(crownHornR, 0.0F, 0.0F, -0.18F);
        head.addChild(crownHornR);

        LegacyModelRenderer crownHornL = box(U_GOLD, V_GOLD, 1.6F, -4.9F, -1.8F, -0.45F, -1.8F, -0.5F, 1, 2, 2);
        setRotateAngle(crownHornL, 0.0F, 0.0F, 0.18F);
        head.addChild(crownHornL);

        // ===== RIGHT ARM (Skystrike: Layered Pylon + Armor Piston + 3-Stage Red Energon Blade) =====
        rightArm = part(U_GREY, V_GREY, -8.0F, -6.8F, 0.0F);
        rightArm.addBox(-2.2F, -1.5F, -2.2F, 4, 3, 4);
        setRotateAngle(rightArm, 0.0F, 0.0F, 0.08F);
        torso.addChild(rightArm);

        rightArm.addChild(box(U_TAN, V_TAN, -0.6F, -2.0F, 0.0F, -1.6F, -0.5F, -2.1F, 3, 1, 4));
        rightArm.addChild(box(U_RED, V_RED, -2.3F, 0.8F, 0.0F, -0.6F, -0.6F, -2.3F, 4, 1, 5));

        // Tall Jet-Fuselage Shoulder Pylon
        LegacyModelRenderer pylonR = box(U_DARK, V_DARK, -1.6F, -1.2F, 0.2F, -1.2F, -9.2F, -1.4F, 2, 10, 3);
        setRotateAngle(pylonR, -0.12F, 0.0F, -0.14F);
        pylonR.addChild(box(U_GREY, V_GREY, 0.0F, -5.0F, -1.6F, -0.9F, -3.5F, -0.3F, 2, 7, 1)); // leading edge fin
        pylonR.addChild(box(U_RED, V_RED, 0.0F, -2.0F, -1.55F, -1.3F, -1.2F, -0.3F, 2, 3, 3));  // crimson intake base
        pylonR.addChild(box(U_RGLOW, V_RGLOW, -1.1F, -2.2F, -1.65F, -0.3F, -0.5F, -0.2F, 1, 1, 1)); // glowing pylon intake
        pylonR.addChild(box(U_GREY, V_GREY, 0.0F, -9.2F, 0.0F, -0.9F, -2.2F, -1.1F, 2, 3, 2)); // nose cone
        pylonR.addChild(box(U_GRILLE, V_GRILLE, 0.0F, 0.9F, 0.4F, -0.8F, -0.4F, -0.9F, 2, 1, 2)); // rear exhaust
        rightArm.addChild(pylonR);

        // Upper Arm & Piston
        rightArm.addChild(box(U_DARK, V_DARK, -0.4F, 1.4F, 0.0F, -1.3F, 0.0F, -1.3F, 3, 5, 3));
        rightArm.addChild(box(U_GREY, V_GREY, -2.0F, 2.2F, 0.0F, -0.4F, 0.0F, -0.7F, 1, 4, 2));

        // Forearm, Elbow Pad & Crimson Fist
        rightForearm = part(U_DARK, V_DARK, -0.4F, 6.2F, 0.0F);
        rightForearm.addBox(-1.5F, 0.0F, -1.6F, 3, 6, 3);
        rightArm.addChild(rightForearm);

        rightForearm.addChild(box(U_RED, V_RED, -0.3F, -0.4F, 1.3F, -1.2F, -0.6F, -0.4F, 2, 2, 1)); // elbow pad
        rightForearm.addChild(box(U_GREY, V_GREY, -1.75F, 1.0F, -0.3F, -0.3F, 0.0F, -1.0F, 1, 4, 2)); // outer forearm rail
        rightForearm.addChild(box(U_RED, V_RED, 0.0F, 4.6F, -0.3F, -1.6F, 0.0F, -1.6F, 3, 2, 3));  // red cuff
        rightForearm.addChild(box(U_RED, V_RED, 0.0F, 6.0F, -0.2F, -1.2F, 0.0F, -1.3F, 2, 2, 3)); // red fist
        rightForearm.addChild(box(U_DARK, V_DARK, -1.4F, 6.4F, -0.8F, -0.3F, 0.0F, -0.6F, 1, 2, 2)); // knuckle guard

        // High-Detail Mounted Forearm Red Energon Blade Assembly (3-stage tapered plasma)
        LegacyModelRenderer swordEmitter = box(U_DARK, V_DARK, -0.3F, 4.6F, -1.8F, -0.9F, -2.2F, -1.2F, 2, 5, 2);
        setRotateAngle(swordEmitter, -0.35F, 0.0F, 0.0F);
        swordEmitter.addChild(box(U_GREY, V_GREY, -1.1F, -1.5F, -0.8F, -0.25F, 0.0F, -0.6F, 1, 4, 1)); // emitter rail R
        swordEmitter.addChild(box(U_GREY, V_GREY, 1.1F, -1.5F, -0.8F, -0.25F, 0.0F, -0.6F, 1, 4, 1));  // emitter rail L
        swordEmitter.addChild(box(U_RGLOW, V_RGLOW, 0.0F, 1.3F, -1.35F, -0.5F, -0.8F, -0.3F, 1, 2, 1)); // glowing emitter core
        swordEmitter.addChild(box(U_RED, V_RED, 0.0F, 2.5F, -0.4F, -1.2F, -0.5F, -1.3F, 2, 1, 3)); // crossguard
        rightForearm.addChild(swordEmitter);

        LegacyModelRenderer bladeBase = box(U_BLADE, V_BLADE, 0.0F, 3.0F, -0.4F, -0.7F, 0.0F, -1.0F, 1, 5, 2);
        swordEmitter.addChild(bladeBase);

        LegacyModelRenderer bladeMid = box(U_BLADE, V_BLADE, 0.0F, 5.0F, -0.1F, -0.55F, 0.0F, -0.75F, 1, 4, 2);
        bladeBase.addChild(bladeMid);

        LegacyModelRenderer bladeTip = box(U_BLADE, V_BLADE, 0.0F, 4.0F, -0.1F, -0.4F, 0.0F, -0.5F, 1, 3, 1);
        bladeMid.addChild(bladeTip);

        // ===== LEFT ARM (Cloudtrap: Sensor Pod + Layered Stealth Wing + 3-Finger Purple Hand) =====
        leftArm = part(U_DARK, V_DARK, 8.0F, -6.8F, 0.0F);
        leftArm.addBox(-1.8F, -2.2F, -2.3F, 4, 4, 5);
        setRotateAngle(leftArm, 0.0F, 0.0F, -0.10F);
        torso.addChild(leftArm);

        LegacyModelRenderer shoulderAngleL = box(U_DARK, V_DARK, 1.5F, -1.0F, 0.0F, -1.0F, -1.8F, -2.1F, 3, 4, 4);
        setRotateAngle(shoulderAngleL, 0.0F, 0.0F, -0.35F);
        shoulderAngleL.addChild(box(U_GREY, V_GREY, 1.8F, -0.8F, 0.0F, -0.3F, -1.2F, -1.6F, 1, 3, 3));
        leftArm.addChild(shoulderAngleL);

        // Recessed Dark Sensor Housing + Bright Neon Green Sensor Light
        leftArm.addChild(box(U_DARK, V_DARK, 0.8F, -0.8F, -2.4F, -1.2F, -0.8F, -0.25F, 2, 2, 1));
        leftArm.addChild(box(U_GREEN, V_GREEN, 0.8F, -0.8F, -2.55F, -0.9F, -0.5F, -0.25F, 2, 1, 1));

        leftArm.addChild(box(U_DARK, V_DARK, 0.4F, 1.4F, 0.0F, -1.3F, 0.0F, -1.3F, 3, 5, 3));
        leftArm.addChild(box(U_GREY, V_GREY, 2.0F, 2.2F, 0.0F, -0.4F, 0.0F, -0.7F, 1, 4, 2));

        leftForearm = part(U_DARK, V_DARK, 0.4F, 6.2F, 0.0F);
        leftForearm.addBox(-1.4F, 0.0F, -1.5F, 3, 6, 3);
        leftArm.addChild(leftForearm);

        leftForearm.addChild(box(U_GREY, V_GREY, 0.3F, -0.4F, 1.3F, -1.0F, -0.6F, -0.4F, 2, 2, 1));

        // Layered Stealth Jet Wing Shield + Gold Accent Stripe + Stabilizer Fin
        LegacyModelRenderer wingBladeL = box(U_GREY, V_GREY, 2.0F, 1.5F, 0.4F, -0.6F, -5.5F, -1.2F, 1, 11, 3);
        setRotateAngle(wingBladeL, 0.06F, 0.0F, -0.16F);
        wingBladeL.addChild(box(U_DARK, V_DARK, 0.45F, -4.5F, 0.2F, -0.3F, 0.0F, -1.2F, 1, 9, 2)); // dark inner backing
        wingBladeL.addChild(box(U_GOLD, V_GOLD, -0.5F, -3.0F, -1.35F, -0.2F, 0.0F, -0.2F, 1, 6, 1)); // gold edge stripe
        LegacyModelRenderer wingTipFin = box(U_DARK, V_DARK, 0.2F, 3.0F, 1.5F, -0.35F, -3.0F, -0.6F, 1, 6, 2);
        setRotateAngle(wingTipFin, 0.14F, 0.0F, 0.0F);
        wingBladeL.addChild(wingTipFin);
        leftForearm.addChild(wingBladeL);

        // Articulated Purple Wrist Cuff + Sculpted 3-Finger Hand & Thumb
        leftForearm.addChild(box(U_PURPLE, V_PURPLE, 0.0F, 4.9F, 0.0F, -1.5F, 0.0F, -1.6F, 3, 1, 3));
        LegacyModelRenderer purplePalm = box(U_PURPLE, V_PURPLE, 0.0F, 5.8F, 0.0F, -1.3F, 0.0F, -1.4F, 3, 2, 3);
        leftForearm.addChild(purplePalm);

        for (int f = 0; f < 3; f++) {
            LegacyModelRenderer finger = box(U_PURPLE, V_PURPLE, 0.7F - f * 0.55F, 1.7F, -0.9F + f * 0.65F, -0.35F, 0.0F, -0.35F, 1, 2, 1);
            setRotateAngle(finger, 0.22F, 0.0F, 0.30F);
            purplePalm.addChild(finger);
        }
        LegacyModelRenderer purpleThumb = box(U_PURPLE, V_PURPLE, -1.2F, 1.2F, -1.1F, -0.45F, 0.0F, -0.45F, 1, 2, 1);
        setRotateAngle(purpleThumb, 0.0F, 0.0F, -0.35F);
        purplePalm.addChild(purpleThumb);

        // ===== RIGHT LEG (Blue Car/Truck Limb: Windshield + Grille + Headlights + Wheel Hubs) =====
        rightLeg = part(U_DARK, V_DARK, -3.5F, 1.0F, 0.0F);
        rightLeg.addBox(-1.6F, 0.0F, -1.6F, 3, 7, 3);
        setRotateAngle(rightLeg, 0.0F, 0.0F, 0.04F);
        pelvis.addChild(rightLeg);

        rightLeg.addChild(box(U_TAN, V_TAN, -0.4F, 0.4F, 0.0F, -1.8F, 0.0F, -2.0F, 3, 6, 4));
        rightLeg.addChild(box(U_GREY, V_GREY, -1.8F, 1.5F, 1.6F, -0.5F, 0.0F, -0.5F, 1, 4, 1)); // rear leg piston

        rightShin = part(U_BLUE, V_BLUE, -0.2F, 7.0F, 0.0F);
        rightShin.addBox(-2.5F, -0.2F, -2.5F, 5, 9, 5);
        setRotateAngle(rightShin, 0.0F, 0.0F, -0.04F);
        rightLeg.addChild(rightShin);

        // Dark Navy Bezel + Cyan Windshield + Center Wiper Pillar + Radiator Grille underneath
        rightShin.addChild(box(U_NAVY, V_NAVY, 0.0F, 0.8F, -2.62F, -2.4F, -1.3F, -0.35F, 5, 3, 1));
        LegacyModelRenderer windshieldKnee = box(U_CYAN, V_CYAN, 0.0F, 0.8F, -2.75F, -2.1F, -1.0F, -0.3F, 4, 2, 1);
        setRotateAngle(windshieldKnee, -0.06F, 0.0F, 0.0F);
        rightShin.addChild(windshieldKnee);
        rightShin.addChild(box(U_NAVY, V_NAVY, 0.0F, 0.8F, -2.85F, -0.25F, -1.05F, -0.2F, 1, 2, 1)); // center pillar
        rightShin.addChild(box(U_GRILLE, V_GRILLE, 0.0F, 3.6F, -2.65F, -1.8F, -1.1F, -0.3F, 4, 2, 1)); // cab grille

        // Gold Side Trim Rails + Side Tire/Wheel Hubs (Side/Back View accuracy)
        rightShin.addChild(box(U_GOLD, V_GOLD, -2.65F, 4.2F, -0.5F, -0.2F, -3.0F, -1.5F, 1, 6, 3));
        rightShin.addChild(box(U_GOLD, V_GOLD, 2.15F, 4.2F, -0.5F, -0.2F, -3.0F, -1.5F, 1, 6, 3));
        rightShin.addChild(box(U_WHEEL, V_WHEEL, -2.75F, 6.2F, 0.4F, -0.35F, -1.4F, -1.4F, 1, 3, 3));
        rightShin.addChild(box(U_BLUE, V_BLUE, 0.0F, 4.5F, 2.55F, -2.0F, -2.8F, -0.5F, 4, 5, 1)); // rear cab panel

        // Glowing Crimson Shin Headlights in Dark Housings
        rightShin.addChild(box(U_NAVY, V_NAVY, -1.35F, 6.5F, -2.65F, -0.95F, -0.7F, -0.25F, 2, 1, 1));
        rightShin.addChild(box(U_RGLOW, V_RGLOW, -1.35F, 6.5F, -2.78F, -0.7F, -0.45F, -0.2F, 1, 1, 1));
        rightShin.addChild(box(U_NAVY, V_NAVY, 1.35F, 6.5F, -2.65F, -0.95F, -0.7F, -0.25F, 2, 1, 1));
        rightShin.addChild(box(U_RGLOW, V_RGLOW, 1.35F, 6.5F, -2.78F, -0.3F, -0.45F, -0.2F, 1, 1, 1));

        // Heavy Blue Boot Toe + Front Bumper + Heel + Exact Y=24.0 Ground Sole
        rightShin.addChild(box(U_BLUE, V_BLUE, 0.0F, 9.0F, -1.8F, -2.4F, -0.8F, -2.0F, 5, 2, 4));
        rightShin.addChild(box(U_DARK, V_DARK, 0.0F, 9.2F, -3.85F, -2.2F, -0.5F, -0.4F, 4, 1, 1)); // front bumper
        rightShin.addChild(box(U_NAVY, V_NAVY, 0.0F, 8.9F, 2.2F, -2.0F, -0.7F, -0.8F, 4, 2, 2)); // rear heel block
        rightShin.addChild(box(U_DARK, V_DARK, 0.0F, 9.9F, -0.7F, -2.4F, -0.4F, -2.8F, 5, 1, 6)); // ground sole (y=24.0)

        // ===== LEFT LEG (Silver-Grey Armored Limb: Faceted Hull + Olive Knee + Calf + 3 Toe Claws) =====
        leftLeg = part(U_DARK, V_DARK, 3.5F, 1.0F, 0.0F);
        leftLeg.addBox(-1.6F, 0.0F, -1.6F, 3, 7, 3);
        setRotateAngle(leftLeg, 0.0F, 0.0F, -0.04F);
        pelvis.addChild(leftLeg);

        leftLeg.addChild(box(U_TAN, V_TAN, 0.4F, 0.4F, 0.0F, -1.2F, 0.0F, -2.0F, 3, 6, 4));
        leftLeg.addChild(box(U_GREY, V_GREY, 1.8F, 1.5F, 1.6F, -0.5F, 0.0F, -0.5F, 1, 4, 1));

        leftShin = part(U_GREY, V_GREY, 0.2F, 7.0F, 0.0F);
        leftShin.addBox(-2.6F, -0.2F, -2.5F, 5, 9, 5);
        setRotateAngle(leftShin, 0.0F, 0.0F, 0.04F);
        leftLeg.addChild(leftShin);

        // Stepped Olive Green Knee Guard + Green Rear Calf Panel
        LegacyModelRenderer oliveKnee = box(U_OLIVE, V_OLIVE, 0.0F, 0.8F, -2.75F, -1.9F, -1.2F, -0.6F, 4, 2, 1);
        oliveKnee.addChild(box(U_OLIVE, V_OLIVE, 0.0F, -0.1F, -0.5F, -1.1F, -0.8F, -0.3F, 2, 2, 1));
        leftShin.addChild(oliveKnee);
        leftShin.addChild(box(U_OLIVE, V_OLIVE, 0.0F, 2.2F, 2.55F, -1.8F, -1.4F, -0.4F, 4, 3, 1));

        // Sloped Silver Armor Plate + Recessed Vertical Dark Intake Slot + Side Thruster Pod
        leftShin.addChild(box(U_GREY, V_GREY, 0.0F, 5.2F, -2.65F, -2.1F, -2.6F, -0.4F, 4, 5, 1));
        leftShin.addChild(box(U_GRILLE, V_GRILLE, 0.0F, 5.2F, -2.85F, -0.6F, -2.1F, -0.25F, 1, 4, 1));
        leftShin.addChild(box(U_DARK, V_DARK, 1.9F, 4.8F, -0.6F, -0.4F, -2.4F, -1.4F, 2, 5, 3));
        leftShin.addChild(box(U_WHEEL, V_WHEEL, 2.75F, 5.2F, 0.2F, -0.3F, -1.4F, -1.4F, 1, 3, 3));
        leftShin.addChild(box(U_DARK, V_DARK, -2.45F, 4.8F, -0.5F, -0.35F, -2.0F, -1.2F, 1, 4, 2));

        // Heavy Charcoal Foot + 3 Distinct Articulated Silver/Charcoal Toe Claws + Heel at Y=24.0
        leftShin.addChild(box(U_DARK, V_DARK, 0.0F, 8.9F, -1.4F, -2.6F, -0.4F, -2.4F, 5, 2, 5));
        leftShin.addChild(box(U_GREY, V_GREY, -1.7F, 9.7F, -3.6F, -0.6F, -0.6F, -0.9F, 1, 1, 2));
        leftShin.addChild(box(U_GREY, V_GREY, 0.0F, 9.7F, -3.75F, -0.6F, -0.6F, -1.0F, 1, 1, 2));
        leftShin.addChild(box(U_GREY, V_GREY, 1.7F, 9.7F, -3.6F, -0.6F, -0.6F, -0.9F, 1, 1, 2));
        leftShin.addChild(box(U_DARK, V_DARK, 0.0F, 9.2F, 2.0F, -2.1F, -0.5F, -0.7F, 4, 2, 2));

        setInitPose();
    }

    private LegacyModelRenderer buildBackTread(float xOffset) {
        LegacyModelRenderer tread = box(U_TREAD, V_TREAD, xOffset, -5.5F, 3.5F, -1.6F, -6.0F, -1.5F, 3, 13, 3);

        // Outer & Inner Roller Wheel Panels
        float outerX = xOffset < 0 ? -1.75F : 1.35F;
        float innerX = xOffset < 0 ? 1.35F : -1.75F;
        tread.addChild(box(U_WHEEL, V_WHEEL, outerX, 0.0F, 0.0F, -0.25F, -5.5F, -1.2F, 1, 11, 2));
        tread.addChild(box(U_WHEEL, V_WHEEL, innerX, 0.0F, 0.0F, -0.25F, -5.0F, -1.1F, 1, 10, 2));

        // Sprocket Caps & Protective Tread Guards
        tread.addChild(box(U_TREAD, V_TREAD, 0.0F, -6.3F, 0.0F, -1.4F, -0.5F, -1.2F, 3, 1, 2));
        tread.addChild(box(U_TREAD, V_TREAD, 0.0F, 7.2F, 0.0F, -1.4F, -0.5F, -1.2F, 3, 1, 2));
        tread.addChild(box(U_DARK, V_DARK, 0.0F, -6.7F, 0.6F, -1.5F, -0.4F, -0.8F, 3, 1, 2));

        // Dual Armored Mounting Struts
        float strutX = xOffset < 0 ? 1.2F : -1.2F;
        tread.addChild(box(U_DARK, V_DARK, strutX, -2.2F, -1.2F, -0.8F, -1.2F, -0.8F, 2, 2, 2));
        tread.addChild(box(U_DARK, V_DARK, strutX, 2.2F, -1.2F, -0.8F, -1.2F, -0.8F, 2, 2, 2));

        return tread;
    }

    private LegacyModelRenderer part(int u, int v, float rx, float ry, float rz) {
        LegacyModelRenderer r = new LegacyModelRenderer(this, u, v);
        r.setRotationPoint(rx, ry, rz);
        return r;
    }

    private LegacyModelRenderer box(int u, int v, float rx, float ry, float rz, float bx, float by, float bz, int w, int h, int d) {
        LegacyModelRenderer r = part(u, v, rx, ry, rz);
        r.addBox(bx, by, bz, w, h, d);
        return r;
    }

    public void animateAndRender(
            PoseStack poseStack,
            VertexConsumer consumer,
            int light,
            int overlay,
            float gestaltProgress,
            float limbSwing,
            float limbSwingAmount,
            float ageInTicks,
            float netHeadYaw,
            float headPitch,
            boolean sneaking,
            float attackAnim
    ) {
        setToInitPose();

        float clampedP = Mth.clamp(gestaltProgress, 0.0F, 1.0F);
        float assemble = 1.0F - (float) Math.pow(1.0F - clampedP, 3.0);
        float spread = 1.0F - assemble;

        if (spread > 0.001F) {
            pelvis.rotationPointY -= spread * 4.5F;
            head.rotationPointY -= spread * 6.0F;
            rightArm.rotationPointX -= spread * 7.5F;
            rightArm.rotationPointY -= spread * 3.0F;
            rightArm.rotateAngleZ += spread * 0.55F;
            leftArm.rotationPointX += spread * 7.5F;
            leftArm.rotationPointY -= spread * 3.0F;
            leftArm.rotateAngleZ -= spread * 0.55F;
            rightLeg.rotationPointX -= spread * 3.0F;
            rightLeg.rotationPointY += spread * 3.0F;
            leftLeg.rotationPointX += spread * 3.0F;
            leftLeg.rotationPointY += spread * 3.0F;
        }

        float stride = Mth.cos(limbSwing * 0.6662F) * 0.52F * limbSwingAmount * assemble;
        rightLeg.rotateAngleX += stride;
        leftLeg.rotateAngleX -= stride;
        rightShin.rotateAngleX += Math.max(0.0F, -stride) * 0.55F;
        leftShin.rotateAngleX += Math.max(0.0F, stride) * 0.55F;

        float walkBob = Math.abs(Mth.sin(limbSwing * 0.6662F)) * 0.75F * limbSwingAmount * assemble;
        pelvis.rotationPointY -= walkBob;
        pelvis.rotateAngleZ += Mth.sin(limbSwing * 0.6662F) * 0.035F * limbSwingAmount * assemble;

        float armSwing = Mth.cos(limbSwing * 0.6662F) * 0.42F * limbSwingAmount * assemble;
        rightArm.rotateAngleX -= armSwing + 0.06F;
        leftArm.rotateAngleX += armSwing - 0.04F;
        rightForearm.rotateAngleX -= 0.22F;
        leftForearm.rotateAngleX -= 0.26F;

        float breath = Mth.sin(ageInTicks * 0.08F) * 0.025F * assemble;
        torso.rotateAngleX += breath;
        rightArm.rotateAngleZ += breath * 0.6F;
        leftArm.rotateAngleZ -= breath * 0.6F;

        if (sneaking) {
            torso.rotateAngleX += 0.20F;
            pelvis.rotationPointY += 1.5F;
            rightLeg.rotateAngleX -= 0.18F;
            leftLeg.rotateAngleX -= 0.18F;
            rightShin.rotateAngleX += 0.28F;
            leftShin.rotateAngleX += 0.28F;
        }

        float clampedYaw = Mth.clamp(netHeadYaw, -55.0F, 55.0F);
        float clampedPitch = Mth.clamp(headPitch, -35.0F, 35.0F);
        faceTarget(head, 1.0F, clampedYaw, clampedPitch);

        if (attackAnim > 0.0F) {
            float swing = Mth.sin(attackAnim * (float) Math.PI);
            rightArm.rotateAngleX -= swing * 1.45F;
            rightArm.rotateAngleY += swing * 0.45F;
            rightForearm.rotateAngleX -= swing * 0.40F;
            torso.rotateAngleY += swing * 0.32F;
        }

        pelvis.render(poseStack, consumer, light, overlay, 0xFFFFFFFF, 0.0625F);
    }
}
