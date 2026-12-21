# Magu Magu no Mi — Awakened Fleet Admiral Edition v1.5.1 (Minecraft Forge 1.20.1)

Mod Trái Dung Nham Thức Tỉnh (**Magu Magu no Mi**) cho **Minecraft Forge 1.20.1 (Forge 47.3.0, Java 17, Official Mojang Mappings)**.

## Tính năng mới ở v1.5.1 (Final + Damage Numbers)
- **Hiển thị Số Dame Nổi 3D (`MaguDamageNumberS2C`):**
  - Hiện chính xác sát thương thực tế sau giáp/kháng cho mọi đòn đánh M1, kỹ năng Z/X/C/G/V/R, vũng dung nham DoT, lãnh địa và lửa đốt.
  - Phân màu & kích cỡ rõ nét theo cấp sát thương:
    - **Đốt cháy / DoT lửa:** Cam đỏ gọn (`#FF6B2B`).
    - **Đòn thường (< 8 DMG):** Cam vàng sáng (`#FFAE42`).
    - **Đòn nặng (8 – 17.9 DMG):** Vàng nhung nham rực (`#FFD94A`).
    - **Đòn cực mạnh (>= 18 DMG) / Xuyên giáp Haki Bá Vương:** Đỏ máu rực cỡ lớn kèm dấu `!` (`#FF2236`).
  - Hiệu ứng nảy pop-in mượt mà, bay vòng cung, tự phóng nhẹ theo khoảng cách để đọc rõ cả khi bắn tầm xa và luôn nổi rõ phía trên VFX lửa (`AFTER_PARTICLES` + `SEE_THROUGH`).
- **Bộ Đếm Tổng Dame Combo trên HUD (`COMBO TOTAL`):**
  - Tự động hiện gọn dưới bảng kỹ năng bên phải khi bạn đang đánh combo (hiển thị tổng DMG + số hit + thanh đếm ngược 3.5 giây).
- **Tích hợp Bật/Tắt trong Bảng Điều Khiển (`[K]` / `/magu menu`):**
  - Thêm mục **Hiển thị Dame (Pop-up): BẬT / TẮT** và lệnh `/magu config damageNumbers <true/false>`.

## Lệnh nhanh trong game
- `/magu menu` hoặc phím **`K`** — Mở Bảng Điều Khiển (Dame, CD, Heat, Phá Map, Độ phá Block, Lửa, Hiện Dame).
- `/magu give` — Nhận trái & mở khóa năng lực ngay.
- `/magu heat 100` — Làm đầy thanh `Core Heat` 100%.
- `/magu clear` — Gỡ năng lực (hoặc uống Xô Sữa `Items.MILK_BUCKET`).

## Nâng cấp ngoại hình Item Trái Ác Quỷ ở v1.5.1
- **Model 3D Voxel thật sự (`magu_magu_no_mi.json`):** Thay thế hoàn toàn sprite 2D phẳng bằng khối Trái Ác Quỷ 3D tròn khối nhiều lớp, xoay góc isometric trong Inventory, có chiều sâu khi cầm trên tay và lơ lửng khi ném ra đất.
- **Texture 32×32 có nhịp thở phát sáng (`.png.mcmeta` 8 frames):**
  - `magu_fruit_body.png`: Vỏ núi lửa đỏ thẫm khói có vân hạt đá, phối tương phản nhẹ với rãnh đen khắc chìm **hoa văn xoáy Trái Ác Quỷ (Devil Fruit Swirls)** phát sáng cam-vàng thở nhẹ theo nhịp.
  - `magu_fruit_magma.png`: Lõi dung nham nóng chảy lộ qua khe nứt, các giọt nham thạch chảy ở đáy và tàn lửa lơ lửng quanh vai trái.
  - `magu_fruit_stem.png`: 4 mảng vỏ đá bazan nứt ôm góc, vương miện đài lửa 4 cánh và **cuống móc câu xoắn chữ S đặc trưng Trái Ác Quỷ One Piece** có chóp lửa.
- **Hiệu ứng sống khi cầm tay:** Tỏa nhẹ tàn lửa `FLAME` và tro núi lửa `ASH` khi cầm Trái Dung Nham trên tay.
