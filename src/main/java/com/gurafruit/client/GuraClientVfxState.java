package com.gurafruit.client;

import com.gurafruit.network.GuraEffectS2C;
import com.magufruit.client.MaguClientVfxState;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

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

    public static float getCurrentWorldTiltDeg() {
        if (worldTiltTicks <= 0 || worldTiltTotal <= 0) return 0.0F;
        float p = 1.0F - (worldTiltTicks / (float) worldTiltTotal);
        float env = Mth.sin(p * (float) Math.PI);
        return Mth.sin(p * (float) (Math.PI * 2.0)) * worldTiltMaxDeg * (0.45F + 0.55F * env);
    }

    public static void handleEffect(int type, double x, double y, double z, float intensity, int durationTicks, float yaw) {
        Minecraft mc = Minecraft.getInstance();

        // Ap dung luc day truc tiep cho LocalPlayer ([F] Tectonic Vault, Dive & [R] Sky Leap) -> 0ms lag, khong bi ma sat triet tieu!
        if (type == GuraEffectS2C.FX_PLAYER_IMPULSE) {
            if (mc.player != null) {
                mc.player.setOnGround(false);
                mc.player.setDeltaMovement(x, y, z);
                mc.player.hasImpulse = true;
            }
            return;
        }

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
                if (dist < 48.0) {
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
