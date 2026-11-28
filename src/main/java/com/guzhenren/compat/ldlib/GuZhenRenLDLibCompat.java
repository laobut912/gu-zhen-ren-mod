package com.guzhenren.compat.ldlib;

import com.guzhenren.api.GuPath;
import com.guzhenren.attachment.ApertureData;
import com.guzhenren.client.gui.JadeUi;
import com.guzhenren.client.render.EssenceVisualPalette;
import com.guzhenren.component.GuInstanceData;
import com.guzhenren.data.AssembledKillerMove;
import com.guzhenren.network.ApertureActionPayload;
import com.guzhenren.registry.ModAttachments;
import com.guzhenren.registry.ModDataComponents;
import com.lowdragmc.lowdraglib2.gui.holder.ModularUIScreen;
import com.lowdragmc.lowdraglib2.gui.sync.bindings.impl.SupplierDataSource;
import com.lowdragmc.lowdraglib2.gui.texture.*;
import com.lowdragmc.lowdraglib2.gui.ui.ModularUI;
import com.lowdragmc.lowdraglib2.gui.ui.UI;
import com.lowdragmc.lowdraglib2.gui.ui.UIElement;
import com.lowdragmc.lowdraglib2.gui.ui.data.Horizontal;
import com.lowdragmc.lowdraglib2.gui.ui.data.TextWrap;
import com.lowdragmc.lowdraglib2.gui.ui.data.Vertical;
import com.lowdragmc.lowdraglib2.gui.ui.elements.Button;
import com.lowdragmc.lowdraglib2.gui.ui.elements.Label;
import com.lowdragmc.lowdraglib2.gui.ui.elements.ProgressBar;
import com.lowdragmc.lowdraglib2.gui.ui.elements.ScrollerView;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * Tích hợp LDLib2 (LowDragLib 2):
 * Màn hình Linh Giám Không Khiếu & Phân Tích Đạo Ngân dùng khung Ngọc Bích - Thanh Đồng đồng bộ
 * với giao diện chính [K], kết hợp thanh tiến độ động (ProgressBar) và bảng cuộn (ScrollerView).
 */
public final class GuZhenRenLDLibCompat {
    private static final IGuiTexture PLAQUE_HEADER_BG = GuiTextureGroup.of(
            new ColorRectTexture(0xEE183F36),
            new ColorBorderTexture(1, JadeUi.BRONZE_LT)
    );
    private static final IGuiTexture INSET_CARD_BG = GuiTextureGroup.of(
            new ColorRectTexture(0xC8050C0A),
            new ColorBorderTexture(1, 0xFF2E5A4E)
    );
    private static final IGuiTexture ROW_BG = GuiTextureGroup.of(
            new ColorRectTexture(0x880D1B18),
            new ColorBorderTexture(1, 0xFF23473E)
    );
    private static final IGuiTexture BTN_BASE = GuiTextureGroup.of(
            new ColorRectTexture(0xEE183E36),
            new ColorBorderTexture(1, JadeUi.BRONZE_LT)
    );
    private static final IGuiTexture BTN_HOVER = GuiTextureGroup.of(
            new ColorRectTexture(0xEE276154),
            new ColorBorderTexture(1, JadeUi.GOLD)
    );
    private static final IGuiTexture BTN_PRESSED = GuiTextureGroup.of(
            new ColorRectTexture(0xEE0E2722),
            new ColorBorderTexture(1, JadeUi.GOLD)
    );
    private static final IGuiTexture BAR_TRACK = GuiTextureGroup.of(
            new ColorRectTexture(0xEE071014),
            new ColorBorderTexture(1, JadeUi.OUTLINE)
    );

    private GuZhenRenLDLibCompat() {}

    public static void openLDLibInspector() {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null) return;
        ApertureData ap = ModAttachments.getAperture(player);

        // 1. Khung Ngọc Thạch 320 x 228 dùng đúng texture aperture_tablet.png 1:1
        UIElement root = new UIElement()
                .lss("width", JadeUi.TABLET_W)
                .lss("height", JadeUi.TABLET_H)
                .lss("padding-all", 11)
                .lss("gap-all", 6)
                .lss("flex-direction", "column")
                .style(s -> s.backgroundTexture(SpriteTexture.of(JadeUi.TABLET)));

        // 2. Hoành phi tiêu đề trên cùng
        UIElement headerBar = new UIElement()
                .lss("height", 22)
                .lss("padding-horizontal", 8)
                .lss("flex-direction", "row")
                .lss("align-items", "center")
                .lss("justify-content", "space-between")
                .style(s -> s.backgroundTexture(PLAQUE_HEADER_BG));

