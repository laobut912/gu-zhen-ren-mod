package com.guzhenren.content.refinement;

import com.guzhenren.api.GuPath;
import com.guzhenren.attachment.ApertureData;
import com.guzhenren.component.GuInstanceData;
import com.guzhenren.content.gu.GuActionEngine;
import com.guzhenren.content.item.GuWormItem;
import com.guzhenren.data.GuDefinition;
import com.guzhenren.data.GuRefinementRecipe;
import com.guzhenren.registry.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Bộ máy xử lý Nuôi Cổ, Luyện Hóa Dã Sinh Cổ và Hợp Luyện Cổ Phương (Thuận/Nghịch Luyện & Phản Phệ).
 */
public final class RefinementEngine {
    private RefinementEngine() {}

    /**
     * Cho Cổ Trùng ở ô slot trong Không Khiếu ăn thức ăn đặc thù từ Túi Nuôi Cổ hoặc hành trang.
     */
    public static boolean feedGuInSlot(ServerPlayer player, int slot, boolean silentAutoFeed) {
        ApertureData aperture = ModAttachments.getAperture(player);
        if (slot < 0 || slot >= ApertureData.GU_SLOTS) return false;
        ItemStack guStack = aperture.getStoredGu().get(slot);
        if (!(guStack.getItem() instanceof GuWormItem guItem)) return false;

        GuInstanceData inst = guStack.getOrDefault(ModDataComponents.GU_INSTANCE, GuInstanceData.DEFAULT_TAMED);
        if (inst.hunger() >= 99.0f) {
            if (!silentAutoFeed) {
                player.displayClientMessage(Component.translatable("message.guzhenren.gu_already_full"), true);
            }
            return false;
        }

        Optional<GuDefinition> defOpt = ModDatapackRegistries.findGuDefinition(player.registryAccess(), guItem);
        ResourceLocation feedItemId = defOpt.map(GuDefinition::feedItem).orElse(guItem.getDefaultFeedItem());
        float restore = defOpt.map(GuDefinition::feedRestoreAmount).orElse(35.0f);
        Item feedItem = BuiltInRegistries.ITEM.get(feedItemId);
        if (feedItem == Items.AIR) return false;

        if (!GuActionEngine.consumeItemFromInventory(player, feedItem, 1)) {
            if (!silentAutoFeed) {
                player.displayClientMessage(Component.translatable("message.guzhenren.missing_feed_item", feedItem.getDescription()), true);
            }
            return false;
        }

        guStack.set(ModDataComponents.GU_INSTANCE, inst.withFeed(restore));
        if (!silentAutoFeed) {
            player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.GENERIC_EAT, SoundSource.PLAYERS, 0.8f, 1.2f);
            player.displayClientMessage(Component.translatable("message.guzhenren.gu_fed_success", guStack.getHoverName()), true);
        }
        return true;
    }

    /**
     * Rót Chân Nguyên luyện hóa Dã Sinh Cổ chưa thuần phục trong Không Khiếu.
     */
    public static boolean refineWildGuInSlot(ServerPlayer player, int slot) {
        ApertureData aperture = ModAttachments.getAperture(player);
        if (!aperture.isAwakened() || slot < 0 || slot >= ApertureData.GU_SLOTS) return false;
        ItemStack guStack = aperture.getStoredGu().get(slot);
        if (!(guStack.getItem() instanceof GuWormItem guItem)) return false;

        GuInstanceData inst = guStack.getOrDefault(ModDataComponents.GU_INSTANCE, GuInstanceData.DEFAULT_TAMED);
        if (inst.isFullyRefined()) {
            player.displayClientMessage(Component.translatable("message.guzhenren.gu_already_refined"), true);
            return false;
        }

        float cost = 10.0f * guItem.getDefaultRank().getLevel();
        if (!aperture.consumeEssence(cost)) {
            player.displayClientMessage(Component.translatable("message.guzhenren.not_enough_essence", String.format("%.0f", cost)), true);
            return false;
        }

        float gain = 30.0f + Math.max(0, aperture.getRank().getLevel() - guItem.getDefaultRank().getLevel()) * 20.0f;
        GuInstanceData updated = inst.withRefinementAdded(gain);
        guStack.set(ModDataComponents.GU_INSTANCE, updated);
        player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 0.9f, 1.2f);

        if (updated.isFullyRefined()) {
            player.sendSystemMessage(Component.translatable("message.guzhenren.wild_gu_tamed", guStack.getHoverName()));
        } else {
            player.displayClientMessage(Component.translatable("message.guzhenren.wild_gu_progress",
                    String.format("%.0f%%", updated.refinementProgress())), true);
        }
        return true;
    }

    public static boolean isNearRefinementCauldron(ServerPlayer player) {
        BlockPos center = player.blockPosition();
        ServerLevel level = player.serverLevel();
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-4, -2, -4), center.offset(4, 2, 4))) {
            if (level.getBlockState(pos).is(ModBlocks.REFINEMENT_CAULDRON.get())) {
                return true;
            }
        }
        return false;
    }

    public static float computeSuccessChance(ServerPlayer player, ApertureData aperture, GuRefinementRecipe recipe) {
        float chance = recipe.baseSuccessChance();
        if (isNearRefinementCauldron(player)) {
            chance += 0.12f;
        }
        int rankAdvantage = aperture.getRank().getLevel() - recipe.minRank().getLevel();
        if (rankAdvantage > 0) {
            chance += rankAdvantage * 0.06f;
        }
        chance += aperture.getDaoMarks(GuPath.WISDOM) * 0.004f;
        return Math.clamp(chance, 0.05f, 0.98f);
    }

    /**
     * Thực hiện Hợp Luyện Cổ theo Cổ Phương Data-Driven.
     */
    public static boolean executeRefinement(ServerPlayer player, ResourceLocation recipeId) {
        ApertureData aperture = ModAttachments.getAperture(player);
        if (!aperture.isAwakened()) {
            player.displayClientMessage(Component.translatable("message.guzhenren.not_awakened"), true);
            return false;
        }

        Optional<Registry<GuRefinementRecipe>> regOpt = player.registryAccess().registry(ModDatapackRegistries.REFINEMENT_RECIPES_KEY);
        if (regOpt.isEmpty()) return false;
        GuRefinementRecipe recipe = regOpt.get().stream()
                .filter(r -> r.id().equals(recipeId))
                .findFirst()
                .orElse(null);
        if (recipe == null) {
            player.displayClientMessage(Component.translatable("message.guzhenren.recipe_not_found"), true);
            return false;
        }

        if (recipe.requiresUnlock() && !aperture.getUnlockedRecipes().contains(recipe.id())) {
            player.displayClientMessage(Component.translatable("message.guzhenren.recipe_locked"), true);
            return false;
        }

        if (aperture.getRank().getLevel() < recipe.minRank().getLevel()) {
            player.displayClientMessage(Component.translatable("message.guzhenren.rank_too_low_refine",
                    Component.translatable(recipe.minRank().getTranslationKey())), true);
            return false;
        }

        if (aperture.getCurrentEssence() < recipe.essenceCost()) {
            player.displayClientMessage(Component.translatable("message.guzhenren.not_enough_essence",
                    String.format("%.0f", recipe.essenceCost())), true);
            return false;
        }

        Item primaryItem = BuiltInRegistries.ITEM.get(recipe.primaryGu());
        Item resultItem = BuiltInRegistries.ITEM.get(recipe.resultGu());
        if (primaryItem == Items.AIR || resultItem == Items.AIR) return false;

        // 1. Tìm Cổ Trùng chính trong Không Khiếu trước, nếu không có mới tìm trong hành trang
        int aperturePrimarySlot = -1;
        int invPrimarySlot = -1;
        for (int i = 0; i < ApertureData.GU_SLOTS; i++) {
            if (aperture.getStoredGu().get(i).is(primaryItem)) {
                aperturePrimarySlot = i;
                break;
            }
        }
        if (aperturePrimarySlot == -1) {
            for (int i = 0; i < player.getInventory().items.size(); i++) {
                if (player.getInventory().items.get(i).is(primaryItem)) {
                    invPrimarySlot = i;
                    break;
                }
            }
        }
        if (aperturePrimarySlot == -1 && invPrimarySlot == -1) {
            player.displayClientMessage(Component.translatable("message.guzhenren.missing_primary_gu", primaryItem.getDescription()), true);
            return false;
        }

        // 2. Kiểm tra đủ toàn bộ Phụ liệu / Phụ cổ trong hành trang + Túi nuôi cổ
        Map<Item, Integer> neededCounts = new HashMap<>();
        for (ResourceLocation ingId : recipe.secondaryIngredients()) {
            Item ingItem = BuiltInRegistries.ITEM.get(ingId);
            if (ingItem == Items.AIR) return false;
            neededCounts.merge(ingItem, 1, Integer::sum);
        }

        for (Map.Entry<Item, Integer> entry : neededCounts.entrySet()) {
            int required = entry.getValue();
            // Nếu primaryGu nằm trong inventory và trùng loại với phụ cổ (ví dụ hợp luyện 2 Nguyệt Quang Cổ!), cần cộng thêm 1
            if (invPrimarySlot != -1 && entry.getKey() == primaryItem) {
                required += 1;
            }
            int found = countItemInPlayerStorage(player, aperture, entry.getKey());
            if (found < required) {
                player.displayClientMessage(Component.translatable("message.guzhenren.missing_secondary_material",
                        entry.getKey().getDescription(), required), true);
                return false;
            }
        }

        // 3. Trừ Chân Nguyên & Phụ liệu
        aperture.consumeEssence(recipe.essenceCost());
        ItemStack primaryStack = aperturePrimarySlot != -1
                ? aperture.getStoredGu().get(aperturePrimarySlot)
                : player.getInventory().items.get(invPrimarySlot);
        GuInstanceData primaryInst = primaryStack.getOrDefault(ModDataComponents.GU_INSTANCE, GuInstanceData.DEFAULT_TAMED);

        // Tránh trừ nhầm ô invPrimarySlot khi thu gom phụ liệu
        ItemStack savedPrimaryCopy = primaryStack.copy();
        if (invPrimarySlot != -1) {
            player.getInventory().items.set(invPrimarySlot, ItemStack.EMPTY);
        }
        for (Map.Entry<Item, Integer> entry : neededCounts.entrySet()) {
            GuActionEngine.consumeItemFromInventory(player, entry.getKey(), entry.getValue());
        }

        ServerLevel level = player.serverLevel();
        boolean nearAltar = isNearRefinementCauldron(player);
        float chance = computeSuccessChance(player, aperture, recipe);
        boolean success = level.random.nextFloat() < chance;

        if (success) {
            ItemStack resultStack = new ItemStack(resultItem);
            resultStack.set(ModDataComponents.GU_INSTANCE,
                    new GuInstanceData(100.0f, 100.0f, primaryInst.vitalGu(), 0));

            if (aperturePrimarySlot != -1) {
                aperture.getStoredGu().set(aperturePrimarySlot, resultStack);
            } else {
                if (!player.getInventory().add(resultStack)) {
                    player.drop(resultStack, false);
                }
            }
            level.playSound(null, player.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.9f, 1.15f);
            level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, player.getX(), player.getY() + 1.0, player.getZ(), 35, 0.4, 0.6, 0.4, 0.15);
            player.sendSystemMessage(Component.translatable("message.guzhenren.refinement_success", resultStack.getHoverName()));
            return true;
        } else {
            // HỢP LUYỆN THẤT BẠI & PHẢN PHỆ!
            float backlash = nearAltar ? recipe.backlashDamage() * 0.75f : recipe.backlashDamage();
            player.hurt(level.damageSources().magic(), backlash);
            aperture.addApertureStress(12.0f);
            level.playSound(null, player.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.7f, 1.3f);
            level.sendParticles(ParticleTypes.LARGE_SMOKE, player.getX(), player.getY() + 1.0, player.getZ(), 25, 0.4, 0.5, 0.4, 0.08);

            if (primaryInst.vitalGu()) {
                // Bản Mệnh Cổ bất tử khi luyện thất bại — chỉ bị trọng thương giảm độ no!
                savedPrimaryCopy.set(ModDataComponents.GU_INSTANCE, primaryInst.withHungerDecay(40.0f, 0));
                if (aperturePrimarySlot != -1) {
                    aperture.getStoredGu().set(aperturePrimarySlot, savedPrimaryCopy);
                } else {
                    player.getInventory().add(savedPrimaryCopy);
                }
                player.sendSystemMessage(Component.translatable("message.guzhenren.refinement_failed_vital_saved", savedPrimaryCopy.getHoverName()));
            } else {
                boolean destroyed = level.random.nextBoolean();
                if (destroyed) {
                    ItemStack husk = new ItemStack(ModItems.DEAD_GU_HUSK.get());
                    if (aperturePrimarySlot != -1) {
                        aperture.getStoredGu().set(aperturePrimarySlot, ItemStack.EMPTY);
                    }
                    if (!player.getInventory().add(husk)) {
                        player.drop(husk, false);
                    }
                    player.sendSystemMessage(Component.translatable("message.guzhenren.refinement_failed_destroyed", savedPrimaryCopy.getHoverName()));
                } else {
                    savedPrimaryCopy.set(ModDataComponents.GU_INSTANCE, primaryInst.withHungerDecay(35.0f, 0));
                    if (aperturePrimarySlot != -1) {
                        aperture.getStoredGu().set(aperturePrimarySlot, savedPrimaryCopy);
                    } else {
                        player.getInventory().add(savedPrimaryCopy);
                    }
                    player.sendSystemMessage(Component.translatable("message.guzhenren.refinement_failed_damaged", savedPrimaryCopy.getHoverName()));
                }
            }
            return false;
        }
    }

    private static int countItemInPlayerStorage(ServerPlayer player, ApertureData aperture, Item item) {
        int count = 0;
        for (ItemStack s : player.getInventory().items) {
            if (s.is(item)) count += s.getCount();
        }
        for (ItemStack s : aperture.getFeedPouch()) {
            if (s.is(item)) count += s.getCount();
        }
        return count;
    }
}
