package com.magufruit.config;

import net.minecraftforge.common.ForgeConfigSpec;

/**
 * Cau hinh thong nhat cho ca Magu Magu no Mi & Gura Gura no Mi (chinh qua phim [K], /magu menu, /gura gui, /fruit menu):
 *  - damageMultiplier   : He so sat thuong (0.25x - 5.0x)
 *  - cooldownMultiplier : He so hoi chieu (0.10x - 3.0x)
 *  - heatGainMultiplier : He so tich Nhiet Loi (Magu) & Ap Suat Dia Chan (Gura) (0.5x - 4.0x)
 *  - destructionLevel   : 0 = OFF, 1 = LIGHT, 2 = NORMAL (mac dinh), 3 = BRUTAL
 *  - destructionScale   : Tinh chinh quy mo pha block (0.25x - 2.0x)
 *  - protectTileEntities: Bao ve ruong, lo, Bedrock, End Portal (mac dinh true)
 *  - cameraShakePercent : Cuong do rung & nghieng camera (0% - 100%, mac dinh 100%)
 *  - realFire           : Bat/tat lua chay that cho Magu (mac dinh true)
 *  - showDamageNumbers  : Hien so dame noi 3D + bang tong dame combo (mac dinh true)
 */
public final class MaguConfig {
    public static final int DEST_OFF = 0;
    public static final int DEST_LIGHT = 1;
    public static final int DEST_NORMAL = 2;
    public static final int DEST_BRUTAL = 3;

    public static final ForgeConfigSpec COMMON_SPEC;

    public static final ForgeConfigSpec.DoubleValue DAMAGE_MULTIPLIER;
    public static final ForgeConfigSpec.DoubleValue COOLDOWN_MULTIPLIER;
    public static final ForgeConfigSpec.DoubleValue HEAT_GAIN_MULTIPLIER;
    public static final ForgeConfigSpec.IntValue DESTRUCTION_LEVEL;
    public static final ForgeConfigSpec.DoubleValue DESTRUCTION_SCALE;
    public static final ForgeConfigSpec.BooleanValue PROTECT_TILE_ENTITIES;
    public static final ForgeConfigSpec.IntValue CAMERA_SHAKE_PERCENT;
    public static final ForgeConfigSpec.BooleanValue REAL_FIRE;
    public static final ForgeConfigSpec.BooleanValue SHOW_DAMAGE_NUMBERS;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        b.push("yonko_fruits_gameplay");
        DAMAGE_MULTIPLIER = b.comment("He so nhan sat thuong cho ca Magu Magu va Gura Gura (0.25 - 5.0).")
                .defineInRange("damageMultiplier", 1.0, 0.25, 5.0);
        COOLDOWN_MULTIPLIER = b.comment("He so nhan thoi gian hoi chieu (0.1 - 3.0).")
                .defineInRange("cooldownMultiplier", 1.0, 0.1, 3.0);
        HEAT_GAIN_MULTIPLIER = b.comment("He so tich Core Heat (Magu) va Seismic Pressure (Gura) (0.5 - 4.0).")
                .defineInRange("heatGainMultiplier", 1.0, 0.5, 4.0);
        DESTRUCTION_LEVEL = b.comment("Cap do pha map: 0=OFF, 1=LIGHT, 2=NORMAL (mac dinh), 3=BRUTAL.")
                .defineInRange("destructionLevel", DEST_NORMAL, DEST_OFF, DEST_BRUTAL);
        DESTRUCTION_SCALE = b.comment("Tinh chinh quy mo ban kinh & do sau pha huy (0.25 - 2.0).")
                .defineInRange("destructionScale", 1.0, 0.25, 2.0);
        PROTECT_TILE_ENTITIES = b.comment("Bao ve ruong (Chest), lo, BlockEntity va Bedrock/Portal (mac dinh true).")
                .define("protectTileEntities", true);
        CAMERA_SHAKE_PERCENT = b.comment("Cuong do rung & nghieng camera 0% - 100% (mac dinh 100).")
                .defineInRange("cameraShakePercent", 100, 0, 100);
        REAL_FIRE = b.comment("Dat lua chay that (Blocks.FIRE) rai rac tren vung dat chay cua Magu Magu.")
                .define("realFire", true);
        SHOW_DAMAGE_NUMBERS = b.comment("Hien thi so sat thuong noi 3D (Damage Pop-up) va bang tong dame combo.")
                .define("showDamageNumbers", true);
        b.pop();
        COMMON_SPEC = b.build();
    }

    public static boolean isMapDestructionEnabled() {
        return DESTRUCTION_LEVEL.get() > DEST_OFF;
    }

    public static double getEffectiveDestructionMultiplier() {
        double levelFactor = switch (DESTRUCTION_LEVEL.get()) {
            case DEST_OFF -> 0.0;
            case DEST_LIGHT -> 0.62;
            case DEST_BRUTAL -> 1.42;
            default -> 1.0;
        };
        return levelFactor * DESTRUCTION_SCALE.get();
    }

    public static float getCameraShakeScale() {
        return CAMERA_SHAKE_PERCENT.get() / 100.0F;
    }

    public static String destructionLevelName(int lvl) {
        return switch (lvl) {
            case DEST_OFF -> "OFF";
            case DEST_LIGHT -> "LIGHT";
            case DEST_BRUTAL -> "BRUTAL";
            default -> "NORMAL";
        };
    }

    private MaguConfig() {}
}
