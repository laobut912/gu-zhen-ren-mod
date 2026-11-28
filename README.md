# Cổ Chân Nhân (Gu Zhen Ren) — Mod Minecraft NeoForge 1.21.1

Mod **Sinh tồn & Tu luyện Sandbox** lấy cảm hứng từ tiểu thuyết *Cổ Chân Nhân (Reverend Insanity)* dành cho **Minecraft Java Edition 1.21.1 (NeoForge)**.

## Tính năng đã hoàn thiện (v0.1.0-alpha — MVP + Lưu Phái & Sát Chiêu)

### 1. Hệ thống Không Khiếu, Tư Chất & Cảnh Giới (Nhất -> Ngũ Chuyển)
- **Khai Khiếu**: Tìm **Linh Tuyền Tuyền Nhãn (`guzhenren:spirit_spring`)** dưới lòng đất (chuột phải vào khối) hoặc dùng **Hy Vọng Cổ (`guzhenren:hope_gu`)** để mở Không Khiếu.
- **Tư Chất chuẩn nguyên tác**:
  - **Đinh Đẳng** (20–39%) | **Bính Đẳng** (40–59%) | **Ất Đẳng** (60–79%) | **Giáp Đẳng** (80–99%)
  - **Thập Tuyệt Thể** (100% — cực hiếm: *Cổ Nguyệt Âm Hoang*, *Bắc Minh Băng Phách*, *Đại Lực Chân Vũ*... hồi Chân Nguyên cực nhanh nhưng có nguy cơ tự bạo Không Khiếu nếu không giải tỏa áp lực!).
  - **Cải mệnh**: Dùng **Huyết Lô Cổ** hấp thu *Tinh Huyết* để nâng trực tiếp % Tư Chất Không Khiếu; dùng **Tửu Trùng** tinh luyện Chân Nguyên vượt 1 tiểu cảnh giới; dùng **Xá Lợi Cổ** đột phá thẳng tiểu cảnh giới.
- **Chân Nguyên Hải & Ôn Dưỡng Khiếu Bích**:
  - Đổi màu theo 5 đại cảnh giới: *Thanh Đồng -> Xích Thiết -> Bạch Ngân -> Hoàng Kim -> Tử Tinh*.
  - Bấm phím **`G`** để vận Chân Nguyên cọ rửa Khiếu Bích và phá vách đột phá.

### 2. Tam Đại Cơ Chế: Nuôi Cổ — Dùng Cổ — Luyện Cổ
- **24 Cổ Trùng kinh điển** trải rộng các Lưu Phái: *Thiên, Nguyệt, Lực, Huyết, Viêm, Băng, Phong, Thổ, Mộc, Nô, Trí, Tửu Đạo*.
- **Nuôi Cổ & Túi Nuôi Tự Động**: Mỗi Cổ Trùng có chu kỳ đói và thức ăn đặc thù (*Cánh Hoa Lan Trăng*, *Mỹ Tửu*, *Tinh Huyết*, *Thịt heo*, *Sáp ong*, *Ngọc thạch*...). Bỏ đói sẽ làm cổ suy yếu 50% uy lực rồi chết thành *Xác Cổ Trùng Khô*.
- **Bản Mệnh Cổ**: Huyết mạch tương liên, không bị hủy diệt ngay cả khi Hợp Luyện thất bại!
- **Hợp Luyện Cổ Phương (Data-Driven)**: 12 công thức Thuận Luyện trong `data/guzhenren/refinement_recipes/*.json`, hỗ trợ đứng gần **Trận Bàn Hợp Luyện Cổ** (+12% tỷ lệ thành công) và dùng **Linh Cơ Cổ (Trí Đạo)** để suy diễn Cổ Phương bí truyền.

### 3. Đạo Ngân Bài Xích & Sát Chiêu (Killer Moves)
- **Đạo Ngân**: Dùng cổ cải tạo nhục thân (*Hắc Thỉ Cổ*, *Bạch Thỉ Cổ*...) tích lũy Đạo Ngân nội tại — cộng hưởng tăng mạnh uy lực cổ cùng Lưu Phái, đồng thời bài xích cổ khác Lưu Phái; cận chiến Lực Đạo kích hoạt nội tại **Thú Lực Hư Ảnh**.
- **Hệ thống Sát Chiêu kép**:
  - **Sát Chiêu chuẩn nguyên tác**: *Nguyệt Toàn Loạn Vũ*, *Vạn Thú Bôn Đằng*, *Huyết Nhận Phong Bạo*, *Băng Hỏa Lưỡng Trọng Thiên*.
  - **Sát Chiêu tự chế (Modular)**: Tự do kết hợp 1 *Cổ Cốt Lõi* + 1–4 *Phụ Cổ* trong giao diện Không Khiếu để sáng tạo Sát Chiêu riêng!