        headerBar.addChild(styledLabel("✦ Linh Giám Không Khiếu", 0xFFFFE082, true));

        String badgeStr;
        int badgeColor;
        if (ap.isAwakened()) {
            var vis = EssenceVisualPalette.getEssenceVisual(ap.getRank(), ap.getEffectiveSubStage());
            badgeStr = Component.translatable(ap.getRank().getTranslationKey()).getString()
                    + " • " + Component.translatable(ap.getSubStage().getTranslationKey()).getString()
                    + " (" + ap.getAptitudePercent() + "%)";
            badgeColor = vis.crestColor();
        } else {
            badgeStr = "Phàm Nhân • Chưa Khai Khiếu";
            badgeColor = 0xFFE74C3C;
        }
        headerBar.addChild(styledLabel(badgeStr, badgeColor, true));
        root.addChild(headerBar);

        // 3. Phần thân chia 2 cột song song
        UIElement body = new UIElement()
                .lss("flex-grow", 1)
                .lss("flex-direction", "row")
                .lss("gap-all", 6);

        // ----- CỘT TRÁI: Tiến độ động + Danh sách Cổ Trùng -----
        UIElement leftCol = new UIElement()
                .lss("width", 148)
                .lss("padding-all", 6)
                .lss("gap-all", 4)
                .lss("flex-direction", "column")
                .style(s -> s.backgroundTexture(INSET_CARD_BG));

        leftCol.addChild(styledLabel("Chân Nguyên & Khiếu Bích", JadeUi.TEXT_GOLD, false));

        int essBarColor = ap.isAwakened()
                ? EssenceVisualPalette.getEssenceVisual(ap.getRank(), ap.getEffectiveSubStage()).bodyColor()
                : 0xFF4A5568;

        leftCol.addChild(createLiveBar(
                () -> {
                    ApertureData cur = liveAperture();
                    return Math.clamp(cur.getCurrentEssence() / Math.max(1f, cur.getMaxEssence()), 0f, 1f);
                },
                () -> {
                    ApertureData cur = liveAperture();
                    return Component.literal(String.format("Chân Nguyên: %.0f / %.0f", cur.getCurrentEssence(), cur.getMaxEssence()));
                },
                essBarColor
        ));

        leftCol.addChild(createLiveBar(
                () -> Math.clamp(liveAperture().getWallProgress() / 100f, 0f, 1f),
                () -> Component.literal(String.format("Khiếu Bích: %.0f%%", liveAperture().getWallProgress())),
                0xFF3498DB
        ));

        leftCol.addChild(createLiveBar(
                () -> Math.clamp(liveAperture().getApertureStress() / 100f, 0f, 1f),
                () -> Component.literal(String.format("Áp lực Khiếu: %.0f%%", liveAperture().getApertureStress())),
                0xFFC0392B
        ));

        leftCol.addChild(styledLabel("Cổ Trùng Đang Nuôi", JadeUi.TEXT_GOLD, false));

        ScrollerView guScroller = new ScrollerView();
        guScroller.lss("flex-grow", 1);
        guScroller.viewContainer(vc -> vc.lss("gap-all", 3).lss("padding-all", 1));

        int guCount = 0;
        for (int i = 0; i < ApertureData.GU_SLOTS; i++) {
            ItemStack st = ap.getStoredGu().get(i);
            if (st.isEmpty()) continue;
            guCount++;
            GuInstanceData inst = st.getOrDefault(ModDataComponents.GU_INSTANCE, GuInstanceData.DEFAULT_TAMED);
            UIElement row = new UIElement()
                    .lss("height", 20)
                    .lss("padding-horizontal", 3)
                    .lss("flex-direction", "row")
                    .lss("align-items", "center")
                    .lss("gap-all", 4)
                    .style(s -> s.backgroundTexture(ROW_BG));

            UIElement icon = new UIElement()
                    .lss("width", 14)
                    .lss("height", 14)
                    .style(s -> s.backgroundTexture(new ItemStackTexture(st)));
            row.addChild(icon);

            UIElement textCol = new UIElement()
                    .lss("flex-grow", 1)
                    .lss("flex-direction", "column");
            String name = (inst.vitalGu() ? "★ " : "") + st.getHoverName().getString();
            textCol.addChild(smallLabel(name, inst.vitalGu() ? 0xFFFFD700 : 0xFFE5E8E8));
            textCol.addChild(smallLabel(String.format("No %.0f%% • Luyện %.0f%%", inst.hunger(), inst.refinementProgress()),
                    inst.isWeakened() ? 0xFFE74C3C : 0xFFA9DFBF));
            row.addChild(textCol);

            guScroller.addScrollViewChild(row);
        }
        if (guCount == 0) {
            guScroller.addScrollViewChild(smallLabel("Chưa có Cổ Trùng. Hãy kéo Cổ vào cầu ở [K].", 0xFF8E9E9A));
        }
        leftCol.addChild(guScroller);
        body.addChild(leftCol);

