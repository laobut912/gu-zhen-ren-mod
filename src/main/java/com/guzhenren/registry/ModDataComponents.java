package com.guzhenren.registry;

import com.guzhenren.GuZhenRenMod;
import com.guzhenren.component.GuInstanceData;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModDataComponents {
    public static final DeferredRegister.DataComponents DATA_COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, GuZhenRenMod.MOD_ID);

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<GuInstanceData>> GU_INSTANCE =
            DATA_COMPONENTS.registerComponentType(
                    "gu_instance",
                    builder -> builder.persistent(GuInstanceData.CODEC).networkSynchronized(GuInstanceData.STREAM_CODEC)
            );

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ResourceLocation>> RECIPE_SCROLL_TARGET =
            DATA_COMPONENTS.registerComponentType(
                    "recipe_target",
                    builder -> builder.persistent(ResourceLocation.CODEC).networkSynchronized(ResourceLocation.STREAM_CODEC)
            );

    private ModDataComponents() {}

    public static void register(IEventBus eventBus) {
        DATA_COMPONENTS.register(eventBus);
    }
}
