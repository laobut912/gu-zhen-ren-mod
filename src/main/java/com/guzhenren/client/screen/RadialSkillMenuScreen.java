package com.guzhenren.client.screen;

import com.guzhenren.attachment.ApertureData;
import com.guzhenren.client.ModKeyBindings;
import com.guzhenren.client.render.EssenceVisualPalette;
import com.guzhenren.component.GuInstanceData;
import com.guzhenren.content.item.GuWormItem;
import com.guzhenren.data.AssembledKillerMove;
import com.guzhenren.data.GuDefinition;
import com.guzhenren.network.ApertureActionPayload;
import com.guzhenren.registry.ModAttachments;
import com.guzhenren.registry.ModDataComponents;
import com.guzhenren.registry.ModDatapackRegistries;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;
import java.util.Optional;

/**
 * Bánh Xe Pháp Trận Chọn Nhanh (Radial Wheel — giữ phím [B]):
 * - Vòng Bát Quái 8 hướng tương ứng 8 Ô Cổ Trùng trong Không Khiếu (cho phép thôi động cả 8 ô tức thì!)
 * - 3 Lệnh Bài Sát Chiêu phía trên vòng tròn (lia chuột lên thả phím để Đổi & Thi Triển ngay Sát Chiêu đó).
 */
public class RadialSkillMenuScreen extends Screen {
    private static final int WHEEL_RADIUS = 64;
    private static final int DEADZONE_RADIUS = 20;

    private int hoveredGuSector = -1;
    private int hoveredKillerMoveIdx = -1;

    public RadialSkillMenuScreen() {
        super(Component.translatable("screen.guzhenren.radial_title"));
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        Player player = Minecraft.getInstance().player;
        if (player == null) return;
        ApertureData ap = ModAttachments.getAperture(player);

        int cx = this.width / 2;
        int cy = this.height / 2 + 8;

        hoveredGuSector = -1;
        hoveredKillerMoveIdx = -1;

        // Nền mờ nhẹ tập trung vào Bánh Xe Pháp Trận
        graphics.fill(0, 0, this.width, this.height, 0x55060A10);

        // 1. Vẽ 3 Lệnh Bài Sát Chiêu ở cung trên bánh xe
        List<AssembledKillerMove> moves = ap.getKillerMoves();
        if (!moves.isEmpty()) {
            int totalW = moves.size() * 98 + (moves.size() - 1) * 6;
            int startX = cx - totalW / 2;
            int plaqueY = cy - WHEEL_RADIUS - 42;

            for (int i = 0; i < moves.size(); i++) {
                AssembledKillerMove m = moves.get(i);
                int px = startX + i * 104;
                boolean hover = mouseX >= px && mouseX < px + 98 && mouseY >= plaqueY && mouseY < plaqueY + 22;
                if (hover) hoveredKillerMoveIdx = i;

                boolean selected = (i == ap.getSelectedKillerMoveIndex());
                graphics.fill(px, plaqueY, px + 98, plaqueY + 22, hover ? 0xEE2C1E0A : 0xCC101824);
                graphics.renderOutline(px, plaqueY, 98, 22, hover ? 0xFFFFF176 : (selected ? 0xFFFFD700 : 0xFF7D6638));

                String nm = m.matchedRecipeId() != null ? Component.translatable(m.displayName()).getString() : m.displayName();
                if (this.font.width(nm) > 90) {
                    nm = this.font.plainSubstrByWidth(nm, 86) + "..";
                }
                graphics.drawCenteredString(this.font, nm, px + 49, plaqueY + 7, hover ? 0xFFFFFFFF : 0xFFFFE082);
            }
        }

        // 2. Tính góc chuột cho 8 Hướng Bát Quái Cổ Trùng
        double dx = mouseX - cx;
        double dy = mouseY - cy;
        double dist = Math.hypot(dx, dy);
        if (hoveredKillerMoveIdx == -1 && dist >= DEADZONE_RADIUS && dist <= WHEEL_RADIUS + 34) {
            // Góc tính từ hướng Bắc (-PI/2) theo chiều kim đồng hồ, chia 8 cung 45°
            double angle = Math.atan2(dy, dx) + Math.PI / 2.0 + Math.PI / 8.0;
            if (angle < 0) angle += Math.PI * 2.0;
            hoveredGuSector = ((int) Math.floor(angle / (Math.PI / 4.0))) % 8;
        }

        // 3. Vẽ Vòng Bát Quái Pháp Trận & 8 Ô Cổ Trùng
        EssenceVisualPalette.drawCircleFilled(graphics, cx, cy, WHEEL_RADIUS + 16, 0xBB0B121C);
        EssenceVisualPalette.drawCircleRing(graphics, cx, cy, WHEEL_RADIUS + 16, 2, 0xFFC8A24A);
        EssenceVisualPalette.drawCircleRing(graphics, cx, cy, DEADZONE_RADIUS + 4, 1, 0x885DADE2);

        for (int i = 0; i < ApertureData.GU_SLOTS; i++) {
            float angle = -((float) Math.PI / 2f) + i * ((float) Math.PI / 4f);
            int nx = cx + Math.round(Mth.cos(angle) * WHEEL_RADIUS);
            int ny = cy + Math.round(Mth.sin(angle) * WHEEL_RADIUS);
            boolean isHovered = (i == hoveredGuSector);

            ItemStack st = ap.getStoredGu().get(i);
            boolean isVital = !st.isEmpty() && st.getOrDefault(ModDataComponents.GU_INSTANCE, GuInstanceData.DEFAULT_TAMED).vitalGu();

            int boxR = isHovered ? 15 : 13;
            EssenceVisualPalette.drawCircleFilled(graphics, nx, ny, boxR, isHovered ? 0xEE223B54 : 0xDD131E2B);
            EssenceVisualPalette.drawCircleRing(graphics, nx, ny, boxR, 2,
                    isHovered ? 0xFFFFF176 : (isVital ? 0xFFFFD700 : 0xFF6E5A32));

            if (!st.isEmpty()) {
                graphics.renderItem(st, nx - 8, ny - 8);
                if (isVital) {
                    graphics.drawString(this.font, "★", nx + 5, ny - 11, 0xFFFFD700, true);
                }
            } else {
                graphics.drawCenteredString(this.font, String.valueOf(i + 1), nx, ny - 4, 0xFF566573);
            }
        }

        // 4. Thông tin chi tiết ở Tâm Bánh Xe
        if (hoveredKillerMoveIdx != -1) {
            AssembledKillerMove m = moves.get(hoveredKillerMoveIdx);
            String nm = m.matchedRecipeId() != null ? Component.translatable(m.displayName()).getString() : m.displayName();
            graphics.drawCenteredString(this.font, "✦ Sát Chiêu: " + nm, cx, cy + WHEEL_RADIUS + 26, 0xFFFFE082);
            graphics.drawCenteredString(this.font, "Thả phím [B] để Đổi & Thi Triển", cx, cy + WHEEL_RADIUS + 38, 0xFFA9DFBF);
        } else if (hoveredGuSector != -1) {
            ItemStack st = ap.getStoredGu().get(hoveredGuSector);
            if (st.getItem() instanceof GuWormItem guItem) {
                Optional<GuDefinition> defOpt = ModDatapackRegistries.findGuDefinition(player.registryAccess(), guItem);
                float baseCost = defOpt.map(GuDefinition::baseEssenceCost).orElse(8.0f * guItem.getDefaultRank().getLevel());
                float effCost = ap.calculateEffectiveEssenceCost(guItem.getDefaultRank(), guItem.getDefaultPath(), baseCost);
                GuInstanceData inst = st.getOrDefault(ModDataComponents.GU_INSTANCE, GuInstanceData.DEFAULT_TAMED);

                graphics.drawCenteredString(this.font, st.getHoverName(), cx, cy + WHEEL_RADIUS + 26, 0xFFFFFFFF);
                graphics.drawCenteredString(this.font,
                        String.format("Chân Nguyên: %.1f | Độ no: %.0f%%", effCost, inst.hunger()),
                        cx, cy + WHEEL_RADIUS + 38, 0xFF76D7EA);
            } else {
                graphics.drawCenteredString(this.font, "Ô Không Khiếu #" + (hoveredGuSector + 1) + " (Trống)", cx, cy + WHEEL_RADIUS + 26, 0xFF95A5A6);
            }
        } else {
            graphics.drawCenteredString(this.font, "Luân Bàn Không Khiếu — Lia chuột & thả [B]", cx, cy + WHEEL_RADIUS + 26, 0xFFE6C365);
        }
    }

