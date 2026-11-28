package com.guzhenren.api;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.StringRepresentable;

import java.util.function.IntFunction;

/**
 * Các Lưu Phái (Paths) trong Cổ Chân Nhân cùng màu sắc & hệ số Đạo Ngân.
 */
public enum GuPath implements StringRepresentable {
    HEAVEN(0, "heaven", 0xE8F8F5, false),       // Thiên Đạo (Hy Vọng, Xá Lợi — không bài xích lưu phái khác)
    MOON(1, "moon", 0x5DADE2, true),            // Nguyệt / Quang Đạo
    STRENGTH(2, "strength", 0xE67E22, true),    // Lực Đạo
    BLOOD(3, "blood", 0xC0392B, true),          // Huyết Đạo
    FIRE(4, "fire", 0xFF5733, true),            // Viêm Đạo
    ICE(5, "ice", 0x85C1E9, true),              // Băng Đạo
    WIND(6, "wind", 0x48C9B0, true),            // Phong Đạo
    EARTH(7, "earth", 0xD4AC0D, true),          // Thổ / Phòng Ngự Đạo
    WOOD(8, "wood", 0x27AE60, true),            // Mộc / Sinh Đạo
    ENSLAVEMENT(9, "enslavement", 0x8E44AD, true), // Nô Đạo
    WISDOM(10, "wisdom", 0xAF7AC5, true),       // Trí Đạo
    SPACE(11, "space", 0x7FB3D5, false),        // Vũ Đạo (tồn trữ)
    FOOD(12, "food", 0xF39C12, false);          // Thực / Tửu Đạo (phụ trợ tu hành)

    public static final Codec<GuPath> CODEC = StringRepresentable.fromEnum(GuPath::values);
    private static final IntFunction<GuPath> BY_ID = ByIdMap.continuous(GuPath::getId, values(), ByIdMap.OutOfBoundsStrategy.ZERO);
    public static final StreamCodec<ByteBuf, GuPath> STREAM_CODEC = ByteBufCodecs.idMapper(BY_ID, GuPath::getId);

    private final int id;
    private final String serializedName;
    private final int color;
    private final boolean conflictsWithOtherPaths;

    GuPath(int id, String serializedName, int color, boolean conflictsWithOtherPaths) {
        this.id = id;
        this.serializedName = serializedName;
        this.color = color;
        this.conflictsWithOtherPaths = conflictsWithOtherPaths;
    }

    public int getId() {
        return id;
    }

    public int getColor() {
        return color;
    }

    public boolean conflictsWithOtherPaths() {
        return conflictsWithOtherPaths;
    }

    public String getTranslationKey() {
        return "path.guzhenren." + serializedName;
    }

    @Override
    public String getSerializedName() {
        return serializedName;
    }
}
