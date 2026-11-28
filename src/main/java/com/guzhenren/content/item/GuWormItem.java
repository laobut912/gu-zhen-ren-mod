package com.guzhenren.content.item;

import com.guzhenren.api.CultivationRank;
import com.guzhenren.api.GuCategory;
import com.guzhenren.api.GuPath;
import com.guzhenren.attachment.ApertureData;
import com.guzhenren.component.GuInstanceData;
import com.guzhenren.content.gu.GuActionEngine;
import com.guzhenren.network.ModNetworking;
import com.guzhenren.registry.ModAttachments;
import com.guzhenren.registry.ModDataComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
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

/**
 * Vật phẩm đại diện cho một cá thể Cổ Trùng sống.
 * Hỗ trợ kích hoạt trực tiếp trên tay hoặc Shift + Chuột phải để thu vào Không Khiếu.
 */
public class GuWormItem extends Item {
    private final CultivationRank defaultRank;
    private final GuPath defaultPath;
    private final GuCategory defaultCategory;
    private final String defaultActionType;
    private final ResourceLocation defaultFeedItem;

    public GuWormItem(
            CultivationRank defaultRank,
            GuPath defaultPath,
            GuCategory defaultCategory,
            String defaultActionType,
            ResourceLocation defaultFeedItem,
            Properties properties
    ) {
        super(properties.stacksTo(1).component(ModDataComponents.GU_INSTANCE.get(), GuInstanceData.DEFAULT_TAMED));
        this.defaultRank = defaultRank;
        this.defaultPath = defaultPath;
        this.defaultCategory = defaultCategory;
        this.defaultActionType = defaultActionType;
        this.defaultFeedItem = defaultFeedItem;
    }

    public CultivationRank getDefaultRank() {
        return defaultRank;
    }

    public GuPath getDefaultPath() {
        return defaultPath;
    }

    public GuCategory getDefaultCategory() {
        return defaultCategory;
    }

    public String getDefaultActionType() {
        return defaultActionType;
    }