    @Override
    public void tick() {
        super.tick();
        Minecraft mc = Minecraft.getInstance();
        long window = mc.getWindow().getWindow();
        InputConstants.Key boundKey = ModKeyBindings.CYCLE_KILLER_MOVE.getKey();
        if (boundKey.getType() == InputConstants.Type.KEYSYM && boundKey.getValue() != InputConstants.UNKNOWN.getValue()) {
            if (!InputConstants.isKeyDown(window, boundKey.getValue())) {
                triggerSelectionAndClose();
            }
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            triggerSelectionAndClose();
            return true;
        } else if (button == 1 && hoveredKillerMoveIdx != -1) {
            // Chuột phải vào Lệnh Bài Sát Chiêu: Chỉ chuyển sang Sát Chiêu đó mà chưa tung ngay
            PacketDistributor.sendToServer(new ApertureActionPayload(
                    ApertureActionPayload.ACTION_SELECT_KILLER_MOVE, hoveredKillerMoveIdx, 0, Optional.empty()));
            this.onClose();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private void triggerSelectionAndClose() {
        if (hoveredKillerMoveIdx != -1) {
            PacketDistributor.sendToServer(new ApertureActionPayload(
                    ApertureActionPayload.ACTION_SELECT_KILLER_MOVE, hoveredKillerMoveIdx, 0, Optional.empty()));
            PacketDistributor.sendToServer(new ApertureActionPayload(
                    ApertureActionPayload.ACTION_CAST_KILLER_MOVE, 0, 0, Optional.empty()));
        } else if (hoveredGuSector != -1) {
            PacketDistributor.sendToServer(new ApertureActionPayload(
                    ApertureActionPayload.ACTION_ACTIVATE_GU, hoveredGuSector, 0, Optional.empty()));
        }
        this.onClose();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
