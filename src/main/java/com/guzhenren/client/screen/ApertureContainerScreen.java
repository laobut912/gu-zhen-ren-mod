package com.guzhenren.client.screen;

import com.guzhenren.client.gui.JadeUi;
import com.guzhenren.api.GuPath;
import com.guzhenren.attachment.ApertureData;
import com.guzhenren.client.render.EssenceVisualPalette;
import com.guzhenren.compat.ldlib.GuZhenRenLDLibCompat;
import com.guzhenren.component.GuInstanceData;
import com.guzhenren.content.item.GuWormItem;
import com.guzhenren.data.AssembledKillerMove;
import com.guzhenren.data.GuRefinementRecipe;
import com.guzhenren.data.KillerMoveDefinition;
import com.guzhenren.menu.ApertureMenu;
import com.guzhenren.network.ApertureActionPayload;
import com.guzhenren.registry.*;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.*;

/**
 * Màn hình Nội Thị Không Khiếu [K] — bảng Ngọc Thạch 320 x 228 chuẩn pixel 1:1.
 *
 * - Nền `aperture_tablet.png` đúng 320x228 (viền đồng 7px), mọi nội dung nằm trong vùng an toàn >= 10px.
 * - Tab, nút, bảng phụ vẽ bằng {@link JadeUi} (fill) nên luôn khít ở mọi kích thước, mọi GUI Scale.
 * - Tổng chiều cao kể cả dải tab = 244px  →  vừa màn 1080p ở GUI Scale 4 (270px).
 * - Tích hợp nút mở LDLib2 Linh Giám khi cài kèm LowDragLib 2.
 */
public class ApertureContainerScreen extends AbstractContainerScreen<ApertureMenu> {
    private static final int TAB_H = 16;
    private static final int TAB_W = 80;
    private static final int TAB_X0 = 10;
    private static final int TAB_STEP = 82;

    // Cột nút Tab 0
    private static final int BTN_X = 222;
    private static final int BTN_Y = 38;
    private static final int BTN_W = 88;
    private static final int BTN_H = 18;
    private static final int BTN_STEP = 21;

    // Tab 1: danh sách Cổ Phương & bảng Đỉnh Lô
    private static final int LIST_X = 10;
    private static final int LIST_Y = 22;
    private static final int LIST_W = 120;
    private static final int LIST_ROW_H = 24;
    private static final int LIST_ROWS = 4;
    private static final int ALTAR_X = 136;
    private static final int ALTAR_Y = 10;
    private static final int ALTAR_W = 174;
    private static final int ALTAR_H = 116;

    // Tab 2: Sát Chiêu
    private static final int KM_X = 118;
    private static final int KM_W = 192;
    private static final int KM_LIST_Y = 88;
    private static final int KM_ROW_H = 12;
    private static final int KM_ROW_STEP = 13;
    private static final int KM_ROW_W = 174;

    private record CustomButtonRect(int x, int y, int w, int h, Component label, List<Component> tooltip, Runnable onClick, boolean goldenGlow) {
        boolean contains(double mx, double my) {
            return mx >= x && mx < x + w && my >= y && my < y + h;
        }
    }

    private int selectedGuSlot = 0;
    private int selectedRecipeIndex = 0;
    private int recipeScrollOffset = 0;
    private int recipeRankFilter = 0; // 0=Tất cả, 1=Chuyển 1-2, 2=Chuyển 3, 3=Chuyển 4-5
    private int supportBitmask = 0;

    // Cache tối ưu FPS: không sort Cổ Phương, không quét block 405 ô, không dựng lại nút ở 60-144 FPS!
    private List<GuRefinementRecipe> cachedAllRecipes = List.of();
    private List<GuRefinementRecipe> cachedFilteredRecipes = List.of();
    private boolean cachedNearAltar = false;
    private boolean lastReadyBreak = false;
    private int tickCounter = 0;

    private final List<CustomButtonRect> actionButtons = new ArrayList<>();
    private ItemStack hoveredVirtualItem = ItemStack.EMPTY;
    private List<Component> hoveredCustomTooltip = null;

    public ApertureContainerScreen(ApertureMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = JadeUi.TABLET_W;
        this.imageHeight = JadeUi.TABLET_H;
        this.inventoryLabelX = ApertureMenu.PLAYER_INV_X;
        this.inventoryLabelY = 133;
    }

    @Override
    protected void init() {
        super.init();
        // Căn giữa theo chiều dọc TÍNH CẢ dải tab phía trên để tab không bao giờ tràn khỏi mép màn hình
        this.topPos = Math.max(TAB_H, (this.height - this.imageHeight + TAB_H) / 2);
        refreshRecipeCache();
        Player player = Minecraft.getInstance().player;
        if (player != null) {
            cachedNearAltar = scanNearAltarClient(player);
            lastReadyBreak = ModAttachments.getAperture(player).getWallProgress() >= 99.9f;
        }
        rebuildActionButtons();
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        tickCounter++;
        Player player = Minecraft.getInstance().player;
        if (player == null) return;
        ApertureData ap = ModAttachments.getAperture(player);
        boolean readyBreak = ap.getWallProgress() >= 99.9f;
        if (readyBreak != lastReadyBreak) {
            lastReadyBreak = readyBreak;
            rebuildActionButtons();
        }
        if (tickCounter % 10 == 0) {
            cachedNearAltar = scanNearAltarClient(player);
            if (menu.getActiveTab() == 1) {
                rebuildActionButtons();
            }
        }
    }

