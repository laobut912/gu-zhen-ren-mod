package com.guzhenren.client.screen;

import com.guzhenren.client.gui.JadeUi;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.List;

/**
 * Màn hình đọc kỳ thư 《Nhân Tổ Truyện & Cổ Sư Bảo Điển》 bằng khung Huyền Ngọc Cổ Phong
 * (dùng tự động khi người chơi chưa cài Patchouli; nếu cài Patchouli sẽ mở giao diện sách lật Patchouli).
 */
public class RenZuTomeScreen extends Screen {

    private static final String[][] CHAPTERS = {
            {
                    "Chương I: Nhân Tổ & Hy Vọng Cổ",
                    "Thuở thái cổ, Nhân Tổ bước đi trong Tuyệt Cảnh bị ba con thái cổ hoang thú vây khốn. Trong khoảnh khắc vạn niệm tro tàn, một điểm bạch quang nhỏ bé mang tên [Hy Vọng Cổ] lặng lẽ bay vào trái tim ông.\n\nNhờ Hy Vọng Cổ mở ra Không Khiếu trong cơ thể, con người mới có thể thu nạp linh khí đất trời hóa thành Chân Nguyên Hải, bước lên con đường Cổ Sư nghịch thiên cải mệnh!"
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
    private final int w = JadeUi.TABLET_W;   // 320
    private final int h = JadeUi.TABLET_H;   // 228
    private static final int NAV_Y = 200;
    private static final int NAV_W = 90;
    private static final int NAV_H = 18;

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
        JadeUi.blitNative(graphics, JadeUi.TABLET, leftPos, topPos, w, h);

        // Hoành phi tiêu đề
        JadeUi.plaque(graphics, leftPos + 40, topPos + 12, w - 80, 20, true, false);
        JadeUi.centeredText(graphics, this.font, "《 Nhân Tổ Truyện & Cổ Sư Bảo Điển 》", leftPos + w / 2, topPos + 18, w - 96, 0xFFFFE082, true);

        JadeUi.centeredText(graphics, this.font, CHAPTERS[page][0], leftPos + w / 2, topPos + 40, w - 24, 0xFF76D7EA, true);
        JadeUi.divider(graphics, leftPos + 20, leftPos + w - 20, topPos + 51);

        int textX = leftPos + 18;
        int textW = w - 36;
        int y = topPos + 57;
        int maxY = topPos + NAV_Y - 10;
        List<FormattedCharSequence> lines = this.font.split(Component.literal(CHAPTERS[page][1]), textW);
        for (FormattedCharSequence line : lines) {
            if (y > maxY) break;
            graphics.drawString(this.font, line, textX, y, 0xFFE5E8E8, false);
            y += 11;
        }

        // Nút chuyển chương
        int ny = topPos + NAV_Y;
        drawBookButton(graphics, leftPos + 14, ny, "◀ Chương trước", mouseX, mouseY);
        graphics.drawCenteredString(this.font, (page + 1) + " / " + CHAPTERS.length, leftPos + w / 2, ny + 5, 0xFFC8A24A);
        drawBookButton(graphics, leftPos + w - 14 - NAV_W, ny, "Chương tiếp ▶", mouseX, mouseY);

        super.render(graphics, mouseX, mouseY, partialTick);
    }

    private void drawBookButton(GuiGraphics g, int x, int y, String text, int mx, int my) {
        boolean hov = mx >= x && mx < x + NAV_W && my >= y && my < y + NAV_H;
        JadeUi.plaque(g, x, y, NAV_W, NAV_H, false, hov);
        JadeUi.centeredText(g, this.font, text, x + NAV_W / 2, y + 5, NAV_W - 10, hov ? 0xFFFFFFFF : 0xFFFFE082, true);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int ny = topPos + NAV_Y;
        if (mouseY >= ny && mouseY < ny + NAV_H) {
            if (mouseX >= leftPos + 14 && mouseX < leftPos + 14 + NAV_W) {
                page = Math.floorMod(page - 1, CHAPTERS.length);
                return true;
            }
            if (mouseX >= leftPos + w - 14 - NAV_W && mouseX < leftPos + w - 14) {
                page = Math.floorMod(page + 1, CHAPTERS.length);
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
