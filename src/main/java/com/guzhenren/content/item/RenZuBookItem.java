package com.guzhenren.content.item;

import com.guzhenren.compat.patchouli.PatchouliCompat;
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
import net.neoforged.fml.ModList;

import java.util.List;

/**
 * Kỳ Thư 《Nhân Tổ Truyện & Cổ Sư Bảo Điển》:
 * - Nếu người chơi cài Patchouli: Mở giao diện Sách Cổ lật trang Patchouli đầy đủ chương hồi!
 * - Nếu chơi độc lập chưa cài Patchouli: Mở màn hình Cổ Điển Trúc Giản tích hợp sẵn trên Client!
 */
public class RenZuBookItem extends Item {
    public RenZuBookItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand usedHand) {
        ItemStack stack = player.getItemInHand(usedHand);
        level.playSound(null, player.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 0.9f, 1.0f);

        if (ModList.get().isLoaded("patchouli")) {
            if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
                PatchouliCompat.openBook(serverPlayer);
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }

        if (level.isClientSide) {
            com.guzhenren.client.ClientBookBridge.openFallbackBook();
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        tooltipComponents.add(Component.translatable("tooltip.guzhenren.ren_zu_book_1").withStyle(ChatFormatting.GOLD));
        tooltipComponents.add(Component.translatable("tooltip.guzhenren.ren_zu_book_2").withStyle(ChatFormatting.GRAY));
    }
}
