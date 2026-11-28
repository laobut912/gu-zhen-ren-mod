package com.guzhenren.api;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.StringRepresentable;

import java.util.function.IntFunction;

/**
 * Tứ Tiểu Cảnh Giới: Sơ Giai (Màng Ánh Sáng) -> Trung Giai (Màng Nước) -> Cao Giai (Màng Đá) -> Đỉnh Phong (Màng Tinh Thể).
 */
public enum SubStage implements StringRepresentable {
    INITIAL(0, "initial", 1.0f),
    MIDDLE(1, "middle", 1.25f),
    UPPER(2, "upper", 1.55f),
    PEAK(3, "peak", 1.9f);

    public static final Codec<SubStage> CODEC = StringRepresentable.fromEnum(SubStage::values);
    private static final IntFunction<SubStage> BY_ID = ByIdMap.continuous(SubStage::getIndex, values(), ByIdMap.OutOfBoundsStrategy.ZERO);
    public static final StreamCodec<ByteBuf, SubStage> STREAM_CODEC = ByteBufCodecs.idMapper(BY_ID, SubStage::getIndex);

    private final int index;
    private final String serializedName;
    private final float essencePurityMultiplier;

    SubStage(int index, String serializedName, float essencePurityMultiplier) {
        this.index = index;
        this.serializedName = serializedName;
        this.essencePurityMultiplier = essencePurityMultiplier;
    }

    public int getIndex() {
        return index;
    }

    public float getEssencePurityMultiplier() {
        return essencePurityMultiplier;
    }

    public boolean isPeak() {
        return this == PEAK;
    }

    public SubStage next() {
        return values()[(this.ordinal() + 1) % values().length];
    }

    public static SubStage fromIndex(int index) {
        return BY_ID.apply(Math.clamp(index, 0, 3));
    }

    public String getTranslationKey() {
        return "substage.guzhenren." + serializedName;
    }

    @Override
    public String getSerializedName() {
        return serializedName;
    }
}
