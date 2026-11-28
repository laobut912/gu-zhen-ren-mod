package com.guzhenren.gametest;

import com.guzhenren.GuZhenRenMod;
import com.guzhenren.api.AptitudeGrade;
import com.guzhenren.api.CultivationRank;
import com.guzhenren.api.GuPath;
import com.guzhenren.api.SubStage;
import com.guzhenren.attachment.ApertureData;
import com.guzhenren.component.GuInstanceData;
import com.guzhenren.content.gu.GuActionEngine;
import com.guzhenren.content.killermove.KillerMoveEngine;
import com.guzhenren.content.refinement.RefinementEngine;
import com.guzhenren.data.AssembledKillerMove;
import com.guzhenren.event.ApertureEventHandler;
import com.guzhenren.registry.ModAttachments;
import com.guzhenren.registry.ModDataComponents;
import com.guzhenren.registry.ModDatapackRegistries;
import com.guzhenren.registry.ModItems;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.Optional;

/**
 * Bộ kiểm thử tự động tích hợp (NeoForge GameTest) xác minh toàn bộ cơ chế Cổ Chân Nhân trên Minecraft 1.21.1 thật.
 */
@GameTestHolder(GuZhenRenMod.MOD_ID)
@PrefixGameTestTemplate(false)
public class GuZhenRenGameTests {

    @GameTest(template = "empty_5x5")
    public static void datapackRegistriesLoadAllEntries(GameTestHelper helper) {
        var access = helper.getLevel().registryAccess();
        int guCount = access.registry(ModDatapackRegistries.GU_WORMS_KEY).map(r -> r.size()).orElse(0);
        int recipeCount = access.registry(ModDatapackRegistries.REFINEMENT_RECIPES_KEY).map(r -> r.size()).orElse(0);
        int killerMoveCount = access.registry(ModDatapackRegistries.KILLER_MOVES_KEY).map(r -> r.size()).orElse(0);

        if (guCount < 24) {
            throw new GameTestAssertException("Expected >= 24 Gu definitions, found " + guCount);
        }
        if (recipeCount < 12) {
            throw new GameTestAssertException("Expected >= 12 Refinement recipes, found " + recipeCount);
        }
        if (killerMoveCount < 4) {
            throw new GameTestAssertException("Expected >= 4 Killer Moves, found " + killerMoveCount);
        }
        helper.succeed();
    }

    @GameTest(template = "empty_5x5")
    public static void awakeningCultivationAndBloodSkullAptitude(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        ApertureData ap = ModAttachments.getAperture(player);

        // 1. Dùng Hy Vọng Cổ để Khai Khiếu
        ItemStack hopeGu = new ItemStack(ModItems.HOPE_GU.get());
        boolean awakened = GuActionEngine.activateGuStack(player, hopeGu, -1);
        if (!awakened || !ap.isAwakened() || ap.getRank() != CultivationRank.RANK_1) {
            throw new GameTestAssertException("Hope Gu failed to awaken player Aperture");
        }

        // 2. Test cải mệnh Tư Chất bằng Huyết Lô Cổ + Tinh Huyết
        ap.awakenWithGrade(AptitudeGrade.GRADE_D, helper.getLevel().random);
        ap.setRank(CultivationRank.RANK_3);
        ap.setCurrentEssence(ap.getMaxEssence());
        int oldApt = ap.getAptitudePercent();

        player.getInventory().add(new ItemStack(ModItems.BLOOD_ESSENCE.get(), 8));
        ItemStack bloodSkull = new ItemStack(ModItems.BLOOD_SKULL_GU.get());
        boolean upgraded = GuActionEngine.activateGuStack(player, bloodSkull, -1);
        if (!upgraded || ap.getAptitudePercent() != oldApt + 2) {
            throw new GameTestAssertException("Blood Skull Gu did not increase Aptitude Percent");
        }

        // 3. Test Thanh Đồng Xá Lợi Cổ đột phá tiểu cảnh giới
        ap.setRank(CultivationRank.RANK_1);
        ap.setSubStage(SubStage.INITIAL);
        ap.setCurrentEssence(ap.getMaxEssence());
        ItemStack relic = new ItemStack(ModItems.BRONZE_RELIC_GU.get());
        if (!GuActionEngine.activateGuStack(player, relic, -1) || ap.getSubStage() != SubStage.MIDDLE) {
            throw new GameTestAssertException("Bronze Relic Gu failed to advance minor SubStage");
        }

        helper.succeed();
    }

