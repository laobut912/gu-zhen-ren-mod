package com.guzhenren.client.hud;

import com.guzhenren.GuZhenRenMod;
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
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * HUD Góc Trái Trên Cùng (AAA Textured Ngọc Bích - Thanh Đồng Song Long):
 * - Nằm gọn ở góc trái trên cùng (x=6, y=6), tuyệt đối không bao giờ đè lên Hotbar, Offhand hay khung Chat.
 * - Kết hợp 3 lớp: Sóng Chân Nguyên Hải 20 sắc -> Mặt Cầu Thủy Tinh Phản Quang -> Khung Song Long Thanh Đồng Chạm Ngọc.
 */
public final class ApertureHudOverlay {
    private static final ResourceLocation MEDALLION_TEX =
            ResourceLocation.fromNamespaceAndPath(GuZhenRenMod.MOD_ID, "textures/gui/hud_medallion.png");
    private static final ResourceLocation ORB_GLASS_TEX =
            ResourceLocation.fromNamespaceAndPath(GuZhenRenMod.MOD_ID, "textures/gui/hud_orb_glass.png");
    private static final ResourceLocation BANNER_TEX =
            ResourceLocation.fromNamespaceAndPath(GuZhenRenMod.MOD_ID, "textures/gui/hud_banner.png");
    private static final ResourceLocation SLOT_TEX =
            ResourceLocation.fromNamespaceAndPath(GuZhenRenMod.MOD_ID, "textures/gui/hud_slot.png");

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

        // Neo cố định ở GÓC TRÁI TRÊN CÙNG (6, 6)
        int hudX = 6;
        int hudY = 6;
        int orbCx = hudX + 29; // 35
        int orbCy = hudY + 29; // 35

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();

        // 1. Lớp 1 (Trong lòng cầu): Sóng Chân Nguyên Hải 20 cấp (bán kính 18px để viền đồng Song Long che khít mép tròn!)
        EssenceVisualPalette.renderFluidOrbCore(graphics, orbCx, orbCy, 18, ap, animSeconds);

        // 2. Lớp 2: Mặt cầu Thủy Tinh Phản Quang 3D
        graphics.blit(ORB_GLASS_TEX, orbCx - 18, orbCy - 18, 0, 0, 36, 36, 64, 64);

        // 3. Lớp 3: Khung Song Long Thanh Đồng Chạm Ngọc Bích (58x58) ôm trọn mặt cầu
        graphics.blit(MEDALLION_TEX, hudX, hudY, 0, 0, 58, 58, 64, 64);

        // Con số Chân Nguyên sắc nét ngay tâm cầu (font 1.0x nguyên bản không nhòe)
        String essNum = String.format("%.0f", ap.getCurrentEssence());
        graphics.drawCenteredString(font, essNum, orbCx, orbCy - 4, 0xFFFFFFFF);

        // 4. Hoành Phi Ngọc Bích Mạ Vàng bên phải Medallion (150 x 30)
        int bannerX = hudX + 55;
        int bannerY = hudY + 1;
        graphics.blit(BANNER_TEX, bannerX, bannerY, 0, 0, 150, 30, 160, 38);

        var vis = EssenceVisualPalette.getEssenceVisual(ap.getRank(), ap.getEffectiveSubStage());
        String stageText = Component.translatable(ap.getRank().getTranslationKey()).getString()
                + " • " + Component.translatable(ap.getSubStage().getTranslationKey()).getString();
        graphics.drawString(font, stageText, bannerX + 10, bannerY + 7, vis.crestColor(), true);

        // Thanh tiến độ Ôn Dưỡng Khiếu Bích khảm bên dưới dòng Cảnh Giới
        int wallBarX = bannerX + 10;
        int wallBarY = bannerY + 19;
        int wallBarW = 128;
        float wallRatio = Math.clamp(ap.getWallProgress() / 100.0f, 0.0f, 1.0f);
        graphics.fill(wallBarX, wallBarY, wallBarX + wallBarW, wallBarY + 3, 0xCC081018);
        int wallFillCol = wallRatio >= 0.999f ? 0xFFFFD700 : 0xFF5DADE2;
        graphics.fill(wallBarX, wallBarY, wallBarX + Math.round(wallBarW * wallRatio), wallBarY + 3, wallFillCol);

        // 5. Cụm 4 Ô Cổ Trùng Chạm Ngọc & Đồng (24x24 mỗi ô)
        int slotStartX = bannerX + 4;
        int slotY = bannerY + 32;
        for (int i = 0; i < 4; i++) {
            int sx = slotStartX + i * 26;
            RenderSystem.enableBlend();
            graphics.blit(SLOT_TEX, sx, slotY, 0, 0, 24, 24, 24, 24);

            ItemStack guStack = ap.getStoredGu().get(i);
            if (!guStack.isEmpty()) {
                GuInstanceData inst = guStack.getOrDefault(ModDataComponents.GU_INSTANCE, GuInstanceData.DEFAULT_TAMED);
                if (inst.vitalGu()) {
                    graphics.renderOutline(sx + 1, slotY + 1, 22, 22, 0xAAFFD700);
                }

                graphics.renderItem(guStack, sx + 4, slotY + 4);

                // Thanh Độ No mảnh tinh tế dưới chân cổ trùng
                int barW = Math.round(16 * (inst.hunger() / 100.0f));
                int hCol = inst.hunger() < 30f ? 0xFFE74C3C : (inst.hunger() < 65f ? 0xFFF1C40F : 0xFF2ECC71);
                graphics.fill(sx + 4, slotY + 20, sx + 20, slotY + 21, 0xAA000000);
                graphics.fill(sx + 4, slotY + 20, sx + 4 + barW, slotY + 21, hCol);

                float cd = player.getCooldowns().getCooldownPercent(guStack.getItem(), partialTick);
                if (cd > 0.0f) {
                    int cdH = Math.round(18 * cd);
                    graphics.fill(sx + 3, slotY + 21 - cdH, sx + 21, slotY + 21, 0x88AED6F1);
                }
            }

            // Nhãn phím tắt sắc nét góc dưới phải ô
            graphics.pose().pushPose();
            graphics.pose().translate(0.0f, 0.0f, 200.0f);
            graphics.drawString(font, SLOT_KEYS[i], sx + 16, slotY + 14, 0xFFFFE082, true);
            graphics.pose().popPose();
        }

        // 6. Dòng thông báo Đột Phá hoặc Sát Chiêu gọn nhẹ ngay dưới 4 ô kỹ năng
        int subInfoY = slotY + 26;
        if (wallRatio >= 0.999f) {
            graphics.drawString(font, Component.translatable("hud.guzhenren.ready_breakthrough"), slotStartX, subInfoY, 0xFFFFD700, true);
        } else if (!ap.getKillerMoves().isEmpty()) {
            int kmIdx = Math.clamp(ap.getSelectedKillerMoveIndex(), 0, ap.getKillerMoves().size() - 1);
            AssembledKillerMove move = ap.getKillerMoves().get(kmIdx);
            String kmName = move.matchedRecipeId() != null
                    ? Component.translatable(move.displayName()).getString()
                    : move.displayName();
            graphics.drawString(font, "☯ [R] " + kmName, slotStartX, subInfoY, 0xFFFFE082, true);
        }
    }
}
