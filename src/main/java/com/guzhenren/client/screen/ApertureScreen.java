package com.guzhenren.client.screen;

import com.guzhenren.api.GuPath;
import com.guzhenren.attachment.ApertureData;
import com.guzhenren.component.GuInstanceData;
import com.guzhenren.data.AssembledKillerMove;
import com.guzhenren.data.GuRefinementRecipe;
import com.guzhenren.network.ApertureActionPayload;
import com.guzhenren.registry.ModAttachments;
import com.guzhenren.registry.ModDataComponents;
import com.guzhenren.registry.ModDatapackRegistries;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Giao diện trung tâm của Cổ Sư (phím K):
 * Tab 0: Không Khiếu, Ôn Dưỡng, Nuôi Cổ & Bản Mệnh Cổ
 * Tab 1: Hợp Luyện Cổ Phương (Data-Driven)
 * Tab 2: Lắp Ghép & Quản Lý Sát Chiêu
 */
public class ApertureScreen extends Screen {
    private int currentTab = 0;
    private int selectedSlot = 0;
    private int selectedRecipeIndex = 0;
    private int supportBitmask = 0;

    private int leftPos;
    private int topPos;
    private final int panelWidth = 300;
    private final int panelHeight = 205;

    public ApertureScreen(int initialTab) {
        super(Component.translatable("screen.guzhenren.aperture_title"));
        this.currentTab = initialTab;
    }

    @Override
    protected void init() {
        this.clearWidgets();
        this.leftPos = (this.width - panelWidth) / 2;
        this.topPos = (this.height - panelHeight) / 2;

        // 3 Nút chuyển Tab trên đỉnh
        this.addRenderableWidget(Button.builder(Component.translatable("screen.guzhenren.tab_aperture"), b -> switchTab(0))
                .bounds(leftPos + 6, topPos - 22, 92, 20).build());
        this.addRenderableWidget(Button.builder(Component.translatable("screen.guzhenren.tab_refinement"), b -> switchTab(1))
                .bounds(leftPos + 104, topPos - 22, 92, 20).build());
        this.addRenderableWidget(Button.builder(Component.translatable("screen.guzhenren.tab_killermove"), b -> switchTab(2))
                .bounds(leftPos + 202, topPos - 22, 92, 20).build());

        if (currentTab == 0) {
            initApertureTab();
        } else if (currentTab == 1) {
            initRefinementTab();
        } else {
            initKillerMoveTab();
        }
    }

    private void switchTab(int tab) {
        this.currentTab = tab;
        this.init();
    }

    private void initApertureTab() {
        int btnX = leftPos + 158;
        int btnY = topPos + 34;

        // Thao tác trên ô Cổ đang chọn
        this.addRenderableWidget(Button.builder(Component.translatable("screen.guzhenren.btn_swap_hand"), b ->
                        sendAction(ApertureActionPayload.ACTION_SWAP_HAND_WITH_SLOT, selectedSlot, 0, Optional.empty()))
                .bounds(btnX, btnY, 132, 20).build());

        this.addRenderableWidget(Button.builder(Component.translatable("screen.guzhenren.btn_feed_gu"), b ->
                        sendAction(ApertureActionPayload.ACTION_FEED_SLOT, selectedSlot, 0, Optional.empty()))
                .bounds(btnX, btnY + 24, 132, 20).build());

        this.addRenderableWidget(Button.builder(Component.translatable("screen.guzhenren.btn_refine_wild"), b ->
                        sendAction(ApertureActionPayload.ACTION_REFINE_WILD_SLOT, selectedSlot, 0, Optional.empty()))
                .bounds(btnX, btnY + 48, 132, 20).build());

        this.addRenderableWidget(Button.builder(Component.translatable("screen.guzhenren.btn_bind_vital"), b ->
                        sendAction(ApertureActionPayload.ACTION_BIND_VITAL_SLOT, selectedSlot, 0, Optional.empty()))
                .bounds(btnX, btnY + 72, 132, 20).build());

        this.addRenderableWidget(Button.builder(Component.translatable("screen.guzhenren.btn_cultivate_wall"), b ->
                        sendAction(ApertureActionPayload.ACTION_CULTIVATE_OR_BREAKTHROUGH, 0, 0, Optional.empty()))
                .bounds(btnX, btnY + 98, 132, 20).build());

        this.addRenderableWidget(Button.builder(Component.translatable("screen.guzhenren.btn_store_feed_pouch"), b ->
                        sendAction(ApertureActionPayload.ACTION_STORE_FEED_POUCH, 0, 0, Optional.empty()))
                .bounds(btnX, btnY + 122, 132, 20).build());
    }

