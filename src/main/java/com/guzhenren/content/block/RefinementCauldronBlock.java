package com.guzhenren.content.block;

import com.guzhenren.registry.ModMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Trận Bàn Hợp Luyện Cổ (Refinement Cauldron):
 * Chuột phải mở thẳng Tab Đỉnh Lô Hợp Luyện; đứng trong phạm vi 4 block được cộng +12% xác suất thành công và giảm 25% sát thương phản phệ.
 */
public class RefinementCauldronBlock extends Block {
    public RefinementCauldronBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
            serverPlayer.displayClientMessage(Component.translatable("message.guzhenren.refinement_altar_bonus"), true);
            ModMenus.openApertureMenu(serverPlayer, 1);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(3) == 0) {
            double x = pos.getX() + 0.25 + random.nextDouble() * 0.5;
            double y = pos.getY() + 1.02;
            double z = pos.getZ() + 0.25 + random.nextDouble() * 0.5;
            level.addParticle(ParticleTypes.ENCHANT, x, y + 0.5, z, 0.0, -0.2, 0.0);
        }
    }
}
