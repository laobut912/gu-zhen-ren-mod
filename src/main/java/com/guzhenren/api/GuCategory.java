package com.guzhenren.api;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.StringRepresentable;

import java.util.function.IntFunction;

/**
 * 6 nhóm công năng chuẩn nguyên tác của Cổ Trùng.
 */
public enum GuCategory implements StringRepresentable {
    ATTACK(0, "attack"),             // Công kích
    DEFENSE(1, "defense"),           // Phòng ngự
    MOVEMENT(2, "movement"),         // Di chuyển
    HEALING(3, "healing"),           // Trị liệu
    RECON(4, "recon"),               // Trinh sát
    CULTIVATION(5, "cultivation");   // Phụ trợ tu hành / Tồn trữ / Cải tạo

    public static final Codec<GuCategory> CODEC = StringRepresentable.fromEnum(GuCategory::values);
    private static final IntFunction<GuCategory> BY_ID = ByIdMap.continuous(GuCategory::getId, values(), ByIdMap.OutOfBoundsStrategy.ZERO);
    public static final StreamCodec<ByteBuf, GuCategory> STREAM_CODEC = ByteBufCodecs.idMapper(BY_ID, GuCategory::getId);

    private final int id;
    private final String name;

    GuCategory(int id, String name) {
        this.id = id;
        this.name = name;
    }

    public int getId() {
        return id;
    }

    public String getTranslationKey() {
        return "category.guzhenren." + name;
    }

    @Override
    public String getSerializedName() {
        return name;
    }
}
