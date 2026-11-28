package com.guzhenren.client.hud;

import com.guzhenren.client.gui.JadeUi;
import com.guzhenren.attachment.ApertureData;
import com.guzhenren.client.render.EssenceVisualPalette;
import com.guzhenren.component.GuInstanceData;
import com.guzhenren.data.AssembledKillerMove;
import com.guzhenren.registry.ModAttachments;
import com.guzhenren.registry.ModDataComponents;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * HUD Góc Trái Trên Cùng (Ngọc Bích - Thanh Đồng Song Long), chuẩn pixel 1:1:
 *
 * <pre>
 *  (4,4) ┌─Medallion 53x53─┐┌──────── Hoành phi 150x24 (48,10) ────────┐
 *        │   orb r=18      ││  Nhất Chuyển • Sơ Giai                    │
 *        │  tâm (30,30)    ││  ▓▓▓▓▓▓▓░░░░░░░ (Khiếu Bích)              │
 *        └─────────────────┘└───────────────────────────────────────────┘
 *                           [Z 22x22][X][C][V]   (58,37) bước 24px
 *                           ☯ [R] Sát chiêu / Sẵn sàng đột phá (58,63)
 * </pre>
 * Mọi texture được blit đúng kích thước gốc nên không còn bị cắt mép hay lệch tâm.
 */
public final class ApertureHudOverlay {
    private static final String[] SLOT_KEYS = {"Z", "X", "C", "V"};

    private static final int HUD_X = 4;
    private static final int HUD_Y = 4;
    private static final int ORB_RADIUS = 18;

    private ApertureHudOverlay() {}

