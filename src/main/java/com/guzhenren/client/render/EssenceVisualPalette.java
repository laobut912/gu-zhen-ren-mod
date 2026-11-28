package com.guzhenren.client.render;

import com.guzhenren.api.CultivationRank;
import com.guzhenren.api.SubStage;
import com.guzhenren.attachment.ApertureData;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;

/**
 * Hệ thống bảng màu 20 cấp Chân Nguyên Hải (Nhất Chuyển Sơ Giai -> Ngũ Chuyển Đỉnh Phong),
 * 4 loại Màng Khiếu Bích (Quang / Thủy / Thạch / Tinh Mạc) và bộ vẽ Quả Cầu Không Khiếu Sống Động.
 */
public final class EssenceVisualPalette {

    public record EssenceVisual(int bodyColor, int crestColor, int deepColor, String nameTranslationKey) {}

    private EssenceVisualPalette() {}

    /**
     * Trả về đúng 20 sắc thái Chân Nguyên chuẩn nguyên tác Cổ Chân Nhân (tự nâng 1 bậc nếu Tửu Trùng đang kích hoạt).
     */
    public static EssenceVisual getEssenceVisual(CultivationRank rank, SubStage stage) {
        return switch (rank) {
            case MORTAL -> new EssenceVisual(0xFF566573, 0xFF85929E, 0xFF2C3E50, "essence.guzhenren.mortal");

            // Nhất Chuyển — Thanh Đồng Chân Nguyên: Nộn Lục -> Thương Lục -> Thâm Lục -> Mặc Lục
            case RANK_1 -> switch (stage) {
                case INITIAL -> new EssenceVisual(0xFF58D68D, 0xFFABEBC6, 0xFF28B463, "essence.guzhenren.r1_initial");
                case MIDDLE -> new EssenceVisual(0xFF2ECC71, 0xFF82E0AA, 0xFF1D8348, "essence.guzhenren.r1_middle");
                case UPPER -> new EssenceVisual(0xFF1E8449, 0xFF52BE80, 0xFF145A32, "essence.guzhenren.r1_upper");
                case PEAK -> new EssenceVisual(0xFF0E4D26, 0xFF2ECC71, 0xFF072814, "essence.guzhenren.r1_peak");
            };

            // Nhị Chuyển — Xích Thiết Chân Nguyên: Thiển Hồng -> Phi Hồng -> Thâm Hồng -> Ám Hồng
            case RANK_2 -> switch (stage) {
                case INITIAL -> new EssenceVisual(0xFFFF7675, 0xFFFFB8B8, 0xFFD63031, "essence.guzhenren.r2_initial");
                case MIDDLE -> new EssenceVisual(0xFFE74C3C, 0xFFFF8A80, 0xFFA93226, "essence.guzhenren.r2_middle");
                case UPPER -> new EssenceVisual(0xFFB02A2A, 0xFFE55039, 0xFF6E1414, "essence.guzhenren.r2_upper");
                case PEAK -> new EssenceVisual(0xFF5E0B15, 0xFFE74C3C, 0xFF33040A, "essence.guzhenren.r2_peak");
            };

            // Tam Chuyển — Bạch Ngân Chân Nguyên: Đạm Bạch -> Hoa Bạch -> Lượng Ngân -> Tuyết Ngân
            case RANK_3 -> switch (stage) {
                case INITIAL -> new EssenceVisual(0xFFAAB7B8, 0xFFD5DBDB, 0xFF717D7E, "essence.guzhenren.r3_initial");
                case MIDDLE -> new EssenceVisual(0xFFCFD8DC, 0xFFECEFF1, 0xFF90A4AE, "essence.guzhenren.r3_middle");
                case UPPER -> new EssenceVisual(0xFFE8F4F8, 0xFFFFFFFF, 0xFFB0BEC5, "essence.guzhenren.r3_upper");
                case PEAK -> new EssenceVisual(0xFFF7FCFF, 0xFFA9CCE3, 0xFFD4E6F1, "essence.guzhenren.r3_peak");
            };

            // Tứ Chuyển — Hoàng Kim Chân Nguyên: Đạm Hoàng -> Minh Hoàng -> Trầm Kim -> Chân Kim
            case RANK_4 -> switch (stage) {
                case INITIAL -> new EssenceVisual(0xFFF7DC6F, 0xFFFCF3CF, 0xFFD4AC0D, "essence.guzhenren.r4_initial");
                case MIDDLE -> new EssenceVisual(0xFFF4C430, 0xFFF9E79F, 0xFFB7950B, "essence.guzhenren.r4_middle");
                case UPPER -> new EssenceVisual(0xFFD49B0B, 0xFFF7DC6F, 0xFF876000, "essence.guzhenren.r4_upper");
                case PEAK -> new EssenceVisual(0xFFFFB800, 0xFFFFF6B3, 0xFF9C640C, "essence.guzhenren.r4_peak");
            };

            // Ngũ Chuyển — Tử Tinh Chân Nguyên: Đạm Tử -> Yên Tử -> Thâm Tử -> Cực Tử Tinh
            case RANK_5 -> switch (stage) {
                case INITIAL -> new EssenceVisual(0xFFC39BD3, 0xFFEBDEF0, 0xFF884EA0, "essence.guzhenren.r5_initial");
                case MIDDLE -> new EssenceVisual(0xFF9B59B6, 0xFFD7BDE2, 0xFF6C3483, "essence.guzhenren.r5_middle");
                case UPPER -> new EssenceVisual(0xFF6C3483, 0xFFAF7AC5, 0xFF4A235A, "essence.guzhenren.r5_upper");
                case PEAK -> new EssenceVisual(0xFF4A148C, 0xFFE056FD, 0xFF26064D, "essence.guzhenren.r5_peak");
            };
        };
    }