    public ResourceLocation getDefaultFeedItem() {
        return defaultFeedItem;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand usedHand) {
        ItemStack stack = player.getItemInHand(usedHand);
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
            // Hy Vọng Cổ dùng trực tiếp để Khai Khiếu ngay cả khi chưa có Không Khiếu
            if ("awaken_hope".equals(defaultActionType)) {
                boolean ok = GuActionEngine.activateGuStack(serverPlayer, stack, -1);
                if (ok) {
                    stack.shrink(1);
                    ModNetworking.syncAperture(serverPlayer);
                    return InteractionResultHolder.consume(stack);
                }
                return InteractionResultHolder.fail(stack);
            }

            ApertureData aperture = ModAttachments.getAperture(serverPlayer);
            if (!aperture.isAwakened()) {
                serverPlayer.displayClientMessage(Component.translatable("message.guzhenren.not_awakened"), true);
                return InteractionResultHolder.fail(stack);
            }

            // Shift + Chuột phải: Đưa Cổ Trùng vào Không Khiếu để ôn dưỡng & dùng phím tắt
            if (serverPlayer.isShiftKeyDown()) {
                for (int i = 0; i < ApertureData.GU_SLOTS; i++) {
                    if (aperture.getStoredGu().get(i).isEmpty()) {
                        aperture.getStoredGu().set(i, stack.copy());
                        stack.setCount(0);
                        if (aperture.findVitalGuSlot().isEmpty()
                                && aperture.getStoredGu().get(i).getOrDefault(ModDataComponents.GU_INSTANCE, GuInstanceData.DEFAULT_TAMED).isFullyRefined()) {
                            aperture.bindVitalGu(i);
                            serverPlayer.sendSystemMessage(Component.translatable("message.guzhenren.vital_gu_auto_bound",
                                    aperture.getStoredGu().get(i).getHoverName()));
                        }
                        if (aperture.countStoredGu() > aperture.getRank().getMaxSafeGuCapacity()) {
                            aperture.addApertureStress(8.0f);
                            serverPlayer.displayClientMessage(Component.translatable("message.guzhenren.over_capacity_stress"), true);
                        } else {
                            serverPlayer.displayClientMessage(Component.translatable("message.guzhenren.gu_stored_in_aperture", i + 1), true);
                        }
                        level.playSound(null, serverPlayer.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 0.8f, 1.3f);
                        ModNetworking.syncAperture(serverPlayer);
                        return InteractionResultHolder.consume(ItemStack.EMPTY);
                    }
                }
                serverPlayer.displayClientMessage(Component.translatable("message.guzhenren.aperture_full"), true);
                return InteractionResultHolder.fail(stack);
            }

            // Chuột phải thường: Thôi động Cổ Trùng ngay trên tay
            boolean activated = GuActionEngine.activateGuStack(serverPlayer, stack, -1);
            ModNetworking.syncAperture(serverPlayer);
            return activated ? InteractionResultHolder.success(stack) : InteractionResultHolder.fail(stack);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        GuInstanceData inst = stack.getOrDefault(ModDataComponents.GU_INSTANCE, GuInstanceData.DEFAULT_TAMED);
        return inst.hunger() < 99.0f;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        GuInstanceData inst = stack.getOrDefault(ModDataComponents.GU_INSTANCE, GuInstanceData.DEFAULT_TAMED);
        return Math.round(13.0f * inst.hunger() / 100.0f);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        GuInstanceData inst = stack.getOrDefault(ModDataComponents.GU_INSTANCE, GuInstanceData.DEFAULT_TAMED);
        if (inst.hunger() < 30.0f) return 0xE74C3C;
        if (inst.hunger() < 65.0f) return 0xF1C40F;
        return 0x2ECC71;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        GuInstanceData inst = stack.getOrDefault(ModDataComponents.GU_INSTANCE, GuInstanceData.DEFAULT_TAMED);
        if (inst.vitalGu()) {
            tooltipComponents.add(Component.translatable("tooltip.guzhenren.vital_gu").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        }
        tooltipComponents.add(Component.translatable("tooltip.guzhenren.rank_and_path",
                Component.translatable(defaultRank.getTranslationKey()),
                Component.translatable(defaultPath.getTranslationKey()),
                Component.translatable(defaultCategory.getTranslationKey())
        ).withStyle(ChatFormatting.AQUA));

        ChatFormatting hungerColor = inst.hunger() < 30.0f ? ChatFormatting.RED : (inst.hunger() < 65.0f ? ChatFormatting.YELLOW : ChatFormatting.GREEN);
        Item feedItemObj = BuiltInRegistries.ITEM.get(defaultFeedItem);
        tooltipComponents.add(Component.translatable("tooltip.guzhenren.hunger_and_feed",
                String.format("%.0f%%", inst.hunger()),
                feedItemObj.getDescription()
        ).withStyle(hungerColor));

        if (!inst.isFullyRefined()) {
            tooltipComponents.add(Component.translatable("tooltip.guzhenren.wild_unrefined",
                    String.format("%.0f%%", inst.refinementProgress())).withStyle(ChatFormatting.LIGHT_PURPLE));
        }
        if ("star_anchor_teleport".equals(defaultActionType)) {
            tooltipComponents.add(Component.translatable("tooltip.guzhenren.star_anchor_hint").withStyle(ChatFormatting.GOLD));
        } else if ("treasure_lotus_bloom".equals(defaultActionType) || "flower_bag_blessing".equals(defaultActionType)) {
            tooltipComponents.add(Component.translatable("tooltip.guzhenren.curios_passive_hint").withStyle(ChatFormatting.YELLOW));
        }
        tooltipComponents.add(Component.translatable("tooltip.guzhenren.store_hint").withStyle(ChatFormatting.DARK_GRAY));
    }
}
