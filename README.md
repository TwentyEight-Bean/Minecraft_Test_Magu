# Magu Magu no Mi — Awakened Fleet Admiral Edition (Minecraft Forge 1.20.1)

Mod Trái Dung Nham Thức Tỉnh (**Magu Magu no Mi**) kết hợp tinh hoa Blox Fruits (Magma V2) và One Piece (Akainu + Bộc Phát Haki Bá Vương) cho **Minecraft Forge 1.20.1 (Forge 47.3.0, Java 17, Official Mojang Mappings)**.

## Cách xuất file `.jar` thành phẩm (`magu-magu-mod-1.0.0-1.20.1.jar`)

### Cách 1: Tự động build & kiểm tra `jar tf` bằng GitHub Actions (1 click, không cần cài JDK)
1. Giải nén thư mục này và đẩy lên 1 repo mới trên GitHub.
2. Vào tab **Actions** → workflow **Build Magu Magu no Mi Forge 1.20.1 JAR** sẽ tự chạy `gradle clean build --no-daemon`, xác minh `magufruit.refmap.json` + `mods.toml` + `assets/magufruit/` bên trong file `.jar`, và xuất Artifact **`magu-magu-mod-1.20.1-jar`**.

### Cách 2: Build trực tiếp trên PC (Windows / Linux / macOS)
1. Cài **Eclipse Temurin JDK 17** và **Gradle 8.8** (hoặc mở bằng IntelliJ IDEA).
2. Chạy `build_windows.bat` hoặc gõ `gradle clean build --no-daemon`.
3. Lấy file `.jar` đã `reobfJar` tại `build/libs/magu-magu-mod-1.0.0-1.20.1.jar` và thả vào thư mục `mods/`.

## Danh sách lệnh test nhanh
- `/magu give` — Nhận trái `Magu Magu no Mi` & mở khóa năng lực ngay.
- `/magu heat 100` — Làm đầy thanh `Core Heat` 100% để test Ultimate `[R] Punk Hazard` và Haki Bá Vương cường hóa.
- `/magu clear` — Gỡ năng lực sạch sẽ (hoặc uống **Xô Sữa** `Items.MILK_BUCKET` trong game).
- `/magu config realFire <true/false>` — Bật/tắt đặt lửa cháy thật (`Blocks.FIRE`, mặc định `false`).
