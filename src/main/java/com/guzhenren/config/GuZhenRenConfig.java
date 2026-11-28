package com.guzhenren.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Cấu hình máy chủ (config/guzhenren-server.toml) cho phép tùy chỉnh nhịp độ tu luyện,
 * sinh thái Thú Vương / Cổ Hoang Dã và cơ chế Nguyên Thạch hỗ trợ Hợp Luyện.
 */
public final class GuZhenRenConfig {
    public static final ModConfigSpec SERVER_SPEC;

    public static final ModConfigSpec.DoubleValue ESSENCE_REGEN_MULTIPLIER;
    public static final ModConfigSpec.DoubleValue GU_HUNGER_DECAY_MULTIPLIER;
    public static final ModConfigSpec.DoubleValue BEAST_KING_SPAWN_CHANCE;
    public static final ModConfigSpec.DoubleValue WILD_GU_AMBIENT_SPAWN_CHANCE;
    public static final ModConfigSpec.DoubleValue CARAVAN_MERCHANT_SPAWN_CHANCE;
    public static final ModConfigSpec.BooleanValue ALLOW_PRIMEVAL_STONE_ASSIST;
    public static final ModConfigSpec.DoubleValue PRIMEVAL_STONE_ESSENCE_VALUE;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();

        b.push("cultivation");
        ESSENCE_REGEN_MULTIPLIER = b
                .comment("He so toc do hoi phuc Chan Nguyen Hai (mac dinh 1.0).")
                .defineInRange("essenceRegenMultiplier", 1.0, 0.1, 10.0);
        GU_HUNGER_DECAY_MULTIPLIER = b
                .comment("He so toc do doi cua Co Trung (0.0 = khong doi, 1.0 = mac dinh).")
                .defineInRange("guHungerDecayMultiplier", 1.0, 0.0, 10.0);
        ALLOW_PRIMEVAL_STONE_ASSIST = b
                .comment("Cho phep tu dong rut them Nguyen Thach trong hanh trang / Tui Nuoi Co khi Hop Luyen hoac Luyen Hoa thieu Chan Nguyen.")
                .define("allowPrimevalStoneAssistRefinement", true);
        PRIMEVAL_STONE_ESSENCE_VALUE = b
                .comment("Luong Chan Nguyen bo sung tu moi vien Nguyen Thach khi ho tro Luyen Co (mac dinh 20.0).")
                .defineInRange("primevalStoneEssenceValue", 20.0, 5.0, 100.0);
        b.pop();

        b.push("ecology");
        BEAST_KING_SPAWN_CHANCE = b
                .comment("Xac suat quai vat tu nhien tien hoa thanh Bach/Thien/Van Thu Vuong (mac dinh 0.048 = 4.8%).")
                .defineInRange("beastKingSpawnChance", 0.048, 0.0, 0.5);
        WILD_GU_AMBIENT_SPAWN_CHANCE = b
                .comment("Xac suat xuat hien Co Trung Hoang Da bay lo lung gan nguoi choi moi chu ky (mac dinh 0.45).")
                .defineInRange("wildGuAmbientSpawnChance", 0.45, 0.0, 1.0);
        CARAVAN_MERCHANT_SPAWN_CHANCE = b
                .comment("Xac suat xuat hien Thuong Nhan Co Su ban ngay (mac dinh 0.30).")
                .defineInRange("caravanMerchantSpawnChance", 0.30, 0.0, 1.0);
        b.pop();

        SERVER_SPEC = b.build();
    }

    private GuZhenRenConfig() {}

    public static float essenceRegenMult() {
        return SERVER_SPEC.isLoaded() ? ESSENCE_REGEN_MULTIPLIER.get().floatValue() : 1.0f;
    }

    public static float hungerDecayMult() {
        return SERVER_SPEC.isLoaded() ? GU_HUNGER_DECAY_MULTIPLIER.get().floatValue() : 1.0f;
    }

    public static float beastKingChance() {
        return SERVER_SPEC.isLoaded() ? BEAST_KING_SPAWN_CHANCE.get().floatValue() : 0.048f;
    }

    public static float wildGuChance() {
        return SERVER_SPEC.isLoaded() ? WILD_GU_AMBIENT_SPAWN_CHANCE.get().floatValue() : 0.45f;
    }

    public static float caravanChance() {
        return SERVER_SPEC.isLoaded() ? CARAVAN_MERCHANT_SPAWN_CHANCE.get().floatValue() : 0.30f;
    }

    public static boolean allowStoneAssist() {
        return !SERVER_SPEC.isLoaded() || ALLOW_PRIMEVAL_STONE_ASSIST.get();
    }

    public static float stoneEssenceValue() {
        return SERVER_SPEC.isLoaded() ? PRIMEVAL_STONE_ESSENCE_VALUE.get().floatValue() : 20.0f;
    }
}
