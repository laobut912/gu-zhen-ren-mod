package com.guzhenren.client;

import com.guzhenren.GuZhenRenMod;
import com.guzhenren.client.hud.ApertureHudOverlay;
import com.guzhenren.client.screen.ApertureScreen;
import com.guzhenren.network.ApertureActionPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.Optional;

/**
 * Đăng ký HUD, Phím tắt và sự kiện bàn phím phía Client (chỉ chạy trên Dist.CLIENT).
 */
public final class GuZhenRenClientEvents {
    private GuZhenRenClientEvents() {}

    @EventBusSubscriber(modid = GuZhenRenMod.MOD_ID, value = Dist.CLIENT)
    public static final class ModBusEvents {
        private ModBusEvents() {}

        @SubscribeEvent
        public static void onClientSetup(FMLClientSetupEvent event) {
            event.enqueueWork(() -> ClientScreenHelper.setOpenRefinementCallback(
                    () -> Minecraft.getInstance().setScreen(new ApertureScreen(1))
            ));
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
                mc.setScreen(new ApertureScreen(0));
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
                PacketDistributor.sendToServer(new ApertureActionPayload(
                        ApertureActionPayload.ACTION_CYCLE_KILLER_MOVE, 0, 0, Optional.empty()));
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