    @GameTest(template = "empty_5x5")
    public static void guNurtureAutoFeedAndVitalStarvationProtection(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        ApertureData ap = ModAttachments.getAperture(player);
        ap.awakenWithGrade(AptitudeGrade.GRADE_B, helper.getLevel().random);

        // Đặt Nguyệt Quang Cổ đói (50%) vào ô 0 và Cánh Hoa Lan Trăng vào Túi Nuôi Tự Động
        ItemStack moonGu = new ItemStack(ModItems.MOONLIGHT_GU.get());
        moonGu.set(ModDataComponents.GU_INSTANCE, new GuInstanceData(50.0f, 100.0f, false, 0));
        ap.getStoredGu().set(0, moonGu);
        ap.getFeedPouch().set(0, new ItemStack(ModItems.MOON_ORCHID_PETAL.get(), 2));

        ApertureEventHandler.tickGuHungerAndAutoFeed(player, ap);
        float fedHunger = ap.getStoredGu().get(0).getOrDefault(ModDataComponents.GU_INSTANCE, GuInstanceData.DEFAULT_TAMED).hunger();
        if (fedHunger <= 65.0f) {
            throw new GameTestAssertException("Auto-feed pouch failed to feed hungry Moonlight Gu, hunger=" + fedHunger);
        }

        // Đặt Cổ thường cạn kiệt độ no quá hạn -> phải chết đói thành Xác Cổ Trùng Khô
        ItemStack starvingGu = new ItemStack(ModItems.FIRE_SEED_GU.get());
        starvingGu.set(ModDataComponents.GU_INSTANCE, new GuInstanceData(0.0f, 100.0f, false, 1200));
        ap.getStoredGu().set(1, starvingGu);
        ApertureEventHandler.tickGuHungerAndAutoFeed(player, ap);
        if (!ap.getStoredGu().get(1).isEmpty()) {
            throw new GameTestAssertException("Non-vital starving Gu should have died");
        }

        helper.succeed();
    }

    @GameTest(template = "empty_5x5")
    public static void canonicalAndModularKillerMovesAndDaoMarks(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        ApertureData ap = ModAttachments.getAperture(player);
        ap.awakenWithGrade(AptitudeGrade.GRADE_A, helper.getLevel().random);
        ap.setRank(CultivationRank.RANK_3);
        ap.setCurrentEssence(ap.getMaxEssence());

        // Kiểm tra cộng hưởng & bài xích Đạo Ngân
        ap.addDaoMarks(GuPath.STRENGTH, 40);
        float strengthMult = ap.computePathPowerMultiplier(GuPath.STRENGTH);
        float fireConflictMult = ap.computePathPowerMultiplier(GuPath.FIRE);
        if (strengthMult <= 1.3f || fireConflictMult >= 1.0f) {
            throw new GameTestAssertException("Dao Mark resonance/conflict calculation invalid: str=" + strengthMult + ", fire=" + fireConflictMult);
        }

        // Lắp ghép Sát Chiêu chuẩn nguyên tác: Nguyệt Toàn Loạn Vũ (Whirling Moon + Moonlight + Moon Shadow)
        ap.getStoredGu().set(0, new ItemStack(ModItems.WHIRLING_MOON_GU.get()));
        ap.getStoredGu().set(1, new ItemStack(ModItems.MOONLIGHT_GU.get()));
        ap.getStoredGu().set(2, new ItemStack(ModItems.MOON_SHADOW_GU.get()));

        Optional<AssembledKillerMove> canonical = KillerMoveEngine.assembleFromAperture(player, 0, List.of(1, 2));
        if (canonical.isEmpty() || canonical.get().matchedRecipeId() == null) {
            throw new GameTestAssertException("Failed to assemble canonical Moon Blade Storm killer move");
        }
        if (!KillerMoveEngine.castSelectedKillerMove(player)) {
            throw new GameTestAssertException("Failed to cast assembled canonical Killer Move");
        }

        // Lắp ghép Sát Chiêu tự chế Modular: Hỏa Chủng Cổ + Bạch Ngọc Cổ
        ap.setCurrentEssence(ap.getMaxEssence());
        ap.getStoredGu().set(3, new ItemStack(ModItems.FIRE_SEED_GU.get()));
        ap.getStoredGu().set(4, new ItemStack(ModItems.WHITE_JADE_GU.get()));
        Optional<AssembledKillerMove> modular = KillerMoveEngine.assembleFromAperture(player, 3, List.of(4));
        if (modular.isEmpty() || modular.get().matchedRecipeId() != null) {
            throw new GameTestAssertException("Failed to synthesize Modular Killer Move");
        }

        // Thử Hợp Luyện Cổ (Vital Gu luôn bảo toàn mạng dù lỡ thất bại, thành công thì nâng cấp thành Huyết Nhận Cổ)
        ap.setCurrentEssence(ap.getMaxEssence());
        ItemStack bloodMark = new ItemStack(ModItems.BLOOD_MARK_GU.get());
        bloodMark.set(ModDataComponents.GU_INSTANCE, new GuInstanceData(100.0f, 100.0f, true, 0));
        ap.getStoredGu().set(5, bloodMark);
        player.getInventory().add(new ItemStack(ModItems.BLOOD_ESSENCE.get(), 4));
        player.getInventory().add(new ItemStack(net.minecraft.world.item.Items.IRON_SWORD, 1));

        RefinementEngine.executeRefinement(player, ResourceLocation.fromNamespaceAndPath(GuZhenRenMod.MOD_ID, "refine_blood_blade"));
        if (ap.getStoredGu().get(5).isEmpty()) {
            throw new GameTestAssertException("Vital Gu should never be destroyed even if refinement fails!");
        }

        helper.succeed();
    }

