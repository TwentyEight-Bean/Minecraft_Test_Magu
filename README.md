# Yonko Devil Fruits Mod v4.1.0 — Fracture-First Logic, Instant Sovereign's Leap & Kinetic Dive (Forge 1.20.1)

Bản hoàn chỉnh **v4.1.0** gộp **Gura Gura no Mi** & **Magu Magu no Mi** trên **Minecraft Forge 1.20.1 (Forge 47.3.0, Java 17, Official Mojang Mappings)**.

## Những sửa lỗi & nâng cấp trọng tâm ở v4.1.0
1. **Xóa sạch vòng tròn trắng xoay lơ lửng khi cầm `Murakumogiri` & dùng chiêu `[Z]`** (không còn vòng tròn lạ trước mặt).
2. **Sửa chuẩn 100% logic "Đập Kính Trước → Kính Lan Rộng & Vỡ → Mới Tung Đòn Tiếp Theo":**
   - **VFX Kính Vỡ:** Giữ nguyên trọn vẹn hình khối kính vỡ Voronoi ngay khi đập trúng, sau đó **phình rộng dần (`1.0x → 1.48x`) + mọc thêm 8 nhánh nứt rìa ngoài** + tiếng kính/thạch anh rạn tăng cao độ cho đến khi vỡ tung.
   - **`[Z]` Kaishin:** Đấm vào không gian tạo xung kích lần 1 + kính nứt lan rộng `1.4s–1.7s` → **khi kính vỡ mới phóng Sóng Hình Cánh Quạt/Tam Giác**.
   - **`[C]` Spatial Clamp (3 Nấc Ép):** Nấc 1 cách `5` block (Hit 1 + choáng + nén rung) → `+1.0s` **vụt giật sát lại cách `3` block & vết nứt bự ra `9.8b`** (Hit 2) → `+0.5s` sập chạm nhau **nổ lớn & vỡ nát kính bắn ra outro**!
   - **`[G]` Heaven Splitter:** Đấm vỡ kính trước → kính lan rộng `0.9s` cùng sét Haki → **khi kính vỡ mới bung chém 180° + chẻ mây + Haki 2-Pass**.
   - **`[V]` Twin Tsunamis:** Gồng `1.0s` → đấm 2 bên tạo 2 tấm kính lan rộng `0.75s` → **kính vỡ cái đùng thì 2 Sóng Thần mới tràn** → **2 sóng va chạm nổ thêm 1 lần nữa** (`noCulling = true` + `SYNC_AGE`/`WAVE_SPEED` hết lỗi mất sóng).
3. **Sửa triệt để `[F]` Sovereign's Leap:**
   - **Bấm `F` 1 lần duy nhất** trên đất → dậm nổ `14b` (PvE choáng 2.2s / PvP rung cực mạnh 1.8s) **VÀ NHẢY VÚT LÊN CAO NGAY LẬP TỨC** vào pha rơi nhẹ cọng lông ngắm `30` block (ZERO `setNoGravity`).
   - **Tâm chỉ hướng đáp 30 block mới:** Gọn sắc nét (vòng ngoài + bullseye + 4 vạch chia + tia định vị dọc mỏng; xanh `< 1.75s`, trắng rực + vòng khóa `>= 1.75s`).
   - **Hiệu ứng gia tốc mới (`renderKineticDiveVfx`):** Xóa bỏ hẳn hình chữ V trắng cũ; thay bằng **4 vòng nén âm thanh Mach + 10 dải gió xé hướng theo vector lao** + **đâm xuyên vỡ ngay 3–4 tầng kính không gian** dọc đường đáp xuống!
4. **Đảm bảo build pass 100% Java 17:** Giữ chuẩn sửa lỗi `final Vec3 lookDir` trong `MaguSkillManager` và kiểm tra tự động toàn bộ lời gọi hàm + biến lambda xuyên suốt 69 file Java.