    private void switchTab(int tab) {
        if (this.minecraft != null && this.minecraft.gameMode != null) {
            this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, tab);
        }
        this.menu.setActiveTab(tab);
        rebuildActionButtons();
    }

    private void setRecipeRankFilter(int filter) {
        this.recipeRankFilter = Math.clamp(filter, 0, 3);
        this.selectedRecipeIndex = 0;
        this.recipeScrollOffset = 0;
        applyRecipeFilter();
        rebuildActionButtons();
    }

    private void refreshRecipeCache() {
        Player player = Minecraft.getInstance().player;
        if (player == null) {
            cachedAllRecipes = List.of();
        } else {
            cachedAllRecipes = player.registryAccess().registry(ModDatapackRegistries.REFINEMENT_RECIPES_KEY)
                    .map(reg -> reg.stream()
                            .sorted(Comparator.comparingInt((GuRefinementRecipe r) -> r.minRank().getLevel())
                                    .thenComparing(r -> r.id().toString()))
                            .toList())
                    .orElse(List.of());
        }
        applyRecipeFilter();
    }

    private void applyRecipeFilter() {
        if (recipeRankFilter == 0) {
            cachedFilteredRecipes = cachedAllRecipes;
            return;
        }
        cachedFilteredRecipes = cachedAllRecipes.stream().filter(r -> {
            int lv = r.minRank().getLevel();
            return switch (recipeRankFilter) {
                case 1 -> lv <= 2;
                case 2 -> lv == 3;
                default -> lv >= 4;
            };
        }).toList();
    }

    private void rebuildActionButtons() {
        actionButtons.clear();
        int tab = menu.getActiveTab();
        Player player = Minecraft.getInstance().player;
        ApertureData ap = player != null ? ModAttachments.getAperture(player) : new ApertureData();

        if (ModList.get().isLoaded("ldlib2")) {
            actionButtons.add(new CustomButtonRect(
                    leftPos + imageWidth - 10 - 52, topPos - TAB_H + 2, 52, TAB_H - 2,
                    Component.literal("✦ LDLib2"),
                    List.of(Component.literal("Mở Linh Giám Không Khiếu (LDLib2 Yoga UI)").withStyle(ChatFormatting.AQUA)),
                    GuZhenRenLDLibCompat::openLDLibInspector,
                    false
            ));
        }

        if (tab == 0) {
            int bx = leftPos + BTN_X;
            int by = topPos + BTN_Y;
            int bw = BTN_W;
            int bh = BTN_H;

            boolean readyBreak = ap.getWallProgress() >= 99.9f;
            actionButtons.add(new CustomButtonRect(
                    bx, by, bw, bh,
                    Component.translatable(readyBreak ? "screen.guzhenren.btn_breakthrough_now" : "screen.guzhenren.btn_cultivate_short"),
                    List.of(
                            Component.translatable("tooltip.guzhenren.btn_cultivate_title").withStyle(ChatFormatting.GOLD),
                            Component.translatable("tooltip.guzhenren.btn_cultivate_desc").withStyle(ChatFormatting.GRAY)
                    ),
                    () -> sendAction(ApertureActionPayload.ACTION_CULTIVATE_OR_BREAKTHROUGH, 0, 0, Optional.empty()),
                    readyBreak
            ));

            actionButtons.add(new CustomButtonRect(
                    bx, by + BTN_STEP, bw, bh,
                    Component.translatable("screen.guzhenren.btn_feed_gu"),
                    List.of(
                            Component.translatable("tooltip.guzhenren.btn_feed_title").withStyle(ChatFormatting.GREEN),
                            Component.translatable("tooltip.guzhenren.btn_feed_desc").withStyle(ChatFormatting.GRAY)
                    ),
                    () -> sendAction(ApertureActionPayload.ACTION_FEED_SLOT, selectedGuSlot, 0, Optional.empty()),
                    false
            ));

            actionButtons.add(new CustomButtonRect(
                    bx, by + BTN_STEP * 2, bw, bh,
                    Component.translatable("screen.guzhenren.btn_refine_short"),
                    List.of(
                            Component.translatable("tooltip.guzhenren.btn_refine_wild_title").withStyle(ChatFormatting.LIGHT_PURPLE),
                            Component.translatable("tooltip.guzhenren.btn_refine_wild_desc").withStyle(ChatFormatting.GRAY)
                    ),
                    () -> sendAction(ApertureActionPayload.ACTION_REFINE_WILD_SLOT, selectedGuSlot, 0, Optional.empty()),
                    false
            ));

            actionButtons.add(new CustomButtonRect(
                    bx, by + BTN_STEP * 3, bw, bh,
                    Component.translatable("screen.guzhenren.btn_vital_short"),
                    List.of(
                            Component.translatable("tooltip.guzhenren.btn_vital_title").withStyle(ChatFormatting.GOLD),
                            Component.translatable("tooltip.guzhenren.btn_vital_desc").withStyle(ChatFormatting.GRAY)
                    ),
                    () -> sendAction(ApertureActionPayload.ACTION_BIND_VITAL_SLOT, selectedGuSlot, 0, Optional.empty()),
                    false
            ));
        } else if (tab == 1) {
            List<Component> refineTip = buildRefineButtonTooltip(player, ap);
            actionButtons.add(new CustomButtonRect(
                    leftPos + ALTAR_X + 6, topPos + ALTAR_Y + ALTAR_H - 6 - BTN_H, ALTAR_W - 12, BTN_H,
                    Component.translatable("screen.guzhenren.btn_execute_refine"),
                    refineTip,
                    () -> {
                        if (!cachedFilteredRecipes.isEmpty()) {
                            GuRefinementRecipe rec = cachedFilteredRecipes.get(Math.clamp(selectedRecipeIndex, 0, cachedFilteredRecipes.size() - 1));
                            sendAction(ApertureActionPayload.ACTION_EXECUTE_REFINEMENT, 0, 0, Optional.of(rec.id()));
                        }
                    },
                    true
            ));
        } else if (tab == 2) {
            actionButtons.add(new CustomButtonRect(
                    leftPos + KM_X, topPos + 52, KM_W, BTN_H,
                    Component.translatable("screen.guzhenren.btn_assemble_killermove"),
                    List.of(Component.translatable("tooltip.guzhenren.btn_assemble_desc").withStyle(ChatFormatting.GRAY)),
                    () -> sendAction(ApertureActionPayload.ACTION_ASSEMBLE_KILLER_MOVE, selectedGuSlot, supportBitmask, Optional.empty()),
                    true
            ));
        }
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        hoveredVirtualItem = ItemStack.EMPTY;
        hoveredCustomTooltip = null;

        Player player = Minecraft.getInstance().player;
        if (player == null) return;
        ApertureData ap = ModAttachments.getAperture(player);

        float animSeconds = (player.tickCount + partialTick) / 20.0f;

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();

        // 1. Dải tab hoành phi (vẽ trước để mép dưới tab đang mở hòa vào viền bảng)
        renderTopTabs(graphics, mouseX, mouseY);

        // 2. Bảng Ngọc Thạch 320x228 — blit nguyên bản 1:1
        JadeUi.blitNative(graphics, JadeUi.TABLET, leftPos, topPos, imageWidth, imageHeight);

        // Tab đang mở "nối" vào bảng: xoá viền trên ngay dưới tab
        int active = menu.getActiveTab();
        int atx = leftPos + TAB_X0 + active * TAB_STEP;
        graphics.fill(atx + 2, topPos, atx + TAB_W - 2, topPos + 2, 0xFF1C463D);

        // Kim tuyến phân cách nửa trên / nửa dưới
        JadeUi.divider(graphics, leftPos + 10, leftPos + imageWidth - 10, topPos + 129);

        // 3. Nửa dưới: Hành trang + 2 cột thông tin
        renderLowerInventoryAndFlanks(graphics, player, ap, mouseX, mouseY);

        // 4. Nửa trên theo tab
        if (active == 0) {
            renderApertureTab(graphics, player, ap, animSeconds, mouseX, mouseY);
        } else if (active == 1) {
            renderRefinementTab(graphics, player, ap, mouseX, mouseY);
        } else {
            renderKillerMoveTab(graphics, player, ap, animSeconds, mouseX, mouseY);
        }

        // 5. Nút
        renderCustomButtons(graphics, mouseX, mouseY);
    }

    private int tabY(int i) {
        return i == menu.getActiveTab() ? topPos - TAB_H : topPos - TAB_H + 3;
    }

    private void renderTopTabs(GuiGraphics graphics, int mouseX, int mouseY) {
        String[] tabKeys = {
                "screen.guzhenren.tab_aperture",
                "screen.guzhenren.tab_refinement",
                "screen.guzhenren.tab_killermove"
        };
        int active = menu.getActiveTab();
        for (int i = 0; i < 3; i++) {
            int tx = leftPos + TAB_X0 + i * TAB_STEP;
            int ty = tabY(i);
            boolean isCurrent = (i == active);
            int th = topPos - ty + 2; // phủ xuống 2px dưới mép bảng
            boolean hovered = mouseX >= tx && mouseX < tx + TAB_W && mouseY >= ty && mouseY < topPos;

            JadeUi.plaque(graphics, tx, ty, TAB_W, th, isCurrent, hovered && !isCurrent);
            int textColor = isCurrent ? 0xFFFFE082 : (hovered ? 0xFFFFFFFF : 0xFFAAB7B8);
            JadeUi.centeredText(graphics, this.font, Component.translatable(tabKeys[i]).getString(),
                    tx + TAB_W / 2, ty + 4, TAB_W - 10, textColor, true);
        }
    }

    private void renderLowerInventoryAndFlanks(GuiGraphics graphics, Player player, ApertureData ap, int mouseX, int mouseY) {
        // 27 ô túi đồ + 9 ô Hotbar — khung 18x18 nguyên bản bao đúng item 16x16
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                JadeUi.slot18(graphics,
                        leftPos + ApertureMenu.PLAYER_INV_X + col * 18,
                        topPos + ApertureMenu.PLAYER_INV_Y + row * 18);
            }
        }
        for (int col = 0; col < 9; col++) {
            JadeUi.slot18(graphics,
                    leftPos + ApertureMenu.PLAYER_INV_X + col * 18,
                    topPos + ApertureMenu.HOTBAR_Y);
        }

        int panelY = topPos + 132;
        int panelW = 65;
        int panelH = 87;
        int innerW = panelW - 8;

        // Cột Trái [10..75): Đạo Ngân
        int lx = leftPos + 10;
        JadeUi.inset(graphics, lx, panelY, panelW, panelH);
        JadeUi.header(graphics, this.font, "Đạo Ngân", lx + 4, panelY + 4, innerW);

        int rowY = panelY + 18;
        int shown = 0;
        for (Map.Entry<GuPath, Integer> e : ap.getAllDaoMarks().entrySet()) {
            if (e.getValue() > 0 && shown < 5) {
                GuPath path = e.getKey();
                int marks = e.getValue();
                graphics.fill(lx + 4, rowY + 2, lx + 8, rowY + 6, 0xFF000000 | path.getColor());
                String shortLine = Component.translatable(path.getTranslationKey()).getString() + ": " + marks;
                JadeUi.text(graphics, this.font, shortLine, lx + 11, rowY, panelW - 15, 0xFFD7BDE2, false);

                if (mouseX >= lx + 2 && mouseX < lx + panelW - 2 && mouseY >= rowY - 1 && mouseY < rowY + 10) {
                    float mult = ap.computePathPowerMultiplier(path);
                    float pen = ap.computeEssenceConflictPenalty(path);
                    hoveredCustomTooltip = List.of(
                            Component.translatable(path.getTranslationKey()).withStyle(ChatFormatting.GOLD),
                            Component.literal(String.format("Đạo Ngân khắc sâu: %d", marks)).withStyle(ChatFormatting.AQUA),
                            Component.literal(String.format("Uy lực Lưu Phái: %.0f%%", mult * 100f)).withStyle(ChatFormatting.GREEN),
                            Component.literal(String.format("Hệ số Chân Nguyên: %.0f%%", pen * 100f)).withStyle(ChatFormatting.YELLOW)
                    );
                }
                rowY += 11;
                shown++;
            }
        }
        if (shown == 0) {
            JadeUi.text(graphics, this.font, "Thuần khiết", lx + 4, rowY, innerW, 0xFF7F8C8D, false);
        }
        if (ap.getDemonicScore() > 0) {
            JadeUi.text(graphics, this.font, "Ma tính: " + ap.getDemonicScore(), lx + 4, panelY + panelH - 12, innerW, 0xFFE74C3C, false);
        }

        // Cột Phải [245..310): Chân Nguyên Hải
        int rx = leftPos + 245;
        JadeUi.inset(graphics, rx, panelY, panelW, panelH);
        JadeUi.header(graphics, this.font, "Chân Nguyên", rx + 4, panelY + 4, innerW);
        if (ap.isAwakened()) {
            var vis = EssenceVisualPalette.getEssenceVisual(ap.getRank(), ap.getEffectiveSubStage());
            JadeUi.text(graphics, this.font, Component.translatable(vis.nameTranslationKey()).getString(), rx + 4, panelY + 18, innerW, vis.crestColor(), false);
            JadeUi.text(graphics, this.font, String.format("%.0f / %.0f", ap.getCurrentEssence(), ap.getMaxEssence()), rx + 4, panelY + 31, innerW, 0xFFFFFFFF, false);

            // thanh Chân Nguyên mảnh
            float ratio = Math.clamp(ap.getCurrentEssence() / Math.max(1f, ap.getMaxEssence()), 0f, 1f);
            graphics.fill(rx + 4, panelY + 41, rx + 4 + innerW, panelY + 44, JadeUi.OUTLINE);
            graphics.fill(rx + 5, panelY + 42, rx + 5 + Math.round((innerW - 2) * ratio), panelY + 43, vis.crestColor());

            JadeUi.text(graphics, this.font, String.format("Bích: %.0f%%", ap.getWallProgress()), rx + 4, panelY + 48, innerW, 0xFF76D7EA, false);
            int stressCol = ap.getApertureStress() > 40f ? 0xFFE74C3C : 0xFFA9DFBF;
            JadeUi.text(graphics, this.font, String.format("Áp lực: %.0f%%", ap.getApertureStress()), rx + 4, panelY + 60, innerW, stressCol, false);
            if (ap.getLiquorBuffTicks() > 0) {
                JadeUi.text(graphics, this.font, "✦ Tửu Trùng", rx + 4, panelY + 72, innerW, 0xFFFFD54F, false);
            }
        } else {
            JadeUi.text(graphics, this.font, "Phàm Nhân", rx + 4, panelY + 24, innerW, 0xFF95A5A6, false);
        }
    }

    // ==================== TAB 0: NỘI THỊ KHÔNG KHIẾU ====================

    private void renderApertureTab(GuiGraphics graphics, Player player, ApertureData ap, float animSeconds, int mouseX, int mouseY) {
        int sphereCx = leftPos + ApertureMenu.SPHERE_CENTER_X;
        int sphereCy = topPos + ApertureMenu.SPHERE_CENTER_Y;
        int sphereRadius = 46;

        // Đế tròn đồng phía sau cầu
        EssenceVisualPalette.drawCircleFilled(graphics, sphereCx, sphereCy, sphereRadius + 4, JadeUi.OUTLINE);
        EssenceVisualPalette.drawCircleRing(graphics, sphereCx, sphereCy, sphereRadius + 3, 2, JadeUi.BRONZE);
        // 1. Cầu Không Khiếu sống động + mặt kính 93x93 (tâm pixel 46)
        EssenceVisualPalette.renderApertureSphere(graphics, sphereCx, sphereCy, sphereRadius, ap, animSeconds);
        JadeUi.blitNative(graphics, JadeUi.ORB_GLASS_SPHERE, sphereCx - sphereRadius, sphereCy - sphereRadius,
                sphereRadius * 2 + 1, sphereRadius * 2 + 1);

        // 8 ô Cổ trong lòng Không Khiếu
        for (int i = 0; i < ApertureData.GU_SLOTS; i++) {
            int sx = leftPos + ApertureMenu.getGuSlotX(i);
            int sy = topPos + ApertureMenu.getGuSlotY(i);
            ItemStack st = ap.getStoredGu().get(i);
            boolean isVital = !st.isEmpty() && st.getOrDefault(ModDataComponents.GU_INSTANCE, GuInstanceData.DEFAULT_TAMED).vitalGu();
            drawTexturedSlot(graphics, sx, sy, i == selectedGuSlot, isVital);
        }

        // 2. Đầu bảng: Cảnh Giới & Tư Chất trải ngang cột giữa + cột nút
        int hx = leftPos + 118;
        int hw = imageWidth - 10 - 118;
        if (!ap.isAwakened()) {
            graphics.drawString(this.font, "Chưa Khai Khiếu", hx, topPos + 12, 0xFFE74C3C, true);
            JadeUi.text(graphics, this.font, "Dùng Hy Vọng Cổ hoặc Linh Tuyền", hx, topPos + 24, hw, 0xFFBDC3C7, false);
        } else {
            var vis = EssenceVisualPalette.getEssenceVisual(ap.getRank(), ap.getEffectiveSubStage());
            String realmLine = Component.translatable(ap.getRank().getTranslationKey()).getString()
                    + " • " + Component.translatable(ap.getSubStage().getTranslationKey()).getString();
            JadeUi.text(graphics, this.font, realmLine, hx, topPos + 12, hw, vis.crestColor(), true);

            String aptLine = Component.translatable(ap.getAptitudeGrade().getTranslationKey()).getString()
                    + " (" + ap.getAptitudePercent() + "%) • "
                    + Component.translatable(EssenceVisualPalette.getWallMembraneTranslationKey(ap.getSubStage())).getString();
            JadeUi.text(graphics, this.font, aptLine, hx, topPos + 24, hw, 0xFFAED6F1, false);
        }
        graphics.fill(hx, topPos + 34, leftPos + imageWidth - 10, topPos + 35, 0x559A7D3A);

        // 3. Cột giữa [118..216): Ô Cổ đang chọn + Túi Nuôi
        int mx = leftPos + 118;
        int mw = BTN_X - 118 - 6;
        ItemStack sel = ap.getStoredGu().get(selectedGuSlot);
        if (!sel.isEmpty()) {
            GuInstanceData inst = sel.getOrDefault(ModDataComponents.GU_INSTANCE, GuInstanceData.DEFAULT_TAMED);
            JadeUi.text(graphics, this.font, "#" + (selectedGuSlot + 1) + " " + sel.getHoverName().getString(), mx, topPos + 40, mw, 0xFFFFF59D, false);
            String hStr = String.format("No %.0f%% • Luyện %.0f%%", inst.hunger(), inst.refinementProgress());
            JadeUi.text(graphics, this.font, hStr, mx, topPos + 52, mw, inst.isWeakened() ? 0xFFE74C3C : 0xFFA9DFBF, false);
        } else {
            JadeUi.text(graphics, this.font, "#" + (selectedGuSlot + 1) + " (Trống)", mx, topPos + 40, mw, 0xFF95A5A6, false);
            JadeUi.text(graphics, this.font, "Kéo Cổ vào lòng cầu", mx, topPos + 52, mw, 0xFF7F8C8D, false);
        }

        JadeUi.text(graphics, this.font, "Túi Nuôi Tự Động", mx, topPos + ApertureMenu.FEED_GRID_Y - 12, mw, 0xFFF39C12, false);
        for (int i = 0; i < ApertureData.FEED_POUCH_SLOTS; i++) {
            int col = i % 3;
            int row = i / 3;
            JadeUi.slot18(graphics,
                    leftPos + ApertureMenu.FEED_GRID_X + col * ApertureMenu.FEED_SPACING,
                    topPos + ApertureMenu.FEED_GRID_Y + row * ApertureMenu.FEED_SPACING);
        }
    }

    // ==================== TAB 1: ĐỈNH LÔ HỢP LUYỆN ====================

    private void renderRefinementTab(GuiGraphics graphics, Player player, ApertureData ap, int mouseX, int mouseY) {
        List<GuRefinementRecipe> recipes = cachedFilteredRecipes;
        int listX = leftPos + LIST_X;
        int listY = topPos + LIST_Y;
        int listH = LIST_ROWS * LIST_ROW_H + 4;

        JadeUi.text(graphics, this.font, "Cổ Phương", listX, topPos + 11, 46, JadeUi.TEXT_GOLD, true);
        // 4 nút lọc Chuyển số gọn nhẹ trên hàng tiêu đề [x = listX + 48 .. listX + 120]
        String[] filterLabels = {"Tất", "1-2", "3", "4-5"};
        for (int f = 0; f < 4; f++) {
            int fx = listX + 48 + f * 18;
            int fy = topPos + 10;
            boolean activeF = (recipeRankFilter == f);
            boolean hovF = mouseX >= fx && mouseX < fx + 17 && mouseY >= fy && mouseY < fy + 10;
            graphics.fill(fx, fy, fx + 17, fy + 10, activeF ? 0xEE245A4E : (hovF ? 0xCC1B4038 : 0xAA0C1917));
            graphics.renderOutline(fx, fy, 17, 10, activeF ? JadeUi.GOLD : 0xFF4A6B60);
            JadeUi.centeredText(graphics, this.font, filterLabels[f], fx + 8, fy + 1, 15, activeF ? 0xFFFFE082 : 0xFFBDC3C7, false);
        }

        JadeUi.inset(graphics, listX, listY, LIST_W, listH);

        int maxOffset = Math.max(0, recipes.size() - LIST_ROWS);
        recipeScrollOffset = Math.clamp(recipeScrollOffset, 0, maxOffset);

        for (int row = 0; row < LIST_ROWS; row++) {
            int idx = recipeScrollOffset + row;
            if (idx >= recipes.size()) break;

            GuRefinementRecipe rec = recipes.get(idx);
            boolean unlocked = !rec.requiresUnlock() || ap.getUnlockedRecipes().contains(rec.id());
            boolean selected = (idx == selectedRecipeIndex);
            int ry = listY + 2 + row * LIST_ROW_H;
            int rw = LIST_W - 8;
            boolean hovered = mouseX >= listX + 2 && mouseX < listX + 2 + rw && mouseY >= ry && mouseY < ry + LIST_ROW_H - 2;

            int bg = selected ? 0xCC1E3548 : (hovered ? 0x99162534 : 0x660E1620);
            int border = selected ? 0xFFFFD700 : 0xFF43586C;
            graphics.fill(listX + 2, ry, listX + 2 + rw, ry + LIST_ROW_H - 2, bg);
            graphics.renderOutline(listX + 2, ry, rw, LIST_ROW_H - 2, border);

            Item iconItem = unlocked ? BuiltInRegistries.ITEM.get(rec.resultGu()) : ModItems.GU_RECIPE_SCROLL.get();
            graphics.renderItem(new ItemStack(iconItem), listX + 5, ry + 3);

            String title = unlocked ? iconItem.getDescription().getString() : "??? Bí Truyền";
            JadeUi.text(graphics, this.font, title, listX + 24, ry + 3, rw - 24, unlocked ? 0xFFFFFFFF : 0xFFE74C3C, false);
            String rankTag = Component.translatable(rec.minRank().getTranslationKey()).getString();
            JadeUi.text(graphics, this.font, rankTag, listX + 24, ry + 12, rw - 24, 0xFF85C1E9, false);
        }

        if (recipes.size() > LIST_ROWS) {
            int trackH = LIST_ROWS * LIST_ROW_H;
            int thumbH = Math.max(16, trackH * LIST_ROWS / recipes.size());
            int thumbY = listY + 2 + Math.round((trackH - thumbH) * (recipeScrollOffset / (float) maxOffset));
            graphics.fill(listX + LIST_W - 5, listY + 2, listX + LIST_W - 2, listY + 2 + trackH, 0x66000000);
            graphics.fill(listX + LIST_W - 5, thumbY, listX + LIST_W - 2, thumbY + thumbH, 0xFFC8A24A);
        }

        // Bảng Trận Đồ Đỉnh Lô
        int dx = leftPos + ALTAR_X;
        int dy = topPos + ALTAR_Y;
        int dw = ALTAR_W;
        JadeUi.inset(graphics, dx, dy, dw, ALTAR_H);

        if (recipes.isEmpty()) return;
        GuRefinementRecipe rec = recipes.get(Math.clamp(selectedRecipeIndex, 0, recipes.size() - 1));
        boolean unlocked = !rec.requiresUnlock() || ap.getUnlockedRecipes().contains(rec.id());

        if (!unlocked) {
            JadeUi.centeredText(graphics, this.font, "Cổ Phương Chưa Giải Mã", dx + dw / 2, dy + 30, dw - 12, 0xFFE74C3C, true);
            JadeUi.centeredText(graphics, this.font, "Dùng Cổ Phương Trúc Giản hoặc Linh Cơ Cổ", dx + dw / 2, dy + 46, dw - 12, 0xFFBDC3C7, false);
            return;
        }

        Item primaryItem = BuiltInRegistries.ITEM.get(rec.primaryGu());
        Item resultItem = BuiltInRegistries.ITEM.get(rec.resultGu());

        Map<Item, Integer> groupedSec = new LinkedHashMap<>();
        for (ResourceLocation rl : rec.secondaryIngredients()) {
            Item it = BuiltInRegistries.ITEM.get(rl);
            if (it != Items.AIR) groupedSec.merge(it, 1, Integer::sum);
        }

        int secY = dy + 8;
        JadeUi.text(graphics, this.font, "Phụ liệu:", dx + 6, secY + 4, 42, 0xFFF9E79F, false);
        int secX = dx + 52;
        for (Map.Entry<Item, Integer> e : groupedSec.entrySet()) {
            if (secX + 17 > dx + dw - 4) break;
            Item secItem = e.getKey();
            int req = e.getValue();
            int have = countItemClient(player, ap, secItem, true);
            if (secItem == primaryItem) have = Math.max(0, have - 1);
            boolean enough = have >= req;
            drawTexturedSlot(graphics, secX, secY, false, enough);
            ItemStack disp = new ItemStack(secItem, req);
            graphics.renderItem(disp, secX, secY);
            graphics.renderItemDecorations(this.font, disp, secX, secY);
            drawCheck(graphics, secX + 12, secY - 3, enough);
            if (mouseX >= secX && mouseX < secX + 16 && mouseY >= secY && mouseY < secY + 16) {
                hoveredVirtualItem = disp;
            }
            secX += 22;
        }

        int midY = dy + 34;
        boolean hasPrimary = countItemClient(player, ap, primaryItem, true) >= 1;
        JadeUi.text(graphics, this.font, "Chủ Cổ:", dx + 6, midY + 4, 42, 0xFFF9E79F, false);
        drawTexturedSlot(graphics, dx + 52, midY, false, hasPrimary);
        ItemStack primStack = new ItemStack(primaryItem);
        graphics.renderItem(primStack, dx + 52, midY);
        drawCheck(graphics, dx + 64, midY - 3, hasPrimary);
        if (mouseX >= dx + 52 && mouseX < dx + 68 && mouseY >= midY && mouseY < midY + 16) {
            hoveredVirtualItem = primStack;
        }

        // mũi tên vàng pixel
        int ax = dx + 76;
        int ay = midY + 7;
        graphics.fill(ax, ay, ax + 18, ay + 2, 0xFFFFD700);
        for (int k = 0; k < 4; k++) {
            graphics.fill(ax + 17 - k, ay - 3 + k, ax + 18 - k, ay + 5 - k, 0xFFFFD700);
        }

        drawTexturedSlot(graphics, dx + 102, midY, true, true);
        ItemStack resStack = new ItemStack(resultItem);
        graphics.renderItem(resStack, dx + 102, midY);
        if (mouseX >= dx + 102 && mouseX < dx + 118 && mouseY >= midY && mouseY < midY + 16) {
            hoveredVirtualItem = resStack;
        }
        JadeUi.text(graphics, this.font, resultItem.getDescription().getString(), dx + 124, midY + 4, dw - 124 - 6, 0xFFFFE082, false);

        float actualChance = computeClientSuccessChance(ap, rec);
        boolean nearAltar = cachedNearAltar;
        boolean needStoneAssist = ap.getCurrentEssence() < rec.essenceCost();
        int stonesExtra = needStoneAssist ? (int) Math.ceil((rec.essenceCost() - ap.getCurrentEssence()) / 20.0f) : 0;
        String rateLine = String.format("Thành công: %.0f%%%s • %.0f CN%s",
                actualChance * 100f, nearAltar ? " (+Đỉnh)" : "", rec.essenceCost(),
                needStoneAssist ? " (+" + stonesExtra + " Đá)" : "");
        JadeUi.text(graphics, this.font, rateLine, dx + 6, dy + 58, dw - 12, 0xFF76D7EA, false);

        boolean rankOk = ap.getRank().getLevel() >= rec.minRank().getLevel();
        String reqLine = String.format("Cần: %s • Phản phệ: %.1f ♥",
                Component.translatable(rec.minRank().getTranslationKey()).getString(),
                nearAltar ? rec.backlashDamage() * 0.75f : rec.backlashDamage());
        JadeUi.text(graphics, this.font, reqLine, dx + 6, dy + 71, dw - 12, rankOk ? 0xFFD7BDE2 : 0xFFE74C3C, false);
    }

    private void drawCheck(GuiGraphics graphics, int x, int y, boolean ok) {
        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, 250);
        graphics.drawString(this.font, ok ? "✓" : "✗", x, y, ok ? 0xFF2ECC71 : 0xFFE74C3C, true);
        graphics.pose().popPose();
    }

    // ==================== TAB 2: LUẬN ĐẠO SÁT CHIÊU ====================

    private void renderKillerMoveTab(GuiGraphics graphics, Player player, ApertureData ap, float animSeconds, int mouseX, int mouseY) {
        int arrayCx = leftPos + ApertureMenu.SPHERE_CENTER_X;
        int arrayCy = topPos + ApertureMenu.SPHERE_CENTER_Y;
        int arrayRadius = 46;

        EssenceVisualPalette.drawCircleFilled(graphics, arrayCx, arrayCy, arrayRadius + 4, JadeUi.OUTLINE);
        EssenceVisualPalette.drawCircleRing(graphics, arrayCx, arrayCy, arrayRadius + 3, 2, JadeUi.BRONZE);
        EssenceVisualPalette.drawCircleFilled(graphics, arrayCx, arrayCy, arrayRadius, 0xFF0A1418);
        EssenceVisualPalette.drawCircleRing(graphics, arrayCx, arrayCy, arrayRadius, 1, 0xFFC8A24A);
        EssenceVisualPalette.drawCircleRing(graphics, arrayCx, arrayCy, 20, 1, 0x665DADE2);

        int coreCenterX = leftPos + ApertureMenu.getGuSlotX(selectedGuSlot) + 8;
        int coreCenterY = topPos + ApertureMenu.getGuSlotY(selectedGuSlot) + 8;

        for (int i = 0; i < ApertureData.GU_SLOTS; i++) {
            if (i != selectedGuSlot && (supportBitmask & (1 << i)) != 0 && !ap.getStoredGu().get(i).isEmpty()) {
                int sx = leftPos + ApertureMenu.getGuSlotX(i) + 8;
                int sy = topPos + ApertureMenu.getGuSlotY(i) + 8;
                drawEnergyLine(graphics, sx, sy, coreCenterX, coreCenterY, 0xCC2ECC71);
            }
        }

        for (int i = 0; i < ApertureData.GU_SLOTS; i++) {
            int sx = leftPos + ApertureMenu.getGuSlotX(i);
            int sy = topPos + ApertureMenu.getGuSlotY(i);
            boolean isCore = (i == selectedGuSlot);
            boolean isSupport = (supportBitmask & (1 << i)) != 0;
            drawTexturedSlot(graphics, sx, sy, isSupport, isCore);

            ItemStack st = ap.getStoredGu().get(i);
            if (!st.isEmpty()) {
                graphics.renderItem(st, sx, sy);
                if (mouseX >= sx && mouseX < sx + 16 && mouseY >= sy && mouseY < sy + 16) {
                    hoveredVirtualItem = st;
                }
            }
            if (isCore || isSupport) {
                graphics.pose().pushPose();
                graphics.pose().translate(0, 0, 250);
                graphics.drawString(this.font, isCore ? "C" : "P", sx + 11, sy - 2, isCore ? 0xFFFFD700 : 0xFF2ECC71, true);
                graphics.pose().popPose();
            }
        }

        int rx = leftPos + KM_X;
        int ry = topPos + 12;
        JadeUi.text(graphics, this.font, "Trái: Cốt Lõi [C] • Phải: Phụ Cổ [P]", rx, ry, KM_W, 0xFFF9E79F, false);

        String previewText = previewSelectedKillerMove(player, ap);
        JadeUi.text(graphics, this.font, previewText, rx, ry + 13, KM_W, 0xFF76D7EA, false);

        int supCount = countValidSelectedSupports(ap);
        String stressPreview = String.format("Áp lực mỗi lần tung: +%.1f%%", supCount > 0 ? (6.0f + supCount * 4.5f) : 0.0f);
        JadeUi.text(graphics, this.font, stressPreview, rx, ry + 26, KM_W, 0xFFD7BDE2, false);

        JadeUi.text(graphics, this.font, "Sát Chiêu Đã Lưu ([R] tung • Giữ [B] Luân Bàn)", rx, topPos + 76, KM_W, JadeUi.TEXT_GOLD, false);
        List<AssembledKillerMove> moves = ap.getKillerMoves();
        if (moves.isEmpty()) {
            JadeUi.text(graphics, this.font, "(Trống — chọn 1 [C] + 1..4 [P] rồi Kết Hợp)", rx, topPos + KM_LIST_Y + 2, KM_W, 0xFF95A5A6, false);
        } else {
            for (int idx = 0; idx < moves.size(); idx++) {
                AssembledKillerMove m = moves.get(idx);
                int my = topPos + KM_LIST_Y + idx * KM_ROW_STEP;
                boolean active = (idx == ap.getSelectedKillerMoveIndex());
                graphics.fill(rx, my, rx + KM_ROW_W, my + KM_ROW_H, active ? 0xBB1F3A4D : 0x77101822);
                graphics.renderOutline(rx, my, KM_ROW_W, KM_ROW_H, active ? 0xFFFFD700 : 0xFF3E5062);

                String nm = (active ? "▶ " : "  ") + (m.matchedRecipeId() != null
                        ? Component.translatable(m.displayName()).getString()
                        : m.displayName());
                JadeUi.text(graphics, this.font, nm, rx + 3, my + 2, KM_ROW_W - 6, active ? 0xFFFFE082 : 0xFFD0D3D4, false);

                int delX = rx + KM_ROW_W + 4;
                boolean delHover = mouseX >= delX && mouseX < delX + 14 && mouseY >= my && mouseY < my + KM_ROW_H;
                graphics.fill(delX, my, delX + 14, my + KM_ROW_H, delHover ? 0xCC922B21 : 0x882C1618);
                graphics.renderOutline(delX, my, 14, KM_ROW_H, 0xFFE74C3C);
                graphics.drawCenteredString(this.font, "×", delX + 7, my + 2, 0xFFFFFFFF);
            }
        }
    }

    private void drawTexturedSlot(GuiGraphics graphics, int itemX, int itemY, boolean selected, boolean goldHighlight) {
        JadeUi.slot18(graphics, itemX, itemY);
        if (goldHighlight) {
            graphics.renderOutline(itemX - 1, itemY - 1, 18, 18, 0xFFFFD700);
        } else if (selected) {
            graphics.renderOutline(itemX - 1, itemY - 1, 18, 18, 0xFF5DADE2);
        }
    }

    private void renderCustomButtons(GuiGraphics graphics, int mouseX, int mouseY) {
        for (CustomButtonRect btn : actionButtons) {
            boolean hovered = btn.contains(mouseX, mouseY);
            JadeUi.plaque(graphics, btn.x(), btn.y(), btn.w(), btn.h(), btn.goldenGlow(), hovered);
            int textY = btn.y() + (btn.h() - 8) / 2;
            JadeUi.centeredText(graphics, this.font, btn.label().getString(), btn.x() + btn.w() / 2, textY, btn.w() - 10,
                    hovered ? 0xFFFFFFFF : (btn.goldenGlow() ? 0xFFFFE082 : 0xFFE5E8E8), true);

            if (hovered && btn.tooltip() != null && !btn.tooltip().isEmpty()) {
                hoveredCustomTooltip = btn.tooltip();
            }
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        this.renderTooltip(graphics, mouseX, mouseY);

        if (this.menu.getCarried().isEmpty()) {
            if (!hoveredVirtualItem.isEmpty()) {
                graphics.renderTooltip(this.font, hoveredVirtualItem, mouseX, mouseY);
            } else if (hoveredCustomTooltip != null) {
                graphics.renderTooltip(this.font, hoveredCustomTooltip, Optional.empty(), mouseX, mouseY);
            }
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(this.font, this.playerInventoryTitle, this.inventoryLabelX, this.inventoryLabelY, 0xFFC8A24A, false);
        if (menu.getActiveTab() == 0 && this.minecraft != null && this.minecraft.player != null) {
            ApertureData ap = ModAttachments.getAperture(this.minecraft.player);
            for (int i = 0; i < ApertureData.GU_SLOTS; i++) {
                ItemStack st = ap.getStoredGu().get(i);
                if (!st.isEmpty() && st.getOrDefault(ModDataComponents.GU_INSTANCE, GuInstanceData.DEFAULT_TAMED).vitalGu()) {
                    int sx = ApertureMenu.getGuSlotX(i);
                    int sy = ApertureMenu.getGuSlotY(i);
                    graphics.pose().pushPose();
                    graphics.pose().translate(0.0f, 0.0f, 250.0f);
                    graphics.drawString(this.font, "★", sx + 10, sy - 2, 0xFFFFD700, true);
                    graphics.pose().popPose();
                }
            }
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        for (int i = 0; i < 3; i++) {
            int tx = leftPos + TAB_X0 + i * TAB_STEP;
            int ty = tabY(i);
            if (mouseX >= tx && mouseX < tx + TAB_W && mouseY >= ty && mouseY < topPos) {
                switchTab(i);
                return true;
            }
        }

        for (CustomButtonRect btn : actionButtons) {
            if (btn.contains(mouseX, mouseY) && button == 0) {
                btn.onClick().run();
                return true;
            }
        }

        int tab = menu.getActiveTab();
        if (tab == 0) {
            for (int i = 0; i < ApertureData.GU_SLOTS; i++) {
                int sx = leftPos + ApertureMenu.getGuSlotX(i);
                int sy = topPos + ApertureMenu.getGuSlotY(i);
                if (mouseX >= sx - 1 && mouseX < sx + 17 && mouseY >= sy - 1 && mouseY < sy + 17) {
                    selectedGuSlot = i;
                    break;
                }
            }
        } else if (tab == 1) {
            // Click vào 4 nút lọc Chuyển số
            int filterX0 = leftPos + LIST_X + 48;
            int filterY = topPos + 10;
            if (mouseY >= filterY && mouseY < filterY + 10) {
                for (int f = 0; f < 4; f++) {
                    int fx = filterX0 + f * 18;
                    if (mouseX >= fx && mouseX < fx + 17) {
                        setRecipeRankFilter(f);
                        return true;
                    }
                }
            }
            List<GuRefinementRecipe> recipes = cachedFilteredRecipes;
            int listX = leftPos + LIST_X + 2;
            int listY = topPos + LIST_Y + 2;
            for (int row = 0; row < LIST_ROWS; row++) {
                int idx = recipeScrollOffset + row;
                if (idx >= recipes.size()) break;
                int ry = listY + row * LIST_ROW_H;
                if (mouseX >= listX && mouseX < listX + LIST_W - 8 && mouseY >= ry && mouseY < ry + LIST_ROW_H - 2) {
                    selectedRecipeIndex = idx;
                    rebuildActionButtons();
                    return true;
                }
            }
        } else if (tab == 2) {
            for (int i = 0; i < ApertureData.GU_SLOTS; i++) {
                int sx = leftPos + ApertureMenu.getGuSlotX(i);
                int sy = topPos + ApertureMenu.getGuSlotY(i);
                if (mouseX >= sx - 1 && mouseX < sx + 17 && mouseY >= sy - 1 && mouseY < sy + 17) {
                    if (button == 1) {
                        if (i != selectedGuSlot) {
                            supportBitmask ^= (1 << i);
                        }
                    } else {
                        selectedGuSlot = i;
                        supportBitmask &= ~(1 << i);
                    }
                    return true;
                }
            }

            Player p = Minecraft.getInstance().player;
            if (p != null) {
                ApertureData ap = ModAttachments.getAperture(p);
                int rx = leftPos + KM_X;
                for (int idx = 0; idx < ap.getKillerMoves().size(); idx++) {
                    int my = topPos + KM_LIST_Y + idx * KM_ROW_STEP;
                    if (mouseX >= rx && mouseX < rx + KM_ROW_W && mouseY >= my && mouseY < my + KM_ROW_H) {
                        sendAction(ApertureActionPayload.ACTION_SELECT_KILLER_MOVE, idx, 0, Optional.empty());
                        return true;
                    }
                    if (mouseX >= rx + KM_ROW_W + 4 && mouseX < rx + KM_ROW_W + 18 && mouseY >= my && mouseY < my + KM_ROW_H) {
                        sendAction(ApertureActionPayload.ACTION_DELETE_KILLER_MOVE, idx, 0, Optional.empty());
                        return true;
                    }
                }
            }
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (menu.getActiveTab() == 1) {
            int maxOffset = Math.max(0, cachedFilteredRecipes.size() - LIST_ROWS);
            recipeScrollOffset = Math.clamp(recipeScrollOffset - (int) Math.signum(scrollY), 0, maxOffset);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    private List<Component> buildRefineButtonTooltip(Player player, ApertureData ap) {
        List<Component> tip = new ArrayList<>();
        tip.add(Component.translatable("tooltip.guzhenren.btn_execute_refine_desc").withStyle(ChatFormatting.GRAY));
        if (player == null || cachedFilteredRecipes.isEmpty()) return tip;

        GuRefinementRecipe rec = cachedFilteredRecipes.get(Math.clamp(selectedRecipeIndex, 0, cachedFilteredRecipes.size() - 1));
        if (rec.requiresUnlock() && !ap.getUnlockedRecipes().contains(rec.id())) {
            tip.add(Component.literal("✗ Cổ Phương chưa được giải mã").withStyle(ChatFormatting.RED));
            return tip;
        }
        if (ap.getRank().getLevel() < rec.minRank().getLevel()) {
            tip.add(Component.literal("✗ Tu vi chưa đạt ")
                    .append(Component.translatable(rec.minRank().getTranslationKey()))
                    .withStyle(ChatFormatting.RED));
        }
        Item prim = BuiltInRegistries.ITEM.get(rec.primaryGu());
        if (countItemClient(player, ap, prim, true) < 1) {
            tip.add(Component.literal("✗ Thiếu Chủ Cổ: ").append(prim.getDescription()).withStyle(ChatFormatting.RED));
        }
        if (ap.getCurrentEssence() < rec.essenceCost()) {
            int stones = (int) Math.ceil((rec.essenceCost() - ap.getCurrentEssence()) / 20.0f);
            int haveStones = countItemClient(player, ap, ModItems.PRIMEVAL_STONE.get(), false);
            if (haveStones >= stones) {
                tip.add(Component.literal("✦ Tự động bổ sung " + stones + " Nguyên Thạch hỗ trợ").withStyle(ChatFormatting.AQUA));
            } else {
                tip.add(Component.literal("✗ Thiếu Chân Nguyên (cần thêm " + stones + " Nguyên Thạch)").withStyle(ChatFormatting.RED));
            }
        }
        return tip;
    }

    private static void drawEnergyLine(GuiGraphics graphics, int x1, int y1, int x2, int y2, int color) {
        int steps = Math.max(Math.abs(x2 - x1), Math.abs(y2 - y1));
        if (steps == 0) return;
        for (int i = 0; i <= steps; i += 2) {
            int px = x1 + (x2 - x1) * i / steps;
            int py = y1 + (y2 - y1) * i / steps;
            graphics.fill(px, py, px + 2, py + 2, color);
        }
    }

    private static int countItemClient(Player player, ApertureData ap, Item item, boolean includeApertureGu) {
        int total = 0;
        for (ItemStack s : player.getInventory().items) {
            if (s.is(item)) total += s.getCount();
        }
        for (ItemStack s : ap.getFeedPouch()) {
            if (s.is(item)) total += s.getCount();
        }
        if (includeApertureGu) {
            for (ItemStack s : ap.getStoredGu()) {
                if (s.is(item)) total += s.getCount();
            }
        }
        return total;
    }

    private static boolean scanNearAltarClient(Player player) {
        if (player.level() == null) return false;
        BlockPos center = player.blockPosition();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int dx = -4; dx <= 4; dx++) {
            for (int dy = -2; dy <= 2; dy++) {
                for (int dz = -4; dz <= 4; dz++) {
                    cursor.set(center.getX() + dx, center.getY() + dy, center.getZ() + dz);
                    if (player.level().getBlockState(cursor).is(ModBlocks.REFINEMENT_CAULDRON.get())) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private float computeClientSuccessChance(ApertureData ap, GuRefinementRecipe rec) {
        float c = rec.baseSuccessChance();
        if (cachedNearAltar) c += 0.12f;
        int rankAdv = ap.getRank().getLevel() - rec.minRank().getLevel();
        if (rankAdv > 0) c += rankAdv * 0.06f;
        c += ap.getDaoMarks(GuPath.WISDOM) * 0.004f;
        return Math.clamp(c, 0.05f, 0.98f);
    }

    private int countValidSelectedSupports(ApertureData ap) {
        int cnt = 0;
        for (int i = 0; i < ApertureData.GU_SLOTS; i++) {
            if (i != selectedGuSlot && (supportBitmask & (1 << i)) != 0 && ap.getStoredGu().get(i).getItem() instanceof GuWormItem) {
                cnt++;
            }
        }
        return Math.min(4, cnt);
    }

    private String previewSelectedKillerMove(Player player, ApertureData ap) {
        ItemStack coreStack = ap.getStoredGu().get(selectedGuSlot);
        if (!(coreStack.getItem() instanceof GuWormItem coreGu)) {
            return "Hãy chọn 1 ô có Cổ Trùng làm Cổ Cốt Lõi [C]";
        }
        List<ResourceLocation> supIds = new ArrayList<>();
        for (int i = 0; i < ApertureData.GU_SLOTS; i++) {
            if (i != selectedGuSlot && (supportBitmask & (1 << i)) != 0) {
                ItemStack st = ap.getStoredGu().get(i);
                if (st.getItem() instanceof GuWormItem) {
                    supIds.add(BuiltInRegistries.ITEM.getKey(st.getItem()));
                }
            }
        }
        if (supIds.isEmpty()) {
            return "Cốt Lõi: " + coreStack.getHoverName().getString() + " — Chuột phải chọn thêm Phụ Cổ [P]";
        }
        ResourceLocation coreId = BuiltInRegistries.ITEM.getKey(coreGu);
        Optional<Registry<KillerMoveDefinition>> regOpt = player.registryAccess().registry(ModDatapackRegistries.KILLER_MOVES_KEY);
        if (regOpt.isPresent()) {
            for (KillerMoveDefinition def : regOpt.get()) {
                if (def.coreGu().equals(coreId) && def.supportGus().size() == supIds.size()
                        && new HashSet<>(def.supportGus()).equals(new HashSet<>(supIds))) {
                    return "★ Bí Truyền: " + Component.translatable(def.translationKey()).getString()
                            + String.format(" (%.0f CN)", def.essenceCost());
                }
            }
        }
        return "✦ Tự Chế: " + coreStack.getHoverName().getString() + " + " + supIds.size() + " Phụ Cổ";
    }

    private void sendAction(int actionId, int slot, int mask, Optional<ResourceLocation> target) {
        PacketDistributor.sendToServer(new ApertureActionPayload(actionId, slot, mask, target));
    }
}
