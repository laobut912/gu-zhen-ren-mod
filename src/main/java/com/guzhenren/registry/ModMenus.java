package com.guzhenren.registry;

import com.guzhenren.GuZhenRenMod;
import com.guzhenren.menu.ApertureMenu;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModMenus {
    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(Registries.MENU, GuZhenRenMod.MOD_ID);

    public static final DeferredHolder<MenuType<?>, MenuType<ApertureMenu>> APERTURE_MENU =
            MENUS.register("aperture_menu", () -> IMenuTypeExtension.create(ApertureMenu::new));

    private ModMenus() {}

    public static void openApertureMenu(ServerPlayer player, int initialTab) {
        com.guzhenren.network.ModNetworking.syncAperture(player);
        player.openMenu(
                new SimpleMenuProvider(
                        (containerId, inv, p) -> new ApertureMenu(containerId, inv, initialTab),
                        Component.translatable("screen.guzhenren.aperture_title")
                ),
                buf -> buf.writeVarInt(initialTab)
        );
    }

    public static void register(IEventBus eventBus) {
        MENUS.register(eventBus);
    }
}
