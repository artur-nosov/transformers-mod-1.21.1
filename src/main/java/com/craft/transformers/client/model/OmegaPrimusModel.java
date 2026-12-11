package com.craft.transformers.client.model;

import com.craft.transformers.client.model.legacy.LegacyModelBase;
import com.craft.transformers.client.model.legacy.LegacyModelRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.util.Mth;

/**
 * Articulated 3D Omega Primus Gestalt Combiner model faithfully matching the 3-view reference sheet:
 * Heroic ~55% leg ratio, Purge head & sleek chest + twin tall back tank treads,
 * Skystrike right arm (tall pylon + blazing Red Energon Blade),
 * Cloudtrap left arm (bright green shoulder sensor + stealth wing + purple hand),
 * Royal Blue right leg (cyan windshield knee + tall yellow stripes + red shin vents),
 * Silver-Grey left leg (olive green knee guard + heavy charcoal foot).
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

    public OmegaPrimusModel() {
        textureWidth = 256;
        textureHeight = 256;

        // ===== PELVIS / WAIST (y=5.5 => legs span 18.5px (~55% of height) to ground at y=24.0) =====
        pelvis = part(U_TAN, V_TAN, 0.0F, 5.5F, 0.0F);
        pelvis.addBox(-2.0F, -1.5F, -2.2F, 4, 3, 4); // center tan codpiece

        LegacyModelRenderer hipAxle = part(U_DARK, V_DARK, 0.0F, 0.0F, 0.0F);
        hipAxle.addBox(-4.5F, -1.0F, -1.5F, 9, 2, 3);
        pelvis.addChild(hipAxle);

        LegacyModelRenderer beltR = part(U_RED, V_RED, -3.5F, -0.5F, 0.0F);
        beltR.addBox(-1.8F, -1.1F, -2.3F, 3, 2, 4);
        pelvis.addChild(beltR);

        LegacyModelRenderer beltL = part(U_RED, V_RED, 3.5F, -0.5F, 0.0F);
        beltL.addBox(-1.2F, -1.1F, -2.3F, 3, 2, 4);
        pelvis.addChild(beltL);

        // ===== SLEEK TORSO & TWIN VERTICAL BACK TANK TREADS =====
        torso = part(U_DARK, V_DARK, 0.0F, -1.0F, 0.0F);
        torso.addBox(-2.5F, -3.0F, -1.9F, 5, 3, 4); // sleek waist/abdomen
        pelvis.addChild(torso);

        LegacyModelRenderer upperChestCore = part(U_DARK, V_DARK, 0.0F, -5.5F, 0.0F);
        upperChestCore.addBox(-6.0F, -2.5F, -2.5F, 12, 5, 5);
        torso.addChild(upperChestCore);

        // Dual angled Tan pectoral plates (Purge front chest)
        LegacyModelRenderer chestPlateR = part(U_TAN, V_TAN, -3.2F, -5.8F, -2.3F);
        chestPlateR.addBox(-2.5F, -2.0F, -2.0F, 5, 4, 3);
        setRotateAngle(chestPlateR, 0.12F, 0.14F, -0.04F);
        torso.addChild(chestPlateR);

        LegacyModelRenderer chestPlateL = part(U_TAN, V_TAN, 3.2F, -5.8F, -2.3F);
        chestPlateL.addBox(-2.5F, -2.0F, -2.0F, 5, 4, 3);
        setRotateAngle(chestPlateL, 0.12F, -0.14F, 0.04F);
        torso.addChild(chestPlateL);

        // Crimson red chest side grilles / vents
        LegacyModelRenderer chestVentR = part(U_RED, V_RED, -5.2F, -5.5F, -2.7F);
        chestVentR.addBox(-1.5F, -2.0F, -1.0F, 3, 4, 2);
        torso.addChild(chestVentR);

        LegacyModelRenderer chestVentL = part(U_RED, V_RED, 5.2F, -5.5F, -2.7F);
        chestVentL.addBox(-1.5F, -2.0F, -1.0F, 3, 4, 2);
        torso.addChild(chestVentL);

        // Collar, shoulder connectors & back armor housing
        LegacyModelRenderer collarPlate = part(U_TAN, V_TAN, 0.0F, -8.2F, 0.0F);
        collarPlate.addBox(-3.5F, -1.0F, -2.1F, 7, 2, 4);
        torso.addChild(collarPlate);

        LegacyModelRenderer shoulderJointR = part(U_PURPLE, V_PURPLE, -6.2F, -7.2F, 0.0F);
        shoulderJointR.addBox(-1.0F, -1.0F, -1.5F, 2, 2, 3);
        torso.addChild(shoulderJointR);

        LegacyModelRenderer shoulderJointL = part(U_PURPLE, V_PURPLE, 6.2F, -7.2F, 0.0F);
        shoulderJointL.addBox(-1.0F, -1.0F, -1.5F, 2, 2, 3);
        torso.addChild(shoulderJointL);

        LegacyModelRenderer backPack = part(U_TAN, V_TAN, 0.0F, -5.3F, 2.8F);
        backPack.addBox(-4.5F, -2.5F, -0.8F, 9, 5, 3);
        torso.addChild(backPack);

        torso.addChild(buildBackTread(-4.4F));
        torso.addChild(buildBackTread(4.4F));

        // ===== HEAD (Purge Helmet + Silver Face + Glowing Green Visor + 3-Prong Gold Crown) =====
        head = part(U_DARK, V_DARK, 0.0F, -9.0F, 0.0F);
        head.addBox(-2.2F, -4.0F, -2.2F, 4, 4, 4);
        torso.addChild(head);

        LegacyModelRenderer cheekR = part(U_DARK, V_DARK, -2.0F, -2.0F, -1.5F);
        cheekR.addBox(-0.6F, -1.5F, -1.0F, 1, 3, 3);
        head.addChild(cheekR);

        LegacyModelRenderer cheekL = part(U_DARK, V_DARK, 2.0F, -2.0F, -1.5F);
        cheekL.addBox(-0.4F, -1.5F, -1.0F, 1, 3, 3);
        head.addChild(cheekL);

        LegacyModelRenderer facePlate = part(U_GREY, V_GREY, 0.0F, -1.2F, -2.35F);
        facePlate.addBox(-1.4F, -1.1F, -0.3F, 3, 2, 1);
        head.addChild(facePlate);

        LegacyModelRenderer visor = part(U_GREEN, V_GREEN, 0.0F, -2.7F, -2.45F);
        visor.addBox(-1.6F, -0.6F, -0.25F, 3, 1, 1);
        head.addChild(visor);

        LegacyModelRenderer crownBase = part(U_GOLD, V_GOLD, 0.0F, -3.9F, -2.2F);
        crownBase.addBox(-2.0F, -1.0F, -0.4F, 4, 1, 1);
        head.addChild(crownBase);

        LegacyModelRenderer crownCenter = part(U_GOLD, V_GOLD, 0.0F, -5.2F, -1.7F);
        crownCenter.addBox(-0.7F, -2.0F, -0.6F, 1, 3, 2);
        head.addChild(crownCenter);

        LegacyModelRenderer crownHornR = part(U_GOLD, V_GOLD, -1.6F, -4.8F, -1.8F);
        crownHornR.addBox(-0.55F, -1.6F, -0.5F, 1, 2, 2);
        setRotateAngle(crownHornR, 0.0F, 0.0F, -0.18F);
        head.addChild(crownHornR);

        LegacyModelRenderer crownHornL = part(U_GOLD, V_GOLD, 1.6F, -4.8F, -1.8F);
        crownHornL.addBox(-0.45F, -1.6F, -0.5F, 1, 2, 2);
        setRotateAngle(crownHornL, 0.0F, 0.0F, 0.18F);
        head.addChild(crownHornL);

        // ===== RIGHT ARM (Skystrike: Tall Jet Pylon + Mid-Thigh Fist + Blazing Red Energon Blade) =====
        rightArm = part(U_GREY, V_GREY, -8.0F, -6.8F, 0.0F);
        rightArm.addBox(-2.2F, -1.5F, -2.2F, 4, 3, 4);
        setRotateAngle(rightArm, 0.0F, 0.0F, 0.08F);
        torso.addChild(rightArm);

        LegacyModelRenderer shoulderTrimR = part(U_RED, V_RED, -2.3F, 0.8F, 0.0F);
        shoulderTrimR.addBox(-0.6F, -0.6F, -2.3F, 4, 1, 5);
        rightArm.addChild(shoulderTrimR);

        LegacyModelRenderer pylonR = part(U_DARK, V_DARK, -1.6F, -1.2F, 0.2F);
        pylonR.addBox(-1.2F, -9.2F, -1.4F, 2, 10, 3);
        setRotateAngle(pylonR, -0.12F, 0.0F, -0.14F);
        rightArm.addChild(pylonR);

        LegacyModelRenderer pylonBaseRed = part(U_RED, V_RED, 0.0F, -2.0F, -1.55F);
        pylonBaseRed.addBox(-1.3F, -1.2F, -0.3F, 2, 3, 3);
        pylonR.addChild(pylonBaseRed);

        LegacyModelRenderer pylonNose = part(U_GREY, V_GREY, 0.0F, -9.2F, 0.0F);
        pylonNose.addBox(-0.9F, -2.2F, -1.1F, 2, 3, 2);
        pylonR.addChild(pylonNose);

        LegacyModelRenderer upperArmR = part(U_DARK, V_DARK, -0.4F, 1.4F, 0.0F);
        upperArmR.addBox(-1.3F, 0.0F, -1.3F, 3, 5, 3);
        rightArm.addChild(upperArmR);

        rightForearm = part(U_DARK, V_DARK, -0.4F, 6.2F, 0.0F);
        rightForearm.addBox(-1.5F, 0.0F, -1.6F, 3, 6, 3);
        rightArm.addChild(rightForearm);

        LegacyModelRenderer wristRedR = part(U_RED, V_RED, 0.0F, 4.6F, -0.3F);
        wristRedR.addBox(-1.6F, 0.0F, -1.6F, 3, 2, 3);
        rightForearm.addChild(wristRedR);

        LegacyModelRenderer rightFist = part(U_RED, V_RED, 0.0F, 6.0F, -0.2F);
        rightFist.addBox(-1.2F, 0.0F, -1.3F, 2, 2, 3);
        rightForearm.addChild(rightFist);

        LegacyModelRenderer swordEmitter = part(U_DARK, V_DARK, -0.3F, 4.6F, -1.8F);
        swordEmitter.addBox(-0.8F, -2.0F, -1.2F, 2, 5, 2);
        setRotateAngle(swordEmitter, -0.35F, 0.0F, 0.0F);
        rightForearm.addChild(swordEmitter);

        LegacyModelRenderer swordCoreRed = part(U_RED, V_RED, 0.0F, 1.5F, -0.4F);
        swordCoreRed.addBox(-1.0F, -1.2F, -1.2F, 2, 3, 2);
        swordEmitter.addChild(swordCoreRed);

        LegacyModelRenderer bladeMain = part(U_BLADE, V_BLADE, 0.0F, 3.0F, -0.4F);
        bladeMain.addBox(-0.6F, 0.0F, -0.9F, 1, 8, 2);
        swordEmitter.addChild(bladeMain);

        LegacyModelRenderer bladeTip = part(U_BLADE, V_BLADE, 0.0F, 8.0F, 0.0F);
        bladeTip.addBox(-0.45F, 0.0F, -0.6F, 1, 3, 1);
        bladeMain.addChild(bladeTip);

        // ===== LEFT ARM (Cloudtrap: Glowing Green Sensor + Long Stealth Wing + Purple Hand) =====
        leftArm = part(U_DARK, V_DARK, 8.0F, -6.8F, 0.0F);
        leftArm.addBox(-1.8F, -2.2F, -2.3F, 4, 4, 5);
        setRotateAngle(leftArm, 0.0F, 0.0F, -0.10F);
        torso.addChild(leftArm);

        LegacyModelRenderer shoulderAngleL = part(U_DARK, V_DARK, 1.5F, -1.0F, 0.0F);
        shoulderAngleL.addBox(-1.0F, -1.8F, -2.1F, 3, 4, 4);
        setRotateAngle(shoulderAngleL, 0.0F, 0.0F, -0.35F);
        leftArm.addChild(shoulderAngleL);

        LegacyModelRenderer sensorGreenL = part(U_GREEN, V_GREEN, 0.8F, -0.8F, -2.48F);
        sensorGreenL.addBox(-1.0F, -0.6F, -0.25F, 2, 1, 1);
        leftArm.addChild(sensorGreenL);

        LegacyModelRenderer upperArmL = part(U_DARK, V_DARK, 0.4F, 1.4F, 0.0F);
        upperArmL.addBox(-1.3F, 0.0F, -1.3F, 3, 5, 3);
        leftArm.addChild(upperArmL);

        leftForearm = part(U_DARK, V_DARK, 0.4F, 6.2F, 0.0F);
        leftForearm.addBox(-1.4F, 0.0F, -1.5F, 3, 6, 3);
        leftArm.addChild(leftForearm);

        LegacyModelRenderer wingBladeL = part(U_GREY, V_GREY, 2.0F, 1.5F, 0.4F);
        wingBladeL.addBox(-0.6F, -5.5F, -1.2F, 1, 11, 3);
        setRotateAngle(wingBladeL, 0.06F, 0.0F, -0.16F);
        leftForearm.addChild(wingBladeL);

        LegacyModelRenderer wingStripeGold = part(U_GOLD, V_GOLD, -0.5F, -3.0F, -1.35F);
        wingStripeGold.addBox(-0.2F, 0.0F, -0.2F, 1, 6, 1);
        wingBladeL.addChild(wingStripeGold);

        LegacyModelRenderer purplePalm = part(U_PURPLE, V_PURPLE, 0.0F, 5.8F, 0.0F);
        purplePalm.addBox(-1.3F, 0.0F, -1.4F, 3, 2, 3);
        leftForearm.addChild(purplePalm);

        LegacyModelRenderer purpleFingers = part(U_PURPLE, V_PURPLE, 0.3F, 1.7F, -0.5F);
        purpleFingers.addBox(-1.1F, 0.0F, -0.9F, 2, 2, 2);
        setRotateAngle(purpleFingers, 0.25F, 0.0F, 0.25F);
        purplePalm.addChild(purpleFingers);

        LegacyModelRenderer purpleThumb = part(U_PURPLE, V_PURPLE, -1.2F, 1.2F, -1.0F);
        purpleThumb.addBox(-0.5F, 0.0F, -0.5F, 1, 2, 1);
        setRotateAngle(purpleThumb, 0.0F, 0.0F, -0.35F);
        purplePalm.addChild(purpleThumb);

        // ===== RIGHT LEG (7px Thigh + 10.5px Royal Blue Shin & Boot => touches exact Y=24.0) =====
        rightLeg = part(U_DARK, V_DARK, -3.5F, 1.0F, 0.0F);
        rightLeg.addBox(-1.6F, 0.0F, -1.6F, 3, 7, 3);
        setRotateAngle(rightLeg, 0.0F, 0.0F, 0.04F);
        pelvis.addChild(rightLeg);

        LegacyModelRenderer thighPlateR = part(U_TAN, V_TAN, -0.4F, 0.4F, 0.0F);
        thighPlateR.addBox(-1.8F, 0.0F, -2.0F, 3, 6, 4);
        rightLeg.addChild(thighPlateR);

        rightShin = part(U_BLUE, V_BLUE, -0.2F, 7.0F, 0.0F);
        rightShin.addBox(-2.5F, -0.2F, -2.5F, 5, 9, 5);
        setRotateAngle(rightShin, 0.0F, 0.0F, -0.04F);
        rightLeg.addChild(rightShin);

        LegacyModelRenderer windshieldKnee = part(U_CYAN, V_CYAN, 0.0F, 0.8F, -2.65F);
        windshieldKnee.addBox(-2.2F, -1.1F, -0.5F, 4, 2, 1);
        setRotateAngle(windshieldKnee, -0.08F, 0.0F, 0.0F);
        rightShin.addChild(windshieldKnee);

        LegacyModelRenderer blueStripeOuter = part(U_GOLD, V_GOLD, -2.65F, 4.2F, -0.5F);
        blueStripeOuter.addBox(-0.2F, -3.0F, -1.5F, 1, 6, 3);
        rightShin.addChild(blueStripeOuter);

        LegacyModelRenderer blueStripeInner = part(U_GOLD, V_GOLD, 2.15F, 4.2F, -0.5F);
        blueStripeInner.addBox(-0.2F, -3.0F, -1.5F, 1, 6, 3);
        rightShin.addChild(blueStripeInner);

        LegacyModelRenderer shinRedR = part(U_RED, V_RED, -1.2F, 6.6F, -2.7F);
        shinRedR.addBox(-0.9F, -0.6F, -0.3F, 2, 1, 1);
        rightShin.addChild(shinRedR);

        LegacyModelRenderer shinRedL = part(U_RED, V_RED, 1.2F, 6.6F, -2.7F);
        shinRedL.addBox(-0.9F, -0.6F, -0.3F, 2, 1, 1);
        rightShin.addChild(shinRedL);

        LegacyModelRenderer bootToeR = part(U_BLUE, V_BLUE, 0.0F, 9.0F, -1.8F);
        bootToeR.addBox(-2.4F, -0.8F, -2.0F, 5, 2, 4);
        rightShin.addChild(bootToeR);

        LegacyModelRenderer soleR = part(U_DARK, V_DARK, 0.0F, 9.9F, -0.7F);
        soleR.addBox(-2.4F, -0.4F, -2.8F, 5, 1, 6);
        rightShin.addChild(soleR);

        // ===== LEFT LEG (7px Thigh + 10.5px Silver-Grey Shin & Boot => touches exact Y=24.0) =====
        leftLeg = part(U_DARK, V_DARK, 3.5F, 1.0F, 0.0F);
        leftLeg.addBox(-1.6F, 0.0F, -1.6F, 3, 7, 3);
        setRotateAngle(leftLeg, 0.0F, 0.0F, -0.04F);
        pelvis.addChild(leftLeg);

        LegacyModelRenderer thighPlateL = part(U_TAN, V_TAN, 0.4F, 0.4F, 0.0F);
        thighPlateL.addBox(-1.2F, 0.0F, -2.0F, 3, 6, 4);
        leftLeg.addChild(thighPlateL);

        leftShin = part(U_GREY, V_GREY, 0.2F, 7.0F, 0.0F);
        leftShin.addBox(-2.6F, -0.2F, -2.5F, 5, 9, 5);
        setRotateAngle(leftShin, 0.0F, 0.0F, 0.04F);
        leftLeg.addChild(leftShin);

        LegacyModelRenderer oliveKnee = part(U_OLIVE, V_OLIVE, 0.0F, 0.8F, -2.75F);
        oliveKnee.addBox(-1.9F, -1.2F, -0.6F, 4, 2, 1);
        leftShin.addChild(oliveKnee);

        LegacyModelRenderer shinRecessL = part(U_DARK, V_DARK, 1.6F, 4.8F, -0.8F);
        shinRecessL.addBox(-0.4F, -2.2F, -1.4F, 2, 4, 3);
        leftShin.addChild(shinRecessL);

        LegacyModelRenderer footL = part(U_DARK, V_DARK, 0.0F, 8.9F, -1.4F);
        footL.addBox(-2.6F, -0.4F, -2.4F, 5, 2, 5);
        leftShin.addChild(footL);

        LegacyModelRenderer clawR = part(U_GREY, V_GREY, -1.3F, 9.7F, -3.5F);
        clawR.addBox(-0.8F, -0.6F, -0.8F, 2, 1, 2);
        leftShin.addChild(clawR);

        LegacyModelRenderer clawL = part(U_GREY, V_GREY, 1.3F, 9.7F, -3.5F);
        clawL.addBox(-0.8F, -0.6F, -0.8F, 2, 1, 2);
        leftShin.addChild(clawL);

        setInitPose();
    }

    private LegacyModelRenderer buildBackTread(float xOffset) {
        LegacyModelRenderer tread = part(U_TREAD, V_TREAD, xOffset, -5.5F, 3.5F);
        tread.addBox(-1.6F, -6.0F, -1.5F, 3, 13, 3);

        LegacyModelRenderer capTop = part(U_TREAD, V_TREAD, 0.0F, -6.3F, 0.0F);
        capTop.addBox(-1.4F, -0.5F, -1.2F, 3, 1, 2);
        tread.addChild(capTop);

        LegacyModelRenderer capBot = part(U_TREAD, V_TREAD, 0.0F, 7.2F, 0.0F);
        capBot.addBox(-1.4F, -0.5F, -1.2F, 3, 1, 2);
        tread.addChild(capBot);

        LegacyModelRenderer strut = part(U_DARK, V_DARK, xOffset < 0 ? 1.2F : -1.2F, 0.0F, -1.2F);
        strut.addBox(-0.8F, -2.0F, -0.8F, 2, 4, 2);
        tread.addChild(strut);

        return tread;
    }

    private LegacyModelRenderer part(int u, int v, float rx, float ry, float rz) {
        LegacyModelRenderer r = new LegacyModelRenderer(this, u, v);
        r.setRotationPoint(rx, ry, rz);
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
