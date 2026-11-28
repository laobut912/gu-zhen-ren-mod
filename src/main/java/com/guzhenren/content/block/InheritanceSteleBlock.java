package com.guzhenren.content.block;

import com.guzhenren.attachment.ApertureData;
import com.guzhenren.component.GuInstanceData;
import com.guzhenren.registry.ModAttachments;
import com.guzhenren.registry.ModDataComponents;
import com.guzhenren.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;

import java.util.List;

/**
 * Bia Truyền Thừa Cổ Sư (Inheritance Stele):
 * Công trình cổ xuất hiện rải rác trong thế giới mở. Cổ Sư đã Khai Khiếu chuột phải sẽ kích hoạt
 * quang trụ truyền thừa và nhận một bộ Cổ Trùng, Xá Lợi Cổ, Cổ Phương Trúc Giản & Nguyên Thạch theo 1 trong 4 Chân Truyền.
 */
public class InheritanceSteleBlock extends Block {
    public static final BooleanProperty CLAIMED = BooleanProperty.create("claimed");

    public InheritanceSteleBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(CLAIMED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(CLAIMED);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        if (!(player instanceof ServerPlayer serverPlayer) || !(level instanceof ServerLevel serverLevel)) {
            return InteractionResult.PASS;
        }

        if (state.getValue(CLAIMED)) {
            serverPlayer.displayClientMessage(Component.translatable("message.guzhenren.inheritance_already_claimed"), true);
            return InteractionResult.CONSUME;
        }

        ApertureData ap = ModAttachments.getAperture(serverPlayer);
        if (!ap.isAwakened()) {
            serverPlayer.displayClientMessage(Component.translatable("message.guzhenren.inheritance_need_awakened"), true);
            return InteractionResult.CONSUME;
        }

        RandomSource rand = serverLevel.random;
        int branch = rand.nextInt(4);
        String inheritanceNameKey;
        List<Item> rewardGus;
        Item relicGu;

        switch (branch) {
            case 0 -> {
                inheritanceNameKey = "inheritance.guzhenren.blood_sea";
                rewardGus = List.of(ModItems.BLOOD_BLADE_GU.get(), ModItems.BLOOD_QI_GU.get(),
                        rand.nextFloat() < 0.35f ? ModItems.BLOOD_SEA_ANCESTRAL_GU.get() : ModItems.BLOOD_MOON_GU.get());
                relicGu = rand.nextFloat() < 0.3f ? ModItems.YELLOW_GOLD_RELIC_GU.get() : ModItems.WHITE_SILVER_RELIC_GU.get();
            }
            case 1 -> {
                inheritanceNameKey = "inheritance.guzhenren.ancient_strength";
                rewardGus = List.of(ModItems.ALL_OUT_EFFORT_GU.get(), ModItems.BITTER_STRENGTH_GU.get(),
                        rand.nextFloat() < 0.35f ? ModItems.PULLING_MOUNTAIN_GU.get() : ModItems.SELF_RELIANCE_GU.get());
                relicGu = rand.nextFloat() < 0.3f ? ModItems.YELLOW_GOLD_RELIC_GU.get() : ModItems.WHITE_SILVER_RELIC_GU.get();
            }
            case 2 -> {
                inheritanceNameKey = "inheritance.guzhenren.moon_clan";
                rewardGus = List.of(ModItems.GOLDEN_MOON_GU.get(), ModItems.CRIMSON_MOON_GU.get(),
                        rand.nextFloat() < 0.35f ? ModItems.FIXED_IMMORTAL_STAR_GU.get() : ModItems.GOLDEN_BELL_SHIELD_GU.get());
                relicGu = rand.nextFloat() < 0.25f ? ModItems.PURPLE_CRYSTAL_RELIC_GU.get() : ModItems.YELLOW_GOLD_RELIC_GU.get();
            }
            default -> {
                inheritanceNameKey = "inheritance.guzhenren.frost_flame";
                rewardGus = List.of(ModItems.DRAGON_FIRE_GU.get(),
                        rand.nextFloat() < 0.4f ? ModItems.BLIZZARD_CORE_GU.get() : ModItems.GOLDEN_BELL_SHIELD_GU.get());
                relicGu = rand.nextFloat() < 0.25f ? ModItems.PURPLE_CRYSTAL_RELIC_GU.get() : ModItems.WHITE_SILVER_RELIC_GU.get();
            }
        }

        // Trao Cổ Trùng chính của truyền thừa (chọn 2 con ngẫu nhiên)
        Item pickedGu = rewardGus.get(rand.nextInt(rewardGus.size()));
        ItemStack guStack = new ItemStack(pickedGu);
        guStack.set(ModDataComponents.GU_INSTANCE, GuInstanceData.WILD_CAPTURED);
        giveOrDrop(serverPlayer, guStack);

        ItemStack relicStack = new ItemStack(relicGu);
        relicStack.set(ModDataComponents.GU_INSTANCE, GuInstanceData.DEFAULT_TAMED);
        giveOrDrop(serverPlayer, relicStack);

        giveOrDrop(serverPlayer, new ItemStack(ModItems.GU_RECIPE_SCROLL.get(), 1 + rand.nextInt(2)));
        giveOrDrop(serverPlayer, new ItemStack(ModItems.PRIMEVAL_STONE.get(), 12 + rand.nextInt(13)));

        serverLevel.setBlock(pos, state.setValue(CLAIMED, true), Block.UPDATE_ALL);
        serverLevel.playSound(null, pos, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.BLOCKS, 1.0f, 1.05f);
        for (int y = 0; y < 8; y++) {
            serverLevel.sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + 0.5 + y * 0.7, pos.getZ() + 0.5,
                    12, 0.35, 0.2, 0.35, 0.04);
        }

        serverPlayer.sendSystemMessage(Component.translatable("message.guzhenren.inheritance_claimed",
                Component.translatable(inheritanceNameKey), guStack.getHoverName(), relicStack.getHoverName()));
        return InteractionResult.CONSUME;
    }

    private static void giveOrDrop(ServerPlayer player, ItemStack stack) {
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
    }
}
