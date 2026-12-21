# Yonko Devil Fruits Mod v2.1.0 — Magu Magu & Gura Gura (TOTAL REWORK) (Forge 1.20.1)

Bản Mod **2 trong 1** gộp **Magu Magu no Mi (v1.5.2)** + **Gura Gura no Mi (TOTAL REWORK — True Emperor of the Sea Edition)** dùng chung **1 Bảng Điều Khiển (`[K]`)**, hiện số dame nổi 3D và bộ phím không xung đột cho **Minecraft Forge 1.20.1 (Forge 47.3.0, Java 17, Official Mojang Mappings)**.

## Những thay đổi lớn trong Gura Gura TOTAL REWORK (v2.1.0)
- **Kiến trúc 4-Pass `SpatialFractureMesh` Voronoi 3D thực sự:** Khe hư vô đen tuyền opaque (`#030508`) + viền rạn trắng chói tán sắc (`#FFFFFF` / `#D8F8FF` / `#9BB5FF`) + **24 mảng đa giác kính nghiêng thật trong 3D (`±6°–14°`)** + **Pass 4 Shatter Burst** vỡ tung quay tròn. Kích thước khổng lồ: `5x5` (`M1`/`F`), `8x8`–`10x10` (`C`/`Z`), `12x12` (`V`), `34–36` block vòm trời (`R`).
- **Hệ thống Neo Vết Nứt Không Gian (`Active Fractures: 0/5`):** Vết nứt của `[Z]`, `[C]`, `[F]` tồn tại thật 5–6 giây, **chặn & bẻ gãy mũi tên/cầu lửa/đạn phép**, và kích nổ dây chuyền đồng loạt bằng `[X]`.
- **Rework toàn bộ 8 kỹ năng độc bản 100% khác Magu:**
  - `[M1]` Combo 3 nhịp nặng tay (Tay Không & Đại Đao 3D `Murakumogiri`).
  - `[Z]` **Kaishin:** Đứng đấm vỡ không khí tạo tường Voronoi `10x10` (Neo 6s) + bức tường sóng phẳng `9x26` cày hẻm đứt gãy.
  - `[X]` **Resonance Rupture:** Có Neo → bóp vỡ kích nổ dây chuyền toàn bộ Neo (7b AoE chồng dame); Không có Neo → giậm đất đẩy trồi **5 Phiến Đá Địa Tầng 3D nghiêng góc** cao 4–5 block.
  - `[C]` **Spatial Clamp:** Đứng xa mở **2 tường Voronoi `8x8`** hai bên mục tiêu (tầm 20b) → vỗ tay ép nát vào giữa → cột sóng đứng hất tung + để lại Neo `6x6`.
  - `[G]` **Heaven-Splitting Clash:** Bổ 180° chẻ đôi mây trời + Haki Bá Vương 2-pass + **Áp Chế Bá Vương** làm bất tỉnh 3s mọi mob `≤ 25 HP`.
  - `[V]` **Twin Abyssal Tsunamis:** 2 tường Voronoi `12x12` → 2 Đại Sóng Thần 3D (`15x21b`) lao ập vào nhau suốt 3.3s → cột nước 22 block.
  - `[R]` **Shima Yurashi (Bẻ Nghiêng Thế Giới):** Không san phẳng, không hút tâm! Túm không gian nứt vòm trời 34b → **Camera Roll `+20° → -20°`** + **nửa Trái địa hình đẩy trồi cao +3..6 block, nửa Phải đánh sụp sâu -3..5 block** + trọng lực nghiêng quăng trượt mọi kẻ địch đập vào vách đá → trả khớp vỡ vòm trời thành mưa đa giác Voronoi + chuỗi nổ đứt gãy Haki 28 tia!
  - `[F]` **Tectonic Vault:** 3 tích trữ phản lực (`3.5s`/điểm): nhìn ngang/lên đạp vỡ không khí `5x5` (để lại Neo) phóng 16 block; trên không nhìn chúi xuống `> 55°` kích hoạt **`Earthsplitter Dive`** lao cắm xuống nổ hố 8 block!

## Lệnh test nhanh trong game
- `/gura give` — Nhận Trái Gura Gura + Đại Đao 3D `Murakumogiri` & kích hoạt ngay.
- `/gura cooldown reset` — Reset toàn bộ hồi chiêu & hồi đầy 3 tích trữ `[F]` để test Ultimate `[R]`.
- `/gura weapon` | `/gura clear` | `/gura gui` | `/fruit menu` | bấm phím **`K`** — Mở Bảng Điều Khiển thống nhất.
- `/magu give` | `/magu heat 100` | `/magu clear` | Uống **Xô Sữa** để gỡ năng lực.
