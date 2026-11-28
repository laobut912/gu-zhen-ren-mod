package com.guzhenren.compat.jade;

import com.guzhenren.GuZhenRenMod;
import com.guzhenren.attachment.ApertureData;
import com.guzhenren.content.block.InheritanceSteleBlock;
import com.guzhenren.content.block.RefinementCauldronBlock;
import com.guzhenren.content.block.SpiritSpringBlock;
import com.guzhenren.content.entity.BeastPhantomEntity;
import com.guzhenren.content.entity.CaravanMerchantEntity;
import com.guzhenren.content.entity.WildGuEntity;
import com.guzhenren.event.WorldEcologyHandler;
import com.guzhenren.registry.ModAttachments;
import com.guzhenren.registry.ModBlocks;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.FlowerBlock;
import snownee.jade.api.*;
import snownee.jade.api.config.IPluginConfig;

/**
 * Tích hợp Jade (WAILA): hiển thị thông tin Linh Tuyền, Trận Bàn Hợp Luyện, Hoa Lan Trăng, Bia Truyền Thừa,
 * Tu Vi Cổ Sư, Cổ Trùng Hoang Dã, Thương Nhân Cổ Sư và Cổ Ký Sinh của Bách / Thiên / Vạn Thú Vương.
 */
@WailaPlugin
public class GuZhenRenJadePlugin implements IWailaPlugin {
    private static final ResourceLocation BLOCK_UID =
            ResourceLocation.fromNamespaceAndPath(GuZhenRenMod.MOD_ID, "jade_blocks");
    private static final ResourceLocation ENTITY_UID =
            ResourceLocation.fromNamespaceAndPath(GuZhenRenMod.MOD_ID, "jade_entities");
    private static final ResourceLocation BEAST_KING_UID =
            ResourceLocation.fromNamespaceAndPath(GuZhenRenMod.MOD_ID, "jade_beast_king");

    @Override
    public void register(IWailaCommonRegistration registration) {
        registration.registerEntityDataProvider(BeastKingDataProvider.INSTANCE, Mob.class);
    }

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerBlockComponent(GuBlockProvider.INSTANCE, SpiritSpringBlock.class);
        registration.registerBlockComponent(GuBlockProvider.INSTANCE, RefinementCauldronBlock.class);
        registration.registerBlockComponent(GuBlockProvider.INSTANCE, FlowerBlock.class);
        registration.registerBlockComponent(GuBlockProvider.INSTANCE, InheritanceSteleBlock.class);

        registration.registerEntityComponent(GuEntityProvider.INSTANCE, Player.class);
        registration.registerEntityComponent(GuEntityProvider.INSTANCE, BeastPhantomEntity.class);
        registration.registerEntityComponent(GuEntityProvider.INSTANCE, WildGuEntity.class);
        registration.registerEntityComponent(GuEntityProvider.INSTANCE, CaravanMerchantEntity.class);
        registration.registerEntityComponent(BeastKingClientProvider.INSTANCE, Mob.class);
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
                boolean claimed = accessor.getBlockState().getValue(InheritanceSteleBlock.CLAIMED);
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
            } else if (accessor.getEntity() instanceof WildGuEntity wildGu) {
                tooltip.add(Component.translatable("jade.guzhenren.wild_gu_hint", wildGu.getGuStack().getHoverName())
                        .withStyle(ChatFormatting.AQUA));
            } else if (accessor.getEntity() instanceof CaravanMerchantEntity) {
                tooltip.add(Component.translatable("jade.guzhenren.caravan_merchant").withStyle(ChatFormatting.YELLOW));
            }
        }

        @Override
        public ResourceLocation getUid() {
            return ENTITY_UID;
        }
    }

    private enum BeastKingDataProvider implements IServerDataProvider<EntityAccessor> {
        INSTANCE;

        @Override
        public void appendServerData(CompoundTag data, EntityAccessor accessor) {
            if (accessor.getEntity() instanceof Mob mob && mob.isCurrentlyGlowing()) {
                int tier = mob.getPersistentData().getInt(WorldEcologyHandler.TAG_BEAST_KING_TIER);
                if (tier > 0) {
                    data.putInt("GuBeastTier", tier);
                    data.putString("GuParasite", mob.getPersistentData().getString(WorldEcologyHandler.TAG_PARASITE_GU));
                }
            }
        }

        @Override
        public ResourceLocation getUid() {
            return BEAST_KING_UID;
        }
    }

    private enum BeastKingClientProvider implements IEntityComponentProvider {
        INSTANCE;

        @Override
        public void appendTooltip(ITooltip tooltip, EntityAccessor accessor, IPluginConfig config) {
            CompoundTag data = accessor.getServerData();
            if (data.contains("GuBeastTier")) {
                String guStr = data.getString("GuParasite");
                ResourceLocation rl = ResourceLocation.tryParse(guStr);
                Item item = rl != null ? BuiltInRegistries.ITEM.get(rl) : Items.AIR;
                if (item != Items.AIR) {
                    tooltip.add(Component.translatable("jade.guzhenren.beast_king_parasite", item.getDescription())
                            .withStyle(ChatFormatting.LIGHT_PURPLE));
                }
            }
        }

        @Override
        public ResourceLocation getUid() {
            return BEAST_KING_UID;
        }
    }
}
