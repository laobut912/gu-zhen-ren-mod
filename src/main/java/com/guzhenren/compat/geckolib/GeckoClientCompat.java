package com.guzhenren.compat.geckolib;

import com.guzhenren.GuZhenRenMod;
import com.guzhenren.content.entity.BeastPhantomEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/**
 * Đăng ký GeoEntityRenderer 3D bán trong suốt phát sáng cho Thú Lực Hư Ảnh khi cài GeckoLib 4.
 */
public final class GeckoClientCompat {
    private GeckoClientCompat() {}

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void registerPhantomRenderer(EntityRenderersEvent.RegisterRenderers event, net.minecraft.world.entity.EntityType<BeastPhantomEntity> type) {
        event.registerEntityRenderer((net.minecraft.world.entity.EntityType) type,
                (EntityRendererProvider.Context ctx) -> new PhantomGeoRenderer(ctx));
    }

    private static final class PhantomGeoRenderer extends GeoEntityRenderer<GeckoPhantomEntity> {
        PhantomGeoRenderer(EntityRendererProvider.Context renderManager) {
            super(renderManager, new DefaultedEntityGeoModel<>(
                    ResourceLocation.fromNamespaceAndPath(GuZhenRenMod.MOD_ID, "beast_phantom")));
        }

        @Override
        public RenderType getRenderType(GeckoPhantomEntity animatable, ResourceLocation texture, MultiBufferSource bufferSource, float partialTick) {
            return RenderType.entityTranslucentEmissive(texture);
        }

        @Override
        public void preRender(PoseStack poseStack, GeckoPhantomEntity animatable, BakedGeoModel model, MultiBufferSource bufferSource, VertexConsumer buffer, boolean isReRender, float partialTick, int packedLight, int packedOverlay, int colour) {
            float lifeRatio = Math.clamp(1.0f - (animatable.tickCount + partialTick) / Math.max(1.0f, animatable.getMaxLife()), 0.15f, 1.0f);
            int alpha = Math.round(lifeRatio * 210.0f);
            int fadedColor = (alpha << 24) | 0xFFD54F;
            poseStack.scale(1.35f, 1.35f, 1.35f);
            super.preRender(poseStack, animatable, model, bufferSource, buffer, isReRender, partialTick, 0xF000F0, packedOverlay, fadedColor);
        }
    }
}