    private void initRefinementTab() {
        List<GuRefinementRecipe> recipes = getClientRecipes();
        this.addRenderableWidget(Button.builder(Component.literal("◀ Trước"), b -> {
            if (!recipes.isEmpty()) {
                selectedRecipeIndex = Math.floorMod(selectedRecipeIndex - 1, recipes.size());
            }
        }).bounds(leftPos + 14, topPos + 168, 68, 20).build());

        this.addRenderableWidget(Button.builder(Component.literal("Tiếp ▶"), b -> {
            if (!recipes.isEmpty()) {
                selectedRecipeIndex = Math.floorMod(selectedRecipeIndex + 1, recipes.size());
            }
        }).bounds(leftPos + 88, topPos + 168, 68, 20).build());

        this.addRenderableWidget(Button.builder(Component.translatable("screen.guzhenren.btn_execute_refine"), b -> {
            List<GuRefinementRecipe> list = getClientRecipes();
            if (!list.isEmpty()) {
                GuRefinementRecipe rec = list.get(Math.clamp(selectedRecipeIndex, 0, list.size() - 1));
                sendAction(ApertureActionPayload.ACTION_EXECUTE_REFINEMENT, 0, 0, Optional.of(rec.id()));
            }
        }).bounds(leftPos + 166, topPos + 168, 120, 20).build());
    }

