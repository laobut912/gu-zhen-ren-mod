package com.guzhenren.registry;

import com.guzhenren.GuZhenRenMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, GuZhenRenMod.MOD_ID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> GU_ZHEN_REN_TAB =
            CREATIVE_TABS.register("gu_zhen_ren_tab", () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.guzhenren"))
                    .icon(() -> ModItems.MOONLIGHT_GU.get().getDefaultInstance())
                    .displayItems((params, output) -> {
                        ModItems.ITEMS.getEntries().forEach(holder -> output.accept(holder.get()));
                    })
                    .build());

    private ModCreativeTabs() {}

    public static void register(IEventBus eventBus) {
        CREATIVE_TABS.register(eventBus);
    }
}
