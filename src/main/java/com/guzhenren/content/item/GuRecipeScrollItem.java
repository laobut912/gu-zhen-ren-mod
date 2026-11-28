package com.guzhenren.content.item;

import com.guzhenren.attachment.ApertureData;
import com.guzhenren.data.GuRefinementRecipe;
import com.guzhenren.network.ModNetworking;
import com.guzhenren.registry.ModAttachments;
import com.guzhenren.registry.ModDataComponents;
import com.guzhenren.registry.ModDatapackRegistries;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Registry;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.Optional;

/**
 * Cổ Phương Trúc Giản (Gu Recipe Scroll):
 * Ghi chép bí thuật Hợp Luyện Cổ; chuột phải để lĩnh ngộ vào ký ức Cổ Sư.
 */
public class GuRecipeScrollItem extends Item {
    public GuRecipeScrollItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand usedHand) {
        ItemStack stack = player.getItemInHand(usedHand);
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
            ApertureData aperture = ModAttachments.getAperture(serverPlayer);
            ResourceLocation target = stack.get(ModDataComponents.RECIPE_SCROLL_TARGET.get());
            Optional<Registry<GuRefinementRecipe>> regOpt = serverPlayer.registryAccess().registry(ModDatapackRegistries.REFINEMENT_RECIPES_KEY);
            if (regOpt.isEmpty()) return InteractionResultHolder.fail(stack);
            Registry<GuRefinementRecipe> reg = regOpt.get();

            if (target == null) {
                // Mở khóa ngẫu nhiên 1 Cổ Phương chưa biết
                List<GuRefinementRecipe> locked = reg.stream()
                        .filter(r -> !aperture.getUnlockedRecipes().contains(r.id()))
                        .toList();
                if (locked.isEmpty()) {
                    serverPlayer.displayClientMessage(Component.translatable("message.guzhenren.all_recipes_unlocked"), true);
                    return InteractionResultHolder.fail(stack);
                }
                target = locked.get(level.random.nextInt(locked.size())).id();
            }

            if (aperture.unlockRecipe(target)) {
                stack.shrink(1);
                level.playSound(null, serverPlayer.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1.0f, 1.1f);
                ModNetworking.syncAperture(serverPlayer);
                serverPlayer.sendSystemMessage(Component.translatable("message.guzhenren.recipe_unlocked", target.getPath()));
                return InteractionResultHolder.consume(stack);
            } else {
                serverPlayer.displayClientMessage(Component.translatable("message.guzhenren.recipe_already_known"), true);
                return InteractionResultHolder.fail(stack);
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        ResourceLocation target = stack.get(ModDataComponents.RECIPE_SCROLL_TARGET.get());
        if (target != null) {
            tooltipComponents.add(Component.translatable("tooltip.guzhenren.recipe_scroll_specific", target.getPath()).withStyle(ChatFormatting.GOLD));
        } else {
            tooltipComponents.add(Component.translatable("tooltip.guzhenren.recipe_scroll_random").withStyle(ChatFormatting.YELLOW));
        }
    }
}
