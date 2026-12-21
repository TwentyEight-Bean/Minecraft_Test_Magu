# Yonko Devil Fruits Mod v3.0.0 (BIG UPDATE) — Magu Magu & Gura Gura (Forge 1.20.1)

Bản **BIG UPDATE v3.0.0** gộp hoàn chỉnh **Magu Magu no Mi (v1.5.2)** + **Gura Gura no Mi (True Emperor Rework)** với nâng cấp toàn diện về **VFX nổi khối 3D thật**, **màu sắc sóng biển đại dương**, **sửa dứt điểm lỗi skill `[F]`**, **Ultimate `[R]` nhảy lên không trung cao thi triển**, và **hoạt ảnh nhân vật + cơ chế điều khiển mượt mà** cho **Minecraft Forge 1.20.1 (Forge 47.3.0, Java 17, Official Mojang Mappings)**.

## Những nâng cấp trọng tâm trong BIG UPDATE v3.0.0
1. **Sửa dứt điểm lỗi Skill `[F]` Tectonic Vault & Xung đột phím Swap Offhand:**
   - Bổ sung cơ chế **đẩy phản lực duy trì 6 tick (`vaultDashTicks`) + đồng bộ xung lực trực tiếp xuống Client (`FX_PLAYER_IMPULSE`)**, tự tắt lực cản Creative Flight khi bật phóng, tách khỏi mặt đất ngay (`setOnGround(false)`) giúp mỗi cú bấm `[F]` bắn vút **16–18 block** chuẩn xác trong cả Survival, Creative và Multiplayer.
   - Đặt đĩa vết nứt Voronoi `5x5` gọn ở phía sau/dưới chân để không che tầm nhìn trước mặt.
   - Hỗ trợ kích hoạt **`Earthsplitter Dive`** dễ dàng khi đang trên không và nhìn xuống `> 48°` **hoặc giữ `Shift` + bấm `F`**.
   - Chặn triệt để phím `F` của vanilla (`keySwapOffhand`) khi đang sở hữu Trái Ác Quỷ để không bao giờ bị đổi `Murakumogiri` sang tay trái.
2. **Nâng cấp Ultimate `[R]` Shima Yurashi — Nhảy Cao Lên Không Trung (`+10.5` Block) Rồi Mới Bẻ Nghiêng Thế Giới:**
   - **Pha 1 (`SKYWARD LEAP!`):** Đạp vỡ vết nứt `6x6` dưới chân, bật nhảy vút lên độ cao **`+10.5` block** kèm vòng sóng áp lực nối đuôi.
   - **Pha 2 (`GRABBING SKY!`):** Lơ lửng uy phong trên không trung (I-frame 100%), giang hai tay túm chặt bầu trời làm nứt toác mạng nhện Voronoi `36` block.
   - **Pha 3 (`TILTING WORLD!`):** Từ trên cao nhìn bao quát toàn bộ chiến trường bẻ nghiêng (`Camera Roll +20° → -20°`, nửa Trái đẩy trồi `+3..6b`, nửa Phải sụp sâu `-3..5b`, quăng trượt toàn bộ kẻ địch).
   - **Pha 4 (`SHATTERING!`):** Vỡ tan vòm trời thành mưa **84 lăng kính Voronoi 3D** + chuỗi đứt gãy Haki Bá Vương 2-Pass + hạ cánh an toàn miễn sát thương rơi.
3. **Làm lại VFX nổi khối 3D (`Độ nổi khối`) & Texture 128×128 thực tế:**
   - **Sóng Thần Đại Dương 3D (`renderTsunamiWave`):** Khối 3D kín dày đặc (mặt lõm ống sóng tối thẫm `#031829` → đỉnh xuyên sáng xanh ngọc `#1CA0BE` → mặt lưng dốc + **2 nắp bịt hai bên hông** không còn mỏng như tờ giấy), thêm **trục bọt sóng 3D cuộn tròn dọc mép đỉnh**, thảm bọt trắng xóa chân sóng và đuôi nước trắng phía sau; texture `tsunami_water.png` & `tsunami_foam.png` 128×128 có vân sóng, ánh caustic nắng dưới nước và bóng bọt biển thật.
   - **Vết Nứt Pha Lê 3D Có Bề Dày (`emitExtrudedCrystalPrism`):** Tất cả 24 mảng Voronoi và mảnh vỡ bay đều là **lăng kính pha lê 3D có độ dày (`0.12–0.36` block) và 4 cạnh vát phản sáng**, kết hợp texture `quake_crack.png` 128×128 có độ nổi bevel thật.
4. **Hoạt ảnh nhân vật toàn diện (`HumanoidModelMixin`):**
   - Tư thế cầm `Murakumogiri` uy dũng khi đứng/đi, chuỗi vung đánh 3 nhịp `[M1]`, kéo tay & đấm bùng `[Z]`, tư thế bay phóng `[F]`, lao cắm `Earthsplitter Dive`, và đủ 4 tư thế `[R]` trên không.

## Cách xuất file `.jar` (`magu-gura-yonko-mod-3.0.0-1.20.1.jar`)
- Giải nén đẩy lên GitHub → tab **Actions** tự build (`reobfJar`) và kiểm tra `jar tf`, hoặc chạy `build_windows.bat` / `gradle clean build --no-daemon` trên PC có JDK 17.
