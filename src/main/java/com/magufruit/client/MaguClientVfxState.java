package com.magufruit.client;

import com.magufruit.network.MaguEffectS2C;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Quan ly trang thai VFX tuc thi phia Client:
 *  - Camera Shake, Anime Impact Frame (2-3 tick), Bau Troi Nui Lua Tan The
 *  - Danh sach WorldBurst 3D (Conqueror's Haki Burst, Magma Fireball, Warning Ring, Melee Arc)
 */
public final class MaguClientVfxState {
    public static float shakeIntensity = 0.0F;
    public static int shakeTicks = 0;
    public static int shakeMaxTicks = 1;

    public static int impactFrameTicks = 0;

    public static float volcanicSkyStrength = 0.0F;
    public static int volcanicSkyTicks = 0;

    public static final List<WorldBurst> ACTIVE_BURSTS = new ArrayList<>();

    private MaguClientVfxState() {}

    public static class WorldBurst {
        public final int type;
        public final Vec3 pos;
        public final float scale;
        public final int maxAge;
        public final float yaw;
        public int age = 0;
        public final long seed;

        public WorldBurst(int type, Vec3 pos, float scale, int maxAge, float yaw) {
            this.type = type;
            this.pos = pos;
            this.scale = scale;
            this.maxAge = Math.max(1, maxAge);
            this.yaw = yaw;
            this.seed = Double.doubleToLongBits(pos.x * 41.0 + pos.z * 19.0) ^ System.nanoTime();
        }
    }

    public static void handleEffect(int type, double x, double y, double z, float intensity, int durationTicks, float yaw) {
        Minecraft mc = Minecraft.getInstance();
        Vec3 pos = new Vec3(x, y, z);
        double dist = mc.player != null ? mc.player.position().distanceTo(pos) : 0.0;
        float falloff = (float) Math.max(0.0, 1.0 - dist / 64.0);

        switch (type) {
            case MaguEffectS2C.FX_CAMERA_SHAKE -> triggerShake(intensity * falloff, durationTicks);
            case MaguEffectS2C.FX_CONQUEROR_HAKI -> {
                triggerShake(2.8F * falloff, 20);
                if (dist < 48.0) {
                    impactFrameTicks = 3; // Anime Impact Frame 3 tick lam toi nen troi de noi bat set den-do
                }
                ACTIVE_BURSTS.add(new WorldBurst(type, pos, intensity, durationTicks, yaw));
            }
            case MaguEffectS2C.FX_MAGMA_EXPLOSION -> {
                triggerShake(Math.min(2.2F, 0.22F * intensity) * falloff, 14);
                ACTIVE_BURSTS.add(new WorldBurst(type, pos, intensity, durationTicks, yaw));
            }
            case MaguEffectS2C.FX_WARNING_RING, MaguEffectS2C.FX_MELEE_ARC -> {
                ACTIVE_BURSTS.add(new WorldBurst(type, pos, intensity, durationTicks, yaw));
            }
            case MaguEffectS2C.FX_VOLCANIC_SKY -> {
                if (dist < 130.0) {
                    volcanicSkyStrength = Math.max(volcanicSkyStrength, intensity);
                    volcanicSkyTicks = Math.max(volcanicSkyTicks, durationTicks);
                }
            }
            default -> {}
        }
    }

    public static void triggerShake(float intensity, int ticks) {
        if (intensity > shakeIntensity || shakeTicks <= 0) {
            shakeIntensity = intensity;
            shakeTicks = Math.max(1, ticks);
            shakeMaxTicks = shakeTicks;
        }
    }

    public static void tick() {
        if (shakeTicks > 0) {
            shakeTicks--;
            if (shakeTicks == 0) shakeIntensity = 0.0F;
        }
        if (impactFrameTicks > 0) {
            impactFrameTicks--;
        }
        if (volcanicSkyTicks > 0) {
            volcanicSkyTicks--;
            if (volcanicSkyTicks == 0) volcanicSkyStrength = 0.0F;
        }
        Iterator<WorldBurst> it = ACTIVE_BURSTS.iterator();
        while (it.hasNext()) {
            WorldBurst b = it.next();
            b.age++;
            if (b.age >= b.maxAge) it.remove();
        }
    }
}
