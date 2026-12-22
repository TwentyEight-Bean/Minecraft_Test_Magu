package com.magufruit.client;

import com.magufruit.network.MaguDamageNumberS2C;
import com.magufruit.network.MaguEffectS2C;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/**
 * Quan ly trang thai VFX tuc thi phia Client:
 *  - Camera Shake, Anime Impact Frame (2-3 tick), Bau Troi Nui Lua Tan The
 *  - Danh sach WorldBurst 3D
 *  - Danh sach So Sat Thuong Noi 3D (DamagePopup) + Bang Tong Dame Combo (Combo DMG Counter)
 */
public final class MaguClientVfxState {
    public static float clientCameraShakeScale = 1.0F;

    public static float shakeIntensity = 0.0F;
    public static int shakeTicks = 0;
    public static int shakeMaxTicks = 1;

    public static int impactFrameTicks = 0;

    public static float volcanicSkyStrength = 0.0F;
    public static int volcanicSkyTicks = 0;

    // Bo dem Tong Dame Combo tren HUD cho nguoi tan cong
    public static float comboDamageTotal = 0.0F;
    public static int comboHitCount = 0;
    public static int comboResetTicks = 0;
    public static final int COMBO_MAX_TICKS = 70; // 3.5 giay

    public static final List<WorldBurst> ACTIVE_BURSTS = new ArrayList<>();
    public static final List<DamagePopup> DAMAGE_POPUPS = new ArrayList<>();
    private static final Random POPUP_RAND = new Random();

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

    public static class DamagePopup {
        public double x, y, z;
        public double prevX, prevY, prevZ;
        public double vx, vy, vz;
        public float amount;
        public int style;
        public String text;
        public final double originX, originY, originZ;
        public final int attackerId;
        public int age = 0;
        public final int maxAge;

        public DamagePopup(double x, double y, double z, float amount, int style, int attackerId) {
            this.originX = x;
            this.originY = y;
            this.originZ = z;
            this.attackerId = attackerId;

            double spread = (style == MaguDamageNumberS2C.STYLE_CRITICAL_HAKI) ? 0.55 : 0.42;
            this.x = x + (POPUP_RAND.nextDouble() - 0.5) * spread * 2.0;
            this.y = y + (POPUP_RAND.nextDouble() - 0.25) * 0.40;
            this.z = z + (POPUP_RAND.nextDouble() - 0.5) * spread * 2.0;
            this.prevX = this.x;
            this.prevY = this.y;
            this.prevZ = this.z;

            this.vx = (POPUP_RAND.nextDouble() - 0.5) * 0.085;
            this.vy = (style == MaguDamageNumberS2C.STYLE_CRITICAL_HAKI) ? 0.145 : 0.105;
            this.vz = (POPUP_RAND.nextDouble() - 0.5) * 0.085;

            this.amount = amount;
            this.style = style;
            this.maxAge = (style == MaguDamageNumberS2C.STYLE_CRITICAL_HAKI) ? 30 : 24;
            rebuildText();
        }

        public void rebuildText() {
            float rounded = Math.round(amount * 10.0F) / 10.0F;
            String numStr = (Math.abs(rounded - Math.round(rounded)) < 0.05F)
                    ? String.valueOf(Math.round(rounded))
                    : String.format("%.1f", rounded);
            this.text = (style == MaguDamageNumberS2C.STYLE_CRITICAL_HAKI) ? (numStr + "!") : numStr;
        }
    }

