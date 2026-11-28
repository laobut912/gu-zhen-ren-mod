package com.guzhenren.client.render;

import com.guzhenren.content.entity.WildGuEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;

/**
 * Hiển thị Cổ Trùng Hoang Dã bằng chính sprite vật phẩm Cổ Trùng xoay nhẹ lơ lửng phát sáng ngoài thế giới.
 */
public class WildGuRenderer extends EntityRenderer<WildGuEntity> {
    public WildGuRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.18f;
    }

    @Override
    public void render(WildGuEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
        poseStack.pushPose();
        float age = entity.tickCount + partialTick;
        float bob = Mth.sin(age * 0.14f) * 0.12f;
        poseStack.translate(0.0, 0.35 + bob, 0.0);
        poseStack.mulPose(Axis.YP.rotationDegrees(age * 4.0f));
        poseStack.scale(0.85f, 0.85f, 0.85f);

        Minecraft.getInstance().getItemRenderer().renderStatic(
                entity.getGuStack(),
                ItemDisplayContext.GROUND,
                LightTexture.FULL_BRIGHT,
                OverlayTexture.NO_OVERLAY,
                poseStack,
                bufferSource,
                entity.level(),
                entity.getId()
        );
        poseStack.popPose();
        super.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(WildGuEntity entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
