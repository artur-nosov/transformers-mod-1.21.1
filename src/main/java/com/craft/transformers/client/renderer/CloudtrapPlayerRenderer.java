package com.craft.transformers.client.renderer;

import com.craft.transformers.TransformersMod;
import com.craft.transformers.client.model.CloudtrapModel;
import com.craft.transformers.client.model.FlamethrowerModel;
import com.craft.transformers.client.model.ITransformerSuitModel;
import com.craft.transformers.client.model.OmegaPrimusModel;
import com.craft.transformers.client.model.PurgeModel;
import com.craft.transformers.client.model.SkystrikeModel;
import com.craft.transformers.client.model.SubwooferModel;
import com.craft.transformers.client.model.VurpModel;
import com.craft.transformers.client.model.WardenPrimeModel;
import com.craft.transformers.client.model.legacy.LegacyModelRenderer;
import com.craft.transformers.cloudtrap.TFPlayerData;
import com.craft.transformers.registry.ModAttachments;
import com.craft.transformers.registry.ModDataComponents;
import com.craft.transformers.registry.ModItems;
import com.craft.transformers.transformer.ArmorColorData;
import com.craft.transformers.transformer.TransformerArmorItem;
import com.craft.transformers.transformer.TransformerType;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;

import javax.annotation.Nullable;
import java.util.EnumMap;
import java.util.Map;

public final class CloudtrapPlayerRenderer {
    private static final ResourceLocation FLAMETHROWER_TEXTURE =
            ResourceLocation.fromNamespaceAndPath(TransformersMod.MOD_ID, "textures/models/weapons/flame_thrower.png");
    private static final ResourceLocation OMEGA_PRIMUS_TEX =
            ResourceLocation.fromNamespaceAndPath(TransformersMod.MOD_ID, "textures/models/gestalt/omega_primus.png");
    private static final ResourceLocation OMEGA_PRIMUS_LIGHTS_TEX =
            ResourceLocation.fromNamespaceAndPath(TransformersMod.MOD_ID, "textures/models/gestalt/omega_primus_lights.png");

    private static final FlamethrowerModel FLAMETHROWER_MODEL = new FlamethrowerModel();
    private static final CloudtrapModel CLOUDTRAP_MODEL = new CloudtrapModel();
    private static final OmegaPrimusModel OMEGA_PRIMUS_MODEL = new OmegaPrimusModel();

    public static final Map<TransformerType, ITransformerSuitModel> SUIT_MODELS = new EnumMap<>(TransformerType.class);

    static {
        SUIT_MODELS.put(TransformerType.CLOUDTRAP, CLOUDTRAP_MODEL);
        SUIT_MODELS.put(TransformerType.SKYSTRIKE, new SkystrikeModel());
        SUIT_MODELS.put(TransformerType.PURGE, new PurgeModel());
        SUIT_MODELS.put(TransformerType.SUBWOOFER, new SubwooferModel());
        SUIT_MODELS.put(TransformerType.VURP, new VurpModel());
        SUIT_MODELS.put(TransformerType.WARDEN, new WardenPrimeModel());
    }

