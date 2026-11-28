package com.guzhenren.network;

import com.guzhenren.attachment.ApertureData;
import com.guzhenren.component.GuInstanceData;
import com.guzhenren.content.gu.GuActionEngine;
import com.guzhenren.content.item.GuWormItem;
import com.guzhenren.content.killermove.KillerMoveEngine;
import com.guzhenren.content.refinement.RefinementEngine;
import com.guzhenren.registry.ModAttachments;
import com.guzhenren.registry.ModDataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

import java.util.ArrayList;
import java.util.List;

/**
 * Đăng ký và điều phối xử lý các gói tin mạng của Cổ Chân Nhân.
 */
public final class ModNetworking {
    private ModNetworking() {}

    public static void registerPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToClient(
                ApertureSyncPayload.TYPE,
                ApertureSyncPayload.STREAM_CODEC,
                ModNetworking::handleClientSync
        );
        registrar.playToServer(
                ApertureActionPayload.TYPE,
                ApertureActionPayload.STREAM_CODEC,
                ModNetworking::handleServerAction
        );
    }

    public static void syncAperture(ServerPlayer player) {
        if (player.connection == null || !player.connection.hasChannel(ApertureSyncPayload.TYPE)) {
            return;
        }
        ApertureData aperture = ModAttachments.getAperture(player);
        PacketDistributor.sendToPlayer(player, new ApertureSyncPayload(aperture.serializeNBT(player.registryAccess())));
    }

    private static void handleClientSync(ApertureSyncPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            Player player = context.player();
            if (player != null) {
                ModAttachments.getAperture(player).deserializeNBT(player.registryAccess(), payload.data());
            }
        });
    }

    private static void handleServerAction(ApertureActionPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            ApertureData aperture = ModAttachments.getAperture(player);

            switch (payload.actionId()) {
                case ApertureActionPayload.ACTION_ACTIVATE_GU -> GuActionEngine.activateSlot(player, payload.primarySlot());

                case ApertureActionPayload.ACTION_CULTIVATE_OR_BREAKTHROUGH -> {
                    if (!aperture.isAwakened()) {
                        player.displayClientMessage(Component.translatable("message.guzhenren.not_awakened"), true);
                    } else if (aperture.getWallProgress() >= 99.9f) {
                        if (aperture.tryBreakthrough()) {
                            player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1.0f, 1.05f);
                            player.sendSystemMessage(Component.translatable("message.guzhenren.breakthrough_success",
                                    Component.translatable(aperture.getRank().getTranslationKey()),
                                    Component.translatable(aperture.getSubStage().getTranslationKey())));
                        } else {
                            player.displayClientMessage(Component.translatable("message.guzhenren.breakthrough_bottleneck"), true);
                        }
                    } else {
                        if (aperture.cultivateWall(12.0f)) {
                            player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.6f, 1.2f);
                            player.displayClientMessage(Component.translatable("message.guzhenren.cultivating_wall",
                                    String.format("%.1f%%", aperture.getWallProgress())), true);
                        } else {
                            player.displayClientMessage(Component.translatable("message.guzhenren.not_enough_essence", "12"), true);
                        }
                    }
                }

                case ApertureActionPayload.ACTION_CAST_KILLER_MOVE -> KillerMoveEngine.castSelectedKillerMove(player);

                case ApertureActionPayload.ACTION_CYCLE_KILLER_MOVE -> {
                    if (!aperture.getKillerMoves().isEmpty()) {
                        aperture.setSelectedKillerMoveIndex(aperture.getSelectedKillerMoveIndex() + 1);
                        var move = aperture.getKillerMoves().get(aperture.getSelectedKillerMoveIndex());
                        Component name = move.matchedRecipeId() != null
                                ? Component.translatable(move.displayName())
                                : Component.literal(move.displayName());
                        player.displayClientMessage(Component.translatable("message.guzhenren.killermove_selected", name), true);
                    }
                }

                case ApertureActionPayload.ACTION_SWAP_HAND_WITH_SLOT -> {
                    int slot = payload.primarySlot();
                    if (aperture.isAwakened() && slot >= 0 && slot < ApertureData.GU_SLOTS) {
                        ItemStack hand = player.getMainHandItem();
                        ItemStack inSlot = aperture.getStoredGu().get(slot);
                        if (!hand.isEmpty() && hand.getItem() instanceof GuWormItem && inSlot.isEmpty()) {
                            aperture.getStoredGu().set(slot, hand.copy());
                            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                        } else if (!inSlot.isEmpty() && hand.isEmpty()) {
                            GuInstanceData inst = inSlot.getOrDefault(ModDataComponents.GU_INSTANCE, GuInstanceData.DEFAULT_TAMED);
                            if (inst.vitalGu()) {
                                player.displayClientMessage(Component.translatable("message.guzhenren.cannot_remove_vital_gu"), true);
                            } else {
                                player.setItemInHand(InteractionHand.MAIN_HAND, inSlot.copy());
                                aperture.getStoredGu().set(slot, ItemStack.EMPTY);
                            }
                        }
                    }
                }

                case ApertureActionPayload.ACTION_FEED_SLOT -> RefinementEngine.feedGuInSlot(player, payload.primarySlot(), false);

                case ApertureActionPayload.ACTION_REFINE_WILD_SLOT -> RefinementEngine.refineWildGuInSlot(player, payload.primarySlot());

                case ApertureActionPayload.ACTION_BIND_VITAL_SLOT -> {
                    if (aperture.bindVitalGu(payload.primarySlot())) {
                        ItemStack st = aperture.getStoredGu().get(payload.primarySlot());
                        player.sendSystemMessage(Component.translatable("message.guzhenren.vital_gu_auto_bound", st.getHoverName()));
                    } else {
                        player.displayClientMessage(Component.translatable("message.guzhenren.gu_not_refined"), true);
                    }
                }

                case ApertureActionPayload.ACTION_EXECUTE_REFINEMENT ->
                        payload.targetId().ifPresent(recipeId -> RefinementEngine.executeRefinement(player, recipeId));

                case ApertureActionPayload.ACTION_ASSEMBLE_KILLER_MOVE -> {
                    int coreSlot = payload.primarySlot();
                    int mask = payload.secondaryBitmask();
                    List<Integer> supports = new ArrayList<>();
                    for (int i = 0; i < ApertureData.GU_SLOTS; i++) {
                        if ((mask & (1 << i)) != 0 && i != coreSlot) {
                            supports.add(i);
                        }
                    }
                    KillerMoveEngine.assembleFromAperture(player, coreSlot, supports);
                }

                case ApertureActionPayload.ACTION_STORE_FEED_POUCH -> {
                    ItemStack hand = player.getMainHandItem();
                    if (!hand.isEmpty() && !(hand.getItem() instanceof GuWormItem)) {
                        for (int i = 0; i < ApertureData.FEED_POUCH_SLOTS; i++) {
                            ItemStack pouchSlot = aperture.getFeedPouch().get(i);
                            if (pouchSlot.isEmpty()) {
                                aperture.getFeedPouch().set(i, hand.copy());
                                player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                                break;
                            } else if (ItemStack.isSameItemSameComponents(pouchSlot, hand) && pouchSlot.getCount() < pouchSlot.getMaxStackSize()) {
                                int space = pouchSlot.getMaxStackSize() - pouchSlot.getCount();
                                int moveCount = Math.min(space, hand.getCount());
                                pouchSlot.grow(moveCount);
                                hand.shrink(moveCount);
                                if (hand.isEmpty()) break;
                            }
                        }
                    }
                }
                case ApertureActionPayload.ACTION_OPEN_APERTURE_MENU -> {
                    com.guzhenren.registry.ModMenus.openApertureMenu(player, payload.primarySlot());
                    return;
                }

                case ApertureActionPayload.ACTION_SELECT_KILLER_MOVE -> {
                    if (!aperture.getKillerMoves().isEmpty()) {
                        aperture.setSelectedKillerMoveIndex(payload.primarySlot());
                        var move = aperture.getKillerMoves().get(aperture.getSelectedKillerMoveIndex());
                        Component name = move.matchedRecipeId() != null
                                ? Component.translatable(move.displayName())
                                : Component.literal(move.displayName());
                        player.displayClientMessage(Component.translatable("message.guzhenren.killermove_selected", name), true);
                    }
                }

                case ApertureActionPayload.ACTION_DELETE_KILLER_MOVE -> {
                    aperture.removeKillerMove(payload.primarySlot());
                }
            }
            if (player.containerMenu != null) {
                player.containerMenu.broadcastChanges();
            }
            syncAperture(player);
        });
    }
}