    @GameTest(template = "empty_5x5")
    public static void apertureContainerMenuDragDropAndVitalLock(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        ApertureData ap = ModAttachments.getAperture(player);
        ap.awakenWithGrade(AptitudeGrade.GRADE_B, helper.getLevel().random);

        // Đặt Nguyệt Quang Cổ vào ô Hotbar #0 và Cánh Hoa Lan Trăng vào ô Hotbar #1
        player.getInventory().setItem(0, new ItemStack(ModItems.MOONLIGHT_GU.get()));
        player.getInventory().setItem(1, new ItemStack(ModItems.MOON_ORCHID_PETAL.get(), 6));

        com.guzhenren.menu.ApertureMenu menu = new com.guzhenren.menu.ApertureMenu(1, player.getInventory(), 0);

        // Hotbar #0 nằm ở slot index 41 (8 Gu + 6 Feed + 27 MainInv = 41)
        menu.quickMoveStack(player, 41);
        if (!ap.getStoredGu().get(0).is(ModItems.MOONLIGHT_GU.get())) {
            throw new GameTestAssertException("Shift-click GuWormItem did not move into Aperture Slot 0");
        }
        if (ap.findVitalGuSlot().isEmpty()) {
            throw new GameTestAssertException("First refined Gu moved into Aperture should auto-bind as Vital Gu");
        }

        // Bản Mệnh Cổ phải được khóa không cho nhấc nhầm ra ngoài
        if (!menu.quickMoveStack(player, 0).isEmpty()) {
            throw new GameTestAssertException("Vital Gu should be locked from accidental quickMove removal");
        }

        // Hotbar #1 (index 42) chứa Cánh Hoa Lan Trăng -> Shift-Click phải bay thẳng vào Túi Nuôi Tự Động (slot 8)
        menu.quickMoveStack(player, 42);
        if (ap.getFeedPouch().get(0).getCount() != 6) {
            throw new GameTestAssertException("Shift-click food item did not move into Auto-Feed Pouch");
        }

        // Chuyển sang Tab 1 (Hợp Luyện Cổ) -> Các slot Không Khiếu phải ẩn isActive() == false để không chắn chuột
        menu.clickMenuButton(player, 1);
        if (menu.getActiveTab() != 1 || menu.getSlot(0).isActive()) {
            throw new GameTestAssertException("Switching ApertureMenu to Tab 1 did not deactivate Tab 0 slots");
        }

        helper.succeed();
    }