    @SubscribeEvent
    public static void onRenderPlayerPre(RenderPlayerEvent.Pre event) {
        Player player = event.getEntity();
        TransformerType type = TransformerArmorItem.getFullSetType(player);
        if (type == null) {
            return;
        }

        event.setCanceled(true);

        float partialTick = event.getPartialTick();
        PoseStack poseStack = event.getPoseStack();
        MultiBufferSource bufferSource = event.getMultiBufferSource();
        int packedLight = event.getPackedLight();

        TFPlayerData data = player.getData(ModAttachments.PLAYER_DATA);
        float progress = data.getTransformProgress(partialTick);

        float bodyYaw = Mth.rotLerp(partialTick, player.yBodyRotO, player.yBodyRot);
        float headYaw = Mth.rotLerp(partialTick, player.yHeadRotO, player.yHeadRot);
        float netHeadYaw = Mth.wrapDegrees(headYaw - bodyYaw);
        float headPitch = Mth.lerp(partialTick, player.xRotO, player.getXRot());
        float ageInTicks = player.tickCount + partialTick;

        float limbSwingAmount = Math.min(1.0F, player.walkAnimation.speed(partialTick));
        float limbSwing = player.walkAnimation.position(partialTick);
        if (progress > 0.5F) {
            bodyYaw = headYaw;
            if (type != TransformerType.PURGE) {
                netHeadYaw = 0.0F;
            }
        }

        float bankOrTurnRad = Mth.clamp(-Mth.wrapDegrees(headYaw - Mth.rotLerp(partialTick, player.yBodyRotO, player.yBodyRot)) * 0.025F, -0.75F, 0.75F);
        ItemStack held = player.getMainHandItem();
        boolean aimingWeapon = progress < 0.25F && (
                (held.is(ModItems.FLAME_THROWER.get()) && player.isUsingItem())
                        || held.is(ModItems.SKYSTRIKES_CROSSBOW.get())
                        || held.is(ModItems.BASS_BLASTER.get())
                        || held.is(ModItems.VURPS_SNIPER.get())
        );

        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - bodyYaw));
        float entityScale = player.getScale();
        poseStack.scale(-entityScale, -entityScale, entityScale);

        int overlay = OverlayTexture.pack(OverlayTexture.u(0.0F), OverlayTexture.v(player.hurtTime > 0 || player.deathTime > 0));

        float gestaltProgress = data.getGestaltProgress(partialTick);
        if (data.getGestaltTicks() > 0 || data.isGestaltMode()) {
            poseStack.translate(0.0F, -1.501F, 0.0F);
            float attackAnim = player.getAttackAnim(partialTick);
            VertexConsumer baseC = bufferSource.getBuffer(RenderType.entityCutoutNoCull(OMEGA_PRIMUS_TEX));
            OMEGA_PRIMUS_MODEL.animateAndRender(
                    poseStack, baseC, packedLight, overlay,
                    gestaltProgress, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, player.isCrouching(), attackAnim
            );
            VertexConsumer lightC = bufferSource.getBuffer(RenderType.entityTranslucentEmissive(OMEGA_PRIMUS_LIGHTS_TEX));
            OMEGA_PRIMUS_MODEL.animateAndRender(
                    poseStack, lightC, LightTexture.FULL_BRIGHT, overlay,
                    gestaltProgress, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, player.isCrouching(), attackAnim
            );
            poseStack.popPose();
            return;
        }

        float liftY = type.isJet() ? progress * 0.55F : progress * 0.05F;
        poseStack.translate(0.0F, -1.501F + liftY, 0.0F);
        ITransformerSuitModel model = SUIT_MODELS.get(type);
        model.setStealthForce(data.isStealthForce());

        ArmorColorData colorData = findSuitColor(player);
        boolean onGroundOrFly = player.onGround() || player.getAbilities().flying;
        if (type.supportsDyeing() && colorData != null) {
            renderSuitPass(model, type.getBaseTexture(), 0xFFFFFFFF, poseStack, bufferSource, packedLight, overlay,
                    progress, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, onGroundOrFly, player.isCrouching(),
                    player.getDeltaMovement().y, aimingWeapon, bankOrTurnRad);
            renderSuitPass(model, type.getPrimaryTexture(), colorData.getPrimaryArgb(), poseStack, bufferSource, packedLight, overlay,
                    progress, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, onGroundOrFly, player.isCrouching(),
                    player.getDeltaMovement().y, aimingWeapon, bankOrTurnRad);
            renderSuitPass(model, type.getSecondaryTexture(), colorData.getSecondaryArgb(), poseStack, bufferSource, packedLight, overlay,
                    progress, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, onGroundOrFly, player.isCrouching(),
                    player.getDeltaMovement().y, aimingWeapon, bankOrTurnRad);
        } else {
            renderSuitPass(model, type.getTexture(), 0xFFFFFFFF, poseStack, bufferSource, packedLight, overlay,
                    progress, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, onGroundOrFly, player.isCrouching(),
                    player.getDeltaMovement().y, aimingWeapon, bankOrTurnRad);
        }

        if (progress < 0.35F && !held.isEmpty()) {
            renderHeldItemOnRobotArm(type, poseStack, bufferSource, packedLight, overlay, held, player, aimingWeapon);
        }

        poseStack.popPose();
    }

    @Nullable
    private static ArmorColorData findSuitColor(Player player) {
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.CHEST, EquipmentSlot.HEAD, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ArmorColorData d = player.getItemBySlot(slot).get(ModDataComponents.ARMOR_COLOR.get());
            if (d != null) return d;
        }
        return null;
    }

    private static void renderSuitPass(
            ITransformerSuitModel model, ResourceLocation texture, int argbColor,
            PoseStack poseStack, MultiBufferSource bufferSource, int packedLight, int overlay,
            float progress, float limbSwing, float limbSwingAmount, float ageInTicks,
            float netHeadYaw, float headPitch, boolean onGround, boolean sneaking,
            double motionY, boolean aimingWeapon, float bankOrTurnRad
    ) {
        VertexConsumer consumer = bufferSource.getBuffer(RenderType.entityCutoutNoCull(texture));
        model.animateAndRenderFullSuit(
                poseStack, consumer, packedLight, overlay, argbColor,
                progress, limbSwing, limbSwingAmount, ageInTicks,
                netHeadYaw, headPitch, onGround, sneaking, motionY, aimingWeapon, bankOrTurnRad
        );
    }

    @SubscribeEvent
    public static void onRenderPlayerPost(RenderPlayerEvent.Post event) {
        Player player = event.getEntity();
        if (TransformerArmorItem.getFullSetType(player) != null || !TransformerArmorItem.hasAnyPiece(player)) {
            return;
        }

        float partialTick = event.getPartialTick();
        PoseStack poseStack = event.getPoseStack();
        MultiBufferSource bufferSource = event.getMultiBufferSource();
        int packedLight = event.getPackedLight();

        float bodyYaw = Mth.rotLerp(partialTick, player.yBodyRotO, player.yBodyRot);
        float headYaw = Mth.rotLerp(partialTick, player.yHeadRotO, player.yHeadRot);
        float netHeadYaw = Mth.wrapDegrees(headYaw - bodyYaw);
        float headPitch = Mth.lerp(partialTick, player.xRotO, player.getXRot());
        float limbSwingAmount = Math.min(1.0F, player.walkAnimation.speed(partialTick));
        float limbSwing = player.walkAnimation.position(partialTick);

        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - bodyYaw));
        poseStack.scale(-1.0F, -1.0F, 1.0F);
        poseStack.translate(0.0F, -1.501F, 0.0F);

        int overlay = OverlayTexture.NO_OVERLAY;

        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ItemStack pieceStack = player.getItemBySlot(slot);
            TransformerType pieceType = TransformerArmorItem.getPieceType(pieceStack);
            if (pieceType != null) {
                ITransformerSuitModel pieceModel = SUIT_MODELS.get(pieceType);
                ArmorColorData pieceColor = pieceStack.get(ModDataComponents.ARMOR_COLOR.get());
                if (pieceType.supportsDyeing() && pieceColor != null) {
                    renderSinglePiecePass(pieceModel, pieceType.getBaseTexture(), 0xFFFFFFFF, slot, poseStack, bufferSource,
                            packedLight, overlay, limbSwing, limbSwingAmount, netHeadYaw, headPitch, player.isCrouching());
                    renderSinglePiecePass(pieceModel, pieceType.getPrimaryTexture(), pieceColor.getPrimaryArgb(), slot, poseStack, bufferSource,
                            packedLight, overlay, limbSwing, limbSwingAmount, netHeadYaw, headPitch, player.isCrouching());
                    renderSinglePiecePass(pieceModel, pieceType.getSecondaryTexture(), pieceColor.getSecondaryArgb(), slot, poseStack, bufferSource,
                            packedLight, overlay, limbSwing, limbSwingAmount, netHeadYaw, headPitch, player.isCrouching());
                } else {
                    renderSinglePiecePass(pieceModel, pieceType.getTexture(), 0xFFFFFFFF, slot, poseStack, bufferSource,
                            packedLight, overlay, limbSwing, limbSwingAmount, netHeadYaw, headPitch, player.isCrouching());
                }
            }
        }
        poseStack.popPose();
    }

    public static void renderSinglePiecePass(
            ITransformerSuitModel model, ResourceLocation texture, int argbColor,
            EquipmentSlot slot, PoseStack poseStack, MultiBufferSource bufferSource,
            int packedLight, int overlay, float limbSwing, float limbSwingAmount,
            float netHeadYaw, float headPitch, boolean sneaking
    ) {
        VertexConsumer consumer = bufferSource.getBuffer(RenderType.entityCutoutNoCull(texture));
        LegacyModelRenderer.colorOverride = argbColor;
        try {
            model.renderSingleSlotPiece(
                    slot, poseStack, consumer, packedLight, overlay,
                    limbSwing, limbSwingAmount, netHeadYaw, headPitch, sneaking
            );
        } finally {
            LegacyModelRenderer.colorOverride = 0xFFFFFFFF;
        }
    }

    private static void renderHeldItemOnRobotArm(
            TransformerType type,
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            int overlay,
            ItemStack held,
            Player player,
            boolean aimingWeapon
    ) {
        poseStack.pushPose();
        if (type == TransformerType.CLOUDTRAP) {
            poseStack.scale(1.1F, 1.1F, 1.1F);
            poseStack.translate(0.0F, -1.1F * 0.0625F, 0.0F);
            CLOUDTRAP_MODEL.waist.postRender(poseStack, 0.0625F);
            CLOUDTRAP_MODEL.torsoConnector.postRender(poseStack, 0.0625F);
            CLOUDTRAP_MODEL.upperBodyBase.postRender(poseStack, 0.0625F);
            CLOUDTRAP_MODEL.shoulderbase.postRender(poseStack, 0.0625F);
            CLOUDTRAP_MODEL.upperArmR.postRender(poseStack, 0.0625F);
            CLOUDTRAP_MODEL.lowerArmR.postRender(poseStack, 0.0625F);
            poseStack.translate(0.02F, 0.36F, -0.05F);
        } else {
            poseStack.translate(-0.36F, aimingWeapon ? 0.25F : 0.56F, aimingWeapon ? -0.35F : -0.18F);
            if (!aimingWeapon) {
                poseStack.mulPose(Axis.XP.rotationDegrees(-20.0F));
            }
        }
        if (held.is(ModItems.FLAME_THROWER.get())) {
            poseStack.mulPose(Axis.YP.rotationDegrees(90.0F));
            poseStack.mulPose(Axis.ZP.rotationDegrees(-10.0F));
            poseStack.scale(0.85F, 0.85F, 0.85F);
            VertexConsumer ftConsumer = bufferSource.getBuffer(RenderType.entityCutoutNoCull(FLAMETHROWER_TEXTURE));
            FLAMETHROWER_MODEL.renderAll(poseStack, ftConsumer, packedLight, overlay);
        } else {
            poseStack.mulPose(Axis.XP.rotationDegrees(-90.0F));
            poseStack.scale(0.75F, 0.75F, 0.75F);
            Minecraft.getInstance().getItemRenderer().renderStatic(
                    player, held, ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, false,
                    poseStack, bufferSource, player.level(), packedLight, overlay, player.getId()
            );
        }
        poseStack.popPose();
    }

    private CloudtrapPlayerRenderer() {}
}