    public static String getWallMembraneTranslationKey(SubStage stage) {
        return switch (stage) {
            case INITIAL -> "wall.guzhenren.light_membrane";     // Quang Mạc (Màng Ánh Sáng)
            case MIDDLE -> "wall.guzhenren.water_membrane";      // Thủy Mạc (Màng Nước)
            case UPPER -> "wall.guzhenren.stone_membrane";       // Thạch Mạc (Màng Đá)
            case PEAK -> "wall.guzhenren.crystal_membrane";      // Tinh Mạc (Màng Tinh Thể)
        };
    }

    private static final java.util.Map<Integer, int[]> HALF_SPAN_CACHE = new java.util.HashMap<>();

    private static int[] halfSpans(int radius) {
        return HALF_SPAN_CACHE.computeIfAbsent(radius, r -> {
            int[] arr = new int[r + 1];
            int r2 = r * r;
            for (int i = 0; i <= r; i++) {
                arr[i] = (int) Math.floor(Math.sqrt(r2 - i * i));
            }
            return arr;
        });
    }

    /**
     * Vẽ Quả Cầu Không Khiếu Sống Động (dùng chung cho cả Màn hình Nội Thị [K] và Mini Orb trên HUD).
     * Đã tối ưu bằng bảng tra bán kính tiền tính (không gọi Math.sqrt mỗi frame) và gộp cột vẽ bầu trời/sóng.
     */
    public static void renderFluidOrbCore(
            GuiGraphics graphics,
            int centerX,
            int centerY,
            int radius,
            ApertureData ap,
            float animSeconds
    ) {
        if (!ap.isAwakened()) {
            drawCircleFilled(graphics, centerX, centerY, radius, 0xDD0D1117);
            return;
        }

        int[] spans = halfSpans(radius);
        EssenceVisual visual = getEssenceVisual(ap.getRank(), ap.getEffectiveSubStage());
        float maxEss = Math.max(1.0f, ap.getMaxEssence());
        float essRatio = Math.clamp(ap.getCurrentEssence() / maxEss, 0.0f, 1.0f);
        float aptitudeHeightFraction = Math.clamp(ap.getAptitudePercent() / 100.0f, 0.18f, 0.96f);
        float seaFillFraction = essRatio * aptitudeHeightFraction;

        int topY = centerY - radius;
        int bottomY = centerY + radius;
        int diameter = radius * 2;
        int aptitudeCeilingY = bottomY - Math.round(diameter * aptitudeHeightFraction);
        float baseSeaTopY = bottomY - (diameter * seaFillFraction);

        boolean hasSea = seaFillFraction > 0.01f;
        float waveAmp = radius >= 30 ? 2.4f : 1.2f;
        float freq1 = radius >= 30 ? 0.14f : 0.24f;
        float freq2 = radius >= 30 ? 0.21f : 0.35f;
        int crestColor = ap.getLiquorBuffTicks() > 0 ? 0xFFFFE082 : visual.crestColor();

        // Một lượt quét theo cột: vẽ cả bầu trời (trên sóng) và sóng Chân Nguyên (dưới sóng) -> giảm gần một nửa draw-call
        for (int dx = -radius; dx <= radius; dx++) {
            int px = centerX + dx;
            int maxDy = spans[Math.abs(dx)];
            int colTop = centerY - maxDy;
            int colBottom = centerY + maxDy;

            if (!hasSea) {
                graphics.fill(px, colTop, px + 1, colBottom + 1, 0xEE0A111C);
                continue;
            }

            float wave1 = Mth.sin(dx * freq1 + animSeconds * 3.1f) * waveAmp;
            float wave2 = Mth.cos(dx * freq2 - animSeconds * 2.3f) * (waveAmp * 0.65f);

            int backWaveY = Math.clamp(Math.round(baseSeaTopY + wave2 - 1.5f), colTop, colBottom);
            int frontWaveY = Math.clamp(Math.round(baseSeaTopY + wave1), colTop, colBottom);
            int highestWaveY = Math.min(backWaveY, frontWaveY);

            if (colTop < highestWaveY) {
                graphics.fill(px, colTop, px + 1, highestWaveY, 0xEE09101A);
            }
            if (backWaveY < frontWaveY) {
                graphics.fill(px, backWaveY, px + 1, frontWaveY, visual.deepColor());
            }
            if (frontWaveY <= colBottom) {
                int midDepthY = (frontWaveY + colBottom) / 2;
                graphics.fill(px, frontWaveY, px + 1, Math.min(colBottom + 1, frontWaveY + 2), crestColor);
                if (frontWaveY + 2 < midDepthY) {
                    graphics.fill(px, frontWaveY + 2, px + 1, midDepthY, visual.bodyColor());
                }
                if (midDepthY <= colBottom) {
                    graphics.fill(px, Math.max(frontWaveY + 2, midDepthY), px + 1, colBottom + 1, visual.deepColor());
                }
            }
        }

        // Vạch đứt nét đánh dấu giới hạn tư chất trên nền trời cầu lớn
        if (radius >= 24 && aptitudeCeilingY >= topY + 2 && aptitudeCeilingY <= bottomY - 2) {
            int halfSpan = spans[Math.abs(aptitudeCeilingY - centerY)];
            int leftX = centerX - halfSpan;
            int rightX = centerX + halfSpan;
            for (int sx = leftX + 3; sx < rightX - 3; sx += 5) {
                graphics.fill(sx, aptitudeCeilingY, Math.min(sx + 3, rightX - 2), aptitudeCeilingY + 1, 0x66F7DC6F);
            }
        }

        if (hasSea) {
            int bubbleCount = radius >= 30 ? 6 : 3;
            int innerR2 = (radius - 3) * (radius - 3);
            for (int b = 0; b < bubbleCount; b++) {
                float cycle = (animSeconds * 0.45f + b * 0.19f) % 1.0f;
                int bx = centerX + Math.round(Mth.sin(b * 2.1f + animSeconds) * (radius * 0.55f));
                int by = Math.round(Mth.lerp(cycle, bottomY - 4, Math.max(topY + 4, baseSeaTopY + 2)));
                if ((bx - centerX) * (bx - centerX) + (by - centerY) * (by - centerY) < innerR2) {
                    graphics.fill(bx, by, bx + 2, by + 2, visual.crestColor());
                }
            }
        }
    }

