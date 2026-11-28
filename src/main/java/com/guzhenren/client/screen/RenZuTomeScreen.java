package com.guzhenren.client.screen;

import com.guzhenren.GuZhenRenMod;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;

import java.util.List;

/**
 * Màn hình đọc kỳ thư 《Nhân Tổ Truyện & Cổ Sư Bảo Điển》 bằng khung Huyền Ngọc Cổ Phong
 * (dùng tự động khi người chơi chưa cài Patchouli; nếu cài Patchouli sẽ mở giao diện sách lật Patchouli).
 */
public class RenZuTomeScreen extends Screen {
    private static final ResourceLocation TABLET_TEX =
            ResourceLocation.fromNamespaceAndPath(GuZhenRenMod.MOD_ID, "textures/gui/aperture_tablet.png");
    private static final ResourceLocation BANNER_TEX =
            ResourceLocation.fromNamespaceAndPath(GuZhenRenMod.MOD_ID, "textures/gui/hud_banner.png");

    private static final String[][] CHAPTERS = {
            {
                    "Chương I: Nhân Tổ & Hy Vọng Cổ",
                    "Thuở thái cổ, Nhân Tổ bước đi trong Tuyệt Cảnh bị ba con thái cổ hoang thú vây khốn. Trong khoảnh khắc vạn niệm俱 tro, một điểm bạch quang nhỏ bé mang tên [Hy Vọng Cổ] lặng lẽ bay vào trái tim ông.\n\nNhờ Hy Vọng Cổ mở ra Không Khiếu trong cơ thể, con người mới có thể thu nạp linh khí đất trời hóa thành Chân Nguyên Hải, bước lên con đường Cổ Sư nghịch thiên cải mệnh!"
            },
            {
                    "Chương II: Tư Chất & Ngũ Chuyển Đỉnh Phong",
                    "• Tư Chất chia làm Đinh (20-39%), Bính (40-59%), Ất (60-79%), Giáp (80-99%) và Thập Tuyệt Thể (100% — dễ chấn nổ Không Khiếu).\n• Ngũ Đại Cảnh Giới Phàm Đạo: Nhất Chuyển Thanh Đồng -> Nhị Chuyển Xích Thiết -> Tam Chuyển Bạch Ngân -> Tứ Chuyển Hoàng Kim -> Ngũ Chuyển Tử Tinh.\n• Bốn Tiểu Giai ứng với 4 Khiếu Bích: Quang Mạc -> Thủy Mạc -> Thạch Mạc -> Tinh Mạc. Dùng Tửu Trùng, Xá Lợi Cổ và Huyết Lô Cổ để phá vỡ giới hạn tư chất!"
            },
            {
                    "Chương III: Nuôi Cổ • Dùng Cổ • Luyện Cổ",
                    "• Nuôi Cổ: Cổ Trùng là sinh linh sống, cần ăn đúng Cổ Tài định kỳ. Hãy kéo thức ăn vào 6 ô [Túi Nuôi Tự Động] trong phím [K] để cổ không chết đói.\n• Bản Mệnh Cổ: Huyết mạch tương liên — dù hợp luyện thất bại cũng chỉ bị thương chứ không bao giờ hủy diệt!\n• Hợp Luyện: Đứng cạnh [Trận Bàn Hợp Luyện Cổ] được +12% xác suất thành công và giảm 25% sát thương phản phệ."
            },
            {
                    "Chương IV: Đạo Ngân & Sát Chiêu",
                    "• Cải tạo cơ thể bằng cổ trùng (Hắc Thỉ, Bạch Thỉ...) khắc Đạo Ngân vĩnh viễn: tăng mạnh uy lực cổ cùng Lưu Phái nhưng bài xích Lưu Phái khác!\n• Sát Chiêu: Ghép 1 Cổ Cốt Lõi [C] + 1..4 Phụ Cổ [P] tạo thành Sát Chiêu Bí Truyền hoặc Tự Chế (bấm [R] để tung, hoặc giữ [B] mở Luân Bàn Bát Quái 8 hướng)!"
            }
    };

    private int page = 0;
    private int leftPos;
    private int topPos;
    private final int w = 356;
    private final int h = 252;

    public RenZuTomeScreen() {
        super(Component.translatable("item.guzhenren.ren_zu_book"));
    }

    @Override
    protected void init() {
        this.leftPos = (this.width - w) / 2;
        this.topPos = (this.height - h) / 2;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics, mouseX, mouseY, partialTick);
        RenderSystem.enableBlend();
        graphics.blit(TABLET_TEX, leftPos, topPos, 0, 0, w, h, 512, 256);
        graphics.blit(BANNER_TEX, leftPos + 98, topPos + 24, 0, 0, 160, 32, 160, 38);

        graphics.drawCenteredString(this.font, "《 Nhân Tổ Truyện & Cổ Sư Bảo Điển 》", leftPos + w / 2, topPos + 35, 0xFFFFE082);
        graphics.drawCenteredString(this.font, CHAPTERS[page][0], leftPos + w / 2, topPos + 64, 0xFF76D7EA);

        List<FormattedCharSequence> lines = this.font.split(Component.literal(CHAPTERS[page][1]), 284);
        int y = topPos + 84;
        for (FormattedCharSequence line : lines) {
            graphics.drawString(this.font, line, leftPos + 36, y, 0xFFE5E8E8, false);
            y += 12;
        }

        // Nút chuyển chương dưới đáy ngọc giản
        int navY = topPos + 202;
        drawBookButton(graphics, leftPos + 42, navY, 76, 20, "◀ Chương trước", mouseX, mouseY);
        graphics.drawCenteredString(this.font, (page + 1) + " / " + CHAPTERS.length, leftPos + w / 2, navY + 6, 0xFFC8A24A);
        drawBookButton(graphics, leftPos + w - 118, navY, 76, 20, "Chương tiếp ▶", mouseX, mouseY);

        super.render(graphics, mouseX, mouseY, partialTick);
    }

    private void drawBookButton(GuiGraphics g, int x, int y, int bw, int bh, String text, int mx, int my) {
        boolean hov = mx >= x && mx < x + bw && my >= y && my < y + bh;
        g.fill(x, y, x + bw, y + bh, hov ? 0xEE223648 : 0xCC111C27);
        g.renderOutline(x, y, bw, bh, hov ? 0xFFFFD700 : 0xFF8D733F);
        g.drawCenteredString(this.font, text, x + bw / 2, y + 6, hov ? 0xFFFFFFFF : 0xFFFFE082);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int navY = topPos + 202;
        if (mouseX >= leftPos + 42 && mouseX < leftPos + 118 && mouseY >= navY && mouseY < navY + 20) {
            page = Math.floorMod(page - 1, CHAPTERS.length);
            return true;
        }
        if (mouseX >= leftPos + w - 118 && mouseX < leftPos + w - 42 && mouseY >= navY && mouseY < navY + 20) {
            page = Math.floorMod(page + 1, CHAPTERS.length);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
