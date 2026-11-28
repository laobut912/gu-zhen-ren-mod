package com.guzhenren.client.hud;

import com.guzhenren.attachment.ApertureData;
import com.guzhenren.component.GuInstanceData;
import com.guzhenren.data.AssembledKillerMove;
import com.guzhenren.registry.ModAttachments;
import com.guzhenren.registry.ModDataComponents;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Giao diện HUD hiển thị Chân Nguyên Hải, Cảnh Giới, Ôn Dưỡng Khiếu Bích, Cổ Trùng ký sinh và Sát Chiêu.
 */
public final class ApertureHudOverlay {
    private static final String[] SLOT_KEYS = {"Z", "X", "C", "V"};

    private ApertureHudOverlay() {}

    public static void render(GuiGraphics graphics, DeltaTracker deltaTracker) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null || mc.options.hideGui || mc.getDebugOverlay().showDebugScreen()) {
            return;
        }

        ApertureData ap = ModAttachments.getAperture(player);
        if (!ap.isAwakened()) {
            return;
        }

        Font font = mc.font;
        int x = 8;
        int y = 8;
        int panelWidth = 148;
        int panelHeight = ap.getApertureStress() > 15.0f ? 62 : 52;

        // Nền bán trong suốt Không Khiếu HUD
        graphics.fill(x - 4, y - 4, x + panelWidth, y + panelHeight, 0x9010141C);
        graphics.renderOutline(x - 4, y - 4, panelWidth + 4, panelHeight + 4, 0xFF3A4A5E);

        // Dòng 1: Cảnh giới + Tư chất
        Component stageTitle = Component.translatable(ap.getRank().getTranslationKey())
                .append(" ")
                .append(Component.translatable(ap.getSubStage().getTranslationKey()));
        int rankColor = 0xFF000000 | ap.getRank().getEssenceColor();
        graphics.drawString(font, stageTitle, x, y, rankColor, true);

        // Dòng 2: Thanh Chân Nguyên Hải
        int barY = y + 12;
        int barWidth = 140;
        float maxEss = Math.max(1.0f, ap.getMaxEssence());
        float essRatio = Math.clamp(ap.getCurrentEssence() / maxEss, 0.0f, 1.0f);
        graphics.fill(x, barY, x + barWidth, barY + 9, 0xFF1E242B);
        graphics.fill(x, barY, x + Math.round(barWidth * essRatio), barY + 9, rankColor);
        String essText = String.format("%.0f / %.0f (%d%%)", ap.getCurrentEssence(), maxEss, ap.getAptitudePercent());
        graphics.drawString(font, essText, x + 4, barY + 1, 0xFFFFFFFF, true);

        // Dòng 3: Thanh Ôn Dưỡng Khiếu Bích
        int wallY = barY + 12;
        float wallRatio = Math.clamp(ap.getWallProgress() / 100.0f, 0.0f, 1.0f);
        graphics.fill(x, wallY, x + barWidth, wallY + 5, 0xFF1E242B);
        int wallColor = wallRatio >= 0.999f ? 0xFFFFD700 : 0xFF5dade2;
        graphics.fill(x, wallY, x + Math.round(barWidth * wallRatio), wallY + 5, wallColor);

        String hintText = wallRatio >= 0.999f
                ? Component.translatable("hud.guzhenren.ready_breakthrough").getString()
                : String.format("Khiếu Bích: %.0f%% [G]", ap.getWallProgress());
        graphics.drawString(font, hintText, x, wallY + 7, wallRatio >= 0.999f ? 0xFFFFD700 : 0xFFBDC3C7, false);

        // Cảnh báo Áp lực Không Khiếu nếu cao
        if (ap.getApertureStress() > 15.0f) {
            String stressText = String.format("Áp lực Khiếu: %.0f%%", ap.getApertureStress());
            graphics.drawString(font, stressText, x, wallY + 17, 0xFFE74C3C, true);
        }

        // Thanh 4 Ô Cổ Trùng Kích Hoạt Nhanh (Z, X, C, V)
        int slotStartY = y + panelHeight + 4;
        for (int i = 0; i < 4; i++) {
            int sx = x + i * 24;
            graphics.fill(sx, slotStartY, sx + 20, slotStartY + 20, 0xAA161B24);
            graphics.renderOutline(sx, slotStartY, 20, 20, 0xFF4B6584);

            ItemStack guStack = ap.getStoredGu().get(i);
            if (!guStack.isEmpty()) {
                graphics.renderItem(guStack, sx + 2, slotStartY + 2);
                GuInstanceData inst = guStack.getOrDefault(ModDataComponents.GU_INSTANCE, GuInstanceData.DEFAULT_TAMED);
                if (inst.vitalGu()) {
                    graphics.drawString(font, "★", sx + 13, slotStartY + 1, 0xFFFFD700, true);
                }
                if (inst.isWeakened()) {
                    graphics.fill(sx + 1, slotStartY + 1, sx + 19, slotStartY + 19, 0x55E74C3C);
                }
                float cd = player.getCooldowns().getCooldownPercent(guStack.getItem(), deltaTracker.getGameTimeDeltaPartialTick(true));
                if (cd > 0.0f) {
                    int cdH = Math.round(18 * cd);
                    graphics.fill(sx + 1, slotStartY + 19 - cdH, sx + 19, slotStartY + 19, 0x88FFFFFF);
                }
            }
            graphics.drawString(font, SLOT_KEYS[i], sx + 2, slotStartY + 12, 0xFFD0D3D4, true);
        }

        // Hiển thị Sát Chiêu đang trang bị [R]
        if (!ap.getKillerMoves().isEmpty()) {
            int kmIdx = Math.clamp(ap.getSelectedKillerMoveIndex(), 0, ap.getKillerMoves().size() - 1);
            AssembledKillerMove move = ap.getKillerMoves().get(kmIdx);
            String kmName = move.matchedRecipeId() != null
                    ? Component.translatable(move.displayName()).getString()
                    : move.displayName();
            graphics.drawString(font, "[R] " + kmName, x, slotStartY + 24, 0xFFF1C40F, true);
        }
    }
}
