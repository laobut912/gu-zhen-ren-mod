package com.guzhenren.client.gui;

import com.guzhenren.GuZhenRenMod;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

/**
 * Bộ công cụ vẽ giao diện Ngọc Bích - Thanh Đồng chuẩn pixel.
 *
 * Nguyên tắc:
 * - Texture luôn được blit với kích thước == kích thước file PNG (1:1), không bao giờ crop/co giãn.
 *   (Các PNG được sinh bởi scripts/gen_gui_textures.py với hình học được ghi chú rõ.)
 * - Khung có kích thước thay đổi (nút, tab, hoành phi, bảng phụ) được vẽ bằng fill() nên luôn
 *   sắc nét và khít tuyệt đối ở mọi kích thước, mọi GUI Scale.
 */
public final class JadeUi {
    public static final ResourceLocation TABLET = tex("aperture_tablet.png");   // 320 x 228
    public static final ResourceLocation SLOT_18 = tex("hud_slot.png");         // item tại (+1,+1)
    public static final ResourceLocation SLOT_22 = tex("hud_slot_22.png");      // item tại (+3,+3)
    public static final ResourceLocation SLOT_24 = tex("hud_slot_24.png");      // item tại (+4,+4)
    public static final ResourceLocation MEDALLION = tex("hud_medallion.png");  // 53 x 53, tâm (26,26)
    public static final ResourceLocation ORB_GLASS_HUD = tex("orb_glass_hud.png");       // 37 x 37 (r=18)
    public static final ResourceLocation ORB_GLASS_SPHERE = tex("orb_glass_sphere.png"); // 93 x 93 (r=46)

    public static final int TABLET_W = 320;
    public static final int TABLET_H = 228;
    public static final int MEDALLION_SIZE = 53;

    public static final int OUTLINE = 0xFF140C06;
    public static final int BRONZE_DK = 0xFF463216;
    public static final int BRONZE = 0xFF7A5A28;
    public static final int BRONZE_LT = 0xFFB8903E;
    public static final int GOLD = 0xFFF0D070;
    public static final int TEXT_GOLD = 0xFFE6C365;

    private JadeUi() {}

    private static ResourceLocation tex(String name) {
        return ResourceLocation.fromNamespaceAndPath(GuZhenRenMod.MOD_ID, "textures/gui/" + name);
    }

    /** Blit nguyên bản 1:1 toàn bộ texture kích thước w x h. */
    public static void blitNative(GuiGraphics g, ResourceLocation rl, int x, int y, int w, int h) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        g.blit(rl, x, y, 0, 0, w, h, w, h);
    }

    /** Ô slot 18x18 bao quanh item 16x16 đặt tại (itemX, itemY). */
    public static void slot18(GuiGraphics g, int itemX, int itemY) {
        blitNative(g, SLOT_18, itemX - 1, itemY - 1, 18, 18);
    }

    /**
     * Hoành phi / nút / tab nổi: viền đen 1px, khung đồng 1px có vát sáng-tối, lòng ngọc chuyển sắc,
     * 4 đinh vàng ở góc.
     */
    public static void plaque(GuiGraphics g, int x, int y, int w, int h, boolean highlighted, boolean hovered) {
        // viền đen ngoài (bo góc 1px)
        g.fill(x + 1, y, x + w - 1, y + h, OUTLINE);
        g.fill(x, y + 1, x + w, y + h - 1, OUTLINE);
        // khung đồng
        int frameTop = highlighted ? GOLD : BRONZE_LT;
        int frameBottom = highlighted ? BRONZE_LT : BRONZE_DK;
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, frameBottom);
        g.fill(x + 1, y + 1, x + w - 1, y + 2, frameTop);
        g.fill(x + 1, y + 1, x + 2, y + h - 1, frameTop);
        // lòng ngọc
        int top = hovered ? 0xFF2F7262 : (highlighted ? 0xFF245A4E : 0xFF1C463D);
        int bottom = hovered ? 0xFF173D34 : (highlighted ? 0xFF113029 : 0xFF0C221D);
        g.fillGradient(x + 2, y + 2, x + w - 2, y + h - 2, top, bottom);
        // vệt sáng mảnh phía trên lòng ngọc
        g.fill(x + 3, y + 2, x + w - 3, y + 3, hovered ? 0x664FE0B8 : 0x333FAF8F);
        // đinh vàng 4 góc
        int stud = highlighted || hovered ? 0xFFFFF1B0 : GOLD;
        g.fill(x + 2, y + 2, x + 3, y + 3, stud);
        g.fill(x + w - 3, y + 2, x + w - 2, y + 3, stud);
        g.fill(x + 2, y + h - 3, x + 3, y + h - 2, stud);
        g.fill(x + w - 3, y + h - 3, x + w - 2, y + h - 2, stud);
    }

    /** Bảng phụ lõm (khắc chìm vào mặt ngọc) cho các cột thông tin. */
    public static void inset(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x, y, x + w, y + h, 0xB0050C0A);
        // vát lõm: trên/trái tối, dưới/phải sáng
        g.fill(x, y, x + w, y + 1, 0xFF030706);
        g.fill(x, y, x + 1, y + h, 0xFF030706);
        g.fill(x, y + h - 1, x + w, y + h, 0xFF2E5A4E);
        g.fill(x + w - 1, y, x + w, y + h, 0xFF2E5A4E);
    }

    /** Tiêu đề bảng phụ: chữ vàng (tự co gọn trong lineW) + gạch chân đồng mảnh. */
    public static void header(GuiGraphics g, Font font, String text, int x, int y, int lineW) {
        text(g, font, text, x, y, lineW, TEXT_GOLD, false);
        g.fill(x, y + 9, x + lineW, y + 10, 0x889A7D3A);
    }

    /** Thanh phân cách kim tuyến có hạt ngọc ở giữa. */
    public static void divider(GuiGraphics g, int x0, int x1, int y) {
        g.fill(x0, y, x1, y + 1, 0xAA9A7D3A);
        g.fill(x0, y + 1, x1, y + 2, 0x66000000);
        int mid = (x0 + x1) / 2;
        g.fill(mid - 2, y - 1, mid + 2, y + 2, GOLD);
        g.fill(mid - 1, y - 1, mid + 1, y + 1, 0xFF48C9A0);
    }

    /** Vẽ chữ tự thu nhỏ để không bao giờ tràn khỏi maxWidth. */
    public static void text(GuiGraphics g, Font font, String text, int x, int y, int maxWidth, int color, boolean shadow) {
        int tw = font.width(text);
        if (tw <= maxWidth || maxWidth <= 0) {
            g.drawString(font, text, x, y, color, shadow);
            return;
        }
        float scale = maxWidth / (float) tw;
        g.pose().pushPose();
        g.pose().translate(x, y + (1.0f - scale) * 4.0f, 0);
        g.pose().scale(scale, scale, 1.0f);
        g.drawString(font, text, 0, 0, color, shadow);
        g.pose().popPose();
    }

    public static void centeredText(GuiGraphics g, Font font, String text, int centerX, int y, int maxWidth, int color, boolean shadow) {
        int tw = font.width(text);
        if (tw <= maxWidth || maxWidth <= 0) {
            g.drawString(font, text, centerX - tw / 2, y, color, shadow);
            return;
        }
        float scale = maxWidth / (float) tw;
        g.pose().pushPose();
        g.pose().translate(centerX - (tw * scale) / 2.0f, y + (1.0f - scale) * 4.0f, 0);
        g.pose().scale(scale, scale, 1.0f);
        g.drawString(font, text, 0, 0, color, shadow);
        g.pose().popPose();
    }
}
