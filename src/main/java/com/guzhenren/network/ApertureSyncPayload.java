package com.guzhenren.network;

import com.guzhenren.GuZhenRenMod;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Đồng bộ dữ liệu Không Khiếu từ Server về Client cho HUD và ApertureScreen.
 */
public record ApertureSyncPayload(CompoundTag data) implements CustomPacketPayload {
    public static final Type<ApertureSyncPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(GuZhenRenMod.MOD_ID, "aperture_sync"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ApertureSyncPayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.COMPOUND_TAG,
                    ApertureSyncPayload::data,
                    ApertureSyncPayload::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
