package com.craft.transformers.client.model;

import com.craft.transformers.client.model.legacy.LegacyModelBase;
import com.craft.transformers.client.model.legacy.LegacyModelRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

public class PowerCanisterModel extends LegacyModelBase {
    public LegacyModelRenderer canister1;
    public LegacyModelRenderer canister2;
    public LegacyModelRenderer canister3;

    public PowerCanisterModel() {
        textureWidth = 32;
        textureHeight = 16;
        canister3 = new LegacyModelRenderer(this, 12, 5);
        canister3.setRotationPoint(0.0F, -1.5F, 0.0F);
        canister3.addBox(-2.0F, 0.0F, -2.0F, 4, 1, 4, 0.0F);
        canister2 = new LegacyModelRenderer(this, 12, 0);
        canister2.setRotationPoint(0.0F, -8.5F, 0.0F);
        canister2.addBox(-2.0F, -1.0F, -2.0F, 4, 1, 4, 0.0F);
        canister1 = new LegacyModelRenderer(this, 0, 0);
        canister1.setRotationPoint(0.0F, 0.0F, 0.0F);
        canister1.addBox(-1.5F, -10.0F, -1.5F, 3, 10, 3, 0.0F);
        canister1.addChild(canister3);
        canister1.addChild(canister2);

        setInitPose();
    }

    public void renderAll(PoseStack poseStack, VertexConsumer consumer, int light, int overlay) {
        setToInitPose();
        canister1.render(poseStack, consumer, light, overlay, 0xFFFFFFFF, 0.0625F);
    }
}