    @GameTest(template = "empty_5x5")
    public static void rank5PeakAndSignatureGu(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        ApertureData ap = ModAttachments.getAperture(player);
        ap.awakenWithGrade(AptitudeGrade.GRADE_A, helper.getLevel().random);
        ap.setRank(CultivationRank.RANK_5);
        ap.setSubStage(SubStage.UPPER);
        ap.setCurrentEssence(ap.getMaxEssence());

        // Dùng Tử Tinh Xá Lợi Cổ (Ngũ Chuyển) đột phá tức thì lên Ngũ Chuyển Đỉnh Phong
        ap.getStoredGu().set(0, new ItemStack(ModItems.PURPLE_CRYSTAL_RELIC_GU.get()));
        if (!GuActionEngine.activateSlot(player, 0)) {
            throw new GameTestAssertException("Purple Crystal Relic Gu failed to activate at Rank 5 Upper");
        }
        if (ap.getRank() != CultivationRank.RANK_5 || ap.getSubStage() != SubStage.PEAK) {
            throw new GameTestAssertException("Expected Rank 5 Peak after Purple Crystal Relic Gu, got " + ap.getRank() + "/" + ap.getSubStage());
        }

        // Kích hoạt Bạt Sơn Cổ (Ngũ Chuyển Lực Đạo) và Cố Định Tinh Quang Cổ (đánh dấu tọa độ)
        ap.setCurrentEssence(ap.getMaxEssence());
        ap.getStoredGu().set(1, new ItemStack(ModItems.PULLING_MOUNTAIN_GU.get()));
        if (!GuActionEngine.activateSlot(player, 1)) {
            throw new GameTestAssertException("Pulling Mountain Gu (Rank 5) failed to activate");
        }

        ap.setCurrentEssence(ap.getMaxEssence());
        ap.getStoredGu().set(2, new ItemStack(ModItems.FIXED_IMMORTAL_STAR_GU.get()));
        if (!GuActionEngine.activateSlot(player, 2)) {
            throw new GameTestAssertException("Fixed Starlight Gu failed to set star anchor");
        }
        if (!player.getPersistentData().getBoolean("guzhenren_star_set")) {
            throw new GameTestAssertException("Star anchor NBT flag not set after Fixed Starlight Gu activation");
        }

        helper.succeed();
    }

    @GameTest(template = "empty_5x5")
    public static void openWorldEcologySystems(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        ApertureData ap = ModAttachments.getAperture(player);
        ap.awakenWithGrade(AptitudeGrade.GRADE_A, helper.getLevel().random);
        ap.setRank(CultivationRank.RANK_3);

        // 1. Bắt Cổ Trùng Hoang Dã (WildGuEntity)
        var wild = com.guzhenren.registry.ModEntities.WILD_GU.get().create(helper.getLevel());
        if (wild == null) {
            throw new GameTestAssertException("Failed to create WildGuEntity");
        }
        wild.setGuStack(new ItemStack(ModItems.MOONLIGHT_GU.get()));
        helper.getLevel().addFreshEntity(wild);
        if (!wild.captureBy(player, helper.getLevel())) {
            throw new GameTestAssertException("Rank 3 cultivator should capture Rank 1 WildGuEntity with 100% chance");
        }
        boolean foundWild = player.getInventory().items.stream().anyMatch(s ->
                s.is(ModItems.MOONLIGHT_GU.get())
                        && !s.getOrDefault(ModDataComponents.GU_INSTANCE, GuInstanceData.DEFAULT_TAMED).isFullyRefined());
        if (!foundWild) {
            throw new GameTestAssertException("Captured Wild Gu should enter player inventory unrefined (0%)");
        }

        // 2. Thương Nhân Cổ Sư (CaravanMerchantEntity) có giao dịch Nguyên Thạch
        var merchant = com.guzhenren.registry.ModEntities.CARAVAN_MERCHANT.get().create(helper.getLevel());
        if (merchant == null || merchant.getOffers().isEmpty()) {
            throw new GameTestAssertException("CaravanMerchantEntity should populate Primeval Stone trade offers");
        }

        // 3. Thăng cấp Vạn Thú Vương (Tier 3) có Cổ Hoang Dã ký sinh & tăng máu
        var zombie = net.minecraft.world.entity.EntityType.ZOMBIE.create(helper.getLevel());
        if (zombie == null) {
            throw new GameTestAssertException("Failed to create test Zombie");
        }
        double baseHp = zombie.getMaxHealth();
        com.guzhenren.event.WorldEcologyHandler.promoteToBeastKing(zombie, 3);
        if (zombie.getPersistentData().getInt(com.guzhenren.event.WorldEcologyHandler.TAG_BEAST_KING_TIER) != 3
                || zombie.getMaxHealth() <= baseHp * 4.0) {
            throw new GameTestAssertException("Beast King Tier 3 promotion did not apply NBT tag or HP boost");
        }

        helper.succeed();
    }

