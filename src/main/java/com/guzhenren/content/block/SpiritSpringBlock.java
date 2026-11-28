package com.guzhenren.content.block;

import com.guzhenren.attachment.ApertureData;
import com.guzhenren.network.ModNetworking;
import com.guzhenren.registry.ModAttachments;
import com.guzhenren.registry.ModGameRules;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Linh Tuyền Tuyền Nhãn (Spirit Spring):
 * Nơi sản sinh Nguyên Thạch, giúp Phàm Nhân Khai Khiếu và tăng mạnh tốc độ hồi Chân Nguyên cho Cổ Sư xung quanh.
 */
public class SpiritSpringBlock extends Block {
    public SpiritSpringBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
            ApertureData aperture = ModAttachments.getAperture(serverPlayer);
            if (!aperture.isAwakened()) {
                aperture.awaken(level.random, ModGameRules.getMinimumAptitude(level.getGameRules()));
                ModNetworking.syncAperture(serverPlayer);
                level.playSound(null, pos, SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.0f, 1.15f);
                serverPlayer.sendSystemMessage(Component.translatable(
                        "message.guzhenren.awaken_success",
                        Component.translatable(aperture.getAptitudeGrade().getTranslationKey()),
                        aperture.getAptitudePercent()
                ));
                if (!aperture.getExtremePhysiqueId().isEmpty()) {
                    serverPlayer.sendSystemMessage(Component.translatable(
                            "message.guzhenren.extreme_physique_warning",
                            Component.translatable("physique.guzhenren." + aperture.getExtremePhysiqueId())
                    ));
                }
            } else {
                aperture.restoreEssence(15.0f);
                ModNetworking.syncAperture(serverPlayer);
                level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8f, 1.2f);
                serverPlayer.displayClientMessage(Component.translatable("message.guzhenren.spirit_spring_absorb"), true);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(2) == 0) {
            double x = pos.getX() + 0.2 + random.nextDouble() * 0.6;
            double y = pos.getY() + 1.05;
            double z = pos.getZ() + 0.2 + random.nextDouble() * 0.6;
            level.addParticle(ParticleTypes.END_ROD, x, y, z, 0.0, 0.04, 0.0);
        }
    }
}