        // ----- CỘT PHẢI: Phân tích Đạo Ngân & Sát Chiêu -----
        UIElement rightCol = new UIElement()
                .lss("flex-grow", 1)
                .lss("padding-all", 6)
                .lss("gap-all", 4)
                .lss("flex-direction", "column")
                .style(s -> s.backgroundTexture(INSET_CARD_BG));

        rightCol.addChild(styledLabel("Phân Tích Đạo Ngân", JadeUi.TEXT_GOLD, false));

        ScrollerView daoScroller = new ScrollerView();
        daoScroller.lss("flex-grow", 1);
        daoScroller.viewContainer(vc -> vc.lss("gap-all", 3).lss("padding-all", 1));

        boolean anyDao = false;
        for (Map.Entry<GuPath, Integer> e : ap.getAllDaoMarks().entrySet()) {
            if (e.getValue() <= 0) continue;
            anyDao = true;
            GuPath path = e.getKey();
            int marks = e.getValue();
            float mult = ap.computePathPowerMultiplier(path);
            float pen = ap.computeEssenceConflictPenalty(path);

            UIElement row = new UIElement()
                    .lss("padding-all", 3)
                    .lss("flex-direction", "column")
                    .lss("gap-all", 1)
                    .style(s -> s.backgroundTexture(ROW_BG));

            UIElement top = new UIElement()
                    .lss("flex-direction", "row")
                    .lss("align-items", "center")
                    .lss("gap-all", 4);
            top.addChild(new UIElement()
                    .lss("width", 6)
                    .lss("height", 6)
                    .style(s -> s.backgroundTexture(new ColorRectTexture(0xFF000000 | path.getColor()))));
            top.addChild(smallLabel(Component.translatable(path.getTranslationKey()).getString() + ": " + marks + " Đạo Ngân", 0xFFFFF59D));
            row.addChild(top);
            row.addChild(smallLabel(String.format("Uy lực: %.0f%% • Tiêu hao CN: %.0f%%", mult * 100f, pen * 100f), 0xFF76D7EA));
            daoScroller.addScrollViewChild(row);
        }
        if (!anyDao) {
            UIElement pureCard = new UIElement()
                    .lss("padding-all", 4)
                    .lss("flex-direction", "column")
                    .lss("gap-all", 2)
                    .style(s -> s.backgroundTexture(ROW_BG));
            pureCard.addChild(smallLabel("Thân Thể Thuần Khiết (0 Đạo Ngân)", 0xFFA9DFBF));
            pureCard.addChild(smallLabel("Mọi Lưu Phái có uy lực 100%, chưa bị xung khắc Chân Nguyên.", 0xFF9FB3AE));
            daoScroller.addScrollViewChild(pureCard);
        }

        // Thẻ Ma Tính & Sát Chiêu hiện hành
        UIElement metaCard = new UIElement()
                .lss("padding-all", 4)
                .lss("flex-direction", "column")
                .lss("gap-all", 2)
                .style(s -> s.backgroundTexture(ROW_BG));
        metaCard.addChild(smallLabel("Ma Tính: " + ap.getDemonicScore()
                + (ap.getDemonicScore() >= 50 ? " (Ma Đạo)" : " (Chính Đạo / Tán Tu)"),
                ap.getDemonicScore() >= 50 ? 0xFFE74C3C : 0xFFAED6F1));
        List<AssembledKillerMove> moves = ap.getKillerMoves();
        if (!moves.isEmpty()) {
            int idx = Math.clamp(ap.getSelectedKillerMoveIndex(), 0, moves.size() - 1);
            AssembledKillerMove mv = moves.get(idx);
            String mvName = mv.matchedRecipeId() != null ? Component.translatable(mv.displayName()).getString() : mv.displayName();
            metaCard.addChild(smallLabel("Sát Chiêu [R]: " + mvName, 0xFFFFE082));
        } else {
            metaCard.addChild(smallLabel("Sát Chiêu [R]: Chưa thiết lập", 0xFF8E9E9A));
        }
        daoScroller.addScrollViewChild(metaCard);

