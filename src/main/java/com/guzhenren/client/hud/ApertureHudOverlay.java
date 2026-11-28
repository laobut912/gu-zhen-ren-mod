package com.guzhenren.client.hud;

import com.guzhenren.attachment.ApertureData;
import com.guzhenren.client.render.EssenceVisualPalette;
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
 * HUD Chiến Đấu Cổ Phong:
 * - Quả cầu Không Khiếu thu nhỏ (mực sóng Chân Nguyên 20 sắc thái + 4 Màng Khiếu Bích + vòng cung Đột Phá)
 * - Thanh 4 Ô Cổ Trùng Nhanh (Z, X, C, V) + Lệnh Bài Sát Chiêu [R] / Luân Bàn [B] nằm gọn góc dưới bên trái cạnh Hotbar.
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
        float partialTick = deltaTracker.getGameTimeDeltaPartialTick(true);
        float animSeconds = (player.tickCount + partialTick) / 20.0f;

        int screenH = graphics.guiHeight();
        int orbCx = 27;
        int orbCy = screenH - 27;
        int orbRadius = 20;

        // 1. Nền lót bán trong suốt đỡ cụm Không Khiếu Orb + Thanh Kỹ Năng
        graphics.fill(4, screenH - 52, 152, screenH - 3, 0x880B1119);
        graphics.renderOutline(4, screenH - 52, 148, 49, 0xAA6E5A32);

        // 2. Quả Cầu Không Khiếu Sống Động thu nhỏ
        EssenceVisualPalette.renderApertureSphere(graphics, orbCx, orbCy, orbRadius, ap, animSeconds);

        // Con số Chân Nguyên chính giữa Quả Cầu
        String essNum = String.format("%.0f", ap.getCurrentEssence());
        graphics.drawCenteredString(font, essNum, orbCx, orbCy - 4, 0xFFFFFFFF);

        // Nếu Khiếu Bích đạt 100%, hiện chữ "ĐỘT!" nhấp nháy dưới đáy cầu
        if (ap.getWallProgress() >= 99.9f) {
            drawMiniText(graphics, font, "★[G] ĐỘT PHÁ", 7, screenH - 12, 0.72f, 0xFFFFD700);
        } else {
            drawMiniText(graphics, font, String.format("%d%%", ap.getAptitudePercent()), orbCx - 7, orbCy + 7, 0.7f, 0xFFE5E8E8);
        }

        // 3. Dòng Tu Vi & Cảnh Giới phía trên 4 ô Cổ
        int rightX = 53;
        var vis = EssenceVisualPalette.getEssenceVisual(ap.getRank(), ap.getEffectiveSubStage());
        String stageTitle = Component.translatable(ap.getRank().getTranslationKey()).getString()
                + " • " + Component.translatable(ap.getSubStage().getTranslationKey()).getString();
        drawMiniText(graphics, font, stageTitle, rightX, screenH - 49, 0.78f, vis.crestColor());

        // Dòng Lệnh Bài Sát Chiêu [R] / Bánh Xe Pháp Trận [B]
        String kmLine;
        int kmColor;
        if (!ap.getKillerMoves().isEmpty()) {
            int kmIdx = Math.clamp(ap.getSelectedKillerMoveIndex(), 0, ap.getKillerMoves().size() - 1);
            AssembledKillerMove move = ap.getKillerMoves().get(kmIdx);
            String kmName = move.matchedRecipeId() != null
                    ? Component.translatable(move.displayName()).getString()
                    : move.displayName();
            kmLine = "[R] " + kmName;
            kmColor = 0xFFFFE082;
        } else {
            kmLine = "[B] Pháp Trận • [K] Khiếu";
            kmColor = 0xFF95A5A6;
        }
        drawMiniText(graphics, font, kmLine, rightX, screenH - 39, 0.75f, kmColor);

        // 4. Thanh 4 Ô Cổ Trùng Nhanh (Z, X, C, V) mạ đồng cổ
        int slotY = screenH - 27;
        for (int i = 0; i < 4; i++) {
            int sx = rightX + i * 23;
            ItemStack guStack = ap.getStoredGu().get(i);
            boolean isVital = !guStack.isEmpty()
                    && guStack.getOrDefault(ModDataComponents.GU_INSTANCE, GuInstanceData.DEFAULT_TAMED).vitalGu();

            graphics.fill(sx, slotY, sx + 20, slotY + 20, 0xCC111923);
            graphics.renderOutline(sx, slotY, 20, 20, isVital ? 0xFFFFD700 : 0xFF8D733F);

            if (!guStack.isEmpty()) {
                graphics.renderItem(guStack, sx + 2, slotY + 2);
                GuInstanceData inst = guStack.getOrDefault(ModDataComponents.GU_INSTANCE, GuInstanceData.DEFAULT_TAMED);

                // Thanh độ no mini dưới đáy ô
                int barW = Math.round(16 * (inst.hunger() / 100.0f));
                int hCol = inst.hunger() < 30f ? 0xFFE74C3C : (inst.hunger() < 65f ? 0xFFF1C40F : 0xFF2ECC71);
                graphics.fill(sx + 2, slotY + 17, sx + 18, slotY + 19, 0xAA000000);
                graphics.fill(sx + 2, slotY + 17, sx + 2 + barW, slotY + 19, hCol);

                if (isVital) {
                    drawMiniText(graphics, font, "★", sx + 13, slotY + 1, 0.7f, 0xFFFFD700);
                }

                // Màn sương hồi chiêu
                float cd = player.getCooldowns().getCooldownPercent(guStack.getItem(), partialTick);
                if (cd > 0.0f) {
                    int cdH = Math.round(18 * cd);
                    graphics.fill(sx + 1, slotY + 19 - cdH, sx + 19, slotY + 19, 0x88D6EAF8);
                }
            }

            // Nhãn phím tắt Z / X / C / V góc trên trái
            drawMiniText(graphics, font, SLOT_KEYS[i], sx + 2, slotY + 2, 0.68f, 0xFFD5DBDB);
        }
    }

    private static void drawMiniText(GuiGraphics graphics, Font font, String text, int x, int y, float scale, int color) {
        graphics.pose().pushPose();
        graphics.pose().translate(x, y, 200.0f);
        graphics.pose().scale(scale, scale, 1.0f);
        graphics.drawString(font, text, 0, 0, color, true);
        graphics.pose().popPose();
    }
}
