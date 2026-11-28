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
}
