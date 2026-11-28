package com.guzhenren.client.render;

import com.guzhenren.content.entity.WildBeastEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.SlimeModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/**
 * Fallback renderer siêu nhẹ cho các loài Hoang Thú khi người chơi chạy mod lẻ không cài GeckoLib 4.
 * (Khi cài GeckoLib 4 hoặc modpack .mrpack, hệ thống tự dùng GeoEntityRenderer 3D đầy đủ xương & hoạt ảnh!)
 */
public class WildBeastFallbackRenderer<T extends WildBeastEntity> extends MobRenderer<T, SlimeModel<T>> {
    private final ResourceLocation texture;

    public WildBeastFallbackRenderer(EntityRendererProvider.Context context, ResourceLocation texture, float shadow) {
        super(context, new SlimeModel<>(context.bakeLayer(ModelLayers.SLIME)), shadow);
        this.texture = texture;
    }

    @Override
    protected void scale(T entity, PoseStack poseStack, float partialTick) {
        float s = entity.getVisualScale();
        poseStack.scale(s, s, s);
    }

    @Override
    public ResourceLocation getTextureLocation(T entity) {
        return texture;
    }
}
