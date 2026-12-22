# Yonko Devil Fruits (Forge 1.20.1) — Technical Handover & Murakumogiri Extension Guide

Tài liệu kỹ thuật dành cho developer hoặc AI khác muốn mở rộng hệ thống chiến đấu của **Đại Đao `Murakumogiri`** (như tích hợp **GeckoLib 4**, **PlayerAnimator**, **Better Combat**, hoặc thêm combo vũ khí chuyên sâu) mà không phá vỡ cấu trúc hiện tại.

## 1. Cấu trúc Mod ID & Entry Point
- **Mod ID:** `yonkofruits` (`com.magufruit.MaguFruitMod`)
- **Loader:** Minecraft 1.20.1, Forge `47.3.0`, Java 17, Official Mojang Mappings
- **Mixin Config:** `src/main/resources/yonkofruits.mixins.json` (Refmap: `yonkofruits.refmap.json`)
- **Network Channel:** `MaguNetwork.CHANNEL` (`yonkofruits:main`, protocol `"2"`)

## 2. Hệ thống Đại Đao `Murakumogiri` hiện đã cài đặt
- **Item Registry:** `com.gurafruit.registry.GuraItems.MURAKUMOGIRI` (`yonkofruits:murakumogiri`)
- **Item Class:** `com.gurafruit.item.MurakumogiriItem` (kế thừa `SwordItem`, tier `NETHERITE`, chống cháy)
- **Model 3D:** `src/main/resources/assets/yonkofruits/models/item/murakumogiri.json` (đã xoay 180° trục Y để lưỡi đao cong hướng lên/ra trước, tua lụa đỏ rủ xuống dưới chắn tay)
- **Nội tại & Đánh thường (`M1`) đã kết nối sẵn:**
  - **Client Input Hook:** `MaguClientEvents.onAttackClick` (`InputEvent.InteractionKeyMappingTriggered`) — kiểm tra `player.getMainHandItem().is(GuraItems.MURAKUMOGIRI.get())`, hủy swing vanilla và gửi `GuraInputC2S.ACTION_M1`.
  - **Server Combat Logic:** `GuraSkillManager.triggerM1(...)` kiểm tra `isHoldingMurakumogiri(player)`:
    - *Nhịp 1 & 2:* Tầm `6.8` block (`+1.8b` so với tay không), sát thương `11.5` xuyên 50% giáp, phát `GuraEffectS2C.FX_BLADE_ARC` → render lưỡi liềm 3D `GuraProceduralMeshes.renderBisentoCrescentArc`.
    - *Nhịp 3 (Bisento Quake Smash):* Xé vết nứt Voronoi `6.5×6.5`, phóng sóng cánh quạt `10.5` block và phá hố chấn động `3.6` block.
  - **Passive Blade Aura:** Trong `MaguClientEvents.onRenderLevelStage`, khi cầm `Murakumogiri` sẽ render `GuraProceduralMeshes.renderQuakeBubble` (luồng sóng áp suất mờ gọn) dọc lưỡi đao.
  - **Idle & Swing Animation:** Trong `HumanoidModelMixin.yonko_applyFruitAnimations` (`setupAnim` TAIL), kiểm tra `m1AnimTicks` và `is(GuraItems.MURAKUMOGIRI.get())`.

## 3. Hướng dẫn cho AI / Dev muốn nâng cấp Animation lên PlayerAnimator / GeckoLib
1. **Thay thế tư thế `HumanoidModelMixin`:**
   - Mọi trạng thái kỹ năng Gura đã được đồng bộ 20 TPS xuống Client trong `IGuraData` (`SyncGuraDataS2C`):
     - `m1Combo` (`0, 1, 2`) & `m1AnimTicks` (`10 -> 0`)
     - `chargingZ` / `zChargeTicks` / `kaishinTicks`
     - `clampPhase` (`1=open, 2=clap`) & `clampTicks`
     - `meidoPhase` (`1=raise bisento, 2=180° cleave`)
     - `tsunamiTicks` (`1..22` = 4-stage dual side-strike)
     - `shimaPhase` (`1=crouch+leap, 2=apex, 3=slam, 4=impact`)
     - `fState` (`F_STOMP_WINDUP`, `F_RECAST_READY`, `F_HOVER_AIM`, `F_SLAM_DIVE`)
   - Chỉ cần đọc các getter trên từ `player.getCapability(GuraDataProvider.GURA_DATA)` trong `PlayerAnimator` modifier layer để trigger keyframe animation `.json` mà không cần sửa Server logic.
2. **Mở rộng đòn đánh riêng cho `Murakumogiri`:**
   - Thêm gói tin hành động mới vào `GuraInputC2S` hoặc bắt `PlayerInteractEvent.RightClickItem` trong `MurakumogiriItem.use(...)` (ví dụ: đòn xoay đại đao chắn đạn hoặc phóng kiếm khí chấn động chuột phải).
3. **Đồng bộ điểm ngắm 30 block (`[F] Sovereign's Leap`):**
   - Cả Client (`MaguClientEvents`) và Server (`GuraSkillManager.launchSovereignDive`) đều gọi chung `GuraSkillManager.computeSovereignAimPoint(Level, Player)`. Nếu thay đổi tầm ngắm 30 block, chỉ cần sửa duy nhất hằng số `GuraSkillManager.F_AIM_MAX_RANGE`.