    public static void render(GuiGraphics graphics, DeltaTracker deltaTracker) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null || mc.options.hideGui || mc.getDebugOverlay().showDebugScreen()) {
            return;
        }
        // Ẩn HUD khi đang mở bất kỳ màn hình nào (trừ khung chat) để không chồng lên GUI.
        if (mc.screen != null && !(mc.screen instanceof ChatScreen)) {
            return;
        }

        ApertureData ap = ModAttachments.getAperture(player);
        if (!ap.isAwakened()) {
            return;
        }

        Font font = mc.font;
        float partialTick = deltaTracker.getGameTimeDeltaPartialTick(true);
        float animSeconds = (player.tickCount + partialTick) / 20.0f;

        int half = JadeUi.MEDALLION_SIZE / 2; // 26 — tâm pixel của medallion
        int orbCx = HUD_X + half;
        int orbCy = HUD_Y + half;

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();

        // 1. Hoành phi vẽ TRƯỚC để medallion đè lên đầu trái => trông như gắn liền một khối
        int bannerX = HUD_X + 44;
        int bannerY = HUD_Y + 6;
        int bannerW = 150;
        int bannerH = 24;
        JadeUi.plaque(graphics, bannerX, bannerY, bannerW, bannerH, false, false);

        var vis = EssenceVisualPalette.getEssenceVisual(ap.getRank(), ap.getEffectiveSubStage());
        String stageText = Component.translatable(ap.getRank().getTranslationKey()).getString()
                + " • " + Component.translatable(ap.getSubStage().getTranslationKey()).getString();
        int textX = bannerX + 12;
        int textMaxW = bannerX + bannerW - 6 - textX;
        JadeUi.text(graphics, font, stageText, textX, bannerY + 4, textMaxW, vis.crestColor(), true);

        // Thanh tiến độ Ôn Dưỡng Khiếu Bích (lõm vào lòng ngọc)
        int wallBarX = textX;
        int wallBarY = bannerY + 15;
        int wallBarW = textMaxW;
        float wallRatio = Math.clamp(ap.getWallProgress() / 100.0f, 0.0f, 1.0f);
        graphics.fill(wallBarX - 1, wallBarY - 1, wallBarX + wallBarW + 1, wallBarY + 4, JadeUi.OUTLINE);
        graphics.fill(wallBarX, wallBarY, wallBarX + wallBarW, wallBarY + 3, 0xFF081018);
        int wallFillCol = wallRatio >= 0.999f ? 0xFFFFD700 : 0xFF5DADE2;
        int filled = Math.round(wallBarW * wallRatio);
        graphics.fill(wallBarX, wallBarY, wallBarX + filled, wallBarY + 3, wallFillCol);
        graphics.fill(wallBarX, wallBarY, wallBarX + filled, wallBarY + 1, 0x66FFFFFF);

        // 2. Lòng cầu: Sóng Chân Nguyên Hải 20 sắc (bán kính 18 — mép bị viền medallion che khít)
        EssenceVisualPalette.renderFluidOrbCore(graphics, orbCx, orbCy, ORB_RADIUS, ap, animSeconds);
        // 3. Mặt cầu thủy tinh 37x37 (tâm pixel 18)
        JadeUi.blitNative(graphics, JadeUi.ORB_GLASS_HUD, orbCx - ORB_RADIUS, orbCy - ORB_RADIUS,
                ORB_RADIUS * 2 + 1, ORB_RADIUS * 2 + 1);
        // 4. Khung Song Long 53x53 (tâm pixel 26)
        JadeUi.blitNative(graphics, JadeUi.MEDALLION, HUD_X, HUD_Y, JadeUi.MEDALLION_SIZE, JadeUi.MEDALLION_SIZE);

        // Cảnh báo Áp Lực Không Khiếu cao (>45%): viền đỏ nhấp nháy nhẹ quanh Medallion
        if (ap.getApertureStress() >= 45.0f) {
            int pulseAlpha = 110 + Math.round((float) Math.sin(animSeconds * 6.0f) * 90.0f);
            int warnCol = (Math.clamp(pulseAlpha, 50, 230) << 24) | 0xE74C3C;
            EssenceVisualPalette.drawCircleRing(graphics, orbCx, orbCy, half + 1, 1, warnCol);
        }

        // Con số Chân Nguyên ngay tâm cầu
        String essNum = String.format("%.0f", ap.getCurrentEssence());
        graphics.drawCenteredString(font, essNum, orbCx + 1, orbCy - 3, 0xFFFFFFFF);

        // 5. Cụm 4 ô Cổ Trùng 22x22 (item ở +3,+3)
        int slotStartX = bannerX + 10;
        int slotY = bannerY + bannerH + 3;
        boolean blinkOn = ((int) (animSeconds * 3.0f) % 2) == 0;
        for (int i = 0; i < 4; i++) {
            int sx = slotStartX + i * 24;
            JadeUi.blitNative(graphics, JadeUi.SLOT_22, sx, slotY, 22, 22);

            ItemStack guStack = ap.getStoredGu().get(i);
            if (!guStack.isEmpty()) {
                GuInstanceData inst = guStack.getOrDefault(ModDataComponents.GU_INSTANCE, GuInstanceData.DEFAULT_TAMED);
                if (inst.vitalGu()) {
                    graphics.renderOutline(sx, slotY, 22, 22, 0xFFFFD700);
                }

                graphics.renderItem(guStack, sx + 3, slotY + 3);

                float cd = player.getCooldowns().getCooldownPercent(guStack.getItem(), partialTick);
                if (cd > 0.0f) {
                    int cdH = Math.round(16 * cd);
                    graphics.fill(sx + 3, slotY + 19 - cdH, sx + 19, slotY + 19, 0x88AED6F1);
                }

                // Thanh Độ No 1px ở hàng trong cùng phía dưới ô + chấm đỏ nhấp nháy khi sắp chết đói (<30%)
                int barW = Math.round(16 * Math.clamp(inst.hunger() / 100.0f, 0f, 1f));
                int hCol = inst.hunger() < 30f ? 0xFFE74C3C : (inst.hunger() < 65f ? 0xFFF1C40F : 0xFF2ECC71);
                graphics.pose().pushPose();
                graphics.pose().translate(0.0f, 0.0f, 200.0f);
                graphics.fill(sx + 3, slotY + 18, sx + 19, slotY + 19, 0xFF000000);
                graphics.fill(sx + 3, slotY + 18, sx + 3 + barW, slotY + 19, hCol);
                if (inst.hunger() < 30f && blinkOn) {
                    graphics.fill(sx + 2, slotY + 2, sx + 5, slotY + 5, 0xFFFF3B30);
                }
                graphics.pose().popPose();
            }

            // Nhãn phím tắt góc trên phải, nằm trọn trong ô
            graphics.pose().pushPose();
            graphics.pose().translate(0.0f, 0.0f, 210.0f);
            graphics.drawString(font, SLOT_KEYS[i], sx + 22 - 2 - font.width(SLOT_KEYS[i]), slotY + 2, 0xFFFFE082, true);
            graphics.pose().popPose();
        }

        // 6. Dòng thông báo Đột Phá / Sát Chiêu + Buff Tửu Trùng & Cảnh báo Áp Lực gọn nhẹ
        int subInfoY = slotY + 25;
        StringBuilder statusLine = new StringBuilder();
        int statusColor = 0xFFFFE082;
        if (wallRatio >= 0.999f) {
            statusLine.append(Component.translatable("hud.guzhenren.ready_breakthrough").getString());
            statusColor = 0xFFFFD700;
        } else if (!ap.getKillerMoves().isEmpty()) {
            int kmIdx = Math.clamp(ap.getSelectedKillerMoveIndex(), 0, ap.getKillerMoves().size() - 1);
            AssembledKillerMove move = ap.getKillerMoves().get(kmIdx);
            String kmName = move.matchedRecipeId() != null
                    ? Component.translatable(move.displayName()).getString()
                    : move.displayName();
            statusLine.append("☯ [R] ").append(kmName);
        }
        if (ap.getLiquorBuffTicks() > 0) {
            if (!statusLine.isEmpty()) statusLine.append("  ");
            statusLine.append("✦ Tửu ").append((ap.getLiquorBuffTicks() + 19) / 20).append("s");
        }
        if (ap.getApertureStress() >= 45.0f) {
            if (!statusLine.isEmpty()) statusLine.append("  ");
            statusLine.append(String.format("⚠ Áp lực %.0f%%", ap.getApertureStress()));
            if (wallRatio < 0.999f) statusColor = 0xFFFF6B6B;
        }
        if (!statusLine.isEmpty()) {
            graphics.drawString(font, statusLine.toString(), slotStartX, subInfoY, statusColor, true);
        }
    }
}
