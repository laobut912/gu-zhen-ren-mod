package com.guzhenren.content.item;

import com.guzhenren.attachment.ApertureData;
import com.guzhenren.network.ModNetworking;
import com.guzhenren.registry.ModAttachments;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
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

/**
 * Nguyên Thạch (Primeval Stone):
 * Nguồn năng lượng thiên địa tinh khiết giúp Cổ Sư hồi phục nhanh Chân Nguyên Hải và dùng làm tiền tệ / cổ tài.
 */
public class PrimevalStoneItem extends Item {
    public PrimevalStoneItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand usedHand) {
        ItemStack stack = player.getItemInHand(usedHand);
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
            ApertureData aperture = ModAttachments.getAperture(serverPlayer);
            if (!aperture.isAwakened()) {
                serverPlayer.displayClientMessage(Component.translatable("message.guzhenren.not_awakened"), true);
                return InteractionResultHolder.fail(stack);
            }
            if (aperture.getCurrentEssence() >= aperture.getMaxEssence() - 0.1f) {
                serverPlayer.displayClientMessage(Component.translatable("message.guzhenren.essence_already_full"), true);
                return InteractionResultHolder.fail(stack);
            }
            aperture.restoreEssence(25.0f);
            stack.shrink(1);
            level.playSound(null, serverPlayer.blockPosition(), SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 0.9f, 1.35f);
            ModNetworking.syncAperture(serverPlayer);
            serverPlayer.displayClientMessage(Component.translatable("message.guzhenren.primeval_stone_used",
                    String.format("%.0f/%.0f", aperture.getCurrentEssence(), aperture.getMaxEssence())), true);
            return InteractionResultHolder.consume(stack);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        tooltipComponents.add(Component.translatable("tooltip.guzhenren.primeval_stone").withStyle(ChatFormatting.AQUA));
    }
}
