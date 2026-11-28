package com.guzhenren.client;

import com.guzhenren.GuZhenRenMod;
import com.guzhenren.client.hud.ApertureHudOverlay;
import com.guzhenren.client.render.BeastPhantomFallbackRenderer;
import com.guzhenren.client.screen.ApertureContainerScreen;
import com.guzhenren.client.screen.RadialSkillMenuScreen;
import com.guzhenren.compat.geckolib.GeckoClientCompat;
import com.guzhenren.network.ApertureActionPayload;
import com.guzhenren.registry.ModAttachments;
import com.guzhenren.registry.ModEntities;
import com.guzhenren.registry.ModMenus;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.Optional;

/**
 * Đăng ký Màn hình Container Không Khiếu, HUD Góc Trái Trên, Bánh Xe Pháp Trận & Renderer thực thể.
 */
public final class GuZhenRenClientEvents {
    private GuZhenRenClientEvents() {}

    @EventBusSubscriber(modid = GuZhenRenMod.MOD_ID, value = Dist.CLIENT)
    public static final class ModBusEvents {
        private ModBusEvents() {}

        @SubscribeEvent
        public static void onRegisterMenuScreens(RegisterMenuScreensEvent event) {
            event.register(ModMenus.APERTURE_MENU.get(), ApertureContainerScreen::new);
        }

        @SubscribeEvent
        public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
            if (ModList.get().isLoaded("geckolib")) {
                GeckoClientCompat.registerAllRenderers(
                        event,
                        ModEntities.BEAST_PHANTOM.get(),
                        ModEntities.LIGHTNING_WOLF.get(),
                        ModEntities.ARMORED_BEAR.get(),
                        ModEntities.BLOOD_BAT.get()
                );
            } else {
                event.registerEntityRenderer(ModEntities.BEAST_PHANTOM.get(), BeastPhantomFallbackRenderer::new);
                event.registerEntityRenderer(ModEntities.LIGHTNING_WOLF.get(),
                        ctx -> new com.guzhenren.client.render.WildBeastFallbackRenderer<>(ctx,
                                ResourceLocation.fromNamespaceAndPath(GuZhenRenMod.MOD_ID, "textures/entity/lightning_wolf.png"), 0.55f));
                event.registerEntityRenderer(ModEntities.ARMORED_BEAR.get(),
                        ctx -> new com.guzhenren.client.render.WildBeastFallbackRenderer<>(ctx,
                                ResourceLocation.fromNamespaceAndPath(GuZhenRenMod.MOD_ID, "textures/entity/armored_bear.png"), 0.85f));
                event.registerEntityRenderer(ModEntities.BLOOD_BAT.get(),
                        ctx -> new com.guzhenren.client.render.WildBeastFallbackRenderer<>(ctx,
                                ResourceLocation.fromNamespaceAndPath(GuZhenRenMod.MOD_ID, "textures/entity/blood_bat.png"), 0.45f));
            }
            event.registerEntityRenderer(ModEntities.WILD_GU.get(), com.guzhenren.client.render.WildGuRenderer::new);
            event.registerEntityRenderer(ModEntities.CARAVAN_MERCHANT.get(), com.guzhenren.client.render.CaravanMerchantRenderer::new);
        }

        @SubscribeEvent
        public static void onRegisterGuiLayers(RegisterGuiLayersEvent event) {
            event.registerAboveAll(
                    ResourceLocation.fromNamespaceAndPath(GuZhenRenMod.MOD_ID, "aperture_hud"),
                    ApertureHudOverlay::render
            );
        }

        @SubscribeEvent
        public static void onRegisterKeyMappings(RegisterKeyMappingsEvent event) {
            event.register(ModKeyBindings.OPEN_APERTURE);
            event.register(ModKeyBindings.CULTIVATE_WALL);
            event.register(ModKeyBindings.CAST_KILLER_MOVE);
            event.register(ModKeyBindings.CYCLE_KILLER_MOVE);
            event.register(ModKeyBindings.CAST_GU_1);
            event.register(ModKeyBindings.CAST_GU_2);
            event.register(ModKeyBindings.CAST_GU_3);
            event.register(ModKeyBindings.CAST_GU_4);
        }
    }

    @EventBusSubscriber(modid = GuZhenRenMod.MOD_ID, value = Dist.CLIENT)
    public static final class GameBusEvents {
        private GameBusEvents() {}

        @SubscribeEvent
        public static void onClientTickPost(ClientTickEvent.Post event) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null || mc.screen != null) return;

            while (ModKeyBindings.OPEN_APERTURE.consumeClick()) {
                PacketDistributor.sendToServer(new ApertureActionPayload(
                        ApertureActionPayload.ACTION_OPEN_APERTURE_MENU, 0, 0, Optional.empty()));
            }
            while (ModKeyBindings.CULTIVATE_WALL.consumeClick()) {
                PacketDistributor.sendToServer(new ApertureActionPayload(
                        ApertureActionPayload.ACTION_CULTIVATE_OR_BREAKTHROUGH, 0, 0, Optional.empty()));
            }
            while (ModKeyBindings.CAST_KILLER_MOVE.consumeClick()) {
                PacketDistributor.sendToServer(new ApertureActionPayload(
                        ApertureActionPayload.ACTION_CAST_KILLER_MOVE, 0, 0, Optional.empty()));
            }
            while (ModKeyBindings.CYCLE_KILLER_MOVE.consumeClick()) {
                if (ModAttachments.getAperture(mc.player).isAwakened()) {
                    mc.setScreen(new RadialSkillMenuScreen());
                }
            }
            while (ModKeyBindings.CAST_GU_1.consumeClick()) {
                sendCastGu(0);
            }
            while (ModKeyBindings.CAST_GU_2.consumeClick()) {
                sendCastGu(1);
            }
            while (ModKeyBindings.CAST_GU_3.consumeClick()) {
                sendCastGu(2);
            }
            while (ModKeyBindings.CAST_GU_4.consumeClick()) {
                sendCastGu(3);
            }
        }

        private static void sendCastGu(int slot) {
            PacketDistributor.sendToServer(new ApertureActionPayload(
                    ApertureActionPayload.ACTION_ACTIVATE_GU, slot, 0, Optional.empty()));
        }
    }
}
