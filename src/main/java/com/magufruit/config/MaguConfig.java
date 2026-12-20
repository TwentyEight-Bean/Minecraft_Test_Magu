package com.magufruit.config;

import net.minecraftforge.common.ForgeConfigSpec;

/**
 * Cau hinh chung cua Magu Magu no Mi (chinh duoc trong game qua /magu config realFire <true/false>).
 */
public final class MaguConfig {
    public static final ForgeConfigSpec COMMON_SPEC;
    public static final ForgeConfigSpec.BooleanValue REAL_FIRE;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        b.push("magu_gameplay");
        REAL_FIRE = b.comment("Neu true, cac vu no dung nham se dat lua that (Blocks.FIRE) rai rac. Mac dinh false de bao ve cong trinh go.")
                .define("realFire", false);
        b.pop();
        COMMON_SPEC = b.build();
    }

    private MaguConfig() {}
}
