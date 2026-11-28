package com.guzhenren.client.render;

import com.guzhenren.content.entity.CaravanMerchantEntity;
import net.minecraft.client.model.VillagerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/**
 * Renderer cho Thương Nhân Cổ Sư dùng VillagerModel gọn gàng chuẩn Minecraft 1.21.1.
 */
public class CaravanMerchantRenderer extends MobRenderer<CaravanMerchantEntity, VillagerModel<CaravanMerchantEntity>> {
    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(com.guzhenren.GuZhenRenMod.MOD_ID, "textures/entity/caravan_merchant.png");

    public CaravanMerchantRenderer(EntityRendererProvider.Context context) {
        super(context, new VillagerModel<>(context.bakeLayer(ModelLayers.WANDERING_TRADER)), 0.5f);
    }

    @Override
    public ResourceLocation getTextureLocation(CaravanMerchantEntity entity) {
        return TEXTURE;
    }
}
