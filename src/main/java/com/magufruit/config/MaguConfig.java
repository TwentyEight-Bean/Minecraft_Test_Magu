package com.magufruit.config;

import net.minecraftforge.common.ForgeConfigSpec;

/**
 * Cau hinh trung tam cua Magu Magu no Mi (chinh truc tiep qua phim [K] hoac /magu menu):
 *  - damageMultiplier   : He so sat thuong toan bo ky nang (0.25x -> 5.0x)
 *  - cooldownMultiplier : He so thoi gian hoi chieu (0.1x -> 2.0x)
 *  - heatGainMultiplier : He so toc do tich Nhiet Loi Core Heat (0.5x -> 4.0x)
 *  - mapDestruction     : Bat/tat pha dia hinh (mac dinh true)
 *  - destructionScale   : Do pha block — quy mo ban kinh & do sau ho no (0.25x -> 2.0x)
 *  - realFire           : Bat/tat dat lua chay that rai rac (mac dinh true)
 *  - showDamageNumbers  : Bat/tat hien thi so dame noi 3D + tong dame combo (mac dinh true)
 */
public final class MaguConfig {
    public static final ForgeConfigSpec COMMON_SPEC;

    public static final ForgeConfigSpec.DoubleValue DAMAGE_MULTIPLIER;
    public static final ForgeConfigSpec.DoubleValue COOLDOWN_MULTIPLIER;
    public static final ForgeConfigSpec.DoubleValue HEAT_GAIN_MULTIPLIER;
    public static final ForgeConfigSpec.BooleanValue MAP_DESTRUCTION;
    public static final ForgeConfigSpec.DoubleValue DESTRUCTION_SCALE;
    public static final ForgeConfigSpec.BooleanValue REAL_FIRE;
    public static final ForgeConfigSpec.BooleanValue SHOW_DAMAGE_NUMBERS;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        b.push("magu_gameplay");
        DAMAGE_MULTIPLIER = b.comment("He so nhan sat thuong cua tat ca ky nang Magu (0.25 - 5.0).")
                .defineInRange("damageMultiplier", 1.0, 0.25, 5.0);
        COOLDOWN_MULTIPLIER = b.comment("He so nhan thoi gian hoi chieu ky nang (0.1 - 2.0).")
                .defineInRange("cooldownMultiplier", 1.0, 0.1, 2.0);
        HEAT_GAIN_MULTIPLIER = b.comment("He so toc do tich thanh Nhiet Loi Core Heat (0.5 - 4.0).")
                .defineInRange("heatGainMultiplier", 1.0, 0.5, 4.0);
        MAP_DESTRUCTION = b.comment("Cho phep ky nang Magu pha huy dia hinh va de lai tan du nui lua.")
                .define("mapDestruction", true);
        DESTRUCTION_SCALE = b.comment("Do pha block: he so quy mo ban kinh & do sau pha huy (0.25 - 2.0).")
                .defineInRange("destructionScale", 1.0, 0.25, 2.0);
        REAL_FIRE = b.comment("Dat lua chay that (Blocks.FIRE) rai rac tren vung dat bi tan pha boi dung nham.")
                .define("realFire", true);
        SHOW_DAMAGE_NUMBERS = b.comment("Hien thi so sat thuong noi 3D (Damage Pop-up) va bang tong dame combo.")
                .define("showDamageNumbers", true);
        b.pop();
        COMMON_SPEC = b.build();
    }

    private MaguConfig() {}
}
