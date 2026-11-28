package com.guzhenren.client.screen;

import com.guzhenren.GuZhenRenMod;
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
 * Màn hình Container Cổ Phong Hạng Nặng (356 x 252 — Texture Ngọc Thạch Chạm Mây Vàng):
 * - Kết hợp khung `aperture_tablet.png`, mặt cầu kính `hud_orb_glass.png`, ô ngọc `hud_slot.png` & hoành phi `hud_banner.png`
 * - Tích hợp nút mở LDLib2 Linh Giám khi cài kèm LowDragLib 2!
 */
public class ApertureContainerScreen extends AbstractContainerScreen<ApertureMenu> {
    private static final ResourceLocation TABLET_TEX =
            ResourceLocation.fromNamespaceAndPath(GuZhenRenMod.MOD_ID, "textures/gui/aperture_tablet.png");
    private static final ResourceLocation ORB_GLASS_TEX =
            ResourceLocation.fromNamespaceAndPath(GuZhenRenMod.MOD_ID, "textures/gui/hud_orb_glass.png");
    private static final ResourceLocation BANNER_TEX =
            ResourceLocation.fromNamespaceAndPath(GuZhenRenMod.MOD_ID, "textures/gui/hud_banner.png");
    private static final ResourceLocation SLOT_TEX =
            ResourceLocation.fromNamespaceAndPath(GuZhenRenMod.MOD_ID, "textures/gui/hud_slot.png");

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
        this.imageWidth = 356;
        this.imageHeight = 252;
        this.inventoryLabelX = ApertureMenu.PLAYER_INV_X;
        this.inventoryLabelY = 141;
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

        if (ModList.get().isLoaded("ldlib2")) {
            actionButtons.add(new CustomButtonRect(
                    leftPos + imageWidth - 82, topPos - 18, 54, 17,
                    Component.literal("✦ LDLib2"),
                    List.of(Component.literal("Mở Linh Giám Không Khiếu (LDLib2 Yoga UI)").withStyle(ChatFormatting.AQUA)),
                    GuZhenRenLDLibCompat::openLDLibInspector,
                    false
            ));
        }