    @GameTest(template = "empty_5x5")
    public static void gradeDPrimevalStoneAssistRefinement(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        ApertureData ap = ModAttachments.getAperture(player);
        // Tư chất Đinh Đẳng (~20-39 CN) ở Ngũ Chuyển vẫn phải luyện hóa & hợp luyện được nhờ quy đổi + Nguyên Thạch hỗ trợ!
        ap.awakenWithGrade(AptitudeGrade.GRADE_D, helper.getLevel().random);
        ap.setRank(CultivationRank.RANK_5);
        ap.setSubStage(SubStage.PEAK);
        ap.setCurrentEssence(ap.getMaxEssence());

        // 1. Luyện hóa Cổ Ngũ Chuyển hoang dã (tốn ~10 CN cùng Chuyển -> Đinh Đẳng luyện ngon lành!)
        ItemStack wildR5 = new ItemStack(ModItems.PULLING_MOUNTAIN_GU.get());
        wildR5.set(ModDataComponents.GU_INSTANCE, GuInstanceData.WILD_CAPTURED);
        ap.getStoredGu().set(0, wildR5);
        if (!RefinementEngine.refineWildGuInSlot(player, 0)) {
            throw new GameTestAssertException("Grade D Rank 5 cultivator should be able to refine same-rank Wild Gu!");
        }

        // 2. Hợp Luyện Cổ Phương tốn 68 CN (> maxEssence 39 của Đinh Đẳng) bằng Nguyên Thạch hỗ trợ + Phụ Cổ trong Không Khiếu!
        ap.setCurrentEssence(ap.getMaxEssence());
        ap.unlockRecipe(ResourceLocation.fromNamespaceAndPath(GuZhenRenMod.MOD_ID, "refine_pulling_mountain"));
        ItemStack primary = new ItemStack(ModItems.BITTER_STRENGTH_GU.get());
        primary.set(ModDataComponents.GU_INSTANCE, new GuInstanceData(100f, 100f, true, 0));
        ap.getStoredGu().set(1, primary);
        // Đặt Phụ Cổ (Toàn Lực Dĩ Phó Cổ) ngay trong Không Khiếu (ô 2)
        ap.getStoredGu().set(2, new ItemStack(ModItems.ALL_OUT_EFFORT_GU.get()));
        player.getInventory().add(new ItemStack(ModItems.BEAST_TENDON.get(), 2));
        player.getInventory().add(new ItemStack(net.minecraft.world.item.Items.OBSIDIAN, 2));
        player.getInventory().add(new ItemStack(ModItems.PRIMEVAL_STONE.get(), 6));

        int stonesBefore = player.getInventory().countItem(ModItems.PRIMEVAL_STONE.get());
        RefinementEngine.executeRefinement(player, ResourceLocation.fromNamespaceAndPath(GuZhenRenMod.MOD_ID, "refine_pulling_mountain"));
        int stonesAfter = player.getInventory().countItem(ModItems.PRIMEVAL_STONE.get());
        if (stonesAfter >= stonesBefore) {
            throw new GameTestAssertException("Expected Primeval Stones to be consumed to cover essence deficit for Grade D cultivator!");
        }

        helper.succeed();
    }

    @GameTest(template = "empty_5x5")
    public static void bodyModifiersPersistAcrossRespawn(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        ApertureData ap = ModAttachments.getAperture(player);
        ap.awakenWithGrade(AptitudeGrade.GRADE_B, helper.getLevel().random);
        ap.setCurrentEssence(ap.getMaxEssence());

        ap.getStoredGu().set(0, new ItemStack(ModItems.BLACK_BOAR_GU.get()));
        if (!GuActionEngine.activateSlot(player, 0)) {
            throw new GameTestAssertException("Black Boar Gu failed to imprint");
        }
        if (!ap.hasBodyModifier("black_boar")) {
            throw new GameTestAssertException("ApertureData did not record black_boar modifier");
        }

        // Giả lập hồi sinh: xoá hết AttributeModifier trên player rồi gọi reapplyBodyModifiers
        var atkAttr = player.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE);
        if (atkAttr == null) throw new GameTestAssertException("Missing ATTACK_DAMAGE attribute");
        ResourceLocation modId = ResourceLocation.fromNamespaceAndPath(GuZhenRenMod.MOD_ID, "black_boar_strength");
        atkAttr.removeModifier(modId);
        if (atkAttr.getModifier(modId) != null) {
            throw new GameTestAssertException("Failed to clear modifier for respawn simulation");
        }

