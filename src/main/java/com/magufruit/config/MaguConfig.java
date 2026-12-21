package com.magufruit.config;

import net.minecraftforge.common.ForgeConfigSpec;

/**
 * Cau hinh chung cua Magu Magu no Mi:
 *  - mapDestruction (mac dinh TRUE): Cho phep ky nang dung nham pha dia hinh tao tan du nui lua chay xem.
 *  - realFire       (mac dinh TRUE): Dat lua chay that rai rac tren vung dat bi tan pha.
 * Chinh truc tiep trong game bang /magu config mapDestruction <true/false> va /magu config realFire <true/false>.
 */
public final class MaguConfig {
    public static final ForgeConfigSpec COMMON_SPEC;
    public static final ForgeConfigSpec.BooleanValue MAP_DESTRUCTION;
    public static final ForgeConfigSpec.BooleanValue REAL_FIRE;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        b.push("magu_gameplay");
        MAP_DESTRUCTION = b.comment("Cho phep ky nang Magu pha huy dia hinh va de lai tan du da bazan/blackstone/magma/dat chay.")
                .define("mapDestruction", true);
        REAL_FIRE = b.comment("Dat lua chay that (Blocks.FIRE) rai rac tren vung dat bi tan pha boi dung nham.")
                .define("realFire", true);
        b.pop();
        COMMON_SPEC = b.build();
    }

    private MaguConfig() {}
}
