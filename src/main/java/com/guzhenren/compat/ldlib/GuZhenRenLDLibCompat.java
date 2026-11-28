package com.guzhenren.compat.ldlib;

import com.guzhenren.api.GuPath;
import com.guzhenren.attachment.ApertureData;
import com.guzhenren.network.ApertureActionPayload;
import com.guzhenren.registry.ModAttachments;
import com.lowdragmc.lowdraglib2.gui.holder.ModularUIScreen;
import com.lowdragmc.lowdraglib2.gui.ui.ModularUI;
import com.lowdragmc.lowdraglib2.gui.ui.UI;
import com.lowdragmc.lowdraglib2.gui.ui.UIElement;
import com.lowdragmc.lowdraglib2.gui.ui.elements.Button;
import com.lowdragmc.lowdraglib2.gui.ui.elements.Label;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.Map;
import java.util.Optional;

/**
 * Tích hợp LDLib2 (LowDragLib 2):
 * Màn hình Linh Giám Đạo Ngân dùng hệ thống Yoga Flexbox hiện đại của LDLib2.
 */
public final class GuZhenRenLDLibCompat {
    private GuZhenRenLDLibCompat() {}

    public static void openLDLibInspector() {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null) return;
        ApertureData ap = ModAttachments.getAperture(player);

        UIElement root = new UIElement()
                .lss("width", 280)
                .lss("height", 195)
                .lss("padding-all", 12)
                .lss("gap-all", 7);

        Label header = new Label().setValue(Component.literal("✦ Linh Giám Không Khiếu (LDLib2 Engine)"));
        root.addChild(header);

        String realmStr = ap.isAwakened()
                ? Component.translatable(ap.getRank().getTranslationKey()).getString() + " • "
                + Component.translatable(ap.getSubStage().getTranslationKey()).getString()
                + String.format(" | Chân Nguyên: %.0f/%.0f (%d%%)", ap.getCurrentEssence(), ap.getMaxEssence(), ap.getAptitudePercent())
                : "Chưa Khai Khiếu";
        root.addChild(new Label().setValue(Component.literal(realmStr)));

        StringBuilder daoSummary = new StringBuilder("Đạo Ngân Nội Tại: ");
        boolean any = false;
        for (Map.Entry<GuPath, Integer> e : ap.getAllDaoMarks().entrySet()) {
            if (e.getValue() > 0) {
                daoSummary.append(Component.translatable(e.getKey().getTranslationKey()).getString())
                        .append("=").append(e.getValue()).append(" ");
                any = true;
            }
        }
        if (!any) daoSummary.append("Thuần Khiết (0)");
        root.addChild(new Label().setValue(Component.literal(daoSummary.toString())));

        Button cultivateBtn = new Button()
                .setText(Component.translatable("screen.guzhenren.btn_cultivate_short"))
                .setOnClick(ev -> PacketDistributor.sendToServer(new ApertureActionPayload(
                        ApertureActionPayload.ACTION_CULTIVATE_OR_BREAKTHROUGH, 0, 0, Optional.empty())));
        root.addChild(cultivateBtn);

        Button backBtn = new Button()
                .setText(Component.literal("◀ Quay lại Không Khiếu Cổ Phong"))
                .setOnClick(ev -> PacketDistributor.sendToServer(new ApertureActionPayload(
                        ApertureActionPayload.ACTION_OPEN_APERTURE_MENU, 0, 0, Optional.empty())));
        root.addChild(backBtn);

        ModularUI modularUI = ModularUI.of(UI.of(root), player);
        mc.setScreen(new ModularUIScreen(modularUI, Component.literal("LDLib2 Aperture Inspector")));
    }
}
