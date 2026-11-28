package com.guzhenren.compat.geckolib;

import com.guzhenren.GuZhenRenMod;
import com.guzhenren.content.entity.*;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/**
 * Đăng ký GeoEntityRenderer 3D cho Thú Lực Hư Ảnh và bộ 3 Hoang Thú (Điện Nhãn Lang, Thiết Giáp Hùng, Huyết Sát Bức).
 */
public final class GeckoClientCompat {
    private GeckoClientCompat() {}

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void registerAllRenderers(
            EntityRenderersEvent.RegisterRenderers event,
            EntityType<BeastPhantomEntity> phantomType,
            EntityType<LightningWolfEntity> wolfType,
            EntityType<ArmoredBearEntity> bearType,
            EntityType<BloodBatEntity> batType
    ) {
        event.registerEntityRenderer((EntityType) phantomType, PhantomGeoRenderer::new);
        event.registerEntityRenderer((EntityType) wolfType,
                (EntityRendererProvider.Context ctx) -> new WildBeastGeoRenderer<>(ctx, "lightning_wolf", 0.55f));
        event.registerEntityRenderer((EntityType) bearType,
                (EntityRendererProvider.Context ctx) -> new WildBeastGeoRenderer<>(ctx, "armored_bear", 0.85f));
        event.registerEntityRenderer((EntityType) batType,
                (EntityRendererProvider.Context ctx) -> new WildBeastGeoRenderer<>(ctx, "blood_bat", 0.45f));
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
            int alpha = Math.round(lifeRatio * 215.0f);
            int fadedColor = (alpha << 24) | 0xFFD54F;
            poseStack.scale(1.35f, 1.35f, 1.35f);
            super.preRender(poseStack, animatable, model, bufferSource, buffer, isReRender, partialTick, 0xF000F0, packedOverlay, fadedColor);
        }
    }

    private static final class WildBeastGeoRenderer<T extends WildBeastEntity & GeoEntity> extends GeoEntityRenderer<T> {
        WildBeastGeoRenderer(EntityRendererProvider.Context renderManager, String modelId, float shadowSize) {
            super(renderManager, new DefaultedEntityGeoModel<>(
                    ResourceLocation.fromNamespaceAndPath(GuZhenRenMod.MOD_ID, modelId), true));
            this.shadowRadius = shadowSize;
        }

        @Override
        public void preRender(PoseStack poseStack, T animatable, BakedGeoModel model, MultiBufferSource bufferSource, VertexConsumer buffer, boolean isReRender, float partialTick, int packedLight, int packedOverlay, int colour) {
            float s = animatable.getVisualScale();
            if (s != 1.0f) {
                poseStack.scale(s, s, s);
            }
            super.preRender(poseStack, animatable, model, bufferSource, buffer, isReRender, partialTick, packedLight, packedOverlay, colour);
        }
    }
}