    private void initKillerMoveTab() {
        this.addRenderableWidget(Button.builder(Component.translatable("screen.guzhenren.btn_assemble_killermove"), b ->
                        sendAction(ApertureActionPayload.ACTION_ASSEMBLE_KILLER_MOVE, selectedSlot, supportBitmask, Optional.empty()))
                .bounds(leftPos + 150, topPos + 146, 138, 20).build());

        this.addRenderableWidget(Button.builder(Component.translatable("screen.guzhenren.btn_cycle_killermove"), b ->
                        sendAction(ApertureActionPayload.ACTION_CYCLE_KILLER_MOVE, 0, 0, Optional.empty()))
                .bounds(leftPos + 150, topPos + 170, 138, 20).build());
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (currentTab == 0 || currentTab == 2) {
            // Nhấp chọn 8 ô Cổ Trùng trong Không Khiếu (lưới 4x2)
            int gridX = leftPos + 14;
            int gridY = topPos + 46;
            for (int i = 0; i < ApertureData.GU_SLOTS; i++) {
                int col = i % 4;
                int row = i / 4;
                int sx = gridX + col * 30;
                int sy = gridY + row * 30;
                if (mouseX >= sx && mouseX < sx + 24 && mouseY >= sy && mouseY < sy + 24) {
                    if (currentTab == 2 && button == 1) {
                        // Chuột phải ở Tab Sát Chiêu: Bật/tắt Phụ Cổ!
                        if (i != selectedSlot) {
                            supportBitmask ^= (1 << i);
                        }
                    } else {
                        selectedSlot = i;
                        supportBitmask &= ~(1 << i);
                    }
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics, mouseX, mouseY, partialTick);

        // Khung nền chính phong cách cổ điển tối màu
        graphics.fill(leftPos, topPos, leftPos + panelWidth, topPos + panelHeight, 0xE610151E);
        graphics.renderOutline(leftPos, topPos, panelWidth, panelHeight, 0xFF6B8E9B);

        Player player = Minecraft.getInstance().player;
        if (player != null) {
            ApertureData ap = ModAttachments.getAperture(player);
            if (currentTab == 0) {
                renderApertureTabContent(graphics, ap);
            } else if (currentTab == 1) {
                renderRefinementTabContent(graphics, ap);
            } else {
                renderKillerMoveTabContent(graphics, ap);
            }
        }

        super.render(graphics, mouseX, mouseY, partialTick);
    }

    private void renderApertureTabContent(GuiGraphics graphics, ApertureData ap) {
        graphics.drawString(this.font, Component.translatable("screen.guzhenren.aperture_title"), leftPos + 12, topPos + 10, 0xFFFFD700, true);
        if (!ap.isAwakened()) {
            graphics.drawString(this.font, Component.translatable("message.guzhenren.not_awakened"), leftPos + 14, topPos + 28, 0xFFE74C3C, false);
            return;
        }

        String rankInfo = Component.translatable(ap.getRank().getTranslationKey()).getString()
                + " " + Component.translatable(ap.getSubStage().getTranslationKey()).getString()
                + " | " + Component.translatable(ap.getAptitudeGrade().getTranslationKey()).getString()
                + " (" + ap.getAptitudePercent() + "%)";
        graphics.drawString(this.font, rankInfo, leftPos + 12, topPos + 24, 0xFF5DADE2, false);

        // Vẽ 8 Ô Cổ Trùng trong Không Khiếu
        int gridX = leftPos + 14;
        int gridY = topPos + 46;
        for (int i = 0; i < ApertureData.GU_SLOTS; i++) {
            int sx = gridX + (i % 4) * 30;
            int sy = gridY + (i / 4) * 30;
            int borderColor = (i == selectedSlot) ? 0xFFFFD700 : 0xFF4A6572;
            graphics.fill(sx, sy, sx + 24, sy + 24, 0xFF1B2430);
            graphics.renderOutline(sx, sy, 24, 24, borderColor);

            ItemStack st = ap.getStoredGu().get(i);
            if (!st.isEmpty()) {
                graphics.renderItem(st, sx + 4, sy + 4);
                GuInstanceData inst = st.getOrDefault(ModDataComponents.GU_INSTANCE, GuInstanceData.DEFAULT_TAMED);
                if (inst.vitalGu()) {
                    graphics.drawString(this.font, "★", sx + 16, sy + 2, 0xFFFFD700, true);
                }
            }
        }

        // Thông tin chi tiết Cổ đang chọn
        ItemStack sel = ap.getStoredGu().get(selectedSlot);
        int infoY = topPos + 112;
        if (!sel.isEmpty()) {
            GuInstanceData inst = sel.getOrDefault(ModDataComponents.GU_INSTANCE, GuInstanceData.DEFAULT_TAMED);
            graphics.drawString(this.font, sel.getHoverName(), leftPos + 14, infoY, 0xFFFFFFFF, false);
            graphics.drawString(this.font, String.format("Độ no: %.0f%% | Luyện hóa: %.0f%%",
                    inst.hunger(), inst.refinementProgress()), leftPos + 14, infoY + 12, 0xFFA9DFBF, false);
        } else {
            graphics.drawString(this.font, "Ô Không Khiếu #" + (selectedSlot + 1) + " (Trống)", leftPos + 14, infoY, 0xFF95A5A6, false);
        }

        // Túi Nuôi Cổ Tự Động (6 ô nhỏ dưới góc trái)
        graphics.drawString(this.font, "Túi Nuôi Cổ Tự Động:", leftPos + 14, topPos + 142, 0xFFF39C12, false);
        for (int i = 0; i < ApertureData.FEED_POUCH_SLOTS; i++) {
            int px = leftPos + 14 + i * 22;
            int py = topPos + 154;
            graphics.fill(px, py, px + 20, py + 20, 0xFF182028);
            graphics.renderOutline(px, py, 20, 20, 0xFF566573);
            ItemStack food = ap.getFeedPouch().get(i);
            if (!food.isEmpty()) {
                graphics.renderItem(food, px + 2, py + 2);
                graphics.renderItemDecorations(this.font, food, px + 2, py + 2);
            }
        }

        // Hiển thị Đạo Ngân tiêu biểu
        StringBuilder daoStr = new StringBuilder("Đạo Ngân: ");
        boolean anyDao = false;
        for (Map.Entry<GuPath, Integer> e : ap.getAllDaoMarks().entrySet()) {
            if (e.getValue() > 0) {
                daoStr.append(Component.translatable(e.getKey().getTranslationKey()).getString())
                        .append(" ").append(e.getValue()).append("  ");
                anyDao = true;
            }
        }
        if (!anyDao) daoStr.append("0");
        graphics.drawString(this.font, daoStr.toString(), leftPos + 14, topPos + 182, 0xFFD2B4DE, false);
    }

    private void renderRefinementTabContent(GuiGraphics graphics, ApertureData ap) {
        graphics.drawString(this.font, Component.translatable("screen.guzhenren.tab_refinement"), leftPos + 14, topPos + 12, 0xFFFFD700, true);
        List<GuRefinementRecipe> recipes = getClientRecipes();
        if (recipes.isEmpty()) {
            graphics.drawString(this.font, "Chưa tải được Cổ Phương.", leftPos + 14, topPos + 36, 0xFF95A5A6, false);
            return;
        }

        GuRefinementRecipe rec = recipes.get(Math.clamp(selectedRecipeIndex, 0, recipes.size() - 1));
        boolean unlocked = !rec.requiresUnlock() || ap.getUnlockedRecipes().contains(rec.id());

        graphics.drawString(this.font, String.format("Cổ Phương (%d/%d): %s",
                selectedRecipeIndex + 1, recipes.size(), rec.id().getPath()), leftPos + 14, topPos + 30, 0xFF5DADE2, false);

        if (!unlocked) {
            graphics.drawString(this.font, "??? [Cổ Phương Bí Truyền - Cần Trúc Giản hoặc Linh Cơ Cổ suy diễn]",
                    leftPos + 14, topPos + 56, 0xFFE74C3C, false);
            return;
        }

        Item resultItem = BuiltInRegistries.ITEM.get(rec.resultGu());
        Item primaryItem = BuiltInRegistries.ITEM.get(rec.primaryGu());

        graphics.drawString(this.font, "Thành phẩm:", leftPos + 14, topPos + 52, 0xFFA9DFBF, false);
        graphics.renderItem(new ItemStack(resultItem), leftPos + 84, topPos + 48);
        graphics.drawString(this.font, resultItem.getDescription(), leftPos + 106, topPos + 52, 0xFFFFFFFF, true);

        graphics.drawString(this.font, "Chủ Cổ:", leftPos + 14, topPos + 76, 0xFFF9E79F, false);
        graphics.renderItem(new ItemStack(primaryItem), leftPos + 84, topPos + 72);
        graphics.drawString(this.font, primaryItem.getDescription(), leftPos + 106, topPos + 76, 0xFFD0D3D4, false);

        graphics.drawString(this.font, "Phụ liệu:", leftPos + 14, topPos + 102, 0xFFF9E79F, false);
        int ix = leftPos + 84;
        for (ResourceLocation ingId : rec.secondaryIngredients()) {
            Item ing = BuiltInRegistries.ITEM.get(ingId);
            graphics.renderItem(new ItemStack(ing), ix, topPos + 98);
            ix += 22;
        }

        graphics.drawString(this.font, String.format("Yêu cầu: %s | Chân Nguyên: %.0f | Xác suất gốc: %.0f%%",
                Component.translatable(rec.minRank().getTranslationKey()).getString(),
                rec.essenceCost(),
                rec.baseSuccessChance() * 100.0f), leftPos + 14, topPos + 128, 0xFFAED6F1, false);
        graphics.drawString(this.font, "Mẹo: Đứng cạnh Trận Bàn Hợp Luyện Cổ được +12% xác suất thành công!",
                leftPos + 14, topPos + 144, 0xFFABB2B9, false);
    }

    private void renderKillerMoveTabContent(GuiGraphics graphics, ApertureData ap) {
        graphics.drawString(this.font, "Lắp Ghép Sát Chiêu (Chuột trái: Cổ Cốt Lõi | Chuột phải: Phụ Cổ)",
                leftPos + 12, topPos + 12, 0xFFFFD700, false);

        int gridX = leftPos + 14;
        int gridY = topPos + 46;
        for (int i = 0; i < ApertureData.GU_SLOTS; i++) {
            int sx = gridX + (i % 4) * 30;
            int sy = gridY + (i / 4) * 30;
            boolean isCore = (i == selectedSlot);
            boolean isSupport = (supportBitmask & (1 << i)) != 0;
            int borderColor = isCore ? 0xFFFFD700 : (isSupport ? 0xFF2ECC71 : 0xFF4A6572);

            graphics.fill(sx, sy, sx + 24, sy + 24, 0xFF1B2430);
            graphics.renderOutline(sx, sy, 24, 24, borderColor);

            ItemStack st = ap.getStoredGu().get(i);
            if (!st.isEmpty()) {
                graphics.renderItem(st, sx + 4, sy + 4);
            }
            if (isCore) {
                graphics.drawString(this.font, "C", sx + 2, sy + 2, 0xFFFFD700, true);
            } else if (isSupport) {
                graphics.drawString(this.font, "P", sx + 2, sy + 2, 0xFF2ECC71, true);
            }
        }

        // Danh sách Sát Chiêu đang sở hữu
        graphics.drawString(this.font, "Sát Chiêu Đã Trang Bị [Phím R thi triển]:", leftPos + 14, topPos + 116, 0xFF5DADE2, false);
        List<AssembledKillerMove> moves = ap.getKillerMoves();
        if (moves.isEmpty()) {
            graphics.drawString(this.font, "(Chưa có Sát Chiêu nào - Hãy chọn 1 Cốt Lõi + 1..4 Phụ Cổ)", leftPos + 14, topPos + 130, 0xFF95A5A6, false);
        } else {
            for (int idx = 0; idx < moves.size(); idx++) {
                AssembledKillerMove m = moves.get(idx);
                String prefix = (idx == ap.getSelectedKillerMoveIndex()) ? "▶ " : "  ";
                String nm = m.matchedRecipeId() != null ? Component.translatable(m.displayName()).getString() : m.displayName();
                graphics.drawString(this.font, prefix + nm, leftPos + 14, topPos + 130 + idx * 12,
                        idx == ap.getSelectedKillerMoveIndex() ? 0xFFF1C40F : 0xFFD0D3D4, false);
            }
        }
    }

    private List<GuRefinementRecipe> getClientRecipes() {
        Player player = Minecraft.getInstance().player;
        if (player == null) return List.of();
        return player.registryAccess().registry(ModDatapackRegistries.REFINEMENT_RECIPES_KEY)
                .map(reg -> reg.stream().toList())
                .orElseGet(ArrayList::new);
    }

    private void sendAction(int actionId, int slot, int mask, Optional<ResourceLocation> target) {
        PacketDistributor.sendToServer(new ApertureActionPayload(actionId, slot, mask, target));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
