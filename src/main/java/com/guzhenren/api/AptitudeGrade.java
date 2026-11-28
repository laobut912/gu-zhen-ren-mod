package com.guzhenren.api;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;

import java.util.function.IntFunction;

/**
 * Tư Chất Không Khiếu: Đinh / Bính / Ất / Giáp Đẳng và Thập Tuyệt Thể.
 */
public enum AptitudeGrade implements StringRepresentable {
    NONE(0, "none", 0, 0, 0.0f),
    GRADE_D(1, "grade_d", 20, 39, 0.5f),          // Đinh Đẳng (20% - 39%)
    GRADE_C(2, "grade_c", 40, 59, 0.85f),         // Bính Đẳng (40% - 59%)
    GRADE_B(3, "grade_b", 60, 79, 1.25f),         // Ất Đẳng (60% - 79%)
    GRADE_A(4, "grade_a", 80, 99, 1.85f),         // Giáp Đẳng (80% - 99%)
    TEN_EXTREME(5, "ten_extreme", 100, 100, 3.2f); // Thập Tuyệt Thể (100% - cực hiếm, dễ tự bạo!)

    public static final Codec<AptitudeGrade> CODEC = StringRepresentable.fromEnum(AptitudeGrade::values);
    private static final IntFunction<AptitudeGrade> BY_ID = ByIdMap.continuous(AptitudeGrade::getId, values(), ByIdMap.OutOfBoundsStrategy.ZERO);
    public static final StreamCodec<ByteBuf, AptitudeGrade> STREAM_CODEC = ByteBufCodecs.idMapper(BY_ID, AptitudeGrade::getId);

    private static final String[] EXTREME_PHYSIQUES = {
            "desolate_ancient_moon",       // Cổ Nguyệt Âm Hoang Thể (Nguyệt / Vũ Đạo)
            "northern_dark_ice_soul",      // Bắc Minh Băng Phách Thể (Băng / Hồn Đạo)
            "great_strength_true_martial", // Đại Lực Chân Vũ Thể (Lực Đạo)
            "blazing_glory_lightning",     // Viêm Hoàng Lôi Trạch Thể (Viêm / Lôi Đạo)
            "carefree_wisdom_heart"        // Tiêu Dao Trí Tâm Thể (Trí Đạo)
    };

    private final int id;
    private final String serializedName;
    private final int minPercent;
    private final int maxPercent;
    private final float regenMultiplier;

    AptitudeGrade(int id, String serializedName, int minPercent, int maxPercent, float regenMultiplier) {
        this.id = id;
        this.serializedName = serializedName;
        this.minPercent = minPercent;
        this.maxPercent = maxPercent;
        this.regenMultiplier = regenMultiplier;
    }

    public int getId() {
        return id;
    }

    public int getMinPercent() {
        return minPercent;
    }

    public int getMaxPercent() {
        return maxPercent;
    }

    public float getRegenMultiplier() {
        return regenMultiplier;
    }

    public int rollPercent(RandomSource random) {
        if (this == NONE) return 0;
        if (minPercent == maxPercent) return minPercent;
        return minPercent + random.nextInt(maxPercent - minPercent + 1);
    }

    public static AptitudeGrade fromPercent(int percent) {
        if (percent <= 0) return NONE;
        if (percent >= 100) return TEN_EXTREME;
        if (percent >= 80) return GRADE_A;
        if (percent >= 60) return GRADE_B;
        if (percent >= 40) return GRADE_C;
        return GRADE_D;
    }

    /**
     * Quay ngẫu nhiên Tư Chất đúng tỷ lệ khắc nghiệt nguyên tác (Đinh 40%, Bính 35%, Ất 18%, Giáp 6%, Thập Tuyệt Thể 1%).
     */
    public static AptitudeGrade rollNaturalAwakening(RandomSource random, AptitudeGrade minFloor) {
        int roll = random.nextInt(100);
        AptitudeGrade result;
        if (roll < 40) {
            result = GRADE_D;
        } else if (roll < 75) {
            result = GRADE_C;
        } else if (roll < 93) {
            result = GRADE_B;
        } else if (roll < 99) {
            result = GRADE_A;
        } else {
            result = TEN_EXTREME;
        }
        return result.ordinal() < minFloor.ordinal() ? minFloor : result;
    }

    public static String rollExtremePhysique(RandomSource random) {
        return EXTREME_PHYSIQUES[random.nextInt(EXTREME_PHYSIQUES.length)];
    }

    public String getTranslationKey() {
        return "aptitude.guzhenren." + serializedName;
    }

    @Override
    public String getSerializedName() {
        return serializedName;
    }
}
