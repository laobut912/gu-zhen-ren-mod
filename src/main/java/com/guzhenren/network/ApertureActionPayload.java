package com.guzhenren.network;

import com.guzhenren.GuZhenRenMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.Optional;

/**
 * Gói tin gửi thao tác từ Client lên Server (mở Container Không Khiếu, thôi động Cổ, ôn dưỡng Khiếu Bích, nuôi Cổ, hợp luyện, Sát Chiêu).
 */
public record ApertureActionPayload(
        int actionId,
        int primarySlot,
        int secondaryBitmask,
        Optional<ResourceLocation> targetId
) implements CustomPacketPayload {
    public static final int ACTION_ACTIVATE_GU = 1;
    public static final int ACTION_CULTIVATE_OR_BREAKTHROUGH = 2;
    public static final int ACTION_CAST_KILLER_MOVE = 3;
    public static final int ACTION_CYCLE_KILLER_MOVE = 4;
    public static final int ACTION_SWAP_HAND_WITH_SLOT = 5;
    public static final int ACTION_FEED_SLOT = 6;
    public static final int ACTION_REFINE_WILD_SLOT = 7;
    public static final int ACTION_BIND_VITAL_SLOT = 8;
    public static final int ACTION_EXECUTE_REFINEMENT = 9;
    public static final int ACTION_ASSEMBLE_KILLER_MOVE = 10;
    public static final int ACTION_STORE_FEED_POUCH = 11;
    public static final int ACTION_OPEN_APERTURE_MENU = 12;
    public static final int ACTION_SELECT_KILLER_MOVE = 13;
    public static final int ACTION_DELETE_KILLER_MOVE = 14;

    public static final Type<ApertureActionPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(GuZhenRenMod.MOD_ID, "aperture_action"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ApertureActionPayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.VAR_INT, ApertureActionPayload::actionId,
                    ByteBufCodecs.VAR_INT, ApertureActionPayload::primarySlot,
                    ByteBufCodecs.VAR_INT, ApertureActionPayload::secondaryBitmask,
                    ByteBufCodecs.optional(ResourceLocation.STREAM_CODEC), ApertureActionPayload::targetId,
                    ApertureActionPayload::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
