package com.guzhenren.client.screen;

import com.guzhenren.api.GuPath;
import com.guzhenren.attachment.ApertureData;
import com.guzhenren.client.render.EssenceVisualPalette;
import com.guzhenren.component.GuInstanceData;
import com.guzhenren.content.item.GuWormItem;
import com.guzhenren.data.AssembledKillerMove;
import com.guzhenren.data.GuRefinementRecipe;
import com.guzhenren.data.KillerMoveDefinition;
import com.guzhenren.menu.ApertureMenu;
import com.guzhenren.network.ApertureActionPayload;
import com.guzhenren.registry.*;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.*;

/**
 * Màn hình Container Cổ Phong chuyên nghiệp cho Cổ Chân Nhân (Nhất Chuyển -> Ngũ Chuyển Đỉnh Phong):
 * - Tab 0: Nội Thị Không Khiếu Sống Động (20 sắc Chân Nguyên, 4 Màng Khiếu Bích) + Kéo-Thả Inventory thực thụ
 * - Tab 1: Đỉnh Lô Hợp Luyện Cổ (Danh sách cuộn, kiểm tra nguyên liệu trực tiếp, xác suất thực tế)
 * - Tab 2: Bát Quái Luận Đạo Sát Chiêu (Lắp ghép Bí truyền & Tự chế, quản lý chọn/xóa Sát Chiêu)
 */
public class ApertureContainerScreen extends AbstractContainerScreen<ApertureMenu> {
    private record CustomButtonRect(int x, int y, int w, int h, Component label, List<Component> tooltip, Runnable onClick, boolean goldenGlow) {
        boolean contains(double mx, double my) {
            return mx >= x && mx < x + w && my >= y && my < y + h;
        }
    }

    private int selectedGuSlot = 0;
    private int selectedRecipeIndex = 0;
    private int recipeScrollOffset = 0;
    private int supportBitmask = 0;

    private final List<CustomButtonRect> actionButtons = new ArrayList<>();
    private ItemStack hoveredVirtualItem = ItemStack.EMPTY;
    private List<Component> hoveredCustomTooltip = null;

    public ApertureContainerScreen(ApertureMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 320;
        this.imageHeight = 228;
        this.inventoryLabelX = ApertureMenu.PLAYER_INV_X;
        this.inventoryLabelY = 136;
    }

    @Override
    protected void init() {
        super.init();
        rebuildActionButtons();
    }

