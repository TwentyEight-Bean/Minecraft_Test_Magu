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
        public final Vec3 targetPos;
        public final float scale;
        public final int maxAge;
        public final float yaw;
        public int age = 0;
        public final long seed;

        public GuraBurst(int type, Vec3 pos, Vec3 targetPos, float scale, int maxAge, float yaw) {
            this.type = type;
            this.pos = pos;
            this.targetPos = targetPos;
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

    public static void handleEffect(GuraEffectS2C m) {
        Minecraft mc = Minecraft.getInstance();
        int type = m.effectType;

        if (type == GuraEffectS2C.FX_PLAYER_IMPULSE) {
            if (mc.player != null) {
                mc.player.setOnGround(false);
                mc.player.setDeltaMovement(m.x, m.y, m.z);
                mc.player.hasImpulse = true;
            }
            return;
        }

        Vec3 pos = new Vec3(m.x, m.y, m.z);
        Vec3 target = new Vec3(m.tx, m.ty, m.tz);
        double dist = mc.player != null ? mc.player.position().distanceTo(pos) : 0.0;
        float falloff = (float) Math.max(0.0, 1.0 - dist / 90.0);

        switch (type) {
            case GuraEffectS2C.FX_CAMERA_SHAKE -> MaguClientVfxState.triggerShake(m.intensity * falloff, m.durationTicks);
            case GuraEffectS2C.FX_EXTREME_SHAKE -> MaguClientVfxState.triggerShake(m.intensity, m.durationTicks);
            case GuraEffectS2C.FX_CONQUEROR_HAKI -> {
                MaguClientVfxState.triggerShake(3.1F * falloff, 24);
                if (dist < 64.0) MaguClientVfxState.impactFrameTicks = 3;
                ACTIVE_BURSTS.add(new GuraBurst(type, pos, target, m.intensity, m.durationTicks, m.yaw));
            }
            case GuraEffectS2C.FX_WORLD_TILT -> {
                if (dist < 48.0) {
                    worldTiltMaxDeg = m.intensity;
                    worldTiltTicks = Math.max(1, m.durationTicks);
                    worldTiltTotal = worldTiltTicks;
                }
            }
            case GuraEffectS2C.FX_QUAKE_RING,
                 GuraEffectS2C.FX_VORONOI_SHATTER,
                 GuraEffectS2C.FX_SKY_VORONOI_WEB,
                 GuraEffectS2C.FX_BLADE_ARC,
                 GuraEffectS2C.FX_WATER_COLLISION,
                 GuraEffectS2C.FX_SKY_RAIN_SHARDS,
                 GuraEffectS2C.FX_AIR_STEP_CRACK,
                 GuraEffectS2C.FX_RESONANCE_LINK,
                 GuraEffectS2C.FX_METEOR_TARGET,
                 GuraEffectS2C.FX_PIERCE_GLASS_WALL -> ACTIVE_BURSTS.add(new GuraBurst(type, pos, target, m.intensity, m.durationTicks, m.yaw));
            default -> {}
        }
    }

    public static void clearAll() {
        worldTiltMaxDeg = 0.0F;
        worldTiltTicks = 0;
        ACTIVE_BURSTS.clear();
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
