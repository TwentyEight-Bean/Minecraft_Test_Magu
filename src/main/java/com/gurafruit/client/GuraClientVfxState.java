package com.gurafruit.client;

import com.gurafruit.network.GuraEffectS2C;
import com.magufruit.client.MaguClientVfxState;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Quan ly trang thai VFX Gura Rework phia Client:
 *  - Camera World Tilt (+20 -> -20 do) cho [R] Shima Yurashi
 *  - Danh sach GuraBurst (Voronoi Shatter, Sky Voronoi Web, Sky Rain Shards, 2-Pass Haki, Smooth Rings, Tsunami Collision)
 */
public final class GuraClientVfxState {
    public static float worldTiltMaxDeg = 0.0F;
    public static int worldTiltTicks = 0;
    public static int worldTiltTotal = 1;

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

    /** Tinh goc nghieng the gioi hien tai (+20 -> -20 do muot ma). */
    public static float getCurrentWorldTiltDeg() {
        if (worldTiltTicks <= 0 || worldTiltTotal <= 0) return 0.0F;
        float p = 1.0F - (worldTiltTicks / (float) worldTiltTotal);
        // Song sin 2 nhip (+20 -> -20 -> 0) tao cam giac be nghieng dao Marineford!
        float env = Mth.sin(p * (float) Math.PI);
        return Mth.sin(p * (float) (Math.PI * 2.0)) * worldTiltMaxDeg * (0.45F + 0.55F * env);
    }

    public static void handleEffect(int type, double x, double y, double z, float intensity, int durationTicks, float yaw) {
        Minecraft mc = Minecraft.getInstance();
        Vec3 pos = new Vec3(x, y, z);
        double dist = mc.player != null ? mc.player.position().distanceTo(pos) : 0.0;
        float falloff = (float) Math.max(0.0, 1.0 - dist / 90.0);

        switch (type) {
            case GuraEffectS2C.FX_CAMERA_SHAKE -> MaguClientVfxState.triggerShake(intensity * falloff, durationTicks);
            case GuraEffectS2C.FX_CONQUEROR_HAKI -> {
                MaguClientVfxState.triggerShake(3.1F * falloff, 24);
                if (dist < 64.0) {
                    MaguClientVfxState.impactFrameTicks = 3;
                }
                ACTIVE_BURSTS.add(new GuraBurst(type, pos, intensity, durationTicks, yaw));
            }
            case GuraEffectS2C.FX_WORLD_TILT -> {
                if (dist < 42.0) {
                    worldTiltMaxDeg = intensity;
                    worldTiltTicks = Math.max(1, durationTicks);
                    worldTiltTotal = worldTiltTicks;
                }
            }
            case GuraEffectS2C.FX_QUAKE_RING,
                 GuraEffectS2C.FX_VORONOI_SHATTER,
                 GuraEffectS2C.FX_SKY_VORONOI_WEB,
                 GuraEffectS2C.FX_BLADE_ARC,
                 GuraEffectS2C.FX_WATER_COLLISION,
                 GuraEffectS2C.FX_SKY_RAIN_SHARDS -> ACTIVE_BURSTS.add(new GuraBurst(type, pos, intensity, durationTicks, yaw));
            default -> {}
        }
    }

    public static void tick() {
        if (worldTiltTicks > 0) {
            worldTiltTicks--;
            if (worldTiltTicks == 0) worldTiltMaxDeg = 0.0F;
        }
        Iterator<GuraBurst> it = ACTIVE_BURSTS.iterator();
        while (it.hasNext()) {
            GuraBurst b = it.next();
            b.age++;
            if (b.age >= b.maxAge) it.remove();
        }
    }
}