    private void switchTab(int tab) {
        if (this.minecraft != null && this.minecraft.gameMode != null) {
            this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, tab);
        }
        this.menu.setActiveTab(tab);
        rebuildActionButtons();
    }

    private void rebuildActionButtons() {
        actionButtons.clear();
        int tab = menu.getActiveTab();
        Player player = Minecraft.getInstance().player;
        ApertureData ap = player != null ? ModAttachments.getAperture(player) : new ApertureData();

        if (tab == 0) {
            int bx = leftPos + 216;
            int by = topPos + 30;
            int bw = 94;
            int bh = 20;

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
                    bx, by + 24, bw, bh,
                    Component.translatable("screen.guzhenren.btn_feed_gu"),
                    List.of(
                            Component.translatable("tooltip.guzhenren.btn_feed_title").withStyle(ChatFormatting.GREEN),
                            Component.translatable("tooltip.guzhenren.btn_feed_desc").withStyle(ChatFormatting.GRAY)
                    ),
                    () -> sendAction(ApertureActionPayload.ACTION_FEED_SLOT, selectedGuSlot, 0, Optional.empty()),
                    false
            ));

            actionButtons.add(new CustomButtonRect(
                    bx, by + 48, bw, bh,
                    Component.translatable("screen.guzhenren.btn_refine_short"),
                    List.of(
                            Component.translatable("tooltip.guzhenren.btn_refine_wild_title").withStyle(ChatFormatting.LIGHT_PURPLE),
                            Component.translatable("tooltip.guzhenren.btn_refine_wild_desc").withStyle(ChatFormatting.GRAY)
                    ),
                    () -> sendAction(ApertureActionPayload.ACTION_REFINE_WILD_SLOT, selectedGuSlot, 0, Optional.empty()),
                    false
            ));

            actionButtons.add(new CustomButtonRect(
                    bx, by + 72, bw, bh,
                    Component.translatable("screen.guzhenren.btn_vital_short"),
                    List.of(
                            Component.translatable("tooltip.guzhenren.btn_vital_title").withStyle(ChatFormatting.GOLD),
                            Component.translatable("tooltip.guzhenren.btn_vital_desc").withStyle(ChatFormatting.GRAY)
                    ),
                    () -> sendAction(ApertureActionPayload.ACTION_BIND_VITAL_SLOT, selectedGuSlot, 0, Optional.empty()),
                    false
            ));
        } else if (tab == 1) {
            actionButtons.add(new CustomButtonRect(
                    leftPos + 162, topPos + 109, 134, 20,
                    Component.translatable("screen.guzhenren.btn_execute_refine"),
                    List.of(Component.translatable("tooltip.guzhenren.btn_execute_refine_desc").withStyle(ChatFormatting.GRAY)),
                    () -> {
                        List<GuRefinementRecipe> recipes = getClientRecipes();
                        if (!recipes.isEmpty()) {
                            GuRefinementRecipe rec = recipes.get(Math.clamp(selectedRecipeIndex, 0, recipes.size() - 1));
                            sendAction(ApertureActionPayload.ACTION_EXECUTE_REFINEMENT, 0, 0, Optional.of(rec.id()));
                        }
                    },
                    true
            ));
        } else if (tab == 2) {
            actionButtons.add(new CustomButtonRect(
                    leftPos + 132, topPos + 54, 174, 19,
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
        rebuildActionButtons();

        float animSeconds = (player.tickCount + partialTick) / 20.0f;

        // 1. Vẽ 3 Thẻ Hoành Phi Tab phía trên
        renderTopTabs(graphics, mouseX, mouseY);

        // 2. Vẽ Khung Cổ Phong chính (320 x 228)
        EssenceVisualPalette.drawAncientPanel(graphics, leftPos, topPos, imageWidth, imageHeight);

        // Đường phân cách mạ vàng giữa Khu Tu Luyện (trên) và Hành Trang (dưới)
        graphics.fill(leftPos + 8, topPos + 134, leftPos + imageWidth - 8, topPos + 135, 0xAA9A7D3A);

        // 3. Vẽ Nửa Dưới: 36 Ô Hành Trang + 2 Cột Phụ Trợ (Đạo Ngân trái & Trạng Thái phải)
        renderLowerInventoryAndFlanks(graphics, player, ap, mouseX, mouseY);

        // 4. Vẽ Nửa Trên theo Tab đang mở
        int tab = menu.getActiveTab();
        if (tab == 0) {
            renderApertureTab(graphics, player, ap, animSeconds, mouseX, mouseY);
        } else if (tab == 1) {
            renderRefinementTab(graphics, player, ap, mouseX, mouseY);
        } else {
            renderKillerMoveTab(graphics, player, ap, animSeconds, mouseX, mouseY);
        }

        // 5. Vẽ các Nút Cổ Phong tùy biến
        renderCustomButtons(graphics, mouseX, mouseY);
    }

    private void renderTopTabs(GuiGraphics graphics, int mouseX, int mouseY) {
        String[] tabKeys = {
                "screen.guzhenren.tab_aperture",
                "screen.guzhenren.tab_refinement",
                "screen.guzhenren.tab_killermove"
        };
        int active = menu.getActiveTab();
        for (int i = 0; i < 3; i++) {
            int tx = leftPos + 8 + i * 103;
            int tw = 98;
            boolean isCurrent = (i == active);
            int ty = isCurrent ? topPos - 20 : topPos - 17;
            int th = isCurrent ? 21 : 18;
            boolean hovered = mouseX >= tx && mouseX < tx + tw && mouseY >= ty && mouseY < ty + th;

            int bgTop = isCurrent ? 0xF51A2938 : (hovered ? 0xE6162230 : 0xD90E151F);
            int border = isCurrent ? 0xFFFFD700 : (hovered ? 0xFFD4AC0D : 0xFF6E5A32);
            graphics.fill(tx, ty, tx + tw, ty + th, bgTop);
            graphics.renderOutline(tx, ty, tw, th, border);
            if (isCurrent) {
                // Xóa cạnh đáy nối liền vào bảng chính
                graphics.fill(tx + 1, topPos, tx + tw - 1, topPos + 2, 0xF20D141D);
            }
            int textColor = isCurrent ? 0xFFFFE082 : (hovered ? 0xFFFFFFFF : 0xFFBDC3C7);
            graphics.drawCenteredString(this.font, Component.translatable(tabKeys[i]), tx + tw / 2, ty + 5, textColor);
        }
    }

    private void renderLowerInventoryAndFlanks(GuiGraphics graphics, Player player, ApertureData ap, int mouseX, int mouseY) {
        // Vẽ viền 27 ô túi đồ + 9 ô Hotbar
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                EssenceVisualPalette.drawAncientSlot(graphics,
                        leftPos + ApertureMenu.PLAYER_INV_X + col * 18,
                        topPos + ApertureMenu.PLAYER_INV_Y + row * 18,
                        false, false);
            }
        }
        for (int col = 0; col < 9; col++) {
            EssenceVisualPalette.drawAncientSlot(graphics,
                    leftPos + ApertureMenu.PLAYER_INV_X + col * 18,
                    topPos + ApertureMenu.HOTBAR_Y,
                    false, false);
        }

        // Cột Trái (x = 8..74): Bảng Đạo Ngân Nội Tại
        int lx = leftPos + 8;
        int ly = topPos + 140;
        graphics.fill(lx, ly, lx + 66, ly + 80, 0x88090E14);
        graphics.renderOutline(lx, ly, 66, 80, 0xFF3E5062);
        graphics.drawString(this.font, "Đạo Ngân", lx + 4, ly + 3, 0xFFE6C365, false);

        int rowY = ly + 15;
        int shown = 0;
        for (Map.Entry<GuPath, Integer> e : ap.getAllDaoMarks().entrySet()) {
            if (e.getValue() > 0 && shown < 4) {
                GuPath path = e.getKey();
                int marks = e.getValue();
                int dotColor = 0xFF000000 | path.getColor();
                graphics.fill(lx + 4, rowY + 2, lx + 8, rowY + 6, dotColor);
                String shortLine = Component.translatable(path.getTranslationKey()).getString() + ": " + marks;
                drawScaledText(graphics, shortLine, lx + 10, rowY, 54, 0xFFD7BDE2);

                if (mouseX >= lx + 2 && mouseX < lx + 64 && mouseY >= rowY - 1 && mouseY < rowY + 9) {
                    float mult = ap.computePathPowerMultiplier(path);
                    float pen = ap.computeEssenceConflictPenalty(path);
                    hoveredCustomTooltip = List.of(
                            Component.translatable(path.getTranslationKey()).withStyle(ChatFormatting.GOLD),
                            Component.literal(String.format("Đạo Ngân khắc sâu: %d", marks)).withStyle(ChatFormatting.AQUA),
                            Component.literal(String.format("Uy lực Lưu Phái: %.0f%%", mult * 100f)).withStyle(ChatFormatting.GREEN),
                            Component.literal(String.format("Hệ số Chân Nguyên: %.0f%%", pen * 100f)).withStyle(ChatFormatting.YELLOW)
                    );
                }
                rowY += 12;
                shown++;
            }
        }
        if (shown == 0) {
            drawScaledText(graphics, "Chưa khắc", lx + 5, rowY, 56, 0xFF7F8C8D);
        }
        if (ap.getDemonicScore() > 0) {
            drawScaledText(graphics, "Ma tính: " + ap.getDemonicScore(), lx + 4, ly + 68, 58, 0xFFE74C3C);
        }

        // Cột Phải (x = 246..312): Trạng Thái Chân Nguyên Hải 20 Cấp
        int rx = leftPos + 246;
        int ry = topPos + 140;
        graphics.fill(rx, ry, rx + 66, ry + 80, 0x88090E14);
        graphics.renderOutline(rx, ry, 66, 80, 0xFF3E5062);
        graphics.drawString(this.font, "Chân Nguyên", rx + 4, ry + 3, 0xFFE6C365, false);

        if (ap.isAwakened()) {
            var vis = EssenceVisualPalette.getEssenceVisual(ap.getRank(), ap.getEffectiveSubStage());
            drawScaledText(graphics, Component.translatable(vis.nameTranslationKey()).getString(), rx + 4, ry + 16, 58, vis.crestColor());
            drawScaledText(graphics, String.format("%.0f / %.0f", ap.getCurrentEssence(), ap.getMaxEssence()), rx + 4, ry + 30, 58, 0xFFFFFFFF);
            drawScaledText(graphics, String.format("Bích: %.0f%%", ap.getWallProgress()), rx + 4, ry + 44, 58, 0xFF76D7EA);
            int stressCol = ap.getApertureStress() > 40f ? 0xFFE74C3C : 0xFFA9DFBF;
            drawScaledText(graphics, String.format("Áp lực: %.0f%%", ap.getApertureStress()), rx + 4, ry + 58, 58, stressCol);
            if (ap.getLiquorBuffTicks() > 0) {
                drawScaledText(graphics, "✦ Tửu Trùng", rx + 4, ry + 69, 58, 0xFFFFD54F);
            }
        } else {
            drawScaledText(graphics, "Phàm Nhân", rx + 4, ry + 22, 58, 0xFF95A5A6);
        }
    }

    // ==================== TAB 0: NỘI THỊ KHÔNG KHIẾU ====================

    private void renderApertureTab(GuiGraphics graphics, Player player, ApertureData ap, float animSeconds, int mouseX, int mouseY) {
        int sphereCx = leftPos + ApertureMenu.SPHERE_CENTER_X;
        int sphereCy = topPos + ApertureMenu.SPHERE_CENTER_Y;
        int sphereRadius = 46;

        // 1. Vẽ Quả Cầu Không Khiếu Sống Động (Sóng Chân Nguyên 20 cấp + 4 Màng Khiếu Bích)
        EssenceVisualPalette.renderApertureSphere(graphics, sphereCx, sphereCy, sphereRadius, ap, animSeconds);

        // Vẽ 8 khung Slot Cổ Trùng lơ lửng trong lòng Không Khiếu
        for (int i = 0; i < ApertureData.GU_SLOTS; i++) {
            int sx = leftPos + ApertureMenu.getGuSlotX(i);
            int sy = topPos + ApertureMenu.getGuSlotY(i);
            ItemStack st = ap.getStoredGu().get(i);
            boolean isVital = !st.isEmpty() && st.getOrDefault(ModDataComponents.GU_INSTANCE, GuInstanceData.DEFAULT_TAMED).vitalGu();
            EssenceVisualPalette.drawAncientSlot(graphics, sx, sy, i == selectedGuSlot, isVital);
            if (isVital) {
                graphics.drawString(this.font, "★", sx + 11, sy - 1, 0xFFFFD700, true);
            }
        }

        // 2. Cột Giữa: Cảnh Giới, Tư Chất, Màng Khiếu Bích & 6 Ô Túi Nuôi Tự Động
        int mx = leftPos + 122;
        int my = topPos + 10;

        if (!ap.isAwakened()) {
            graphics.drawString(this.font, "Chưa Khai Khiếu", mx, my, 0xFFE74C3C, true);
            drawScaledText(graphics, "Dùng Hy Vọng Cổ hoặc Linh Tuyền", mx, my + 14, 180, 0xFFBDC3C7);
        } else {
            String realmLine = Component.translatable(ap.getRank().getTranslationKey()).getString()
                    + " • " + Component.translatable(ap.getSubStage().getTranslationKey()).getString();
            var vis = EssenceVisualPalette.getEssenceVisual(ap.getRank(), ap.getEffectiveSubStage());
            drawScaledText(graphics, realmLine, mx, my, 188, vis.crestColor());

            String aptLine = Component.translatable(ap.getAptitudeGrade().getTranslationKey()).getString()
                    + " (" + ap.getAptitudePercent() + "%) | "
                    + Component.translatable(EssenceVisualPalette.getWallMembraneTranslationKey(ap.getSubStage())).getString();
            drawScaledText(graphics, aptLine, mx, my + 12, 188, 0xFFAED6F1);

            // Cổ Trùng đang chọn để thao tác
            ItemStack sel = ap.getStoredGu().get(selectedGuSlot);
            if (!sel.isEmpty()) {
                GuInstanceData inst = sel.getOrDefault(ModDataComponents.GU_INSTANCE, GuInstanceData.DEFAULT_TAMED);
                drawScaledText(graphics, "Ô #" + (selectedGuSlot + 1) + ": " + sel.getHoverName().getString(), mx, my + 28, 90, 0xFFFFF59D);
                String hStr = String.format("No %.0f%% | Luyện %.0f%%", inst.hunger(), inst.refinementProgress());
                drawScaledText(graphics, hStr, mx, my + 40, 90, inst.isWeakened() ? 0xFFE74C3C : 0xFFA9DFBF);
            } else {
                drawScaledText(graphics, "Ô #" + (selectedGuSlot + 1) + " (Trống)", mx, my + 28, 90, 0xFF95A5A6);
                drawScaledText(graphics, "Kéo Cổ Trùng vào cầu", mx, my + 40, 90, 0xFF7F8C8D);
            }
        }

        // Khung 6 Ô Túi Nuôi Cổ Tự Động (3x2)
        drawScaledText(graphics, "Túi Nuôi Tự Động:", leftPos + ApertureMenu.FEED_GRID_X - 2, topPos + 78, 88, 0xFFF39C12);
        for (int i = 0; i < ApertureData.FEED_POUCH_SLOTS; i++) {
            int col = i % 3;
            int row = i / 3;
            EssenceVisualPalette.drawAncientSlot(graphics,
                    leftPos + ApertureMenu.FEED_GRID_X + col * 20,
                    topPos + ApertureMenu.FEED_GRID_Y + row * 20,
                    false, false);
        }
    }

    // ==================== TAB 1: ĐỈNH LÔ HỢP LUYỆN ====================

    private void renderRefinementTab(GuiGraphics graphics, Player player, ApertureData ap, int mouseX, int mouseY) {
        List<GuRefinementRecipe> recipes = getClientRecipes();
        int listX = leftPos + 10;
        int listY = topPos + 22;
        int listW = 122;
        int rowH = 26;
        int visibleRows = 4;

        graphics.drawString(this.font, "Cổ Phương Lục (" + recipes.size() + ")", listX, topPos + 9, 0xFFE6C365, true);
        graphics.fill(listX, listY, listX + listW, listY + visibleRows * rowH + 4, 0xAA0A1017);
        graphics.renderOutline(listX, listY, listW, visibleRows * rowH + 4, 0xFF4A6075);

        int maxOffset = Math.max(0, recipes.size() - visibleRows);
        recipeScrollOffset = Math.clamp(recipeScrollOffset, 0, maxOffset);

        for (int row = 0; row < visibleRows; row++) {
            int idx = recipeScrollOffset + row;
            if (idx >= recipes.size()) break;

            GuRefinementRecipe rec = recipes.get(idx);
            boolean unlocked = !rec.requiresUnlock() || ap.getUnlockedRecipes().contains(rec.id());
            boolean selected = (idx == selectedRecipeIndex);
            int ry = listY + 2 + row * rowH;
            boolean hovered = mouseX >= listX + 2 && mouseX < listX + listW - 6 && mouseY >= ry && mouseY < ry + rowH - 2;

            int bg = selected ? 0xCC213547 : (hovered ? 0x99182635 : 0x66101822);
            int border = selected ? 0xFFFFD700 : 0xFF34495E;
            graphics.fill(listX + 2, ry, listX + listW - 6, ry + rowH - 2, bg);
            graphics.renderOutline(listX + 2, ry, listW - 8, rowH - 2, border);

            Item iconItem = unlocked ? BuiltInRegistries.ITEM.get(rec.resultGu()) : ModItems.GU_RECIPE_SCROLL.get();
            graphics.renderItem(new ItemStack(iconItem), listX + 5, ry + 4);

            String title = unlocked ? iconItem.getDescription().getString() : "??? Bí Truyền";
            drawScaledText(graphics, title, listX + 24, ry + 4, 90, unlocked ? 0xFFFFFFFF : 0xFFE74C3C);
            String rankTag = Component.translatable(rec.minRank().getTranslationKey()).getString();
            drawScaledText(graphics, rankTag, listX + 24, ry + 14, 90, 0xFF85C1E9);
        }

        // Thanh cuộn nhỏ bên phải danh sách
        if (recipes.size() > visibleRows) {
            int trackH = visibleRows * rowH;
            int thumbH = Math.max(16, trackH * visibleRows / recipes.size());
            int thumbY = listY + 2 + Math.round((trackH - thumbH) * (recipeScrollOffset / (float) maxOffset));
            graphics.fill(listX + listW - 4, listY + 2, listX + listW - 1, listY + 2 + trackH, 0x66000000);
            graphics.fill(listX + listW - 4, thumbY, listX + listW - 1, thumbY + thumbH, 0xFFC8A24A);
        }

        // Bảng Trận Đồ Đỉnh Lô bên phải
        int dx = leftPos + 138;
        int dy = topPos + 10;
        int dw = 172;
        int dh = 120;
        graphics.fill(dx, dy, dx + dw, dy + dh, 0x990B121B);
        graphics.renderOutline(dx, dy, dw, dh, 0xFF7D6638);

        if (recipes.isEmpty()) return;
        GuRefinementRecipe rec = recipes.get(Math.clamp(selectedRecipeIndex, 0, recipes.size() - 1));
        boolean unlocked = !rec.requiresUnlock() || ap.getUnlockedRecipes().contains(rec.id());

        if (!unlocked) {
            graphics.drawCenteredString(this.font, "Cổ Phương Chưa Giải Mã", dx + dw / 2, dy + 32, 0xFFE74C3C);
            drawScaledText(graphics, "Dùng Cổ Phương Trúc Giản hoặc Linh Cơ Cổ", dx + 10, dy + 50, dw - 20, 0xFFBDC3C7);
            return;
        }

        // Đếm số lượng nguyên liệu đang có trong Túi đồ + Túi nuôi cổ
        Item primaryItem = BuiltInRegistries.ITEM.get(rec.primaryGu());
        Item resultItem = BuiltInRegistries.ITEM.get(rec.resultGu());

        // Hàng trên: Các Phụ Liệu (Secondary Ingredients)
        Map<Item, Integer> groupedSec = new LinkedHashMap<>();
        for (ResourceLocation rl : rec.secondaryIngredients()) {
            Item it = BuiltInRegistries.ITEM.get(rl);
            if (it != Items.AIR) groupedSec.merge(it, 1, Integer::sum);
        }

        drawScaledText(graphics, "Phụ liệu:", dx + 6, dy + 8, 44, 0xFFF9E79F);
        int secX = dx + 52;
        for (Map.Entry<Item, Integer> e : groupedSec.entrySet()) {
            Item secItem = e.getKey();
            int req = e.getValue();
            int have = countItemClient(player, ap, secItem, false);
            boolean enough = have >= req;
            EssenceVisualPalette.drawAncientSlot(graphics, secX, dy + 5, false, enough);
            ItemStack disp = new ItemStack(secItem, req);
            graphics.renderItem(disp, secX, dy + 5);
            graphics.renderItemDecorations(this.font, disp, secX, dy + 5);
            graphics.drawString(this.font, enough ? "✓" : "✗", secX + 11, dy + 2, enough ? 0xFF2ECC71 : 0xFFE74C3C, true);
            if (mouseX >= secX && mouseX < secX + 16 && mouseY >= dy + 5 && mouseY < dy + 21) {
                hoveredVirtualItem = disp;
            }
            secX += 24;
        }

        // Hàng giữa: Chủ Cổ -> Thành Phẩm
        int midY = dy + 34;
        boolean hasPrimary = countItemClient(player, ap, primaryItem, true) >= 1;
        drawScaledText(graphics, "Chủ Cổ:", dx + 8, midY + 4, 42, 0xFFF9E79F);
        EssenceVisualPalette.drawAncientSlot(graphics, dx + 52, midY, false, hasPrimary);
        ItemStack primStack = new ItemStack(primaryItem);
        graphics.renderItem(primStack, dx + 52, midY);
        graphics.drawString(this.font, hasPrimary ? "✓" : "✗", dx + 63, midY - 2, hasPrimary ? 0xFF2ECC71 : 0xFFE74C3C, true);
        if (mouseX >= dx + 52 && mouseX < dx + 68 && mouseY >= midY && mouseY < midY + 16) {
            hoveredVirtualItem = primStack;
        }

        graphics.drawString(this.font, "══▶", dx + 78, midY + 4, 0xFFFFD700, true);

        EssenceVisualPalette.drawAncientSlot(graphics, dx + 106, midY, true, true);
        ItemStack resStack = new ItemStack(resultItem);
        graphics.renderItem(resStack, dx + 106, midY);
        if (mouseX >= dx + 106 && mouseX < dx + 122 && mouseY >= midY && mouseY < midY + 16) {
            hoveredVirtualItem = resStack;
        }
        drawScaledText(graphics, resultItem.getDescription().getString(), dx + 128, midY + 4, 40, 0xFFFFE082);

        // Tính xác suất thực tế ngay trên Client để hiển thị minh bạch
        float actualChance = computeClientSuccessChance(player, ap, rec);
        boolean nearAltar = isNearAltarClient(player);
        String rateLine = String.format("Thành công: %.0f%%%s | Tốn: %.0f CN",
                actualChance * 100f, nearAltar ? " (+Đỉnh)" : "", rec.essenceCost());
        drawScaledText(graphics, rateLine, dx + 8, dy + 60, dw - 16, 0xFF76D7EA);

        String reqLine = String.format("Cần: %s | Phản phệ: %.1f ♥",
                Component.translatable(rec.minRank().getTranslationKey()).getString(),
                nearAltar ? rec.backlashDamage() * 0.75f : rec.backlashDamage());
        drawScaledText(graphics, reqLine, dx + 8, dy + 74, dw - 16, 0xFFD7BDE2);
    }

    // ==================== TAB 2: LUẬN ĐẠO SÁT CHIÊU ====================

    private void renderKillerMoveTab(GuiGraphics graphics, Player player, ApertureData ap, float animSeconds, int mouseX, int mouseY) {
        int arrayCx = leftPos + 64;
        int arrayCy = topPos + 68;
        int arrayRadius = 44;

        // 1. Vẽ Bát Quái Pháp Trận bên trái
        EssenceVisualPalette.drawCircleFilled(graphics, arrayCx, arrayCy, arrayRadius, 0xCC090F18);
        EssenceVisualPalette.drawCircleRing(graphics, arrayCx, arrayCy, arrayRadius, 2, 0xFFC8A24A);
        EssenceVisualPalette.drawCircleRing(graphics, arrayCx, arrayCy, 20, 1, 0x665DADE2);

        int coreCenterX = leftPos + ApertureMenu.getGuSlotX(selectedGuSlot) + 8;
        int coreCenterY = topPos + ApertureMenu.getGuSlotY(selectedGuSlot) + 8;

        // Vẽ tia Linh Tuyến nối từ các Phụ Cổ [P] về Cổ Cốt Lõi [C]
        for (int i = 0; i < ApertureData.GU_SLOTS; i++) {
            if (i != selectedGuSlot && (supportBitmask & (1 << i)) != 0 && !ap.getStoredGu().get(i).isEmpty()) {
                int sx = leftPos + ApertureMenu.getGuSlotX(i) + 8;
                int sy = topPos + ApertureMenu.getGuSlotY(i) + 8;
                drawEnergyLine(graphics, sx, sy, coreCenterX, coreCenterY, 0xCC2ECC71);
            }
        }

        // Vẽ 8 Ô Cổ trên Bát Quái Trận Đồ
        for (int i = 0; i < ApertureData.GU_SLOTS; i++) {
            int sx = leftPos + ApertureMenu.getGuSlotX(i);
            int sy = topPos + ApertureMenu.getGuSlotY(i);
            boolean isCore = (i == selectedGuSlot);
            boolean isSupport = (supportBitmask & (1 << i)) != 0;
            EssenceVisualPalette.drawAncientSlot(graphics, sx, sy, isSupport, isCore);

            ItemStack st = ap.getStoredGu().get(i);
            if (!st.isEmpty()) {
                graphics.renderItem(st, sx, sy);
                if (mouseX >= sx && mouseX < sx + 16 && mouseY >= sy && mouseY < sy + 16) {
                    hoveredVirtualItem = st;
                }
            }
            if (isCore) {
                graphics.drawString(this.font, "C", sx + 11, sy - 1, 0xFFFFD700, true);
            } else if (isSupport) {
                graphics.drawString(this.font, "P", sx + 11, sy - 1, 0xFF2ECC71, true);
            }
        }

        // 2. Bảng Phân Tích & Danh Sách Sát Chiêu bên phải
        int rx = leftPos + 126;
        int ry = topPos + 10;
        drawScaledText(graphics, "Chuột trái: Cốt Lõi [C] | Chuột phải: Phụ Cổ [P]", rx, ry, 184, 0xFFF9E79F);

        // Dự đoán Sát Chiêu trước khi bấm Kết Hợp
        String previewText = previewSelectedKillerMove(player, ap);
        drawScaledText(graphics, previewText, rx, ry + 14, 184, 0xFF76D7EA);

        int supCount = countValidSelectedSupports(ap);
        String stressPreview = String.format("Áp lực mỗi lần tung: +%.1f%%", supCount > 0 ? (6.0f + supCount * 4.5f) : 0.0f);
        drawScaledText(graphics, stressPreview, rx, ry + 27, 184, 0xFFD7BDE2);

        // Danh sách 3 Sát Chiêu đã lưu (y = 76..130)
        drawScaledText(graphics, "Sát Chiêu Đã Lưu (Nhấp chọn | [R] tung | Giữ [B] Luân Bàn):", rx, topPos + 76, 184, 0xFFE6C365);
        List<AssembledKillerMove> moves = ap.getKillerMoves();
        if (moves.isEmpty()) {
            drawScaledText(graphics, "(Trống — Hãy chọn 1 [C] + 1..4 [P] rồi bấm Kết Hợp)", rx + 2, topPos + 92, 180, 0xFF95A5A6);
        } else {
            for (int idx = 0; idx < moves.size(); idx++) {
                AssembledKillerMove m = moves.get(idx);
                int my = topPos + 88 + idx * 14;
                boolean active = (idx == ap.getSelectedKillerMoveIndex());
                graphics.fill(rx, my, rx + 166, my + 13, active ? 0xBB1F3A4D : 0x77101822);
                graphics.renderOutline(rx, my, 166, 13, active ? 0xFFFFD700 : 0xFF3E5062);

                String nm = (active ? "▶ " : "  ") + (m.matchedRecipeId() != null
                        ? Component.translatable(m.displayName()).getString()
                        : m.displayName());
                drawScaledText(graphics, nm, rx + 3, my + 3, 158, active ? 0xFFFFE082 : 0xFFD0D3D4);

                // Nút [×] xóa Sát Chiêu
                int delX = rx + 168;
                boolean delHover = mouseX >= delX && mouseX < delX + 14 && mouseY >= my && mouseY < my + 13;
                graphics.fill(delX, my, delX + 14, my + 13, delHover ? 0xCC922B21 : 0x882C1618);
                graphics.renderOutline(delX, my, 14, 13, 0xFFE74C3C);
                graphics.drawCenteredString(this.font, "×", delX + 7, my + 2, 0xFFFFFFFF);
            }
        }
    }

    private void renderCustomButtons(GuiGraphics graphics, int mouseX, int mouseY) {
        for (CustomButtonRect btn : actionButtons) {
            boolean hovered = btn.contains(mouseX, mouseY);
            int bgTop = btn.goldenGlow()
                    ? (hovered ? 0xEE5D4312 : 0xDD3E2C0A)
                    : (hovered ? 0xEE1C3144 : 0xDD12202E);
            int border = btn.goldenGlow()
                    ? (hovered ? 0xFFFFF176 : 0xFFFFD700)
                    : (hovered ? 0xFF76D7EA : 0xFFA68942);

            graphics.fill(btn.x(), btn.y(), btn.x() + btn.w(), btn.y() + btn.h(), bgTop);
            graphics.renderOutline(btn.x(), btn.y(), btn.w(), btn.h(), border);
            drawScaledCenteredText(graphics, btn.label().getString(), btn.x() + btn.w() / 2, btn.y() + 6, btn.w() - 8,
                    hovered ? 0xFFFFFFFF : (btn.goldenGlow() ? 0xFFFFE082 : 0xFFE5E8E8));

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
        // Bỏ tiêu đề mặc định của AbstractContainerScreen để dùng bố cục Cổ Phong riêng
        graphics.drawString(this.font, this.playerInventoryTitle, this.inventoryLabelX, this.inventoryLabelY, 0xFFC8A24A, false);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        // 1. Nhấp chuyển 3 Tab Hoành Phi phía trên
        for (int i = 0; i < 3; i++) {
            int tx = leftPos + 8 + i * 103;
            int ty = (i == menu.getActiveTab()) ? topPos - 20 : topPos - 17;
            if (mouseX >= tx && mouseX < tx + 98 && mouseY >= ty && mouseY < topPos + 1) {
                switchTab(i);
                return true;
            }
        }

        // 2. Nhấp các Nút Cổ Phong tùy biến
        for (CustomButtonRect btn : actionButtons) {
            if (btn.contains(mouseX, mouseY) && button == 0) {
                btn.onClick().run();
                return true;
            }
        }

        int tab = menu.getActiveTab();
        if (tab == 0) {
            // Cập nhật ô Cổ đang chọn khi click vào bất kỳ ô Cổ nào trong Không Khiếu (vẫn cho phép super xử lý kéo-thả!)
            for (int i = 0; i < ApertureData.GU_SLOTS; i++) {
                int sx = leftPos + ApertureMenu.getGuSlotX(i);
                int sy = topPos + ApertureMenu.getGuSlotY(i);
                if (mouseX >= sx - 1 && mouseX < sx + 17 && mouseY >= sy - 1 && mouseY < sy + 17) {
                    selectedGuSlot = i;
                    break;
                }
            }
        } else if (tab == 1) {
            // Chọn Cổ Phương trong danh sách cuộn
            List<GuRefinementRecipe> recipes = getClientRecipes();
            int listX = leftPos + 12;
            int listY = topPos + 24;
            for (int row = 0; row < 4; row++) {
                int idx = recipeScrollOffset + row;
                if (idx >= recipes.size()) break;
                int ry = listY + row * 26;
                if (mouseX >= listX && mouseX < listX + 114 && mouseY >= ry && mouseY < ry + 24) {
                    selectedRecipeIndex = idx;
                    return true;
                }
            }
        } else if (tab == 2) {
            // Chọn Cổ Cốt Lõi [Chuột trái] / Phụ Cổ [Chuột phải] trên Bát Quái Trận Đồ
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

            // Nhấp chọn hoặc xóa Sát Chiêu đã lưu
            Player p = Minecraft.getInstance().player;
            if (p != null) {
                ApertureData ap = ModAttachments.getAperture(p);
                int rx = leftPos + 126;
                for (int idx = 0; idx < ap.getKillerMoves().size(); idx++) {
                    int my = topPos + 88 + idx * 14;
                    if (mouseX >= rx && mouseX < rx + 166 && mouseY >= my && mouseY < my + 13) {
                        sendAction(ApertureActionPayload.ACTION_SELECT_KILLER_MOVE, idx, 0, Optional.empty());
                        return true;
                    }
                    if (mouseX >= rx + 168 && mouseX < rx + 182 && mouseY >= my && mouseY < my + 13) {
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
            List<GuRefinementRecipe> recipes = getClientRecipes();
            int maxOffset = Math.max(0, recipes.size() - 4);
            recipeScrollOffset = Math.clamp(recipeScrollOffset - (int) Math.signum(scrollY), 0, maxOffset);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    // ==================== TIỆN ÍCH VẼ CHỮ CO GIÃN & TÍNH TOÁN ====================

    private void drawScaledText(GuiGraphics graphics, String text, int x, int y, int maxWidth, int color) {
        int textWidth = this.font.width(text);
        if (textWidth <= maxWidth || maxWidth <= 0) {
            graphics.drawString(this.font, text, x, y, color, false);
        } else {
            float scale = maxWidth / (float) textWidth;
            graphics.pose().pushPose();
            graphics.pose().translate(x, y + (1.0f - scale) * 4.0f, 0);
            graphics.pose().scale(scale, scale, 1.0f);
            graphics.drawString(this.font, text, 0, 0, color, false);
            graphics.pose().popPose();
        }
    }

    private void drawScaledCenteredText(GuiGraphics graphics, String text, int centerX, int y, int maxWidth, int color) {
        int textWidth = this.font.width(text);
        if (textWidth <= maxWidth || maxWidth <= 0) {
            graphics.drawString(this.font, text, centerX - textWidth / 2, y, color, true);
        } else {
            float scale = maxWidth / (float) textWidth;
            graphics.pose().pushPose();
            graphics.pose().translate(centerX - (textWidth * scale) / 2.0f, y + (1.0f - scale) * 4.0f, 0);
            graphics.pose().scale(scale, scale, 1.0f);
            graphics.drawString(this.font, text, 0, 0, color, true);
            graphics.pose().popPose();
        }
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

    private List<GuRefinementRecipe> getClientRecipes() {
        Player player = Minecraft.getInstance().player;
        if (player == null) return List.of();
        return player.registryAccess().registry(ModDatapackRegistries.REFINEMENT_RECIPES_KEY)
                .map(reg -> reg.stream()
                        .sorted(Comparator.comparingInt((GuRefinementRecipe r) -> r.minRank().getLevel())
                                .thenComparing(r -> r.id().toString()))
                        .toList())
                .orElseGet(ArrayList::new);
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

    private static boolean isNearAltarClient(Player player) {
        if (player.level() == null) return false;
        BlockPos center = player.blockPosition();
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-4, -2, -4), center.offset(4, 2, 4))) {
            if (player.level().getBlockState(pos).is(ModBlocks.REFINEMENT_CAULDRON.get())) {
                return true;
            }
        }
        return false;
    }

    private static float computeClientSuccessChance(Player player, ApertureData ap, GuRefinementRecipe rec) {
        float c = rec.baseSuccessChance();
        if (isNearAltarClient(player)) c += 0.12f;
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
