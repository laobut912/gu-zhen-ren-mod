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

    // ==================== KỲ THƯ & BẢO CỔ PHỤ KIỆN (CURIOS / PATCHOULI) ====================
    public static final DeferredItem<Item> REN_ZU_BOOK = ITEMS.register("ren_zu_book",
            () -> new com.guzhenren.content.item.RenZuBookItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));

    public static final DeferredItem<GuWormItem> FLOWER_CLOTH_BAG_GU = registerGu("flower_cloth_bag_gu",
            CultivationRank.RANK_1, GuPath.SPACE, GuCategory.CULTIVATION, "flower_bag_blessing",
            rl("minecraft", "sweet_berries"), Rarity.UNCOMMON);

    public static final DeferredItem<GuWormItem> HEAVENLY_ESSENCE_TREASURE_LOTUS = registerGu("heavenly_essence_treasure_lotus",
            CultivationRank.RANK_3, GuPath.HEAVEN, GuCategory.CULTIVATION, "treasure_lotus_bloom",
            rl("guzhenren", "primeval_stone"), Rarity.EPIC);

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