---

## Phím tắt mặc định (v0.2.0-alpha — Đại Tu UI Cổ Phong)
| Phím | Chức năng |
| :---: | :--- |
| **`K`** | Mở **Container Nội Thị Không Khiếu** (Kéo-Thả trực tiếp Hành Trang, Quả Cầu Không Khiếu 20 sắc Chân Nguyên, Đỉnh Lô Hợp Luyện & Bát Quái Sát Chiêu) |
| **`G`** | Ôn Dưỡng Khiếu Bích / Phá Vách Đột Phá |
| **`Z` `X` `C` `V`** | Kích hoạt nhanh Cổ Trùng ở ô 1 – 4 cạnh Hotbar |
| **`R`** | Thi triển Sát Chiêu đang chọn |
| **Giữ `B`** | Mở **Bánh Xe Pháp Trận Bát Quái (Radial Wheel)** — lia chuột & thả phím để tung nhanh cả **8 ô Cổ Trùng** hoặc **3 Sát Chiêu** |

## Hệ Sinh Thái 6 Mod Phụ Trợ Đã Tích Hợp (`v0.3.0-alpha`)
Mod hoạt động mượt mà cả khi cài độc lập lẫn khi kết hợp cùng bộ 6 mod phụ trợ trên **NeoForge 1.21.1** (có sẵn gói **`Co-Chan-Nhan-Modpack-0.3.0-alpha.mrpack`** trên trang Releases để tự động cài đủ chỉ với 1 cú nhấp chuột trên Prism Launcher / Modrinth App / CurseForge):
1. **JEI (`Just Enough Items`)**: Tra cứu trực quan 3 danh mục riêng (*Đỉnh Lô Hợp Luyện Cổ*, *Phàm Đạo Sát Chiêu*, *Thực Phổ Nuôi Cổ*) khi nhấn `R` / `U`.
2. **Patchouli**: Mở kỳ thư **《Nhân Tổ Truyện & Cổ Sư Bảo Điển》** dưới dạng sách lật trang cổ điển (cũng tích hợp sẵn trình đọc Ngọc Giản riêng nếu không cài Patchouli).
3. **Jade (`WAILA`)**: Hiển thị thông tin *Linh Tuyền*, *Trận Bàn Hợp Luyện*, *Hoa Lan Trăng*, *Thú Lực Hư Ảnh* và cảnh giới tu vi khi nhìn vào mục tiêu.
4. **GeckoLib 4**: Kích hoạt mô hình xương 3D phát sáng cho thực thể **Thú Lực Hư Ảnh** khi xuất chiêu Lực Đạo.
5. **Curios API**: Đeo **Thiên Nguyên Bảo Liên** (+2.5 Chân Nguyên/giây như Linh Tuyền di động) và **Hoa Bố Túi Cổ** (+Giáp & giảm áp lực Không Khiếu) vào ô trang sức *Charm / Belt*.
6. **LDLib2 (`LowDragLib 2`)**: Mở thêm nút **`✦ LDLib2`** ngay góc phải trên của màn hình `[K]` để xem *Linh Giám Không Khiếu* trên nền Yoga UI.

## Lệnh hỗ trợ (`/guzhenren`)
- `/guzhenren status` — Kiểm tra chi tiết Không Khiếu, Chân Nguyên, Áp lực & Đạo Ngân.
- `/guzhenren awaken <grade_d|grade_c|grade_b|grade_a|ten_extreme>` — Khai Khiếu theo bậc chỉ định.
- `/guzhenren rank <1-5> <0-3>` — Đặt nhanh Đại Cảnh Giới & Tiểu Cảnh Giới.
- `/guzhenren essence <amount>` — Hồi phục Chân Nguyên.
- `/guzhenren unlockall` — Mở khóa toàn bộ Cổ Phương bí truyền.

## Build & Kiểm thử
```bash
./gradlew build runGameTestServer
python3 scripts/build_modpack.py
./gradlew runClient
```
