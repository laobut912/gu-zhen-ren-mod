package com.guzhenren.client.render;

import com.guzhenren.GuZhenRenMod;
import com.guzhenren.content.entity.BeastPhantomEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/**
 * Renderer dự phòng phát sáng cho Thú Lực Hư Ảnh khi người chơi chưa cài GeckoLib 4.
 */
public class BeastPhantomFallbackRenderer extends EntityRenderer<BeastPhantomEntity> {
    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(GuZhenRenMod.MOD_ID, "textures/item/all_out_effort_gu.png");

    public BeastPhantomFallbackRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(BeastPhantomEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
        poseStack.pushPose();
        poseStack.translate(0.0, 0.9, 0.0);
        poseStack.mulPose(this.entityRenderDispatcher.cameraOrientation());
        poseStack.scale(1.8f, 1.8f, 1.8f);

        float alphaRatio = Math.clamp(1.0f - (entity.tickCount + partialTick) / Math.max(1.0f, entity.getMaxLife()), 0.1f, 0.95f);
        int alpha = Math.round(alphaRatio * 230.0f);

        VertexConsumer vc = bufferSource.getBuffer(RenderType.entityTranslucentEmissive(TEXTURE));
        PoseStack.Pose pose = poseStack.last();
        addVertex(vc, pose, -0.5f, -0.5f, 0.0f, 1.0f, alpha);
        addVertex(vc, pose, 0.5f, -0.5f, 1.0f, 1.0f, alpha);
        addVertex(vc, pose, 0.5f, 0.5f, 1.0f, 0.0f, alpha);
        addVertex(vc, pose, -0.5f, 0.5f, 0.0f, 0.0f, alpha);
        poseStack.popPose();
    }

    private static void addVertex(VertexConsumer vc, PoseStack.Pose pose, float x, float y, float u, float v, int alpha) {
        vc.addVertex(pose, x, y, 0.0f)
                .setColor(255, 225, 130, alpha)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(0xF000F0)
                .setNormal(pose, 0.0f, 1.0f, 0.0f);
    }

    @Override
    public ResourceLocation getTextureLocation(BeastPhantomEntity entity) {
        return TEXTURE;
    }
}
