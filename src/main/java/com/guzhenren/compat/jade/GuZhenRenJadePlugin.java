package com.guzhenren.compat.jade;

import com.guzhenren.GuZhenRenMod;
import com.guzhenren.attachment.ApertureData;
import com.guzhenren.content.block.RefinementCauldronBlock;
import com.guzhenren.content.block.SpiritSpringBlock;
import com.guzhenren.content.entity.BeastPhantomEntity;
import com.guzhenren.registry.ModAttachments;
import com.guzhenren.registry.ModBlocks;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.FlowerBlock;
import snownee.jade.api.*;
import snownee.jade.api.config.IPluginConfig;

/**
 * Tích hợp Jade (WAILA) hiển thị thông tin Linh Tuyền, Trận Bàn Hợp Luyện, Hoa Lan Trăng và Tu Vi Cổ Sư.
 */
@WailaPlugin
public class GuZhenRenJadePlugin implements IWailaPlugin {
    private static final ResourceLocation BLOCK_UID =
            ResourceLocation.fromNamespaceAndPath(GuZhenRenMod.MOD_ID, "jade_blocks");
    private static final ResourceLocation ENTITY_UID =
            ResourceLocation.fromNamespaceAndPath(GuZhenRenMod.MOD_ID, "jade_entities");

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerBlockComponent(GuBlockProvider.INSTANCE, SpiritSpringBlock.class);
        registration.registerBlockComponent(GuBlockProvider.INSTANCE, RefinementCauldronBlock.class);
        registration.registerBlockComponent(GuBlockProvider.INSTANCE, FlowerBlock.class);
        registration.registerBlockComponent(GuBlockProvider.INSTANCE, com.guzhenren.content.block.InheritanceSteleBlock.class);

        registration.registerEntityComponent(GuEntityProvider.INSTANCE, Player.class);
        registration.registerEntityComponent(GuEntityProvider.INSTANCE, BeastPhantomEntity.class);
        registration.registerEntityComponent(GuEntityProvider.INSTANCE, com.guzhenren.content.entity.WildGuEntity.class);
        registration.registerEntityComponent(GuEntityProvider.INSTANCE, com.guzhenren.content.entity.CaravanMerchantEntity.class);
    }

    private enum GuBlockProvider implements IBlockComponentProvider {
        INSTANCE;

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            if (accessor.getBlock() == ModBlocks.SPIRIT_SPRING.get()) {
                tooltip.add(Component.translatable("jade.guzhenren.spirit_spring_1").withStyle(ChatFormatting.AQUA));
                tooltip.add(Component.translatable("jade.guzhenren.spirit_spring_2").withStyle(ChatFormatting.GREEN));
            } else if (accessor.getBlock() == ModBlocks.REFINEMENT_CAULDRON.get()) {
                tooltip.add(Component.translatable("jade.guzhenren.refinement_altar_1").withStyle(ChatFormatting.GOLD));
                tooltip.add(Component.translatable("jade.guzhenren.refinement_altar_2").withStyle(ChatFormatting.YELLOW));
            } else if (accessor.getBlock() == ModBlocks.MOON_ORCHID.get()) {
                tooltip.add(Component.translatable("jade.guzhenren.moon_orchid").withStyle(ChatFormatting.BLUE));
            } else if (accessor.getBlock() == ModBlocks.INHERITANCE_STELE.get()) {
                boolean claimed = accessor.getBlockState().getValue(com.guzhenren.content.block.InheritanceSteleBlock.CLAIMED);
                tooltip.add(Component.translatable(claimed ? "jade.guzhenren.stele_claimed" : "jade.guzhenren.stele_ready")
                        .withStyle(claimed ? ChatFormatting.GRAY : ChatFormatting.GOLD));
            }
        }

        @Override
        public ResourceLocation getUid() {
            return BLOCK_UID;
        }
    }

    private enum GuEntityProvider implements IEntityComponentProvider {
        INSTANCE;

        @Override
        public void appendTooltip(ITooltip tooltip, EntityAccessor accessor, IPluginConfig config) {
            if (accessor.getEntity() instanceof Player player) {
                ApertureData ap = ModAttachments.getAperture(player);
                if (ap.isAwakened()) {
                    tooltip.add(Component.translatable("jade.guzhenren.player_cultivation",
                            Component.translatable(ap.getRank().getTranslationKey()),
                            Component.translatable(ap.getSubStage().getTranslationKey())
                    ).withStyle(ChatFormatting.GOLD));
                }
            } else if (accessor.getEntity() instanceof BeastPhantomEntity) {
                tooltip.add(Component.translatable("jade.guzhenren.beast_phantom").withStyle(ChatFormatting.GOLD));
            } else if (accessor.getEntity() instanceof com.guzhenren.content.entity.WildGuEntity wildGu) {
                tooltip.add(Component.translatable("jade.guzhenren.wild_gu_hint", wildGu.getGuStack().getHoverName())
                        .withStyle(ChatFormatting.AQUA));
            } else if (accessor.getEntity() instanceof com.guzhenren.content.entity.CaravanMerchantEntity) {
                tooltip.add(Component.translatable("jade.guzhenren.caravan_merchant").withStyle(ChatFormatting.YELLOW));
            }
        }

        @Override
        public ResourceLocation getUid() {
            return ENTITY_UID;
        }
    }
}
