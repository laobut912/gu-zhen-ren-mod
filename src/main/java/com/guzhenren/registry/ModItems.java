package com.guzhenren.registry;

import com.guzhenren.GuZhenRenMod;
import com.guzhenren.api.CultivationRank;
import com.guzhenren.api.GuCategory;
import com.guzhenren.api.GuPath;
import com.guzhenren.content.item.GuRecipeScrollItem;
import com.guzhenren.content.item.GuWormItem;
import com.guzhenren.content.item.PrimevalStoneItem;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(GuZhenRenMod.MOD_ID);

    // ==================== BLOCK ITEMS ====================
    public static final DeferredItem<BlockItem> SPIRIT_SPRING_ITEM = ITEMS.registerSimpleBlockItem("spirit_spring", ModBlocks.SPIRIT_SPRING);
    public static final DeferredItem<BlockItem> REFINEMENT_CAULDRON_ITEM = ITEMS.registerSimpleBlockItem("refinement_cauldron", ModBlocks.REFINEMENT_CAULDRON);
    public static final DeferredItem<BlockItem> MOON_ORCHID_ITEM = ITEMS.registerSimpleBlockItem("moon_orchid", ModBlocks.MOON_ORCHID);
    public static final DeferredItem<BlockItem> INHERITANCE_STELE_ITEM = ITEMS.registerSimpleBlockItem("inheritance_stele", ModBlocks.INHERITANCE_STELE);

    // ==================== TÀI NGUYÊN & CỔ TÀI (GU MATERIALS) ====================
    public static final DeferredItem<Item> PRIMEVAL_STONE = ITEMS.register("primeval_stone",
            () -> new PrimevalStoneItem(new Item.Properties().stacksTo(64).rarity(Rarity.UNCOMMON)));

    public static final DeferredItem<Item> MOON_ORCHID_PETAL = ITEMS.registerSimpleItem("moon_orchid_petal", new Item.Properties());
    public static final DeferredItem<Item> FINE_WINE = ITEMS.registerSimpleItem("fine_wine", new Item.Properties().stacksTo(16));
    public static final DeferredItem<Item> BLOOD_ESSENCE = ITEMS.registerSimpleItem("blood_essence", new Item.Properties());
    public static final DeferredItem<Item> BEAST_TENDON = ITEMS.registerSimpleItem("beast_tendon", new Item.Properties());
    public static final DeferredItem<Item> DEAD_GU_HUSK = ITEMS.registerSimpleItem("dead_gu_husk", new Item.Properties());
    public static final DeferredItem<Item> GU_RECIPE_SCROLL = ITEMS.register("gu_recipe_scroll",
            () -> new GuRecipeScrollItem(new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON)));

    // ==================== THIÊN ĐẠO & TU HÀNH PHỤ TRỢ ====================
    public static final DeferredItem<GuWormItem> HOPE_GU = registerGu("hope_gu",
            CultivationRank.RANK_1, GuPath.HEAVEN, GuCategory.CULTIVATION, "awaken_hope",
            rl("guzhenren", "primeval_stone"), Rarity.RARE);

    public static final DeferredItem<GuWormItem> LIQUOR_WORM_GU = registerGu("liquor_worm_gu",
            CultivationRank.RANK_1, GuPath.FOOD, GuCategory.CULTIVATION, "liquor_refine",
            rl("guzhenren", "fine_wine"), Rarity.UNCOMMON);

    public static final DeferredItem<GuWormItem> BRONZE_RELIC_GU = registerGu("bronze_relic_gu",
            CultivationRank.RANK_1, GuPath.HEAVEN, GuCategory.CULTIVATION, "relic_rank_1",
            rl("guzhenren", "primeval_stone"), Rarity.RARE);

    public static final DeferredItem<GuWormItem> RED_STEEL_RELIC_GU = registerGu("red_steel_relic_gu",
            CultivationRank.RANK_2, GuPath.HEAVEN, GuCategory.CULTIVATION, "relic_rank_2",
            rl("guzhenren", "primeval_stone"), Rarity.EPIC);

    // ==================== NGUYỆT / QUANG ĐẠO (MOON PATH) ====================
    public static final DeferredItem<GuWormItem> MOONLIGHT_GU = registerGu("moonlight_gu",
            CultivationRank.RANK_1, GuPath.MOON, GuCategory.ATTACK, "moon_blade",
            rl("guzhenren", "moon_orchid_petal"), Rarity.COMMON);

    public static final DeferredItem<GuWormItem> WHIRLING_MOON_GU = registerGu("whirling_moon_gu",
            CultivationRank.RANK_2, GuPath.MOON, GuCategory.ATTACK, "whirling_moon_blade",
            rl("guzhenren", "moon_orchid_petal"), Rarity.UNCOMMON);

    public static final DeferredItem<GuWormItem> GOLDEN_MOON_GU = registerGu("golden_moon_gu",
            CultivationRank.RANK_3, GuPath.MOON, GuCategory.ATTACK, "golden_moon_arc",
            rl("minecraft", "gold_nugget"), Rarity.RARE);

    public static final DeferredItem<GuWormItem> MOON_SHADOW_GU = registerGu("moon_shadow_gu",
            CultivationRank.RANK_2, GuPath.MOON, GuCategory.MOVEMENT, "moon_shadow_veil",
            rl("guzhenren", "moon_orchid_petal"), Rarity.UNCOMMON);

    // ==================== LỰC ĐẠO (STRENGTH PATH) ====================
    public static final DeferredItem<GuWormItem> BLACK_BOAR_GU = registerGu("black_boar_gu",
            CultivationRank.RANK_1, GuPath.STRENGTH, GuCategory.CULTIVATION, "imprint_black_boar",
            rl("minecraft", "porkchop"), Rarity.COMMON);

    public static final DeferredItem<GuWormItem> WHITE_BOAR_GU = registerGu("white_boar_gu",
            CultivationRank.RANK_1, GuPath.STRENGTH, GuCategory.CULTIVATION, "imprint_white_boar",
            rl("minecraft", "cooked_porkchop"), Rarity.COMMON);

    public static final DeferredItem<GuWormItem> BROWN_BEAR_STRENGTH_GU = registerGu("brown_bear_strength_gu",
            CultivationRank.RANK_2, GuPath.STRENGTH, GuCategory.ATTACK, "bear_phantom_slam",
            rl("minecraft", "honeycomb"), Rarity.UNCOMMON);

    public static final DeferredItem<GuWormItem> ALL_OUT_EFFORT_GU = registerGu("all_out_effort_gu",
            CultivationRank.RANK_3, GuPath.STRENGTH, GuCategory.ATTACK, "all_out_beast_surge",
            rl("guzhenren", "beast_tendon"), Rarity.EPIC);

    // ==================== HUYẾT ĐẠO (BLOOD PATH) ====================
    public static final DeferredItem<GuWormItem> BLOOD_MARK_GU = registerGu("blood_mark_gu",
            CultivationRank.RANK_1, GuPath.BLOOD, GuCategory.ATTACK, "blood_siphon_bolt",
            rl("guzhenren", "blood_essence"), Rarity.COMMON);

    public static final DeferredItem<GuWormItem> BLOOD_BLADE_GU = registerGu("blood_blade_gu",
            CultivationRank.RANK_2, GuPath.BLOOD, GuCategory.ATTACK, "blood_crescent_slash",
            rl("guzhenren", "blood_essence"), Rarity.UNCOMMON);

    public static final DeferredItem<GuWormItem> BLOOD_SKULL_GU = registerGu("blood_skull_gu",
            CultivationRank.RANK_3, GuPath.BLOOD, GuCategory.CULTIVATION, "blood_skull_aptitude",
            rl("guzhenren", "blood_essence"), Rarity.EPIC);

    public static final DeferredItem<GuWormItem> BLOOD_ESCAPE_GU = registerGu("blood_escape_gu",
            CultivationRank.RANK_2, GuPath.BLOOD, GuCategory.MOVEMENT, "blood_flash_step",
            rl("guzhenren", "blood_essence"), Rarity.RARE);

    // ==================== PHÒNG NGỰ, DI CHUYỂN, TRỊ LIỆU, TRINH SÁT, TRÍ, NÔ, VIÊM, BĂNG ====================
    public static final DeferredItem<GuWormItem> WHITE_JADE_GU = registerGu("white_jade_gu",
            CultivationRank.RANK_2, GuPath.EARTH, GuCategory.DEFENSE, "white_jade_armor",
            rl("minecraft", "quartz"), Rarity.UNCOMMON);

    public static final DeferredItem<GuWormItem> GALE_WHEEL_GU = registerGu("gale_wheel_gu",
            CultivationRank.RANK_1, GuPath.WIND, GuCategory.MOVEMENT, "gale_dash",
            rl("minecraft", "feather"), Rarity.COMMON);

    public static final DeferredItem<GuWormItem> VITALITY_LEAF_GU = registerGu("vitality_leaf_gu",
            CultivationRank.RANK_1, GuPath.WOOD, GuCategory.HEALING, "vitality_heal",
            rl("minecraft", "oak_sapling"), Rarity.COMMON);

    public static final DeferredItem<GuWormItem> EARTH_HEARING_EAR_GRASS_GU = registerGu("earth_hearing_ear_grass_gu",
            CultivationRank.RANK_2, GuPath.EARTH, GuCategory.RECON, "earth_hearing_pulse",
            rl("minecraft", "carrot"), Rarity.UNCOMMON);

    public static final DeferredItem<GuWormItem> SPIRIT_FLASH_GU = registerGu("spirit_flash_gu",
            CultivationRank.RANK_2, GuPath.WISDOM, GuCategory.CULTIVATION, "wisdom_deduce_recipe",
            rl("minecraft", "lapis_lazuli"), Rarity.RARE);

    public static final DeferredItem<GuWormItem> FIRE_SEED_GU = registerGu("fire_seed_gu",
            CultivationRank.RANK_1, GuPath.FIRE, GuCategory.ATTACK, "fire_seed_orb",
            rl("minecraft", "coal"), Rarity.COMMON);

    public static final DeferredItem<GuWormItem> FROST_BREATH_GU = registerGu("frost_breath_gu",
            CultivationRank.RANK_1, GuPath.ICE, GuCategory.ATTACK, "frost_wave",
            rl("minecraft", "snowball"), Rarity.COMMON);

    public static final DeferredItem<GuWormItem> WOLF_ENSLAVEMENT_GU = registerGu("wolf_enslavement_gu",
            CultivationRank.RANK_1, GuPath.ENSLAVEMENT, GuCategory.CULTIVATION, "enslave_wolf",
            rl("minecraft", "bone"), Rarity.UNCOMMON);

    // ==================== BẢO CỔ PHỤ KIỆN (CURIOS) ====================
    public static final DeferredItem<GuWormItem> FLOWER_CLOTH_BAG_GU = registerGu("flower_cloth_bag_gu",
            CultivationRank.RANK_1, GuPath.SPACE, GuCategory.CULTIVATION, "flower_bag_blessing",
            rl("minecraft", "sweet_berries"), Rarity.UNCOMMON);

    public static final DeferredItem<GuWormItem> HEAVENLY_ESSENCE_TREASURE_LOTUS = registerGu("heavenly_essence_treasure_lotus",
            CultivationRank.RANK_3, GuPath.HEAVEN, GuCategory.CULTIVATION, "treasure_lotus_bloom",
            rl("guzhenren", "primeval_stone"), Rarity.EPIC);

    // ==================== GIAI ĐOẠN 2B: XÁ LỢI & CỔ TRÙNG TAM -> NGŨ CHUYỂN ĐỈNH PHONG ====================
    public static final DeferredItem<GuWormItem> WHITE_SILVER_RELIC_GU = registerGu("white_silver_relic_gu",
            CultivationRank.RANK_3, GuPath.HEAVEN, GuCategory.CULTIVATION, "relic_rank_3",
            rl("guzhenren", "primeval_stone"), Rarity.RARE);

    public static final DeferredItem<GuWormItem> YELLOW_GOLD_RELIC_GU = registerGu("yellow_gold_relic_gu",
            CultivationRank.RANK_4, GuPath.HEAVEN, GuCategory.CULTIVATION, "relic_rank_4",
            rl("guzhenren", "primeval_stone"), Rarity.EPIC);

    public static final DeferredItem<GuWormItem> PURPLE_CRYSTAL_RELIC_GU = registerGu("purple_crystal_relic_gu",
            CultivationRank.RANK_5, GuPath.HEAVEN, GuCategory.CULTIVATION, "relic_rank_5",
            rl("guzhenren", "primeval_stone"), Rarity.EPIC);

    // Lực Đạo Tứ - Ngũ Chuyển
    public static final DeferredItem<GuWormItem> BITTER_STRENGTH_GU = registerGu("bitter_strength_gu",
            CultivationRank.RANK_4, GuPath.STRENGTH, GuCategory.ATTACK, "bitter_strength_burst",
            rl("guzhenren", "beast_tendon"), Rarity.RARE);

    public static final DeferredItem<GuWormItem> SELF_RELIANCE_GU = registerGu("self_reliance_gu",
            CultivationRank.RANK_4, GuPath.STRENGTH, GuCategory.HEALING, "self_reliance_heal",
            rl("guzhenren", "beast_tendon"), Rarity.RARE);

    public static final DeferredItem<GuWormItem> PULLING_MOUNTAIN_GU = registerGu("pulling_mountain_gu",
            CultivationRank.RANK_5, GuPath.STRENGTH, GuCategory.ATTACK, "pulling_mountain_crush",
            rl("guzhenren", "beast_tendon"), Rarity.EPIC);

    // Huyết Đạo Tứ - Ngũ Chuyển
    public static final DeferredItem<GuWormItem> BLOOD_QI_GU = registerGu("blood_qi_gu",
            CultivationRank.RANK_4, GuPath.BLOOD, GuCategory.ATTACK, "blood_qi_nova",
            rl("guzhenren", "blood_essence"), Rarity.RARE);

    public static final DeferredItem<GuWormItem> BLOOD_MOON_GU = registerGu("blood_moon_gu",
            CultivationRank.RANK_4, GuPath.BLOOD, GuCategory.ATTACK, "blood_moon_crescent",
            rl("guzhenren", "blood_essence"), Rarity.RARE);

    public static final DeferredItem<GuWormItem> BLOOD_SEA_ANCESTRAL_GU = registerGu("blood_sea_ancestral_gu",
            CultivationRank.RANK_5, GuPath.BLOOD, GuCategory.ATTACK, "blood_sea_vortex",
            rl("guzhenren", "blood_essence"), Rarity.EPIC);

    // Nguyệt / Phòng Ngự / Không Gian / Viêm / Băng Tứ - Ngũ Chuyển
    public static final DeferredItem<GuWormItem> CRIMSON_MOON_GU = registerGu("crimson_moon_gu",
            CultivationRank.RANK_4, GuPath.MOON, GuCategory.ATTACK, "crimson_moon_fan",
            rl("guzhenren", "moon_orchid_petal"), Rarity.RARE);

    public static final DeferredItem<GuWormItem> GOLDEN_BELL_SHIELD_GU = registerGu("golden_bell_shield_gu",
            CultivationRank.RANK_4, GuPath.EARTH, GuCategory.DEFENSE, "golden_bell_barrier",
            rl("minecraft", "gold_ingot"), Rarity.RARE);

    public static final DeferredItem<GuWormItem> FIXED_IMMORTAL_STAR_GU = registerGu("fixed_immortal_star_gu",
            CultivationRank.RANK_5, GuPath.SPACE, GuCategory.MOVEMENT, "star_anchor_teleport",
            rl("minecraft", "ender_pearl"), Rarity.EPIC);

    public static final DeferredItem<GuWormItem> DRAGON_FIRE_GU = registerGu("dragon_fire_gu",
            CultivationRank.RANK_4, GuPath.FIRE, GuCategory.ATTACK, "dragon_fire_breath",
            rl("minecraft", "blaze_powder"), Rarity.RARE);

    public static final DeferredItem<GuWormItem> BLIZZARD_CORE_GU = registerGu("blizzard_core_gu",
            CultivationRank.RANK_5, GuPath.ICE, GuCategory.ATTACK, "blizzard_cataclysm",
            rl("minecraft", "blue_ice"), Rarity.EPIC);

    // ==================== TRỨNG TRIỆU HỒI HOANG THÚ 3D ====================
    public static final DeferredItem<Item> LIGHTNING_WOLF_SPAWN_EGG = ITEMS.register("lightning_wolf_spawn_egg",
            () -> new net.neoforged.neoforge.common.DeferredSpawnEggItem(ModEntities.LIGHTNING_WOLF, 0x2E384E, 0x5AE1FF, new Item.Properties()));

    public static final DeferredItem<Item> ARMORED_BEAR_SPAWN_EGG = ITEMS.register("armored_bear_spawn_egg",
            () -> new net.neoforged.neoforge.common.DeferredSpawnEggItem(ModEntities.ARMORED_BEAR, 0x3E2E24, 0xB68A38, new Item.Properties()));

    public static final DeferredItem<Item> BLOOD_BAT_SPAWN_EGG = ITEMS.register("blood_bat_spawn_egg",
            () -> new net.neoforged.neoforge.common.DeferredSpawnEggItem(ModEntities.BLOOD_BAT, 0x34121C, 0xC81A2E, new Item.Properties()));

    private ModItems() {}

    private static DeferredItem<GuWormItem> registerGu(
            String name,
            CultivationRank rank,
            GuPath path,
            GuCategory category,
            String actionType,
            ResourceLocation feedItem,
            Rarity rarity
    ) {
        return ITEMS.register(name, () -> new GuWormItem(rank, path, category, actionType, feedItem, new Item.Properties().rarity(rarity)));
    }

    private static ResourceLocation rl(String namespace, String path) {
        return ResourceLocation.fromNamespaceAndPath(namespace, path);
    }

    public static void register(IEventBus eventBus) {
        ITEMS.register(eventBus);
    }
}