    public static void renderApertureSphere(
            GuiGraphics graphics,
            int centerX,
            int centerY,
            int radius,
            ApertureData ap,
            float animSeconds
    ) {
        renderFluidOrbCore(graphics, centerX, centerY, radius, ap, animSeconds);
        if (!ap.isAwakened()) {
            drawCircleRing(graphics, centerX, centerY, radius, 2, 0xFF4A5568);
            return;
        }
        renderWallMembrane(graphics, centerX, centerY, radius, ap.getSubStage(), animSeconds);

        // 4. Vẽ vòng cung tiến độ Ôn Dưỡng Khiếu Bích (0..100%) ôm sát viền ngoài
        float wallRatio = Math.clamp(ap.getWallProgress() / 100.0f, 0.0f, 1.0f);
        if (wallRatio > 0.01f) {
            int arcColor = wallRatio >= 0.999f ? 0xFFFFD700 : 0xFF76D7EA;
            drawProgressArc(graphics, centerX, centerY, radius + 2, wallRatio, arcColor);
        }

        // 5. Nếu Áp lực Không Khiếu cao (>25%): Vẽ các tia rạn nứt huyết quang cảnh báo nổ khiếu!
        if (ap.getApertureStress() > 25.0f) {
            int crackCount = Math.min(6, 1 + (int) (ap.getApertureStress() / 18.0f));
            for (int c = 0; c < crackCount; c++) {
                float angle = c * 1.047f + 0.4f;
                int rStart = radius - 1;
                int rEnd = Math.max(4, radius - Math.round(radius * 0.38f));
                for (int r = rEnd; r <= rStart; r += 2) {
                    float jitter = Mth.sin(r * 0.7f + c) * 0.08f;
                    int cx = centerX + Math.round(Mth.cos(angle + jitter) * r);
                    int cy = centerY + Math.round(Mth.sin(angle + jitter) * r);
                    graphics.fill(cx, cy, cx + 2, cy + 2, 0xFFE74C3C);
                }
            }
        }
    }