        rightCol.addChild(daoScroller);
        body.addChild(rightCol);
        root.addChild(body);

        // 4. Hàng nút thao tác Ngọc Bích - Thanh Đồng dưới đáy
        UIElement footer = new UIElement()
                .lss("height", 20)
                .lss("flex-direction", "row")
                .lss("gap-all", 6);

        boolean readyBreak = ap.getWallProgress() >= 99.9f;
        Button cultivateBtn = styledButton(
                Component.translatable(readyBreak ? "screen.guzhenren.btn_breakthrough_now" : "screen.guzhenren.btn_cultivate_short"),
                readyBreak ? 0xFFFFE082 : 0xFFE5E8E8,
                () -> PacketDistributor.sendToServer(new ApertureActionPayload(
                        ApertureActionPayload.ACTION_CULTIVATE_OR_BREAKTHROUGH, 0, 0, Optional.empty()))
        );
        cultivateBtn.lss("flex-grow", 1);
        footer.addChild(cultivateBtn);

        Button backBtn = styledButton(
                Component.literal("◀ Quay lại Không Khiếu"),
                0xFFFFE082,
                () -> PacketDistributor.sendToServer(new ApertureActionPayload(
                        ApertureActionPayload.ACTION_OPEN_APERTURE_MENU, 0, 0, Optional.empty()))
        );
        backBtn.lss("flex-grow", 1);
        footer.addChild(backBtn);

        root.addChild(footer);

        ModularUI modularUI = ModularUI.of(UI.of(root), player);
        mc.setScreen(new JadeModularScreen(modularUI, Component.literal("Linh Giám Không Khiếu")));
    }

    private static ApertureData liveAperture() {
        Player p = Minecraft.getInstance().player;
        return p != null ? ModAttachments.getAperture(p) : new ApertureData();
    }

    private static Label styledLabel(String text, int color, boolean shadow) {
        Label lbl = new Label();
        lbl.setValue(Component.literal(text));
        lbl.textStyle(ts -> ts.textColor(color).textShadow(shadow).adaptiveWidth(true).adaptiveHeight(true));
        return lbl;
    }

    private static Label smallLabel(String text, int color) {
        Label lbl = new Label();
        lbl.setValue(Component.literal(text));
        lbl.textStyle(ts -> ts.textColor(color).textShadow(false).textWrap(TextWrap.WRAP).adaptiveHeight(true));
        return lbl;
    }

    private static ProgressBar createLiveBar(Supplier<Float> progressSupplier, Supplier<Component> textSupplier, int fillColor) {
        ProgressBar pb = new ProgressBar();
        pb.lss("height", 14);
        pb.setRange(0f, 1f);
        pb.setValue(progressSupplier.get());
        pb.bindDataSource(SupplierDataSource.of(progressSupplier));
        pb.barContainer(c -> c.style(s -> s.backgroundTexture(BAR_TRACK)).lss("padding-all", 1));
        pb.bar(b -> b.style(s -> s.backgroundTexture(new ColorRectTexture(fillColor))));
        pb.label(l -> {
            l.setValue(textSupplier.get());
            l.bindDataSource(SupplierDataSource.of(textSupplier));
            l.textStyle(ts -> ts.textColor(0xFFFFFFFF).textShadow(true)
                    .textAlignHorizontal(Horizontal.CENTER)
                    .textAlignVertical(Vertical.CENTER));
        });
        return pb;
    }

    private static Button styledButton(Component text, int textColor, Runnable onClick) {
        Button btn = new Button();
        btn.lss("height", 20);
        btn.setText(text);
        btn.buttonStyle(bs -> bs
                .baseTexture(BTN_BASE)
                .hoverTexture(BTN_HOVER)
                .pressedTexture(BTN_PRESSED));
        btn.textStyle(ts -> ts.textColor(textColor).textShadow(true)
                .textAlignHorizontal(Horizontal.CENTER)
                .textAlignVertical(Vertical.CENTER));
        btn.setOnClick(ev -> onClick.run());
        return btn;
    }

    /**
     * Subclass của ModularUIScreen thêm lớp nền mờ tối phía sau bảng ngọc,
     * đồng bộ với màn hình Container [K] để chữ không bị chìm vào địa hình thế giới.
     */
    private static final class JadeModularScreen extends ModularUIScreen {
        JadeModularScreen(ModularUI modularUI, Component title) {
            super(modularUI, title);
        }

        @Override
        public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            graphics.fill(0, 0, this.width, this.height, 0xB8080D10);
            super.renderBackground(graphics, mouseX, mouseY, partialTick);
        }
    }
}