    public static void addDamagePopup(MaguDamageNumberS2C msg) {
        // Gop 2 goi tin sat thuong xuyen giap (physical + indirectMagic) cung 1 tick tren cung 1 muc tieu -> 1 con so duy nhat sach dep!
        boolean merged = false;
        for (int i = DAMAGE_POPUPS.size() - 1; i >= 0; i--) {
            DamagePopup p = DAMAGE_POPUPS.get(i);
            if (p.age <= 1 && p.attackerId == msg.attackerId && p.style != MaguDamageNumberS2C.STYLE_BURN_DOT
                    && msg.style != MaguDamageNumberS2C.STYLE_BURN_DOT) {
                double dx = p.originX - msg.x, dy = p.originY - msg.y, dz = p.originZ - msg.z;
                if (dx * dx + dy * dy + dz * dz < 1.25) {
                    p.amount += msg.amount;
                    if (msg.style == MaguDamageNumberS2C.STYLE_CRITICAL_HAKI || p.amount >= 18.0F) {
                        p.style = MaguDamageNumberS2C.STYLE_CRITICAL_HAKI;
                    } else if (p.amount >= 8.0F) {
                        p.style = MaguDamageNumberS2C.STYLE_HEAVY;
                    }
                    p.rebuildText();
                    merged = true;
                    break;
                }
            }
        }

        if (!merged) {
            if (DAMAGE_POPUPS.size() >= 64) {
                DAMAGE_POPUPS.remove(0);
            }
            DAMAGE_POPUPS.add(new DamagePopup(msg.x, msg.y, msg.z, msg.amount, msg.style, msg.attackerId));
        }

        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && mc.player.getId() == msg.attackerId) {
            if (comboResetTicks <= 0) {
                comboDamageTotal = 0.0F;
                comboHitCount = 0;
            }
            comboDamageTotal += msg.amount;
            if (!merged) {
                comboHitCount++;
            }
            comboResetTicks = COMBO_MAX_TICKS;
        }
    }

    public static void clearAll() {
        shakeIntensity = 0.0F;
        shakeTicks = 0;
        impactFrameTicks = 0;
        volcanicSkyStrength = 0.0F;
        volcanicSkyTicks = 0;
        comboDamageTotal = 0.0F;
        comboHitCount = 0;
        comboResetTicks = 0;
        ACTIVE_BURSTS.clear();
        DAMAGE_POPUPS.clear();
    }

    public static void handleEffect(int type, double x, double y, double z, float intensity, int durationTicks, float yaw) {
        Minecraft mc = Minecraft.getInstance();
        Vec3 pos = new Vec3(x, y, z);
        double dist = mc.player != null ? mc.player.position().distanceTo(pos) : 0.0;
        float falloff = (float) Math.max(0.0, 1.0 - dist / 64.0);

        if (type == MaguEffectS2C.FX_SURGE_VELOCITY) {
            if (mc.player != null) {
                mc.player.setOnGround(false);
                mc.player.setDeltaMovement(x, y, z);
                mc.player.hasImpulse = true;
            }
            return;
        }
        switch (type) {
            case MaguEffectS2C.FX_CAMERA_SHAKE -> triggerShake(intensity * falloff, durationTicks);
            case MaguEffectS2C.FX_CONQUEROR_HAKI -> {
                triggerShake(2.8F * falloff, 20);
                if (dist < 48.0) {
                    impactFrameTicks = 3;
                }
                ACTIVE_BURSTS.add(new WorldBurst(type, pos, intensity, durationTicks, yaw));
            }
            case MaguEffectS2C.FX_MAGMA_EXPLOSION -> {
                triggerShake(Math.min(2.2F, 0.22F * intensity) * falloff, 14);
                ACTIVE_BURSTS.add(new WorldBurst(type, pos, intensity, durationTicks, yaw));
            }
            case MaguEffectS2C.FX_WARNING_RING, MaguEffectS2C.FX_MELEE_ARC, MaguEffectS2C.FX_THERMAL_IGNITION -> {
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
        if (comboResetTicks > 0) {
            comboResetTicks--;
            if (comboResetTicks == 0) {
                comboDamageTotal = 0.0F;
                comboHitCount = 0;
            }
        }

        Iterator<WorldBurst> it = ACTIVE_BURSTS.iterator();
        while (it.hasNext()) {
            WorldBurst b = it.next();
            b.age++;
            if (b.age >= b.maxAge) it.remove();
        }

        Iterator<DamagePopup> pit = DAMAGE_POPUPS.iterator();
        while (pit.hasNext()) {
            DamagePopup p = pit.next();
            p.prevX = p.x;
            p.prevY = p.y;
            p.prevZ = p.z;
            p.x += p.vx;
            p.y += p.vy;
            p.z += p.vz;
            p.vx *= 0.88;
            p.vz *= 0.88;
            p.vy = (p.vy - 0.0055) * 0.92; // Bay vong cung nhe len tren roi cham dan
            p.age++;
            if (p.age >= p.maxAge) pit.remove();
        }
    }
}