    private static void renderWallMembrane(GuiGraphics graphics, int cx, int cy, int radius, SubStage stage, float animSeconds) {
        switch (stage) {
            case INITIAL -> {
                // Quang Mạc (Màng Ánh Sáng): Viền bạch quang nhấp nháy dịu nhẹ
                int alpha = 175 + Math.round(Mth.sin(animSeconds * 3.5f) * 55);
                int color = (Math.clamp(alpha, 100, 255) << 24) | 0xEAF2F8;
                drawCircleRing(graphics, cx, cy, radius, 2, color);
            }
            case MIDDLE -> {
                // Thủy Mạc (Màng Nước): Viền bích thủy lưu chuyển quanh cầu
                drawCircleRing(graphics, cx, cy, radius, 2, 0xDD48C9B0);
                for (int i = 0; i < 8; i++) {
                    float a = animSeconds * 1.4f + i * ((float) Math.PI / 4f);
                    int rx = cx + Math.round(Mth.cos(a) * radius);
                    int ry = cy + Math.round(Mth.sin(a) * radius);
                    graphics.fill(rx - 1, ry - 1, rx + 2, ry + 2, 0xFFA3E4D7);
                }
            }
            case UPPER -> {
                // Thạch Mạc (Màng Đá): Vách đá cổ dày 2 tầng kiên cố
                drawCircleRing(graphics, cx, cy, radius, 3, 0xFF7F8C8D);
                drawCircleRing(graphics, cx, cy, radius - 2, 1, 0xFFBDC3C7);
            }
            case PEAK -> {
                // Tinh Mạc (Màng Tinh Thể): Vách pha lê lấp lánh phản quang cực hạn
                drawCircleRing(graphics, cx, cy, radius, 2, 0xFFE8DAEF);
                for (int i = 0; i < 12; i++) {
                    float a = -animSeconds * 0.9f + i * ((float) Math.PI / 6f);
                    int rx = cx + Math.round(Mth.cos(a) * radius);
                    int ry = cy + Math.round(Mth.sin(a) * radius);
                    int sparkColor = (i % 2 == 0) ? 0xFFFFFFFF : 0xFFF9E79F;
                    graphics.fill(rx - 1, ry - 1, rx + 2, ry + 2, sparkColor);
                }
            }
        }
    }

