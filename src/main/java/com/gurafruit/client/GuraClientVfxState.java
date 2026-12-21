package com.gurafruit.client;

import com.gurafruit.network.GuraEffectS2C;
import com.magufruit.client.MaguClientVfxState;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Quan ly VFX tuc thi cua Gura Gura no Mi phia Client:
 *  - World Tilt Camera Roll (+-14 do) & Bau troi ran nut cho [R] Shima Yurashi
 *  - Danh sach GuraBurst 3D (Song ap luc tron, Manh kinh vo bay, Haki 2-pass, Vet chem Murakumogiri, Cot nuoc Song Than)
 */
public final class GuraClientVfxState {
    public static float worldTiltMaxDeg = 0.0F;
    public static int worldTiltTicks = 0;
    public static int worldTiltTotal = 1;

    public static int shatteredSkyTicks = 0;
    public static float shatteredSkyStrength = 0.0F;

    public static final List<GuraBurst> ACTIVE_BURSTS = new ArrayList<>();

    private GuraClientVfxState() {}

    public static class GuraBurst {
        public final int type;
        public final Vec3 pos;
        public final float scale;
        public final int maxAge;
        public final float yaw;
        public int age = 0;
        public final long seed;

        public GuraBurst(int type, Vec3 pos, float scale, int maxAge, float yaw) {
            this.type = type;
            this.pos = pos;
            this.scale = scale;
            this.maxAge = Math.max(1, maxAge);
            this.yaw = yaw;
            this.seed = Double.doubleToLongBits(pos.x * 53.0 + pos.z * 29.0) ^ System.nanoTime();
        }
    }

    public static void handleEffect(int type, double x, double y, double z, float intensity, int durationTicks, float yaw) {
        Minecraft mc = Minecraft.getInstance();
        Vec3 pos = new Vec3(x, y, z);
        double dist = mc.player != null ? mc.player.position().distanceTo(pos) : 0.0;
        float falloff = (float) Math.max(0.0, 1.0 - dist / 80.0);

        switch (type) {
            case GuraEffectS2C.FX_CAMERA_SHAKE -> MaguClientVfxState.triggerShake(intensity * falloff, durationTicks);
            case GuraEffectS2C.FX_CONQUEROR_HAKI -> {
                MaguClientVfxState.triggerShake(3.0F * falloff, 22);
                if (dist < 56.0) {
                    MaguClientVfxState.impactFrameTicks = 3;
                }
                ACTIVE_BURSTS.add(new GuraBurst(type, pos, intensity, durationTicks, yaw));
            }
            case GuraEffectS2C.FX_WORLD_TILT -> {
                if (dist < 110.0) {
                    worldTiltMaxDeg = intensity;
                    worldTiltTicks = Math.max(1, durationTicks);
                    worldTiltTotal = worldTiltTicks;
                }
            }
            case GuraEffectS2C.FX_SHATTERED_SKY -> {
                if (dist < 140.0) {
                    shatteredSkyStrength = Math.max(shatteredSkyStrength, intensity);
                    shatteredSkyTicks = Math.max(shatteredSkyTicks, durationTicks);
                }
            }
            case GuraEffectS2C.FX_QUAKE_RING,
                 GuraEffectS2C.FX_GLASS_SHATTER,
                 GuraEffectS2C.FX_BLADE_ARC,
                 GuraEffectS2C.FX_WATER_COLLISION -> ACTIVE_BURSTS.add(new GuraBurst(type, pos, intensity, durationTicks, yaw));
            default -> {}
        }
    }

    public static void tick() {
        if (worldTiltTicks > 0) {
            worldTiltTicks--;
            if (worldTiltTicks == 0) worldTiltMaxDeg = 0.0F;
        }
        if (shatteredSkyTicks > 0) {
            shatteredSkyTicks--;
            if (shatteredSkyTicks == 0) shatteredSkyStrength = 0.0F;
        }
        Iterator<GuraBurst> it = ACTIVE_BURSTS.iterator();
        while (it.hasNext()) {
            GuraBurst b = it.next();
            b.age++;
            if (b.age >= b.maxAge) it.remove();
        }
    }
}