        GuActionEngine.reapplyBodyModifiers(player);
        if (atkAttr.getModifier(modId) == null) {
            throw new GameTestAssertException("reapplyBodyModifiers did not restore black_boar_strength after respawn!");
        }

        helper.succeed();
    }

    @GameTest(template = "empty_5x5")
    public static void beamWallBlockingAndCuriosRefinementCheck(GameTestHelper helper) {
        // 1. Kiểm tra Cổ thụ động (Curios / Linh Liên) chỉ kích hoạt khi đã Luyện Hóa 100% và không suy yếu
        if (GuInstanceData.WILD_CAPTURED.isPassiveActive()) {
            throw new GameTestAssertException("Unrefined wild Gu must NOT grant passive effects!");
        }
        if (new GuInstanceData(10.0f, 100.0f, false, 0).isPassiveActive()) {
            throw new GameTestAssertException("Weakened/starving Gu must NOT grant passive effects!");
        }
        if (!GuInstanceData.DEFAULT_TAMED.isPassiveActive()) {
            throw new GameTestAssertException("Refined healthy Gu should be active!");
        }

        // 2. Kiểm tra tường đá chặn tia Nguyệt Nhận (quái sau tường không mất máu)
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        var origin = helper.absolutePos(new net.minecraft.core.BlockPos(1, 1, 2));
        player.moveTo(origin.getX() + 0.5, origin.getY(), origin.getZ() + 0.5, -90.0f, 0.0f); // nhìn hướng +X

        // Đặt tường đá dày tại x=2, y=1..2, z=2
        helper.setBlock(2, 1, 2, net.minecraft.world.level.block.Blocks.STONE);
        helper.setBlock(2, 2, 2, net.minecraft.world.level.block.Blocks.STONE);

        // Đặt Zombie sau tường đá tại x=3, y=1, z=2
        var behindPos = helper.absolutePos(new net.minecraft.core.BlockPos(3, 1, 2));
        var zombie = net.minecraft.world.entity.EntityType.ZOMBIE.create(helper.getLevel());
        if (zombie == null) throw new GameTestAssertException("Failed to create Zombie");
        zombie.moveTo(behindPos.getX() + 0.5, behindPos.getY(), behindPos.getZ() + 0.5, 0f, 0f);
        helper.getLevel().addFreshEntity(zombie);
        float hpBefore = zombie.getHealth();

        GuActionEngine.fireCrescentBeam(player, helper.getLevel(), 10.0, 12.0f, true, net.minecraft.core.particles.ParticleTypes.END_ROD, 0.0f);
        if (zombie.getHealth() < hpBefore) {
            throw new GameTestAssertException("Crescent beam penetrated solid stone wall!");
        }

        helper.succeed();
    }

    @GameTest(template = "empty_5x5")
    public static void customWildBeastsAndKingScaling(GameTestHelper helper) {
        var wolf = com.guzhenren.registry.ModEntities.LIGHTNING_WOLF.get().create(helper.getLevel());
        var bear = com.guzhenren.registry.ModEntities.ARMORED_BEAR.get().create(helper.getLevel());
        var bat = com.guzhenren.registry.ModEntities.BLOOD_BAT.get().create(helper.getLevel());
        if (wolf == null || bear == null || bat == null) {
            throw new GameTestAssertException("Failed to create one of the 3 custom 3D Wild Beast entities");
        }

        com.guzhenren.event.WorldEcologyHandler.promoteToBeastKing(bear, 3);
        if (bear.getKingTier() != 3 || bear.getVisualScale() < 1.6f) {
            throw new GameTestAssertException("Armored Bear Myriad King should have kingTier=3 and scale>=1.6f");
        }
        String bearGu = bear.getPersistentData().getString(com.guzhenren.event.WorldEcologyHandler.TAG_PARASITE_GU);
        if (!bearGu.contains("pulling_mountain") && !bearGu.contains("self_reliance")) {
            throw new GameTestAssertException("Tier 3 Armored Bear King should carry Strength-path Rank 4/5 Gu, got: " + bearGu);
        }

        com.guzhenren.event.WorldEcologyHandler.promoteToBeastKing(bat, 2);
        String batGu = bat.getPersistentData().getString(com.guzhenren.event.WorldEcologyHandler.TAG_PARASITE_GU);
        if (!batGu.contains("blood_")) {
            throw new GameTestAssertException("Tier 2 Blood Bat King should carry Blood-path Gu, got: " + batGu);
        }

        helper.succeed();
    }
}
