package com.guzhenren.registry;

import com.guzhenren.api.AptitudeGrade;
import net.minecraft.world.level.GameRules;

/**
 * Các GameRule tùy chỉnh độ khắc nghiệt cho thế giới Cổ Chân Nhân.
 */
public final class ModGameRules {
    public static GameRules.Key<GameRules.IntegerValue> MIN_APTITUDE_GRADE;
    public static GameRules.Key<GameRules.BooleanValue> EXTREME_PHYSIQUE_DETONATION;

    private ModGameRules() {}

    public static void init() {
        if (MIN_APTITUDE_GRADE == null) {
            // Mặc định 1 = Đinh Đẳng (100% ngẫu nhiên khắc nghiệt như nguyên tác), có thể chỉnh lên 2 (Bính) hoặc 3 (Ất)
            MIN_APTITUDE_GRADE = GameRules.register(
                    "guzhenrenMinimumAptitudeGrade",
                    GameRules.Category.PLAYER,
                    GameRules.IntegerValue.create(1)
            );
            EXTREME_PHYSIQUE_DETONATION = GameRules.register(
                    "guzhenrenExtremePhysiqueDetonation",
                    GameRules.Category.PLAYER,
                    GameRules.BooleanValue.create(true)
            );
        }
    }

    public static AptitudeGrade getMinimumAptitude(GameRules rules) {
        if (MIN_APTITUDE_GRADE == null) return AptitudeGrade.GRADE_D;
        int val = Math.clamp(rules.getInt(MIN_APTITUDE_GRADE), 1, 5);
        return AptitudeGrade.values()[val];
    }
}
