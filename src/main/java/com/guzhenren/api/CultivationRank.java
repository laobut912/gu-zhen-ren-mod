package com.guzhenren.api;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.StringRepresentable;

import java.util.function.IntFunction;

/**
 * Cảnh giới tu hành Phàm Nhân (Phàm Nhân -> Nhất Chuyển ~ Ngũ Chuyển).
 */
public enum CultivationRank implements StringRepresentable {
    MORTAL(0, "mortal", 0x95A5A6, 0.0f, 0),
    RANK_1(1, "rank_1", 0x2ECC71, 1.0f, 4),      // Nhất Chuyển - Thanh Đồng Chân Nguyên
    RANK_2(2, "rank_2", 0xE74C3C, 4.0f, 5),      // Nhị Chuyển - Xích Thiết Chân Nguyên
    RANK_3(3, "rank_3", 0xECF0F1, 16.0f, 6),     // Tam Chuyển - Bạch Ngân Chân Nguyên
    RANK_4(4, "rank_4", 0xF1C40F, 64.0f, 7),     // Tứ Chuyển - Hoàng Kim Chân Nguyên
    RANK_5(5, "rank_5", 0x9B59B6, 256.0f, 8);    // Ngũ Chuyển - Tử Tinh Chân Nguyên

    public static final Codec<CultivationRank> CODEC = StringRepresentable.fromEnum(CultivationRank::values);
    private static final IntFunction<CultivationRank> BY_ID = ByIdMap.continuous(CultivationRank::getLevel, values(), ByIdMap.OutOfBoundsStrategy.ZERO);
    public static final StreamCodec<ByteBuf, CultivationRank> STREAM_CODEC = ByteBufCodecs.idMapper(BY_ID, CultivationRank::getLevel);

    private final int level;
    private final String serializedName;
    private final int essenceColor;
    private final float essenceQualityFactor;
    private final int maxSafeGuCapacity;

    CultivationRank(int level, String serializedName, int essenceColor, float essenceQualityFactor, int maxSafeGuCapacity) {
        this.level = level;
        this.serializedName = serializedName;
        this.essenceColor = essenceColor;
        this.essenceQualityFactor = essenceQualityFactor;
        this.maxSafeGuCapacity = maxSafeGuCapacity;
    }

    public int getLevel() {
        return level;
    }

    public int getEssenceColor() {
        return essenceColor;
    }

    public float getEssenceQualityFactor() {
        return essenceQualityFactor;
    }

    public int getMaxSafeGuCapacity() {
        return maxSafeGuCapacity;
    }

    public CultivationRank next() {
        int nextIdx = Math.min(this.ordinal() + 1, values().length - 1);
        return values()[nextIdx];
    }

    public static CultivationRank fromLevel(int level) {
        return BY_ID.apply(Math.clamp(level, 0, 5));
    }

    public String getTranslationKey() {
        return "rank.guzhenren." + serializedName;
    }

    @Override
    public String getSerializedName() {
        return serializedName;
    }
}