    public static void drawCircleFilled(GuiGraphics graphics, int cx, int cy, int radius, int color) {
        for (int dy = -radius; dy <= radius; dy++) {
            int half = (int) Math.floor(Math.sqrt(radius * radius - dy * dy));
            graphics.fill(cx - half, cy + dy, cx + half + 1, cy + dy + 1, color);
        }
    }

    public static void drawCircleRing(GuiGraphics graphics, int cx, int cy, int outerRadius, int thickness, int color) {
        int innerSq = Math.max(0, (outerRadius - thickness) * (outerRadius - thickness));
        int outerSq = outerRadius * outerRadius;
        for (int dy = -outerRadius; dy <= outerRadius; dy++) {
            int maxDx = (int) Math.floor(Math.sqrt(outerSq - dy * dy));
            int minDx = (dy * dy < innerSq) ? (int) Math.ceil(Math.sqrt(innerSq - dy * dy)) : 0;
            if (minDx <= maxDx) {
                graphics.fill(cx - maxDx, cy + dy, cx - minDx + 1, cy + dy + 1, color);
                if (minDx > 0) {
                    graphics.fill(cx + minDx, cy + dy, cx + maxDx + 1, cy + dy + 1, color);
                } else {
                    graphics.fill(cx, cy + dy, cx + maxDx + 1, cy + dy + 1, color);
                }
            }
        }
    }

    public static void drawProgressArc(GuiGraphics graphics, int cx, int cy, int radius, float progress, int color) {
        int steps = Math.max(24, radius * 3);
        int filledSteps = Math.round(steps * progress);
        for (int i = 0; i < filledSteps; i++) {
            float angle = -((float) Math.PI / 2f) + (i / (float) steps) * ((float) Math.PI * 2f);
            int px = cx + Math.round(Mth.cos(angle) * radius);
            int py = cy + Math.round(Mth.sin(angle) * radius);
            graphics.fill(px, py, px + 2, py + 2, color);
        }
    }

    /**
     * Vẽ khung bảng phong cách Cổ Phong Tu Tiên (nền huyền ngọc, viền đồng mạ vàng, hoa văn Hồi Văn 4 góc).
     */
    public static void drawAncientPanel(GuiGraphics graphics, int x, int y, int w, int h) {
        // Bóng đổ ngoài
        graphics.fill(x + 3, y + 3, x + w + 3, y + h + 3, 0x88000000);
        // Nền huyền thiết chuyển sắc trên-dưới
        graphics.fillGradient(x, y, x + w, y + h, 0xF20D141D, 0xF5131E2B);
        // Viền đồng cổ 2 lớp
        graphics.renderOutline(x, y, w, h, 0xFFC8A24A);
        graphics.renderOutline(x + 2, y + 2, w - 4, h - 4, 0xFF4B6578);

        // Hoa văn Hồi Văn 4 góc (Corner Jade/Gold Ornaments)
        int c = 0xFFE6C365;
        // Top-Left
        graphics.fill(x + 1, y + 1, x + 8, y + 3, c);
        graphics.fill(x + 1, y + 1, x + 3, y + 8, c);
        // Top-Right
        graphics.fill(x + w - 8, y + 1, x + w - 1, y + 3, c);
        graphics.fill(x + w - 3, y + 1, x + w - 1, y + 8, c);
        // Bottom-Left
        graphics.fill(x + 1, y + h - 3, x + 8, y + h - 1, c);
        graphics.fill(x + 1, y + h - 8, x + 3, y + h - 1, c);
        // Bottom-Right
        graphics.fill(x + w - 8, y + h - 3, x + w - 1, y + h - 1, c);
        graphics.fill(x + w - 3, y + h - 8, x + w - 1, y + h - 1, c);
    }

    /**
     * Vẽ ô Slot viền ngọc/đồng cổ.
     */
    public static void drawAncientSlot(GuiGraphics graphics, int x, int y, boolean selected, boolean vitalHighlight) {
        int bg = selected ? 0xCC243447 : 0xAA121A24;
        int border = vitalHighlight ? 0xFFFFD700 : (selected ? 0xFF5DADE2 : 0xFF7D6638);
        graphics.fill(x - 1, y - 1, x + 17, y + 17, bg);
        graphics.renderOutline(x - 1, y - 1, 18, 18, border);
    }
}