        if (tab == 0) {
            int bx = leftPos + 234;
            int by = topPos + 42;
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
                    bx, by + 23, bw, bh,
                    Component.translatable("screen.guzhenren.btn_feed_gu"),
                    List.of(
                            Component.translatable("tooltip.guzhenren.btn_feed_title").withStyle(ChatFormatting.GREEN),
                            Component.translatable("tooltip.guzhenren.btn_feed_desc").withStyle(ChatFormatting.GRAY)
                    ),
                    () -> sendAction(ApertureActionPayload.ACTION_FEED_SLOT, selectedGuSlot, 0, Optional.empty()),
                    false
            ));

            actionButtons.add(new CustomButtonRect(
                    bx, by + 46, bw, bh,
                    Component.translatable("screen.guzhenren.btn_refine_short"),
                    List.of(
                            Component.translatable("tooltip.guzhenren.btn_refine_wild_title").withStyle(ChatFormatting.LIGHT_PURPLE),
                            Component.translatable("tooltip.guzhenren.btn_refine_wild_desc").withStyle(ChatFormatting.GRAY)
                    ),
                    () -> sendAction(ApertureActionPayload.ACTION_REFINE_WILD_SLOT, selectedGuSlot, 0, Optional.empty()),
                    false
            ));

            actionButtons.add(new CustomButtonRect(
                    bx, by + 69, bw, bh,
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
                    leftPos + 178, topPos + 114, 134, 20,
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
                    leftPos + 148, topPos + 64, 174, 19,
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

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();

        // 1. Vẽ 3 Thẻ Hoành Phi Tab phía trên viền mây vàng
        renderTopTabs(graphics, mouseX, mouseY);

        // 2. Vẽ Bảng Ngọc Thạch Chạm Mây Vàng (356 x 252 từ atlas 512 x 256)
        graphics.blit(TABLET_TEX, leftPos, topPos, 0, 0, imageWidth, imageHeight, 512, 256);

        // Thanh kim tuyến mảnh phân cách Không Khiếu (trên) và Hành Trang (dưới)
        graphics.fill(leftPos + 28, topPos + 139, leftPos + imageWidth - 28, topPos + 140, 0xAA9A7D3A);

        // 3. Vẽ Nửa Dưới: 36 Ô Hành Trang chạm ngọc + 2 Cột Đạo Ngân & Chân Nguyên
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

        // 5. Vẽ các Nút Cổ Phong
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
            int tx = leftPos + 28 + i * 80;
            int tw = 76;
            boolean isCurrent = (i == active);
            int ty = isCurrent ? topPos - 18 : topPos - 15;
            int th = isCurrent ? 20 : 17;
            boolean hovered = mouseX >= tx && mouseX < tx + tw && mouseY >= ty && mouseY < ty + th;

            RenderSystem.enableBlend();
            graphics.blit(BANNER_TEX, tx, ty, 0, 0, tw, th, 160, 38);
            if (isCurrent) {
                graphics.renderOutline(tx, ty, tw, th, 0xFFFFD700);
            }
            int textColor = isCurrent ? 0xFFFFE082 : (hovered ? 0xFFFFFFFF : 0xFFBDC3C7);
            drawScaledCenteredText(graphics, Component.translatable(tabKeys[i]).getString(), tx + tw / 2, ty + 5, tw - 8, textColor);
        }
    }

    private void renderLowerInventoryAndFlanks(GuiGraphics graphics, Player player, ApertureData ap, int mouseX, int mouseY) {
        // Vẽ 27 ô túi đồ + 9 ô Hotbar bằng texture ngọc khắc `hud_slot.png`
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                drawTexturedSlot(graphics,
                        leftPos + ApertureMenu.PLAYER_INV_X + col * 18,
                        topPos + ApertureMenu.PLAYER_INV_Y + row * 18,
                        false, false);
            }
        }
        for (int col = 0; col < 9; col++) {
            drawTexturedSlot(graphics,
                    leftPos + ApertureMenu.PLAYER_INV_X + col * 18,
                    topPos + ApertureMenu.HOTBAR_Y,
                    false, false);
        }

        // Cột Trái (x = 28..92): Bảng Đạo Ngân Nội Tại
        int lx = leftPos + 28;
        int ly = topPos + 144;
        graphics.fill(lx, ly, lx + 64, ly + 82, 0x99070D14);
        graphics.renderOutline(lx, ly, 64, 82, 0xFF6E5A32);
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
                drawScaledText(graphics, shortLine, lx + 10, rowY, 52, 0xFFD7BDE2);

                if (mouseX >= lx + 2 && mouseX < lx + 62 && mouseY >= rowY - 1 && mouseY < rowY + 9) {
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
            drawScaledText(graphics, "Thuần khiết (0)", lx + 4, rowY, 56, 0xFF7F8C8D);
        }
        if (ap.getDemonicScore() > 0) {
            drawScaledText(graphics, "Ma tính: " + ap.getDemonicScore(), lx + 4, ly + 69, 56, 0xFFE74C3C);
        }

        // Cột Phải (x = 264..328): Trạng Thái Chân Nguyên Hải 20 Cấp
        int rx = leftPos + 264;
        int ry = topPos + 144;
        graphics.fill(rx, ry, rx + 64, ry + 82, 0x99070D14);
        graphics.renderOutline(rx, ry, 64, 82, 0xFF6E5A32);
        graphics.drawString(this.font, "Chân Nguyên", rx + 3, ry + 3, 0xFFE6C365, false);

        if (ap.isAwakened()) {
            var vis = EssenceVisualPalette.getEssenceVisual(ap.getRank(), ap.getEffectiveSubStage());
            drawScaledText(graphics, Component.translatable(vis.nameTranslationKey()).getString(), rx + 4, ry + 16, 56, vis.crestColor());
            drawScaledText(graphics, String.format("%.0f / %.0f", ap.getCurrentEssence(), ap.getMaxEssence()), rx + 4, ry + 30, 56, 0xFFFFFFFF);
            drawScaledText(graphics, String.format("Bích: %.0f%%", ap.getWallProgress()), rx + 4, ry + 44, 56, 0xFF76D7EA);
            int stressCol = ap.getApertureStress() > 40f ? 0xFFE74C3C : 0xFFA9DFBF;
            drawScaledText(graphics, String.format("Áp lực: %.0f%%", ap.getApertureStress()), rx + 4, ry + 58, 56, stressCol);
            if (ap.getLiquorBuffTicks() > 0) {
                drawScaledText(graphics, "✦ Tửu Trùng", rx + 4, ry + 70, 56, 0xFFFFD54F);
            }
        } else {
            drawScaledText(graphics, "Phàm Nhân", rx + 4, ry + 24, 56, 0xFF95A5A6);
        }
    }

    // ==================== TAB 0: NỘI THỊ KHÔNG KHIẾU ====================

    private void renderApertureTab(GuiGraphics graphics, Player player, ApertureData ap, float animSeconds, int mouseX, int mouseY) {
        int sphereCx = leftPos + ApertureMenu.SPHERE_CENTER_X;
        int sphereCy = topPos + ApertureMenu.SPHERE_CENTER_Y;
        int sphereRadius = 46;

        // 1. Quả Cầu Không Khiếu Sống Động + Mặt Cầu Thủy Tinh Phản Quang 3D
        EssenceVisualPalette.renderApertureSphere(graphics, sphereCx, sphereCy, sphereRadius, ap, animSeconds);
        RenderSystem.enableBlend();
        graphics.blit(ORB_GLASS_TEX, sphereCx - sphereRadius, sphereCy - sphereRadius,
                0, 0, sphereRadius * 2, sphereRadius * 2, 64, 64);

        // 8 Khung Ô Cổ chạm ngọc trong lòng Không Khiếu
        for (int i = 0; i < ApertureData.GU_SLOTS; i++) {
            int sx = leftPos + ApertureMenu.getGuSlotX(i);
            int sy = topPos + ApertureMenu.getGuSlotY(i);
            ItemStack st = ap.getStoredGu().get(i);
            boolean isVital = !st.isEmpty() && st.getOrDefault(ModDataComponents.GU_INSTANCE, GuInstanceData.DEFAULT_TAMED).vitalGu();
            drawTexturedSlot(graphics, sx, sy, i == selectedGuSlot, isVital);
            if (isVital) {
                graphics.drawString(this.font, "★", sx + 11, sy - 1, 0xFFFFD700, true);
            }
        }

        // 2. Cột Giữa: Cảnh Giới, Tư Chất, Màng Khiếu Bích & 6 Ô Túi Nuôi Tự Động
        int mx = leftPos + 138;
        int my = topPos + 24;

        if (!ap.isAwakened()) {
            graphics.drawString(this.font, "Chưa Khai Khiếu", mx, my, 0xFFE74C3C, true);
            drawScaledText(graphics, "Dùng Hy Vọng Cổ hoặc Linh Tuyền", mx, my + 14, 180, 0xFFBDC3C7);
        } else {
            String realmLine = Component.translatable(ap.getRank().getTranslationKey()).getString()
                    + " • " + Component.translatable(ap.getSubStage().getTranslationKey()).getString();
            var vis = EssenceVisualPalette.getEssenceVisual(ap.getRank(), ap.getEffectiveSubStage());
            drawScaledText(graphics, realmLine, mx, my, 186, vis.crestColor());

            String aptLine = Component.translatable(ap.getAptitudeGrade().getTranslationKey()).getString()
                    + " (" + ap.getAptitudePercent() + "%) | "
                    + Component.translatable(EssenceVisualPalette.getWallMembraneTranslationKey(ap.getSubStage())).getString();
            drawScaledText(graphics, aptLine, mx, my + 12, 186, 0xFFAED6F1);

            ItemStack sel = ap.getStoredGu().get(selectedGuSlot);
            if (!sel.isEmpty()) {
                GuInstanceData inst = sel.getOrDefault(ModDataComponents.GU_INSTANCE, GuInstanceData.DEFAULT_TAMED);
                drawScaledText(graphics, "Ô #" + (selectedGuSlot + 1) + ": " + sel.getHoverName().getString(), mx, my + 30, 92, 0xFFFFF59D);
                String hStr = String.format("No %.0f%% | Luyện %.0f%%", inst.hunger(), inst.refinementProgress());
                drawScaledText(graphics, hStr, mx, my + 42, 92, inst.isWeakened() ? 0xFFE74C3C : 0xFFA9DFBF);
            } else {
                drawScaledText(graphics, "Ô #" + (selectedGuSlot + 1) + " (Trống)", mx, my + 30, 92, 0xFF95A5A6);
                drawScaledText(graphics, "Kéo Cổ vào lòng cầu", mx, my + 42, 92, 0xFF7F8C8D);
            }
        }

        // 6 Ô Túi Nuôi Cổ Tự Động chạm ngọc (3x2)
        drawScaledText(graphics, "Túi Nuôi Tự Động:", leftPos + ApertureMenu.FEED_GRID_X - 2, topPos + 88, 88, 0xFFF39C12);
        for (int i = 0; i < ApertureData.FEED_POUCH_SLOTS; i++) {
            int col = i % 3;
            int row = i / 3;
            drawTexturedSlot(graphics,
                    leftPos + ApertureMenu.FEED_GRID_X + col * 20,
                    topPos + ApertureMenu.FEED_GRID_Y + row * 20,
                    false, false);
        }
    }

    // ==================== TAB 1: ĐỈNH LÔ HỢP LUYỆN ====================

    private void renderRefinementTab(GuiGraphics graphics, Player player, ApertureData ap, int mouseX, int mouseY) {
        List<GuRefinementRecipe> recipes = getClientRecipes();
        int listX = leftPos + 28;
        int listY = topPos + 36;
        int listW = 122;
        int rowH = 24;
        int visibleRows = 4;

        graphics.drawString(this.font, "Cổ Phương Lục (" + recipes.size() + ")", listX, topPos + 24, 0xFFE6C365, true);
        graphics.fill(listX, listY, listX + listW, listY + visibleRows * rowH + 4, 0xAA080E15);
        graphics.renderOutline(listX, listY, listW, visibleRows * rowH + 4, 0xFF6E5A32);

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

            int bg = selected ? 0xCC1E3548 : (hovered ? 0x99162534 : 0x660E1620);
            int border = selected ? 0xFFFFD700 : 0xFF43586C;
            graphics.fill(listX + 2, ry, listX + listW - 6, ry + rowH - 2, bg);
            graphics.renderOutline(listX + 2, ry, listW - 8, rowH - 2, border);

            Item iconItem = unlocked ? BuiltInRegistries.ITEM.get(rec.resultGu()) : ModItems.GU_RECIPE_SCROLL.get();
            graphics.renderItem(new ItemStack(iconItem), listX + 5, ry + 3);

            String title = unlocked ? iconItem.getDescription().getString() : "??? Bí Truyền";
            drawScaledText(graphics, title, listX + 24, ry + 3, 88, unlocked ? 0xFFFFFFFF : 0xFFE74C3C);
            String rankTag = Component.translatable(rec.minRank().getTranslationKey()).getString();
            drawScaledText(graphics, rankTag, listX + 24, ry + 13, 88, 0xFF85C1E9);
        }

        if (recipes.size() > visibleRows) {
            int trackH = visibleRows * rowH;
            int thumbH = Math.max(16, trackH * visibleRows / recipes.size());
            int thumbY = listY + 2 + Math.round((trackH - thumbH) * (recipeScrollOffset / (float) maxOffset));
            graphics.fill(listX + listW - 4, listY + 2, listX + listW - 1, listY + 2 + trackH, 0x66000000);
            graphics.fill(listX + listW - 4, thumbY, listX + listW - 1, thumbY + thumbH, 0xFFC8A24A);
        }

        // Bảng Trận Đồ Đỉnh Lô bên phải
        int dx = leftPos + 156;
        int dy = topPos + 24;
        int dw = 172;
        int dh = 112;
        graphics.fill(dx, dy, dx + dw, dy + dh, 0x99091119);
        graphics.renderOutline(dx, dy, dw, dh, 0xFF7D6638);

        if (recipes.isEmpty()) return;
        GuRefinementRecipe rec = recipes.get(Math.clamp(selectedRecipeIndex, 0, recipes.size() - 1));
        boolean unlocked = !rec.requiresUnlock() || ap.getUnlockedRecipes().contains(rec.id());

        if (!unlocked) {
            graphics.drawCenteredString(this.font, "Cổ Phương Chưa Giải Mã", dx + dw / 2, dy + 32, 0xFFE74C3C);
            drawScaledText(graphics, "Dùng Cổ Phương Trúc Giản hoặc Linh Cơ Cổ", dx + 10, dy + 50, dw - 20, 0xFFBDC3C7);
            return;
        }

        Item primaryItem = BuiltInRegistries.ITEM.get(rec.primaryGu());
        Item resultItem = BuiltInRegistries.ITEM.get(rec.resultGu());

        Map<Item, Integer> groupedSec = new LinkedHashMap<>();
        for (ResourceLocation rl : rec.secondaryIngredients()) {
            Item it = BuiltInRegistries.ITEM.get(rl);
            if (it != Items.AIR) groupedSec.merge(it, 1, Integer::sum);
        }

        drawScaledText(graphics, "Phụ liệu:", dx + 6, dy + 9, 44, 0xFFF9E79F);
        int secX = dx + 52;
        for (Map.Entry<Item, Integer> e : groupedSec.entrySet()) {
            Item secItem = e.getKey();
            int req = e.getValue();
            int have = countItemClient(player, ap, secItem, false);
            boolean enough = have >= req;
            drawTexturedSlot(graphics, secX, dy + 6, false, enough);
            ItemStack disp = new ItemStack(secItem, req);
            graphics.renderItem(disp, secX, dy + 6);
            graphics.renderItemDecorations(this.font, disp, secX, dy + 6);
            graphics.drawString(this.font, enough ? "✓" : "✗", secX + 11, dy + 3, enough ? 0xFF2ECC71 : 0xFFE74C3C, true);
            if (mouseX >= secX && mouseX < secX + 16 && mouseY >= dy + 6 && mouseY < dy + 22) {
                hoveredVirtualItem = disp;
            }
            secX += 24;
        }

        int midY = dy + 34;
        boolean hasPrimary = countItemClient(player, ap, primaryItem, true) >= 1;
        drawScaledText(graphics, "Chủ Cổ:", dx + 8, midY + 4, 42, 0xFFF9E79F);
        drawTexturedSlot(graphics, dx + 52, midY, false, hasPrimary);
        ItemStack primStack = new ItemStack(primaryItem);
        graphics.renderItem(primStack, dx + 52, midY);
        graphics.drawString(this.font, hasPrimary ? "✓" : "✗", dx + 63, midY - 2, hasPrimary ? 0xFF2ECC71 : 0xFFE74C3C, true);
        if (mouseX >= dx + 52 && mouseX < dx + 68 && mouseY >= midY && mouseY < midY + 16) {
            hoveredVirtualItem = primStack;
        }

        graphics.drawString(this.font, "══▶", dx + 78, midY + 4, 0xFFFFD700, true);

        drawTexturedSlot(graphics, dx + 106, midY, true, true);
        ItemStack resStack = new ItemStack(resultItem);
        graphics.renderItem(resStack, dx + 106, midY);
        if (mouseX >= dx + 106 && mouseX < dx + 122 && mouseY >= midY && mouseY < midY + 16) {
            hoveredVirtualItem = resStack;
        }
        drawScaledText(graphics, resultItem.getDescription().getString(), dx + 128, midY + 4, 40, 0xFFFFE082);

        float actualChance = computeClientSuccessChance(player, ap, rec);
        boolean nearAltar = isNearAltarClient(player);
        String rateLine = String.format("Thành công: %.0f%%%s | Tốn: %.0f CN",
                actualChance * 100f, nearAltar ? " (+Đỉnh)" : "", rec.essenceCost());
        drawScaledText(graphics, rateLine, dx + 8, dy + 59, dw - 16, 0xFF76D7EA);

        String reqLine = String.format("Cần: %s | Phản phệ: %.1f ♥",
                Component.translatable(rec.minRank().getTranslationKey()).getString(),
                nearAltar ? rec.backlashDamage() * 0.75f : rec.backlashDamage());
        drawScaledText(graphics, reqLine, dx + 8, dy + 72, dw - 16, 0xFFD7BDE2);
    }

    // ==================== TAB 2: LUẬN ĐẠO SÁT CHIÊU ====================

    private void renderKillerMoveTab(GuiGraphics graphics, Player player, ApertureData ap, float animSeconds, int mouseX, int mouseY) {
        int arrayCx = leftPos + ApertureMenu.SPHERE_CENTER_X;
        int arrayCy = topPos + ApertureMenu.SPHERE_CENTER_Y;
        int arrayRadius = 44;

        EssenceVisualPalette.drawCircleFilled(graphics, arrayCx, arrayCy, arrayRadius, 0xCC090F18);
        EssenceVisualPalette.drawCircleRing(graphics, arrayCx, arrayCy, arrayRadius, 2, 0xFFC8A24A);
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
            if (isCore) {
                graphics.drawString(this.font, "C", sx + 11, sy - 1, 0xFFFFD700, true);
            } else if (isSupport) {
                graphics.drawString(this.font, "P", sx + 11, sy - 1, 0xFF2ECC71, true);
            }
        }

        int rx = leftPos + 142;
        int ry = topPos + 24;
        drawScaledText(graphics, "Chuột trái: Cốt Lõi [C] | Chuột phải: Phụ Cổ [P]", rx, ry, 184, 0xFFF9E79F);

        String previewText = previewSelectedKillerMove(player, ap);
        drawScaledText(graphics, previewText, rx, ry + 13, 184, 0xFF76D7EA);

        int supCount = countValidSelectedSupports(ap);
        String stressPreview = String.format("Áp lực mỗi lần tung: +%.1f%%", supCount > 0 ? (6.0f + supCount * 4.5f) : 0.0f);
        drawScaledText(graphics, stressPreview, rx, ry + 26, 184, 0xFFD7BDE2);

        drawScaledText(graphics, "Sát Chiêu Đã Lưu (Nhấp chọn | [R] tung | Giữ [B] Luân Bàn):", rx, topPos + 85, 184, 0xFFE6C365);
        List<AssembledKillerMove> moves = ap.getKillerMoves();
        if (moves.isEmpty()) {
            drawScaledText(graphics, "(Trống — Chọn 1 [C] + 1..4 [P] rồi bấm Kết Hợp)", rx + 2, topPos + 99, 180, 0xFF95A5A6);
        } else {
            for (int idx = 0; idx < moves.size(); idx++) {
                AssembledKillerMove m = moves.get(idx);
                int my = topPos + 96 + idx * 14;
                boolean active = (idx == ap.getSelectedKillerMoveIndex());
                graphics.fill(rx, my, rx + 166, my + 13, active ? 0xBB1F3A4D : 0x77101822);
                graphics.renderOutline(rx, my, 166, 13, active ? 0xFFFFD700 : 0xFF3E5062);

                String nm = (active ? "▶ " : "  ") + (m.matchedRecipeId() != null
                        ? Component.translatable(m.displayName()).getString()
                        : m.displayName());
                drawScaledText(graphics, nm, rx + 3, my + 3, 158, active ? 0xFFFFE082 : 0xFFD0D3D4);

                int delX = rx + 168;
                boolean delHover = mouseX >= delX && mouseX < delX + 14 && mouseY >= my && mouseY < my + 13;
                graphics.fill(delX, my, delX + 14, my + 13, delHover ? 0xCC922B21 : 0x882C1618);
                graphics.renderOutline(delX, my, 14, 13, 0xFFE74C3C);
                graphics.drawCenteredString(this.font, "×", delX + 7, my + 2, 0xFFFFFFFF);
            }
        }
    }

    private void drawTexturedSlot(GuiGraphics graphics, int itemX, int itemY, boolean selected, boolean goldHighlight) {
        RenderSystem.enableBlend();
        graphics.blit(SLOT_TEX, itemX - 1, itemY - 1, 0, 0, 18, 18, 24, 24);
        if (goldHighlight) {
            graphics.renderOutline(itemX - 1, itemY - 1, 18, 18, 0xFFFFD700);
        } else if (selected) {
            graphics.renderOutline(itemX - 1, itemY - 1, 18, 18, 0xFF5DADE2);
        }
    }

    private void renderCustomButtons(GuiGraphics graphics, int mouseX, int mouseY) {
        for (CustomButtonRect btn : actionButtons) {
            boolean hovered = btn.contains(mouseX, mouseY);
            RenderSystem.enableBlend();
            graphics.blit(BANNER_TEX, btn.x(), btn.y(), 0, 0, btn.w(), btn.h(), 160, 38);
            int border = btn.goldenGlow()
                    ? (hovered ? 0xFFFFF176 : 0xFFFFD700)
                    : (hovered ? 0xFF76D7EA : 0xFFA68942);
            graphics.renderOutline(btn.x(), btn.y(), btn.w(), btn.h(), border);
            drawScaledCenteredText(graphics, btn.label().getString(), btn.x() + btn.w() / 2, btn.y() + 6, btn.w() - 10,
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
        graphics.drawString(this.font, this.playerInventoryTitle, this.inventoryLabelX, this.inventoryLabelY, 0xFFC8A24A, false);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        for (int i = 0; i < 3; i++) {
            int tx = leftPos + 28 + i * 80;
            int ty = (i == menu.getActiveTab()) ? topPos - 18 : topPos - 15;
            if (mouseX >= tx && mouseX < tx + 76 && mouseY >= ty && mouseY < topPos + 1) {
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
            List<GuRefinementRecipe> recipes = getClientRecipes();
            int listX = leftPos + 30;
            int listY = topPos + 38;
            for (int row = 0; row < 4; row++) {
                int idx = recipeScrollOffset + row;
                if (idx >= recipes.size()) break;
                int ry = listY + row * 24;
                if (mouseX >= listX && mouseX < listX + 114 && mouseY >= ry && mouseY < ry + 22) {
                    selectedRecipeIndex = idx;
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
                int rx = leftPos + 142;
                for (int idx = 0; idx < ap.getKillerMoves().size(); idx++) {
                    int my = topPos + 96 + idx * 14;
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
