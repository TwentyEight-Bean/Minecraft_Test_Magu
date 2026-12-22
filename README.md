# Yonko Devil Fruits Mod v4.0.0 — Sovereign's Leap, Progressive Fractures & Magu Rebalance (Forge 1.20.1)

Bản **v4.0.0** gộp hoàn chỉnh **Gura Gura no Mi** & **Magu Magu no Mi** trên **Minecraft Forge 1.20.1 (Forge 47.3.0, Java 17, Official Mojang Mappings)**.

## Tóm tắt nâng cấp lớn ở v4.0.0
- **Gura Gura — Hiệu ứng Vết Nứt Lan Rộng Từ Từ + SFX Tầng:** Mọi vết nứt không gian Voronoi 3D giờ **bò lan mạng nhện từng vòng từ tâm ra ngoài** như kính/băng đang nứt toác dưới áp suất, đi kèm tiếng rạn kính/thạch anh tăng dần cao độ trước khi nổ vỡ 3 tầng.
- **Gura Gura — `[F] Sovereign's Leap` (Thay mới 100% — State Machine 4 trạng thái, KHÔNG `setNoGravity`):**
  - *Nhịp 1:* Rặn dậm `0.8s` (Super Armor) → dậm nổ `14b` (hất tung; **PvE:** choáng nặng `2.2s` Slowness 5/Weakness 2/Mining Fatigue 3; **PvP:** rung màn hình cực mạnh `1.8s` không khóa cứng) → mở cửa sổ Recast `5.0s`.
  - *Nhịp 2:* Bấm `F` lần 2 bật nhảy cao `~10b`, rơi nhẹ như cọng lông (`vy >= -0.045`, giữ trọng lực vanilla 100% chống kẹt bay) & xoay camera 360° ngắm **Vòng Tròn Định Vị 30 Block** (vạch mốc `1.75s` trên Cast Bar báo đã có thể phóng sớm bằng `F`/`M1`, tự động phóng ở `2.8s`).
  - *Nhịp 3:* Đạp vỡ không khí `5×5` sau chân → phi đập có kiểm soát (`1.75 b/t`) → tiếp đất nổ hố đá vỡ, `8×8` Voronoi shatter, 2 vòng sóng `12b`, để lại Neo `5×5` (`5s`) và hồi chiêu `11s`.
- **Gura Gura — Sửa & Nâng cấp `[Z]`, `[C]`, `[V]`, `[R]`, `Murakumogiri`, Item:**
  - `[Z]` **Kaishin:** Đổi sang **Sóng Hình Cánh Quạt / Tam Giác mở rộng** (`2.6b → 18..24.5b` rộng).
  - `[C]` **Spatial Clamp:** Di chuyển đúng 2 bức tường `8×8` gốc vào nhau như 2 lòng bàn tay vỗ → hợp nhất thành **Siêu Neo `13.5×13.5`**.
  - `[V]` **Twin Tsunamis:** `noCulling = true` + đồng bộ `SYNC_AGE`/`WAVE_SPEED` → **tuyệt đối không còn mất sóng biển**.
  - `[R]` **Shima Yurashi:** Chậm và uy lực hơn (`3.7s` vận chiêu + Cast Bar) → đào **Hố Cầu Lõm 360° bán kính `22b`, sâu `13b`** + nổ AOE hình tròn đường kính `48b`.
  - **Bỏ cục trắng lớn:** Rework `renderQuakeBubble` thành 3 vòng sóng áp suất mờ gọn ôm sát cánh tay/lưỡi đao.
  - **`Murakumogiri`:** Xoay chuẩn 180° quanh trục cán (lưỡi cong hướng lên, tua đỏ rủ xuống), nâng cấp lưỡi liềm chém 3D (`renderBisentoCrescentArc`) & kèm `DEV_HANDOVER_ARCHITECTURE.md`.
  - **Item `Gura Gura no Mi`:** Vẽ lại dáng 2D 32×32 cao to, vai rộng đô con.
- **Magu Magu:** Sửa bay lên không trung `[F] Magma Surge` mượt qua `FX_SURGE_VELOCITY`, giảm 50% tốc độ bay (`0.59`/`0.47`), tăng **x2 toàn bộ thời gian hồi chiêu**.

## Cách xuất file `.jar` (`magu-gura-yonko-mod-4.0.0-1.20.1.jar`)
- Giải nén đẩy lên GitHub → tab **Actions** tự chạy `gradle clean build --no-daemon` (`reobfJar`) và kiểm tra `jar tf`, hoặc chạy `build_windows.bat` trên PC có JDK 17.
