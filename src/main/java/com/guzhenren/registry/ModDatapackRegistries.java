package com.guzhenren.registry;

import com.guzhenren.GuZhenRenMod;
import com.guzhenren.data.GuDefinition;
import com.guzhenren.data.GuRefinementRecipe;
import com.guzhenren.data.KillerMoveDefinition;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DataPackRegistryEvent;

import java.util.Optional;

/**
 * Đăng ký các Datapack Registries đồng bộ mạng cho Cổ Trùng, Cổ Phương và Sát Chiêu.
 */
public final class ModDatapackRegistries {
    public static final ResourceKey<Registry<GuDefinition>> GU_WORMS_KEY =
            ResourceKey.createRegistryKey(ResourceLocation.fromNamespaceAndPath(GuZhenRenMod.MOD_ID, "gu_worms"));

    public static final ResourceKey<Registry<GuRefinementRecipe>> REFINEMENT_RECIPES_KEY =
            ResourceKey.createRegistryKey(ResourceLocation.fromNamespaceAndPath(GuZhenRenMod.MOD_ID, "refinement_recipes"));

    public static final ResourceKey<Registry<KillerMoveDefinition>> KILLER_MOVES_KEY =
            ResourceKey.createRegistryKey(ResourceLocation.fromNamespaceAndPath(GuZhenRenMod.MOD_ID, "killer_moves"));

    private ModDatapackRegistries() {}

    public static void onNewDatapackRegistries(DataPackRegistryEvent.NewRegistry event) {
        event.dataPackRegistry(GU_WORMS_KEY, GuDefinition.CODEC, GuDefinition.CODEC);
        event.dataPackRegistry(REFINEMENT_RECIPES_KEY, GuRefinementRecipe.CODEC, GuRefinementRecipe.CODEC);
        event.dataPackRegistry(KILLER_MOVES_KEY, KillerMoveDefinition.CODEC, KillerMoveDefinition.CODEC);
    }

    public static Optional<GuDefinition> findGuDefinition(RegistryAccess registryAccess, Item item) {
        ResourceLocation itemId = BuiltInRegistries.ITEM.getKey(item);
        return registryAccess.registry(GU_WORMS_KEY)
                .flatMap(reg -> reg.stream().filter(def -> def.itemId().equals(itemId)).findFirst());
    }
}
