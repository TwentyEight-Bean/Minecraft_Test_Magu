# Yonko Devil Fruits Mod v2.0.0 — Magu Magu no Mi & Gura Gura no Mi (Minecraft Forge 1.20.1)

Bản Mod **gộp thống nhất 2 trong 1** gồm **Trái Dung Nham (Magu Magu no Mi v1.5.2)** và **Trái Chấn Động (Gura Gura no Mi — Tứ Hoàng Râu Trắng + Đại Đao 3D Murakumogiri)** dùng chung **1 Bảng Điều Khiển (`[K]`)**, **1 bộ phím kỹ năng không xung đột**, **hiện số dame nổi 3D + Combo Total HUD** và **4 cấp phá map** cho **Minecraft Forge 1.20.1 (Forge 47.3.0, Java 17, Official Mojang Mappings)**.

## Cách xuất file `.jar` thành phẩm (`magu-gura-yonko-mod-2.0.0-1.20.1.jar`)
1. **GitHub Actions (Không cần cài JDK/Gradle):** Giải nén đẩy lên GitHub → tab **Actions** tự chạy `gradle clean build --no-daemon` + kiểm tra `jar tf` (`yonkofruits.refmap.json`, `mods.toml`, `murakumogiri.json`, toàn bộ class/texture) → tải Artifact **`magu-gura-yonko-mod-1.20.1-jar`**.
2. **Build trực tiếp trên PC:** Cài JDK 17 + Gradle 8.8 → chạy `build_windows.bat` hoặc `gradle clean build --no-daemon` → lấy file `.jar` trong `build/libs/` thả vào `mods/`.

## Phím tắt & Lệnh nhanh trong game
- **`K`** hoặc `/fruit menu` / `/magu menu` / `/gura gui` — Mở **Bảng Điều Khiển Thống Nhất 2 Tab** (chỉnh Dame, Cooldown, 4 cấp phá Map `OFF/LIGHT/NORMAL/BRUTAL`, Scale phá Block, Bảo vệ Rương/TileEntity, Camera Shake %, Tích Heat/Áp Suất, Hiện Dame 3D, Lửa thật & 6 nút Test Nhanh).
- **Trái Gura Gura no Mi:** `/gura give` (nhận Trái + Đại Đao 3D Murakumogiri), `/gura weapon`, `/gura pressure 100`, `/gura clear`, `/gura config destruction <off|light|normal|brutal>`.
- **Trái Magu Magu no Mi:** `/magu give`, `/magu heat 100`, `/magu clear`, `/magu config realFire <true/false>`.
- **Gỡ năng lực:** Uống **Xô Sữa (`Items.MILK_BUCKET`)** sẽ gỡ sạch năng lực Trái Ác Quỷ đang sở hữu.
