package com.gurafruit.skill;

import com.gurafruit.capability.GuraCapabilityEvents;
import com.gurafruit.capability.GuraDataProvider;
import com.gurafruit.capability.IGuraData;
import com.gurafruit.entity.GuraShockwaveEntity;
import com.gurafruit.entity.GuraVfxEntity;
import com.gurafruit.entity.SpatialFractureEntity;
import com.gurafruit.entity.TectonicSlabEntity;
import com.gurafruit.network.GuraEffectS2C;
import com.gurafruit.network.GuraInputC2S;
import com.gurafruit.registry.GuraItems;
import com.magufruit.config.MaguConfig;
import com.magufruit.entity.MaguFakeDebrisEntity;
import com.magufruit.network.MaguNetwork;
import com.magufruit.skill.MaguSkillManager;
import com.magufruit.skill.VolcanicTerrainDestroyer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * Bo dieu khien trung tam Gura Gura no Mi (v4.1 — Fracture-First Causality & Instant-Leap Sovereign's Leap):
 *  - QUY TAC LOGIC CỐT LÕI: Moi skill lien quan kinh vo deu DAP VAO KHONG GIAN TRUOC -> KINH NUT LAN RONG TU TU ->
 *    DEN LUC VO TUNG MOI BUNG HOAT ANH / SONG / HAKI TIEP THEO!
 *  - [Z] Kaishin : Dam kinh (Xung kich 1) -> Kinh lan rong 1.4s..1.7s -> VO KINH -> Phong Song Hinh Canh Quat!
 *  - [C] Spatial Clamp : 2 tuong cach 5b (Hit 1 + Choang + Nen vao trong) -> 1.0s -> Vut giat cach 3b & To hon (Hit 2) -> 0.5s -> Va cham No & Vo kinh outro!
 *  - [G] Heaven Splitter: Dam kinh truoc (0.9s lan rong + set Haki) -> VO KINH -> Bung chem 180° + Che troi + Haki 2-Pass!
 *  - [V] Twin Tsunamis  : 1.0s ran gong -> Dam 2 ben (0.75s kinh 2 ben lan rong) -> VO KINH -> Song Than tran ra -> Va cham no them 1 phat!
 *  - [F] Sovereign's Leap: Bam 1 LAN la dam chan no + NHAY CAO LIEN -> Roi nhe cong long ngam 30b -> Lao xuyen 3-4 tang kinh vo ngay -> Dap no!
 */
public final class GuraSkillManager {
    public static final int CD_M1 = 14;
    public static final int CD_Z = 110;
    public static final int CD_X = 120;
    public static final int CD_C = 190;
    public static final int CD_G = 240;
    public static final int CD_V = 300;
    public static final int CD_R = 440;
    public static final int CD_F = 220;

    // [Z] Kaishin timings
    public static final int Z_HOLD_THRESHOLD = 9;    // 0.45s
    public static final int Z_MAX_CHARGE = 28;       // 1.40s
    public static final int Z_CRACK_TAP_TICKS = 28;  // 1.40s kinh lan rong roi vo -> song canh quat
    public static final int Z_CRACK_HOLD_TICKS = 34; // 1.70s kinh lan rong roi vo -> dai song canh quat

    // [C] Spatial Clamp 3-stage stepped crush exact timings
    public static final int CLAMP_STAGE2_TICK = 21;  // +1.0s: vut giat tu 5b -> 3b & to hon
    public static final int CLAMP_STAGE3_TICK = 31;  // +0.5s: sap cham nhau 0b -> no lon & vo kinh outro!

    // [G] Heaven Splitter (glass crack first -> shatter -> unleash!)
    public static final int MEIDO_STRIKE_GLASS_TICK = 9;  // 0.45s dam kinh truoc
    public static final int MEIDO_SHATTER_TICK = 27;      // +0.90s kinh lan rong & vo -> bung Haki 180°!

    // [V] Twin Tsunamis (1.0s wind-up -> 0.75s fracture expand & shatter -> waves -> collide!)
    public static final int TSUNAMI_PUNCH_TICK = 20;      // 1.00s ran gong -> dam 2 ben
    public static final int TSUNAMI_RELEASE_TICK = 35;    // +0.75s (15t) kinh lan rong & VO -> 2 song than tran!
    public static final int TSUNAMI_TRAVEL_TICKS = 64;    // 3.20s song lao vao nhau
    public static final int TSUNAMI_COLLIDE_TICK = TSUNAMI_RELEASE_TICK + TSUNAMI_TRAVEL_TICKS; // tick 99 -> va cham no!

    // [R] Shima Yurashi (Slow Heavy Ultimate -> 360° Deep Hemispherical Meteor Crater)
    public static final int SHIMA_CROUCH_TICKS = 8;
    public static final int SHIMA_LEAP_TICKS   = 24;
    public static final int SHIMA_CHARGE_TICKS = 60;
    public static final int SHIMA_SLAM_TICKS   = 74;
    public static final int SHIMA_END_TICKS    = 94;

    // [F] Sovereign's Leap (1-press stomp+leap -> feather hover 30b -> glass-piercing dive!)
    public static final int F_STOMP_TICKS = 9;       // 0.45s ran dam gon, dam xong nhay cao LIEN!
    public static final int F_HOVER_MIN_LAUNCH = 35; // 1.75s moc cho phong som
    public static final int F_HOVER_MAX_TICKS = 56;  // 2.80s tu dong phong
    public static final int F_DIVE_MAX_TICKS = 35;   // 1.75s lao toi da
    public static final double F_AIM_MAX_RANGE = 30.0;

    private GuraSkillManager() {}

    public static void handleInput(ServerPlayer player, int action) {
        if (player.isSpectator() || !player.isAlive()) return;
        player.getCapability(GuraDataProvider.GURA_DATA).ifPresent(data -> {
            if (!data.hasFruit()) return;
            if (data.isInvulnerableSkillState()) return;

            // Trong pha HOVER_AIM cua [F]: chi cho phep bam F hoac M1 (khi >= 1.75s) de phong som!
            if (data.getFState() == IGuraData.F_HOVER_AIM) {
                if ((action == GuraInputC2S.ACTION_F_PRESS || action == GuraInputC2S.ACTION_M1)
                        && data.getFStateTicks() >= F_HOVER_MIN_LAUNCH) {
                    launchSovereignDive(player, data);
                    GuraCapabilityEvents.syncToAll(player);
                }
                return;
            }
            if (data.getFState() == IGuraData.F_STOMP_WINDUP || data.getFState() == IGuraData.F_SLAM_DIVE) {
                return;
            }

            switch (action) {
                case GuraInputC2S.ACTION_M1 -> triggerM1(player, data);
                case GuraInputC2S.ACTION_Z_PRESS -> startChargeZ(player, data);
                case GuraInputC2S.ACTION_Z_RELEASE -> releaseChargeZ(player, data);
                case GuraInputC2S.ACTION_X_PRESS -> triggerResonanceRupture(player, data);
                case GuraInputC2S.ACTION_C_PRESS -> startSpatialClamp(player, data);
                case GuraInputC2S.ACTION_G_PRESS -> startHeavenSplitter(player, data);
                case GuraInputC2S.ACTION_V_PRESS -> startTwinTsunamis(player, data);
                case GuraInputC2S.ACTION_R_PRESS -> startShimaYurashi(player, data);
                case GuraInputC2S.ACTION_F_PRESS -> startSovereignLeap(player, data);
                default -> {}
            }
            GuraCapabilityEvents.syncToAll(player);
        });
    }

    // =========================================================================
    // SHARED HELPERS
    // =========================================================================
    public static boolean isEnemyTarget(ServerPlayer caster, LivingEntity entity) {
        if (!entity.isAlive() || entity.getUUID().equals(caster.getUUID())) return false;
        if (entity instanceof TamableAnimal pet && caster.getUUID().equals(pet.getOwnerUUID())) return false;
        return true;
    }

    public static boolean isHoldingMurakumogiri(ServerPlayer player) {
        return player.getMainHandItem().is(GuraItems.MURAKUMOGIRI.get());
    }

    public static Vec3 computeSovereignAimPoint(Level level, Player player) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle().normalize();
        Vec3 maxEnd = eye.add(look.scale(F_AIM_MAX_RANGE));

        BlockHitResult hit = level.clip(new ClipContext(eye, maxEnd, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        if (hit.getType() != HitResult.Type.MISS) {
            return hit.getLocation();
        }
        Vec3 downEnd = maxEnd.add(0, -45.0, 0);
        BlockHitResult downHit = level.clip(new ClipContext(maxEnd, downEnd, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        if (downHit.getType() != HitResult.Type.MISS) {
            return downHit.getLocation();
        }
        return new Vec3(maxEnd.x, Math.max(level.getMinBuildHeight() + 2, player.getY()), maxEnd.z);
    }

    public static List<SpatialFractureEntity> getActiveAnchors(ServerLevel sl, ServerPlayer owner, double radius) {
        UUID id = owner.getUUID();
        AABB box = owner.getBoundingBox().inflate(radius);
        return sl.getEntitiesOfClass(SpatialFractureEntity.class, box,
                f -> f.isAlive() && f.isAnchor() && id.equals(f.getOwnerUuid()));
    }

    public static void enforceAnchorLimit(ServerLevel sl, ServerPlayer owner) {
        List<SpatialFractureEntity> anchors = getActiveAnchors(sl, owner, 96.0);
        if (anchors.size() > 5) {
            anchors.sort(Comparator.comparingInt(SpatialFractureEntity::getAgeTicks).reversed());
            for (int i = 0; i < anchors.size() - 5; i++) {
                anchors.get(i).shatterPeacefully(sl);
            }
        }
        int finalCount = Math.min(5, getActiveAnchors(sl, owner, 96.0).size());
        owner.getCapability(GuraDataProvider.GURA_DATA).ifPresent(d -> d.setActiveFractureCount(finalCount));
    }

    public static float getDamageMultiplier() {
        return MaguConfig.DAMAGE_MULTIPLIER.get().floatValue();
    }

    private static int scaledCooldown(int baseTicks) {
        return Math.max(2, Math.round(baseTicks * MaguConfig.COOLDOWN_MULTIPLIER.get().floatValue()));
    }

    public static void applyGuraDamage(ServerLevel sl, ServerPlayer caster, LivingEntity target,
                                       float rawDamage, boolean armorPierce) {
        float total = rawDamage * getDamageMultiplier();
        if (armorPierce) {
            float pierce = total * 0.50F;
            float normal = total - pierce;
            target.invulnerableTime = 0;
            target.hurt(sl.damageSources().playerAttack(caster), normal);
            if (target.isAlive() && pierce > 0.1F) {
                target.invulnerableTime = 0;
                target.hurt(sl.damageSources().indirectMagic(caster, caster), pierce);
            }
        } else {
            target.invulnerableTime = 0;
            target.hurt(sl.damageSources().playerAttack(caster), total);
        }
    }

    // =========================================================================
    // 1. [M1] HEAVY QUAKE STRIKES / MURAKUMOGIRI BISENTO ARTS (3 Nhip nang tay)
    // =========================================================================
    private static void triggerM1(ServerPlayer player, IGuraData data) {
        if (data.getCdM1() > 0 || data.isChargingZ() || data.getKaishinTicks() > 0
                || data.getClampPhase() > 0 || data.getMeidoPhase() > 0) return;

        ServerLevel sl = player.serverLevel();
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle().normalize();
        boolean bisento = isHoldingMurakumogiri(player);
        int step = data.getM1Combo();

        if (!bisento) {
            if (step == 0 || step == 1) {
                List<LivingEntity> hitList = hitLine(sl, player, eye, look, 4.7, 2.0, 7.5F, 0.58, 0.24, 10, false);
                Vec3 fxPos = hitList.isEmpty() ? eye.add(look.scale(2.5)) : hitList.get(0).position().add(0, hitList.get(0).getBbHeight() * 0.55, 0);
                SpatialFractureEntity.spawn(sl, player, fxPos, look, 2.8F, 18, false, false);
                MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_CAMERA_SHAKE, fxPos.x, fxPos.y, fxPos.z, 0.45F, 5), sl, fxPos, 32.0);
                data.setM1Combo(step + 1);
                data.setCdM1(CD_M1);
            } else {
                Vec3 crackPos = eye.add(look.scale(2.3));
                SpatialFractureEntity.spawn(sl, player, crackPos, look, 5.5F, 30, false, true);
                GuraShockwaveEntity.launchFan(sl, player, GuraShockwaveEntity.MODE_M1_WAVE, crackPos, look, 1.75, 2.5F, 8.5F, 12.0F, 7);
                MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_CAMERA_SHAKE, crackPos.x, crackPos.y, crackPos.z, 1.0F, 9), sl, crackPos, 48.0);
                data.setM1Combo(0);
                data.setCdM1(CD_M1 + 8);
            }
        } else {
            if (step == 0 || step == 1) {
                Vec3 slashPos = eye.add(look.scale(3.4));
                hitLine(sl, player, eye, look, 6.8, 3.4, 11.5F, 0.85, 0.30, 12, true);
                float rollYaw = player.getYRot() + (step == 0 ? -24.0F : 24.0F);
                MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_BLADE_ARC, slashPos.x, slashPos.y - 0.15, slashPos.z, 5.6F, 11, rollYaw), sl, slashPos, 64.0);
                sl.playSound(null, slashPos.x, slashPos.y, slashPos.z, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.6F, step == 0 ? 0.58F : 0.72F);
                sl.playSound(null, slashPos.x, slashPos.y, slashPos.z, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 1.1F, 0.78F);
                sl.sendParticles(ParticleTypes.END_ROD, slashPos.x, slashPos.y, slashPos.z, 10, 1.4, 0.5, 1.4, 0.08);
                data.setM1Combo(step + 1);
                data.setCdM1(CD_M1 + 2);
            } else {
                Vec3 tipPos = eye.add(look.scale(3.6));
                SpatialFractureEntity.spawn(sl, player, tipPos, look, 6.5F, 34, false, true);
                GuraShockwaveEntity.launchFan(sl, player, GuraShockwaveEntity.MODE_M1_WAVE, tipPos, look, 1.85, 3.0F, 10.5F, 16.5F, 8);
                BlockPos g = MaguSkillManager.findGround(sl, BlockPos.containing(tipPos.x, tipPos.y, tipPos.z));
                TectonicTerrainDestroyer.carveSeismicCrater(sl, new Vec3(tipPos.x, g.getY() + 1.0, tipPos.z), 3.6, 1.3);
                MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_QUAKE_RING, tipPos.x, g.getY() + 1.1, tipPos.z, 6.2F, 14), sl, tipPos, 72.0);
                MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_CAMERA_SHAKE, tipPos.x, tipPos.y, tipPos.z, 1.25F, 10), sl, tipPos, 56.0);
                sl.playSound(null, tipPos.x, tipPos.y, tipPos.z, SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 1.4F, 0.52F);
                data.setM1Combo(0);
                data.setCdM1(CD_M1 + 10);
            }
        }
        data.setM1AnimTicks(10);
        data.setM1ResetTicks(56);
    }

    // =========================================================================
    // 2. [Z] KAISHIN — DAP KINH (XUNG KICH 1) -> LAN RONG 1.4-1.7s -> VO KINH -> SONG CANH QUAT!
    // =========================================================================
    private static void startChargeZ(ServerPlayer player, IGuraData data) {
        if (data.getCdZ() > 0 || data.isChargingZ() || data.getKaishinTicks() > 0
                || data.getClampPhase() > 0 || data.getMeidoPhase() > 0) return;
        data.setChargingZ(true);
        data.setZChargeTicks(1);
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 12, 2, false, false));
        ServerLevel sl = player.serverLevel();
        sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.2F, 0.52F);
    }

    private static void releaseChargeZ(ServerPlayer player, IGuraData data) {
        if (!data.isChargingZ()) return;
        int held = data.getZChargeTicks();
        data.setChargingZ(false);
        data.setZChargeTicks(0);
        data.setCdZ(scaledCooldown(CD_Z));
        data.setKaishinTicks(held >= Z_HOLD_THRESHOLD ? 100 + Math.min(28, held) : 1);
    }

    private static void tickKaishin(ServerPlayer player, IGuraData data) {
        ServerLevel sl = player.serverLevel();

        // 1) Giai doan tu luc [Z] (khong co vong trang xoay; chi hat khi hut nhe quanh tay phai!)
        if (data.isChargingZ()) {
            int ct = data.getZChargeTicks() + 1;
            data.setZChargeTicks(ct);
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 4, 2, false, false));
            Vec3 look = player.getLookAngle();
            Vec3 rawR = look.cross(new Vec3(0, 1, 0));
            Vec3 right = rawR.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : rawR.normalize();
            Vec3 hand = player.getEyePosition().add(right.scale(0.45)).add(0, -0.25, 0);
            sl.sendParticles(ParticleTypes.CLOUD, hand.x, hand.y, hand.z, 2, 0.25, 0.25, 0.25, 0.01);
            sl.sendParticles(ParticleTypes.END_ROD, hand.x, hand.y, hand.z, 1, 0.20, 0.20, 0.20, 0.01);
            if (ct == Z_HOLD_THRESHOLD) {
                sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_CLUSTER_HIT, SoundSource.PLAYERS, 1.2F, 1.15F);
            }
            if (ct >= Z_MAX_CHARGE + 4) {
                releaseChargeZ(player, data);
            }
            return;
        }

        // 2) Cu dam vao khong gian -> Xung kich 1 + Xuat hien Kinh Nut (lan rong 1.4s..1.7s)
        int kt = data.getKaishinTicks();
        if (kt > 0) {
            boolean over = kt >= 100;
            int rawHeld = over ? (kt - 100) : 0;
            int step = over ? 4 : kt;

            if (step == 4) {
                Vec3 look = player.getLookAngle().normalize();
                Vec3 punchPos = player.getEyePosition().add(look.scale(2.5));
                float ratio = over ? Math.min(1.0F, (rawHeld - Z_HOLD_THRESHOLD) / (float) (Z_MAX_CHARGE - Z_HOLD_THRESHOLD)) : 0.0F;
                int crackDuration = over ? Z_CRACK_HOLD_TICKS : Z_CRACK_TAP_TICKS;
                float startSz = over ? (8.5F + ratio * 1.5F) : 7.0F;
                float endSz = startSz * 1.48F;

                // XUNG KICH LAN 1 NGAY KHI DAM VAO KHONG GIAN!
                hitLine(sl, player, player.getEyePosition(), look, 6.2, 2.8, over ? 9.5F : 7.0F, 0.75, 0.30, 18, false);
                MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_QUAKE_RING, punchPos.x, punchPos.y - 0.3, punchPos.z, 4.5F, 12), sl, punchPos, 72.0);
                MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_CAMERA_SHAKE, punchPos.x, punchPos.y, punchPos.z, 1.45F, 10), sl, punchPos, 72.0);

                // Tam kinh nut xuat hien ngay lap tuc (size startSz -> lan rong ra endSz trong 1.4s..1.7s -> VO!)
                SpatialFractureEntity crack = SpatialFractureEntity.spawn(sl, player, punchPos, look, startSz, crackDuration, true, false);
                crack.setEndSize(endSz);

                // Hen gio dung luc kinh vo (crackDuration ticks) moi phong Song Hinh Canh Quat!
                data.setZCrackOrigin(punchPos.x, punchPos.y, punchPos.z, look.x, look.y, look.z);
                data.setZCrackOvercharged(over);
                data.setZCrackRatio(ratio);
                data.setZCrackMaxTicks(crackDuration);
                data.setZCrackTicks(1);

                data.setKaishinTicks(5);
                GuraCapabilityEvents.syncToAll(player);
            } else {
                int next = step + 1;
                data.setKaishinTicks(next >= 12 ? 0 : next);
            }
        }

        // 3) Dem thoi gian kinh lan rong -> DUNG LUC KINH VO TUNG -> PHONG SONG HINH CANH QUAT!
        int zct = data.getZCrackTicks();
        if (zct > 0) {
            zct++;
            if (zct >= data.getZCrackMaxTicks()) {
                Vec3 pos = new Vec3(data.getZCrackX(), data.getZCrackY(), data.getZCrackZ());
                Vec3 dir = new Vec3(data.getZCrackDirX(), data.getZCrackDirY(), data.getZCrackDirZ()).normalize();
                boolean over = data.isZCrackOvercharged();
                float ratio = data.getZCrackRatio();

                float startW = over ? 3.2F : 2.6F;
                float endW = over ? (20.0F + ratio * 5.0F) : 18.5F;
                float dmg = over ? (21.0F + ratio * 9.0F) : 17.0F;
                int life = over ? 15 : 12;

                GuraShockwaveEntity.launchFan(sl, player, GuraShockwaveEntity.MODE_KAISHIN_FAN,
                        pos, dir, over ? 1.95 : 1.85, startW, endW, dmg, life);
                MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_CAMERA_SHAKE, pos.x, pos.y, pos.z, over ? 2.2F : 1.7F, 14), sl, pos, 88.0);
                sl.playSound(null, pos.x, pos.y, pos.z, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 1.8F, 0.52F);
                sl.playSound(null, pos.x, pos.y, pos.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 2.0F, 0.48F);

                data.setZCrackTicks(0);
                GuraCapabilityEvents.syncToAll(player);
            } else {
                data.setZCrackTicks(zct);
            }
        }
    }

    // =========================================================================
    // 3. [X] RESONANCE RUPTURE — Chain Detonate Anchors OR 5 Tectonic Stone Slabs
    // =========================================================================
    private static void triggerResonanceRupture(ServerPlayer player, IGuraData data) {
        if (data.getCdX() > 0 || data.getClampPhase() > 0 || data.getMeidoPhase() > 0) return;

        ServerLevel sl = player.serverLevel();
        List<SpatialFractureEntity> anchors = getActiveAnchors(sl, player, 40.0);
        data.setCdX(scaledCooldown(CD_X));

        if (!anchors.isEmpty()) {
            data.setRuptureAnimMode(1);
            data.setRuptureAnimTicks(14);
            sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 1.35F, 0.62F);

            Vec3 prevNode = player.getEyePosition().add(0, -0.1, 0);
            for (SpatialFractureEntity f : anchors) {
                Vec3 fPos = f.position();
                MaguNetwork.sendNear(
                        new GuraEffectS2C(GuraEffectS2C.FX_RESONANCE_LINK, prevNode.x, prevNode.y, prevNode.z,
                                fPos.x, fPos.y, fPos.z, 1.0F, 14, 0.0F),
                        sl, fPos, 96.0
                );
                prevNode = fPos;
                f.detonateResonance(sl, player);
            }
            data.setActiveFractureCount(0);
        } else {
            data.setRuptureAnimMode(2);
            data.setRuptureAnimTicks(15);
            Vec3 aim = MaguSkillManager.raycastPoint(sl, player, 20.0);
            BlockPos g = MaguSkillManager.findGround(sl, BlockPos.containing(aim.x, aim.y + 2.0, aim.z));
            Vec3 center = new Vec3(aim.x, g.getY() + 1.0, aim.z);
            BlockState groundSt = sl.getBlockState(g);
            if (!groundSt.blocksMotion()) groundSt = Blocks.COBBLED_DEEPSLATE.defaultBlockState();

            TectonicTerrainDestroyer.carveSeismicCrater(sl, center, 5.5, 1.6);
            MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_QUAKE_RING, center.x, center.y + 0.12, center.z, 7.0F, 16), sl, center, 80.0);
            MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_CAMERA_SHAKE, center.x, center.y, center.z, 1.4F, 12), sl, center, 64.0);
            sl.playSound(null, center.x, center.y, center.z, SoundEvents.DEEPSLATE_BREAK, SoundSource.PLAYERS, 2.2F, 0.48F);
            sl.playSound(null, center.x, center.y, center.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 1.6F, 0.60F);

            for (int i = 0; i < 5; i++) {
                double a = (Math.PI * 2.0 * i) / 5.0 + sl.random.nextDouble() * 0.25;
                double rad = 2.6 + sl.random.nextDouble() * 1.1;
                Vec3 sPos = center.add(Math.cos(a) * rad, -0.4, Math.sin(a) * rad);
                float yaw = (float) Math.toDegrees(Math.atan2(-Math.cos(a), -Math.sin(a)));
                float h = 4.2F + (i % 2) * 0.9F;
                TectonicSlabEntity.spawn(sl, sPos, groundSt, h, yaw, 24.0F + (i % 3) * 4.0F, 48);
            }

            AABB aoe = new AABB(center, center).inflate(5.8, 5.0, 5.8);
            for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, aoe, en -> isEnemyTarget(player, en))) {
                applyGuraDamage(sl, player, e, 16.5F, true);
                e.setDeltaMovement(e.getDeltaMovement().x * 0.2, 1.38, e.getDeltaMovement().z * 0.2);
                e.hurtMarked = true;
            }
        }
    }

    // =========================================================================
    // 4. [C] SPATIAL CLAMP — 3-STAGE STEPPED CRUSH (5b -> +1.0s Jolt 3b Bigger -> +0.5s Final Slam & Shatter Outro!)
    // =========================================================================
    private static void startSpatialClamp(ServerPlayer player, IGuraData data) {
        if (data.getCdC() > 0 || data.getClampPhase() > 0 || data.getMeidoPhase() > 0) return;

        ServerLevel sl = player.serverLevel();
        Vec3 aim = MaguSkillManager.raycastPoint(sl, player, 20.0);
        Vec3 look = player.getLookAngle().normalize();
        List<LivingEntity> aimed = hitLineFindOnly(sl, player, player.getEyePosition(), look, 20.0, 2.8);
        Vec3 center = aimed.isEmpty() ? aim : aimed.get(0).position().add(0, 1.4, 0);
        BlockPos g = MaguSkillManager.findGround(sl, BlockPos.containing(center.x, center.y + 1.0, center.z));
        Vec3 clampPos = new Vec3(center.x, Math.max(g.getY() + 3.4, center.y), center.z);

        Vec3 horiz = new Vec3(look.x, 0, look.z);
        if (horiz.lengthSqr() < 1e-4) horiz = new Vec3(0, 0, 1);
        Vec3 right = horiz.normalize().cross(new Vec3(0, 1, 0)).normalize();

        data.setCdC(scaledCooldown(CD_C));
        data.setClampPhase(1);
        data.setClampTicks(0);
        data.setClampCenter(clampPos.x, clampPos.y, clampPos.z, right.x, right.z);

        // --- NAC 1 (Tick 0): 2 tuong kinh 7x7 ep gan nhau cach 5 BLOCK (+-2.5b)! ---
        SpatialFractureEntity leftW = SpatialFractureEntity.spawn(sl, player, clampPos.add(right.scale(-2.5)), right, 7.0F, CLAMP_STAGE3_TICK + 6, false, false);
        SpatialFractureEntity rightW = SpatialFractureEntity.spawn(sl, player, clampPos.add(right.scale(2.5)), right.scale(-1), 7.0F, CLAMP_STAGE3_TICK + 6, false, false);
        leftW.setEndSize(7.6F);
        rightW.setEndSize(7.6F);
        data.setClampLeftId(leftW.getId());
        data.setClampRightId(rightW.getId());

        // Hit 1 + Choang + VFX rung & no nhe nhu bi nen ep vao trong!
        MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_QUAKE_RING, clampPos.x, g.getY() + 1.1, clampPos.z, 5.2F, 12), sl, clampPos, 80.0);
        MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_CAMERA_SHAKE, clampPos.x, clampPos.y, clampPos.z, 1.25F, 12), sl, clampPos, 72.0);
        sl.playSound(null, clampPos.x, clampPos.y, clampPos.z, SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 1.5F, 0.72F);
        sl.playSound(null, clampPos.x, clampPos.y, clampPos.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 1.1F, 0.85F);
        sl.sendParticles(ParticleTypes.CLOUD, clampPos.x, clampPos.y, clampPos.z, 18, 2.2, 1.5, 2.2, 0.05);

        AABB box1 = new AABB(clampPos, clampPos).inflate(4.5, 4.5, 4.5);
        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, box1, en -> isEnemyTarget(player, en))) {
            applyGuraDamage(sl, player, e, 8.0F, false);
            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 34, 6, false, false));
            e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 34, 1, false, false));
            Vec3 pull = clampPos.subtract(e.position()).scale(0.45);
            e.setDeltaMovement(pull.x, 0.08, pull.z);
            e.hurtMarked = true;
        }
    }

    private static void tickSpatialClamp(ServerPlayer player, IGuraData data) {
        int phase = data.getClampPhase();
        if (phase <= 0) return;

        ServerLevel sl = player.serverLevel();
        int t = data.getClampTicks() + 1;
        data.setClampTicks(t);

        Vec3 center = new Vec3(data.getClampX(), data.getClampY(), data.getClampZ());
        Vec3 right = new Vec3(data.getClampRightX(), 0, data.getClampRightZ()).normalize();

        // Giu nen ke dich ben trong khoang giua 2 tuong
        double curHalf = (phase == 1) ? 3.2 : 2.2;
        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(curHalf, 4.5, curHalf),
                en -> isEnemyTarget(player, en))) {
            Vec3 pull = center.subtract(e.position()).scale(0.28);
            e.setDeltaMovement(pull.x, Math.min(0.05, e.getDeltaMovement().y), pull.z);
            e.hurtMarked = true;
        }

        // --- NAC 2 (+1.0s / tick 21): VUT GIAT CAI DUNG sat lai cach 3 BLOCK (+-1.5b) & VET NUT BU RA TO HON (9.8b)! ---
        if (phase == 1 && t >= CLAMP_STAGE2_TICK) {
            data.setClampPhase(2);
            Entity lEnt = sl.getEntity(data.getClampLeftId());
            Entity rEnt = sl.getEntity(data.getClampRightId());
            if (lEnt instanceof SpatialFractureEntity lw && lw.isAlive()) {
                Vec3 lp = center.add(right.scale(-1.5));
                lw.setPos(lp.x, lp.y, lp.z);
                lw.setSize(9.8F);
                lw.setEndSize(11.0F);
            }
            if (rEnt instanceof SpatialFractureEntity rw && rw.isAlive()) {
                Vec3 rp = center.add(right.scale(1.5));
                rw.setPos(rp.x, rp.y, rp.z);
                rw.setSize(9.8F);
                rw.setEndSize(11.0F);
            }

            // Hit 2 + tieng giat manh + no nen tang 2!
            BlockPos g = MaguSkillManager.findGround(sl, BlockPos.containing(center.x, center.y + 1.0, center.z));
            MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_QUAKE_RING, center.x, g.getY() + 1.15, center.z, 6.8F, 12), sl, center, 96.0);
            MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_CAMERA_SHAKE, center.x, center.y, center.z, 1.75F, 12), sl, center, 80.0);
            sl.playSound(null, center.x, center.y, center.z, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 2.2F, 0.58F);
            sl.playSound(null, center.x, center.y, center.z, SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 1.9F, 0.52F);
            sl.playSound(null, center.x, center.y, center.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 1.6F, 0.65F);
            sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, center.x, center.y, center.z, 1, 0.6, 0.6, 0.6, 0.0);

            for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(4.5, 4.5, 4.5),
                    en -> isEnemyTarget(player, en))) {
                applyGuraDamage(sl, player, e, 10.5F, true);
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20, 8, false, false));
            }
            GuraCapabilityEvents.syncToAll(player);
            return;
        }

        // --- NAC 3 (+0.5s / tick 31): SAP DUNG NHAU -> NO LON & VO NAT KINH BAN RA OUTRO! ---
        if (phase == 2 && t >= CLAMP_STAGE3_TICK) {
            Entity lEnt = sl.getEntity(data.getClampLeftId());
            Entity rEnt = sl.getEntity(data.getClampRightId());
            if (lEnt != null) lEnt.discard();
            if (rEnt != null) rEnt.discard();

            BlockPos g = MaguSkillManager.findGround(sl, BlockPos.containing(center.x, center.y + 1.0, center.z));
            Vec3 groundCenter = new Vec3(center.x, g.getY() + 1.0, center.z);

            TectonicTerrainDestroyer.carveSeismicCrater(sl, groundCenter, 7.8, 2.7);
            GuraVfxEntity.spawn(sl, player, GuraVfxEntity.TYPE_QUAKE_PILLAR, groundCenter, new Vec3(0, 1, 0), 5.5F, 20.0F, 28);
            // OUTRO VO NAT KINH BAN RA KHAP NOI!
            MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_VORONOI_SHATTER, center.x, center.y, center.z, 14.5F, 34), sl, center, 144.0);
            MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_QUAKE_RING, groundCenter.x, groundCenter.y + 0.14, groundCenter.z, 12.0F, 22), sl, groundCenter, 128.0);
            MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_CAMERA_SHAKE, center.x, center.y, center.z, 2.5F, 20), sl, center, 112.0);

            sl.playSound(null, center.x, center.y, center.z, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 2.8F, 0.44F);
            sl.playSound(null, center.x, center.y, center.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 2.8F, 0.42F);
            sl.playSound(null, center.x, center.y, center.z, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 2.2F, 0.48F);
            sl.playSound(null, center.x, center.y, center.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 2.6F, 0.45F);
            sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, center.x, center.y, center.z, 3, 1.5, 1.0, 1.5, 0.0);

            for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(7.8, 6.5, 7.8),
                    en -> isEnemyTarget(player, en))) {
                applyGuraDamage(sl, player, e, 19.0F, true);
                GuraCombatEvents.markFractureTarget(sl, e);
                Vec3 out = e.position().subtract(center);
                if (out.lengthSqr() < 0.05) out = new Vec3(0.4, 0, 0.4);
                e.setDeltaMovement(out.normalize().scale(1.65).add(0, 1.65, 0));
                e.hurtMarked = true;
            }

            // De lai 1 Sieu Neo 11x11 (5s) sau vu no outro de co the ket hop [X]!
            SpatialFractureEntity.spawn(sl, player, center, right, 11.0F, 100, true, false);

            data.setClampPhase(0);
            data.setClampTicks(0);
            data.setClampLeftId(-1);
            data.setClampRightId(-1);
            GuraCapabilityEvents.syncToAll(player);
        }
    }

    // =========================================================================
    // 5. [G] HEAVEN SPLITTER — DAM KINH TRUOC -> LAN RONG 0.9s -> VO KINH -> BUNG HAKI 180° + CHE TROI!
    // =========================================================================
    private static void startHeavenSplitter(ServerPlayer player, IGuraData data) {
        if (data.getCdG() > 0 || data.getMeidoPhase() > 0 || data.getClampPhase() > 0) return;

        ServerLevel sl = player.serverLevel();
        Vec3 look = player.getLookAngle();
        Vec3 horiz = new Vec3(look.x, 0, look.z);
        if (horiz.lengthSqr() < 1e-4) horiz = new Vec3(0, 0, 1);
        horiz = horiz.normalize();

        data.setCdG(scaledCooldown(CD_G));
        data.setMeidoPhase(1);
        data.setMeidoTicks(0);
        data.setMeidoOrigin(player.getX(), player.getY(), player.getZ(), horiz.x, horiz.z);
        if (data.getTsunamiTicks() > 0) {
            data.setTsunamiHakiEmpowered(true);
        }

        sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 2.2F, 0.52F);
    }

    private static void tickHeavenSplitter(ServerPlayer player, IGuraData data) {
        int phase = data.getMeidoPhase();
        if (phase <= 0) return;

        ServerLevel sl = player.serverLevel();
        int t = data.getMeidoTicks() + 1;
        data.setMeidoTicks(t);
        Vec3 horiz = new Vec3(data.getMeidoDirX(), 0, data.getMeidoDirZ()).normalize();

        // Pha 1 (0..9t / 0.45s): Vung cao Murakumogiri -> Tick 9: DAM VO KINH KHONG GIAN TRUOC!
        if (phase == 1) {
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 4, 4, false, false));
            if (t >= MEIDO_STRIKE_GLASS_TICK) {
                data.setMeidoPhase(2);
                Vec3 crackPos = player.getEyePosition().add(horiz.scale(3.4));
                data.setMeidoOrigin(crackPos.x, crackPos.y, crackPos.z, horiz.x, horiz.z);

                // Tam kinh nut 8.5 -> 13.0 lan rong trong dung 18 ticks (0.9s) roi VO!
                SpatialFractureEntity crack = SpatialFractureEntity.spawn(sl, player, crackPos, horiz, 8.5F, MEIDO_SHATTER_TICK - MEIDO_STRIKE_GLASS_TICK, false, false);
                crack.setEndSize(13.0F);

                // Hit 1 lam khung ke dich truoc mat
                hitLine(sl, player, player.getEyePosition(), horiz, 7.0, 3.0, 7.0F, 0.4, 0.15, 20, false);
                MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_CAMERA_SHAKE, crackPos.x, crackPos.y, crackPos.z, 1.2F, 10), sl, crackPos, 64.0);
                GuraCapabilityEvents.syncToAll(player);
            }
            return;
        }

        // Pha 2 (9..27t / 0.90s): Kinh nut lan rong + set Haki lach tach -> Tick 27: KINH VO -> BUNG CHIEU HAKI 180°!
        if (phase == 2 && t >= MEIDO_SHATTER_TICK) {
            Vec3 crackOrigin = new Vec3(data.getMeidoX(), data.getMeidoY(), data.getMeidoZ());
            Vec3 right = horiz.cross(new Vec3(0, 1, 0)).normalize();
            Vec3 impact = crackOrigin.add(horiz.scale(4.5));
            BlockPos g = MaguSkillManager.findGround(sl, BlockPos.containing(impact.x, impact.y + 3.0, impact.z));
            Vec3 center = new Vec3(impact.x, g.getY() + 1.0, impact.z);

            // Che doi may troi + 3 ranh dut gay + Haki Ba Vuong 2-Pass!
            GuraVfxEntity.spawn(sl, player, GuraVfxEntity.TYPE_SKY_SLASH,
                    player.position().add(horiz.scale(14.0)).add(0, 28.0, 0), horiz, 44.0F, 3.8F, 54);
            for (int k = -1; k <= 1; k++) {
                Vec3 arcDir = horiz.add(right.scale(k * 0.65)).normalize();
                TectonicTerrainDestroyer.carveSeismicTrench(sl, player.position().add(arcDir.scale(2.0)), arcDir, 15.0, 2.4, 2.0);
            }

            VolcanicTerrainDestroyer.clearFoliageInRadius(sl, center, 18.0);
            TectonicTerrainDestroyer.carveSeismicCrater(sl, center, 8.2, 2.6);
            MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_CONQUEROR_HAKI, center.x, center.y + 1.2, center.z, 18.5F, 34), sl, center, 150.0);

            sl.playSound(null, center.x, center.y, center.z, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 2.4F, 0.42F);
            sl.playSound(null, center.x, center.y, center.z, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 2.8F, 0.46F);
            sl.playSound(null, center.x, center.y, center.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 2.5F, 0.55F);
            sl.playSound(null, center.x, center.y, center.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 2.4F, 0.46F);

            AABB aoe = new AABB(player.position(), player.position()).inflate(18.5, 10.0, 18.5);
            for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, aoe, en -> isEnemyTarget(player, en))) {
                Vec3 toE = e.position().subtract(player.position());
                double dist = toE.length();
                if (dist > 18.5) continue;

                boolean inFrontArc = dist < 4.5 || new Vec3(toE.x, 0, toE.z).normalize().dot(horiz) >= -0.05;
                if (inFrontArc) {
                    applyGuraDamage(sl, player, e, 26.5F, true);
                    Vec3 out = toE.lengthSqr() < 0.05 ? horiz : toE.normalize();
                    e.setDeltaMovement(out.scale(2.15).add(0, 0.95, 0));
                    e.hurtMarked = true;
                }
                if (e.isAlive() && e.getHealth() <= 25.0F && !(e instanceof ServerPlayer)) {
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 10, false, false));
                    e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60, 10, false, false));
                    e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60, 0, false, false));
                    sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, e.getX(), e.getY() + e.getBbHeight() + 0.35, e.getZ(), 10, 0.3, 0.2, 0.3, 0.05);
                }
            }

            data.setMeidoPhase(0);
            data.setMeidoTicks(0);
            GuraCapabilityEvents.syncToAll(player);
        }
    }

    // =========================================================================
    // 6. [V] TWIN ABYSSAL TSUNAMIS:
    //    1.0s Gong -> Dam 2 ben -> 0.75s Kinh 2 ben lan rong & VO DUNG -> SONG THAN TRAN -> VA CHAM NO!
    // =========================================================================
    private static void startTwinTsunamis(ServerPlayer player, IGuraData data) {
        if (data.getCdV() > 0 || data.getTsunamiTicks() > 0 || data.getClampPhase() > 0) return;

        ServerLevel sl = player.serverLevel();
        Vec3 look = player.getLookAngle();
        Vec3 horiz = new Vec3(look.x, 0, look.z);
        if (horiz.lengthSqr() < 1e-4) horiz = new Vec3(0, 0, 1);
        horiz = horiz.normalize();
        Vec3 right = horiz.cross(new Vec3(0, 1, 0)).normalize();

        Vec3 targetAhead = player.position().add(horiz.scale(10.0));
        BlockPos g = MaguSkillManager.findGround(sl, BlockPos.containing(targetAhead.x, targetAhead.y + 4.0, targetAhead.z));

        data.setCdV(scaledCooldown(CD_V));
        data.setTsunamiTicks(1);
        data.setTsunamiOrigin(targetAhead.x, g.getY() + 1.0, targetAhead.z, right.x, right.z);

        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 24, 4, false, false));
        sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 2.0F, 0.56F);
    }

    private static void tickTwinTsunamis(ServerPlayer player, IGuraData data) {
        int t = data.getTsunamiTicks();
        if (t <= 0) return;
        ServerLevel sl = player.serverLevel();
        t++;
        data.setTsunamiTicks(t);

        Vec3 center = new Vec3(data.getTsunamiX(), data.getTsunamiY(), data.getTsunamiZ());
        Vec3 right = new Vec3(data.getTsunamiRightX(), 0, data.getTsunamiRightZ()).normalize();

        // Tick 20 (1.0s): Dam bung 2 ben -> 2 Tam Kinh 9.0 -> 14.0 lan rong trong dung 0.75s (15 ticks)!
        if (t == TSUNAMI_PUNCH_TICK) {
            Vec3 leftWall = player.getEyePosition().add(right.scale(-4.2));
            Vec3 rightWall = player.getEyePosition().add(right.scale(4.2));
            SpatialFractureEntity lf = SpatialFractureEntity.spawn(sl, player, leftWall, right.scale(-1), 9.0F, TSUNAMI_RELEASE_TICK - TSUNAMI_PUNCH_TICK, false, false);
            SpatialFractureEntity rf = SpatialFractureEntity.spawn(sl, player, rightWall, right, 9.0F, TSUNAMI_RELEASE_TICK - TSUNAMI_PUNCH_TICK, false, false);
            lf.setEndSize(14.0F);
            rf.setEndSize(14.0F);
            MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_CAMERA_SHAKE, player.getX(), player.getY(), player.getZ(), 1.6F, 14), sl, player.position(), 96.0);
        } else if (t == TSUNAMI_RELEASE_TICK) {
            // Tick 35 (1.75s): 2 Tam kinh VO TUNG CAI DUNG -> LUC NAY SONG THAN MOI TRAN RA!
            Vec3 leftPos = center.add(right.scale(-20.0));
            Vec3 rightPos = center.add(right.scale(20.0));
            BlockPos lg = MaguSkillManager.findGround(sl, BlockPos.containing(leftPos.x, leftPos.y + 6.0, leftPos.z));
            BlockPos rg = MaguSkillManager.findGround(sl, BlockPos.containing(rightPos.x, rightPos.y + 6.0, rightPos.z));

            double speed = 20.0 / TSUNAMI_TRAVEL_TICKS;
            GuraVfxEntity.spawnTsunamiWave(sl, player, new Vec3(leftPos.x, lg.getY() + 1.0, leftPos.z), right, 20.0F, 14.5F, TSUNAMI_TRAVEL_TICKS, speed);
            GuraVfxEntity.spawnTsunamiWave(sl, player, new Vec3(rightPos.x, rg.getY() + 1.0, rightPos.z), right.scale(-1), 20.0F, 14.5F, TSUNAMI_TRAVEL_TICKS, speed);

            MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_CAMERA_SHAKE, center.x, center.y, center.z, 2.0F, 16), sl, center, 112.0);
            sl.playSound(null, center.x, center.y + 5.0, center.z, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 2.2F, 0.50F);
            sl.playSound(null, center.x, center.y + 5.0, center.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 2.4F, 0.48F);
            sl.playSound(null, center.x, center.y + 5.0, center.z, SoundEvents.GENERIC_SPLASH, SoundSource.PLAYERS, 3.0F, 0.44F);
        } else if (t == TSUNAMI_COLLIDE_TICK) {
            // Tick 99 (4.95s): 2 CON SONG THAN VA CHAM NHAU -> PHAT NO THEM 1 CAI CUC LON!
            BlockPos cg = MaguSkillManager.findGround(sl, BlockPos.containing(center.x, center.y + 5.0, center.z));
            Vec3 exactCenter = new Vec3(center.x, cg.getY() + 1.0, center.z);

            boolean hakiStorm = data.isTsunamiHakiEmpowered();
            data.setTsunamiHakiEmpowered(false);
            if (hakiStorm) {
                MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_CONQUEROR_HAKI, exactCenter.x, exactCenter.y + 3.0, exactCenter.z, 20.0F, 34), sl, exactCenter, 160.0);
                sl.playSound(null, exactCenter.x, exactCenter.y + 5.0, exactCenter.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 2.8F, 0.55F);
            }

            MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_WATER_COLLISION, exactCenter.x, exactCenter.y, exactCenter.z, 14.0F, 30), sl, exactCenter, 160.0);
            MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_QUAKE_RING, exactCenter.x, exactCenter.y + 0.2, exactCenter.z, 17.0F, 24), sl, exactCenter, 144.0);
            MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_CAMERA_SHAKE, exactCenter.x, exactCenter.y, exactCenter.z, 2.6F, 22), sl, exactCenter, 128.0);
            GuraVfxEntity.spawn(sl, player, GuraVfxEntity.TYPE_QUAKE_PILLAR, exactCenter, new Vec3(0, 1, 0), 7.0F, 22.0F, 28);

            sl.playSound(null, exactCenter.x, exactCenter.y + 5.0, exactCenter.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 3.2F, 0.44F);
            sl.playSound(null, exactCenter.x, exactCenter.y + 5.0, exactCenter.z, SoundEvents.GENERIC_SPLASH, SoundSource.PLAYERS, 3.2F, 0.40F);
            sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, exactCenter.x, exactCenter.y + 3.0, exactCenter.z, 4, 3.0, 2.0, 3.0, 0.0);
            sl.sendParticles(ParticleTypes.SPLASH, exactCenter.x, exactCenter.y + 6.0, exactCenter.z, 160, 6.0, 7.0, 6.0, 0.48);
            sl.sendParticles(ParticleTypes.CLOUD, exactCenter.x, exactCenter.y + 7.0, exactCenter.z, 100, 6.0, 5.5, 6.0, 0.20);

            TectonicTerrainDestroyer.carveSeismicCrater(sl, exactCenter, hakiStorm ? 11.5 : 9.0, hakiStorm ? 3.2 : 2.4);
            AABB aoe = new AABB(exactCenter, exactCenter).inflate(hakiStorm ? 17.5 : 14.5, 15.0, hakiStorm ? 17.5 : 14.5);
            for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, aoe, en -> isEnemyTarget(player, en))) {
                applyGuraDamage(sl, player, e, hakiStorm ? 32.0F : 25.0F, true);
                Vec3 out = e.position().subtract(exactCenter);
                if (out.lengthSqr() < 0.05) out = new Vec3(0.4, 0, 0.4);
                e.setDeltaMovement(out.normalize().scale(hakiStorm ? 2.1 : 1.6).add(0, 1.65, 0));
                e.hurtMarked = true;
            }
            data.setTsunamiTicks(0);
            GuraCapabilityEvents.syncToAll(player);
        }
    }

    // =========================================================================
    // 7. [R] SHIMA YURASHI — SLOW HEAVY ULTIMATE -> 360° DEEP METEOR CRATER (R=22, D=13)
    // =========================================================================
    private static void startShimaYurashi(ServerPlayer player, IGuraData data) {
        if (data.getCdR() > 0 || data.getShimaPhase() > 0) return;

        ServerLevel sl = player.serverLevel();
        BlockPos g = MaguSkillManager.findGround(sl, player.blockPosition());
        Vec3 center = new Vec3(player.getX(), g.getY() + 1.0, player.getZ());
        Vec3 look = player.getLookAngle();
        Vec3 horiz = new Vec3(look.x, 0, look.z);
        if (horiz.lengthSqr() < 1e-4) horiz = new Vec3(0, 0, 1);
        horiz = horiz.normalize();

        data.setCdR(scaledCooldown(CD_R));
        data.setShimaPhase(1);
        data.setShimaTicks(0);
        data.setFallImmuneTicks(260);
        data.setShimaOrigin(center.x, center.y, center.z, horiz.x, horiz.z);

        if (player.getAbilities().flying) {
            player.getAbilities().flying = false;
            player.onUpdateAbilities();
        }
        sl.playSound(null, center.x, center.y, center.z, SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 2.6F, 0.45F);
        MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_CAMERA_SHAKE, center.x, center.y, center.z, 1.0F, 12), sl, center, 80.0);
    }

    private static void tickShimaYurashi(ServerPlayer player, IGuraData data) {
        int phase = data.getShimaPhase();
        if (phase <= 0) return;

        ServerLevel sl = player.serverLevel();
        int t = data.getShimaTicks() + 1;
        data.setShimaTicks(t);

        Vec3 center = new Vec3(data.getShimaX(), data.getShimaY(), data.getShimaZ());
        double apexY = center.y + 18.0;
        player.fallDistance = 0;
        data.setFallImmuneTicks(180);

        if (phase == 1) {
            if (t <= SHIMA_CROUCH_TICKS) {
                player.setDeltaMovement(Vec3.ZERO);
                player.teleportTo(center.x, center.y, center.z);
                if (t == SHIMA_CROUCH_TICKS) {
                    player.setOnGround(false);
                    MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_QUAKE_RING, center.x, center.y + 0.12, center.z, 8.5F, 16), sl, center, 112.0);
                    sl.playSound(null, center.x, center.y, center.z, SoundEvents.TRIDENT_RIPTIDE_3, SoundSource.PLAYERS, 2.2F, 0.50F);
                    sl.playSound(null, center.x, center.y, center.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 2.0F, 0.48F);
                }
                return;
            }
            double p = Math.min(1.0, (t - SHIMA_CROUCH_TICKS) / (double) (SHIMA_LEAP_TICKS - SHIMA_CROUCH_TICKS));
            double easeOut = 1.0 - (1.0 - p) * (1.0 - p);
            double curY = center.y + easeOut * 18.0;
            player.setNoGravity(true);
            player.setDeltaMovement(Vec3.ZERO);
            player.teleportTo(center.x, curY, center.z);

            if (t % 4 == 0) {
                MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_QUAKE_RING, center.x, curY - 0.3, center.z, 3.4F + (float) p * 3.8F, 10), sl, center, 112.0);
                sl.sendParticles(ParticleTypes.CLOUD, center.x, curY - 0.5, center.z, 12, 0.8, 0.3, 0.8, 0.08);
            }

            if (t >= SHIMA_LEAP_TICKS) {
                data.setShimaPhase(2);
                MaguNetwork.sendNear(
                        new GuraEffectS2C(GuraEffectS2C.FX_SKY_VORONOI_WEB, center.x, apexY + 10.0, center.z, 38.0F, (SHIMA_SLAM_TICKS - SHIMA_LEAP_TICKS) + 6, player.getYRot()),
                        sl, center, 192.0
                );
                MaguNetwork.sendNear(
                        new GuraEffectS2C(GuraEffectS2C.FX_METEOR_TARGET, center.x, center.y + 0.12, center.z, 22.0F, (SHIMA_SLAM_TICKS - SHIMA_LEAP_TICKS) + 2, 0.0F),
                        sl, center, 192.0
                );
                sl.playSound(null, center.x, apexY, center.z, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 3.0F, 0.40F);
                sl.playSound(null, center.x, apexY, center.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 3.0F, 0.38F);
                GuraCapabilityEvents.syncToAll(player);
            }
            return;
        }

        if (phase == 2) {
            player.setNoGravity(true);
            player.setDeltaMovement(Vec3.ZERO);
            player.teleportTo(center.x, apexY, center.z);

            float p = (t - SHIMA_LEAP_TICKS) / (float) (SHIMA_CHARGE_TICKS - SHIMA_LEAP_TICKS);
            if (t % 7 == 0) {
                MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_CAMERA_SHAKE, center.x, apexY, center.z, 0.9F + p * 1.4F, 9), sl, center, 144.0);
                sl.playSound(null, center.x, apexY, center.z, SoundEvents.AMETHYST_CLUSTER_HIT, SoundSource.PLAYERS, 2.0F, 0.55F + p * 0.65F);
                sl.playSound(null, center.x, apexY, center.z, SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 2.5F, 0.50F + p * 0.35F);
            }

            if (t >= SHIMA_CHARGE_TICKS) {
                data.setShimaPhase(3);
                sl.playSound(null, center.x, apexY, center.z, SoundEvents.TRIDENT_RIPTIDE_3, SoundSource.PLAYERS, 2.6F, 0.42F);
                sl.playSound(null, center.x, apexY, center.z, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 2.2F, 0.58F);
                GuraCapabilityEvents.syncToAll(player);
            }
            return;
        }

        if (phase == 3) {
            double p = Math.min(1.0, (t - SHIMA_CHARGE_TICKS) / (double) (SHIMA_SLAM_TICKS - SHIMA_CHARGE_TICKS));
            double curY = apexY - (p * p * p) * 18.0;
            player.setNoGravity(true);
            player.setDeltaMovement(Vec3.ZERO);
            player.teleportTo(center.x, Math.max(center.y, curY), center.z);
            sl.sendParticles(ParticleTypes.CLOUD, center.x, curY + 1.0, center.z, 14, 0.9, 1.2, 0.9, 0.10);
            sl.sendParticles(ParticleTypes.END_ROD, center.x, curY + 0.8, center.z, 10, 0.8, 1.0, 0.8, 0.08);

            if (t >= SHIMA_SLAM_TICKS) {
                data.setShimaPhase(4);
                player.setNoGravity(false);

                TectonicTerrainDestroyer.carveMeteorCrater(sl, center, 22.0, 13.0);
                BlockPos craterFloor = MaguSkillManager.findGround(sl, BlockPos.containing(center.x, center.y + 2.0, center.z));
                player.teleportTo(center.x, craterFloor.getY() + 1.0, center.z);
                player.setDeltaMovement(Vec3.ZERO);

                MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_SKY_RAIN_SHARDS, center.x, apexY + 8.0, center.z, 38.0F, 56), sl, center, 192.0);
                MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_CONQUEROR_HAKI, center.x, center.y + 1.5, center.z, 28.0F, 42), sl, center, 192.0);
                MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_QUAKE_RING, center.x, center.y + 0.4, center.z, 27.0F, 30), sl, center, 192.0);
                MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_WORLD_TILT, center.x, center.y, center.z, 14.0F, 28), sl, center, 128.0);
                GuraVfxEntity.spawn(sl, player, GuraVfxEntity.TYPE_QUAKE_PILLAR, new Vec3(center.x, craterFloor.getY() + 1.0, center.z), new Vec3(0, 1, 0), 9.5F, 36.0F, 38);

                sl.playSound(null, center.x, center.y, center.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 3.8F, 0.36F);
                sl.playSound(null, center.x, center.y, center.z, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 3.6F, 0.38F);
                sl.playSound(null, center.x, center.y, center.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 3.4F, 0.44F);
                sl.playSound(null, center.x, center.y, center.z, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 3.4F, 0.34F);
                sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, center.x, center.y + 1.5, center.z, 12, 9.0, 3.0, 9.0, 0.0);

                for (int i = 0; i < 36; i++) {
                    double a = (Math.PI * 2.0 * i) / 36.0 + sl.random.nextDouble() * 0.2;
                    double rad = 3.0 + sl.random.nextDouble() * 16.0;
                    double spd = 0.58 + sl.random.nextDouble() * 0.78;
                    Vec3 dp = new Vec3(center.x + Math.cos(a) * rad, center.y + 1.2, center.z + Math.sin(a) * rad);
                    Vec3 dv = new Vec3(Math.cos(a) * spd, 0.90 + sl.random.nextDouble() * 0.75, Math.sin(a) * spd);
                    BlockState bSt = (i % 3 == 0) ? Blocks.BASALT.defaultBlockState()
                            : ((i % 2 == 0) ? Blocks.COBBLED_DEEPSLATE.defaultBlockState() : Blocks.COBBLESTONE.defaultBlockState());
                    MaguFakeDebrisEntity.spawnDebris(sl, dp, dv, bSt, 0.95F + sl.random.nextFloat() * 0.55F, 64);
                }

                double aoeRadius = 24.0;
                AABB box = new AABB(center, center).inflate(aoeRadius, 24.0, aoeRadius);
                for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, box, en -> isEnemyTarget(player, en))) {
                    double hDist = Math.hypot(e.getX() - center.x, e.getZ() - center.z);
                    if (hDist > aoeRadius) continue;

                    float distFactor = (float) Math.max(0.60, 1.0 - (hDist / aoeRadius) * 0.40);
                    applyGuraDamage(sl, player, e, 44.0F * distFactor, true);
                    Vec3 out = e.position().subtract(center);
                    if (out.lengthSqr() < 0.05) out = new Vec3(0.4, 0, 0.4);
                    e.setDeltaMovement(out.normalize().scale(2.6).add(0, 1.80, 0));
                    e.hurtMarked = true;
                }
                GuraCapabilityEvents.syncToAll(player);
            }
            return;
        }

        if (phase == 4 && t >= SHIMA_END_TICKS) {
            player.setNoGravity(false);
            data.setShimaPhase(0);
            data.setShimaTicks(0);
            GuraCapabilityEvents.syncToAll(player);
        }
    }

    // =========================================================================
    // 8. [F] SOVEREIGN'S LEAP — BAM 1 LAN DAM CHAN + NHAY CAO LIEN -> ROI LONG NGAM 30B -> LAO XUYEN TANG KINH!
    //    (ZERO setNoGravity! Tuyet doi khong ket bay!)
    // =========================================================================
    private static void startSovereignLeap(ServerPlayer player, IGuraData data) {
        if (data.getFState() != IGuraData.F_IDLE || data.getCdF() > 0 || !player.onGround()) return;
        data.setFState(IGuraData.F_STOMP_WINDUP);
        data.setFStateTicks(0);
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, F_STOMP_TICKS + 2, 4, false, false));
        ServerLevel sl = player.serverLevel();
        sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.DEEPSLATE_BREAK, SoundSource.PLAYERS, 1.3F, 0.62F);
    }

    private static void launchSovereignDive(ServerPlayer player, IGuraData data) {
        ServerLevel sl = player.serverLevel();
        Vec3 target = computeSovereignAimPoint(sl, player);
        data.setFTarget(target.x, target.y, target.z);
        data.setFState(IGuraData.F_SLAM_DIVE);
        data.setFStateTicks(0);
        data.setFallImmuneTicks(110);
        player.fallDistance = 0;

        Vec3 dir = target.subtract(player.position());
        Vec3 norm = dir.lengthSqr() < 1e-4 ? new Vec3(0, -1, 0) : dir.normalize();

        // Tang kinh dau tien vo ngay sau got chan khi dap khong!
        Vec3 kickPos = player.position().subtract(norm.scale(1.0));
        MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_PIERCE_GLASS_WALL, kickPos.x, kickPos.y, kickPos.z,
                kickPos.x + norm.x, kickPos.y + norm.y, kickPos.z + norm.z, 5.2F, 10, 0.0F), sl, kickPos, 96.0);
        MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_VORONOI_SHATTER, kickPos.x, kickPos.y, kickPos.z, 5.2F, 18), sl, kickPos, 96.0);
        sl.playSound(null, kickPos.x, kickPos.y, kickPos.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 2.0F, 0.72F);
        sl.playSound(null, kickPos.x, kickPos.y, kickPos.z, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 1.8F, 0.85F);
        sl.playSound(null, kickPos.x, kickPos.y, kickPos.z, SoundEvents.TRIDENT_RIPTIDE_3, SoundSource.PLAYERS, 1.8F, 0.52F);

        Vec3 vel = norm.scale(1.85);
        player.setDeltaMovement(vel);
        player.hurtMarked = true;
        MaguNetwork.sendToPlayer(new GuraEffectS2C(GuraEffectS2C.FX_PLAYER_IMPULSE, vel.x, vel.y, vel.z, 1.0F, 1), player);
    }

    private static void tickSovereignLeap(ServerPlayer player, IGuraData data) {
        int state = data.getFState();
        if (state == IGuraData.F_IDLE) return;

        ServerLevel sl = player.serverLevel();
        int t = data.getFStateTicks() + 1;
        data.setFStateTicks(t);

        // --- STATE 1: STOMP_WINDUP (0..9t / 0.45s) -> DAM NO + NHAY CAO LIEN! ---
        if (state == IGuraData.F_STOMP_WINDUP) {
            if (t >= F_STOMP_TICKS) {
                executeStompAndImmediateLeap(sl, player, data);
            }
            return;
        }

        // --- STATE 2: HOVER_AIM (0..56t / 2.8s — Roi nhe cong long, KHONG tat trong luc!) ---
        if (state == IGuraData.F_HOVER_AIM) {
            player.fallDistance = 0;
            data.setFallImmuneTicks(60);

            if (t >= 8) {
                Vec3 vel = player.getDeltaMovement();
                double vx = vel.x * 0.65;
                double vy = Math.max(vel.y, -0.045);
                if (vy > 0.12) vy *= 0.62;
                double vz = vel.z * 0.65;
                player.setDeltaMovement(vx, vy, vz);
                player.hurtMarked = true;
                MaguNetwork.sendToPlayer(new GuraEffectS2C(GuraEffectS2C.FX_PLAYER_IMPULSE, vx, vy, vz, 1.0F, 1), player);
            }

            if (t == F_HOVER_MIN_LAUNCH) {
                sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.4F, 1.38F);
            }

            if (t >= F_HOVER_MAX_TICKS) {
                launchSovereignDive(player, data);
                GuraCapabilityEvents.syncToAll(player);
            }
            return;
        }

        // --- STATE 3: SLAM_DIVE (Lao 1.85 b/t & XUYEN VO LIEN TIEP 3-4 TANG KINH KHONG GIAN!) ---
        if (state == IGuraData.F_SLAM_DIVE) {
            player.fallDistance = 0;
            data.setFallImmuneTicks(60);

            Vec3 target = new Vec3(data.getFTargetX(), data.getFTargetY(), data.getFTargetZ());
            Vec3 toTarget = target.subtract(player.position());
            double dist = toTarget.length();

            boolean hitTrigger = player.onGround() || player.horizontalCollision || dist < 2.2 || t >= F_DIVE_MAX_TICKS;
            if (hitTrigger) {
                executeSovereignSlamImpact(sl, player, data);
                return;
            }

            Vec3 norm = toTarget.normalize();
            Vec3 steered = norm.scale(1.85);
            player.setDeltaMovement(steered);
            player.hurtMarked = true;
            MaguNetwork.sendToPlayer(new GuraEffectS2C(GuraEffectS2C.FX_PLAYER_IMPULSE, steered.x, steered.y, steered.z, 1.0F, 1), player);

            // XUYEN QUA CAC TANG KINH KHONG GIAN TREN DUONG DAP XUONG (Vo ngay lap tuc — khong cho nut tu tu!)
            if (dist > 3.5 && (t == 3 || t == 7 || t == 11 || t == 15)) {
                Vec3 wallPos = player.position().add(norm.scale(1.4)).add(0, 0.8, 0);
                MaguNetwork.sendNear(
                        new GuraEffectS2C(GuraEffectS2C.FX_PIERCE_GLASS_WALL, wallPos.x, wallPos.y, wallPos.z,
                                wallPos.x + norm.x, wallPos.y + norm.y, wallPos.z + norm.z, 4.8F, 10, 0.0F),
                        sl, wallPos, 96.0
                );
                MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_VORONOI_SHATTER, wallPos.x, wallPos.y, wallPos.z, 5.0F, 18), sl, wallPos, 96.0);
                sl.playSound(null, wallPos.x, wallPos.y, wallPos.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.9F, 0.85F + (t * 0.025F));
                sl.playSound(null, wallPos.x, wallPos.y, wallPos.z, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 1.7F, 0.95F + (t * 0.025F));
                sl.sendParticles(ParticleTypes.END_ROD, wallPos.x, wallPos.y, wallPos.z, 10, 0.8, 0.8, 0.8, 0.14);
            }

            sl.sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY() + 0.7, player.getZ(), 4, 0.30, 0.30, 0.30, 0.03);
            sl.sendParticles(ParticleTypes.CRIT, player.getX(), player.getY() + 0.6, player.getZ(), 5, 0.45, 0.45, 0.45, 0.12);
        }
    }

    private static void executeStompAndImmediateLeap(ServerLevel sl, ServerPlayer player, IGuraData data) {
        Vec3 pos = player.position();
        VolcanicTerrainDestroyer.clearFoliageInRadius(sl, pos, 14.0);
        if (MaguConfig.isMapDestructionEnabled()) {
            TectonicTerrainDestroyer.carveSeismicCrater(sl, pos, 12.0, 1.2);
        }

        MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_QUAKE_RING, pos.x, pos.y + 0.12, pos.z, 14.0F, 18), sl, pos, 112.0);
        MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_CAMERA_SHAKE, pos.x, pos.y, pos.z, 1.5F, 12), sl, pos, 64.0);
        sl.playSound(null, pos.x, pos.y, pos.z, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 1.8F, 0.60F);
        sl.playSound(null, pos.x, pos.y, pos.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 2.0F, 0.55F);
        sl.sendParticles(ParticleTypes.CLOUD, pos.x, pos.y + 0.25, pos.z, 42, 4.5, 0.3, 4.5, 0.14);

        AABB aoe = new AABB(pos, pos).inflate(14.0, 5.0, 14.0);
        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, aoe, en -> isEnemyTarget(player, en))) {
            if (Math.hypot(e.getX() - pos.x, e.getZ() - pos.z) > 14.0) continue;

            applyGuraDamage(sl, player, e, 10.5F, false);
            e.setDeltaMovement(e.getDeltaMovement().x * 0.4, 0.72, e.getDeltaMovement().z * 0.4);
            e.hurtMarked = true;

            if (e instanceof ServerPlayer otherPlayer) {
                MaguNetwork.sendToPlayer(new GuraEffectS2C(GuraEffectS2C.FX_EXTREME_SHAKE, pos.x, pos.y, pos.z, 3.2F, 36), otherPlayer);
            } else {
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 44, 4, false, true));
                e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 44, 1, false, true));
                e.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 44, 2, false, true));
            }
        }

        // NGAY KHI DAM NO -> NHAY VOT LEN CAO LIEN (~11 block) & CHUYEN THANG SANG HOVER_AIM!
        if (player.getAbilities().flying) {
            player.getAbilities().flying = false;
            player.onUpdateAbilities();
        }
        player.setOnGround(false);
        player.fallDistance = 0;
        data.setFState(IGuraData.F_HOVER_AIM);
        data.setFStateTicks(0);
        data.setFallImmuneTicks(160);

        player.setDeltaMovement(0.0, 1.42, 0.0);
        player.hurtMarked = true;
        MaguNetwork.sendToPlayer(new GuraEffectS2C(GuraEffectS2C.FX_PLAYER_IMPULSE, 0.0, 1.42, 0.0, 1.0F, 1), player);
        GuraCapabilityEvents.syncToAll(player);
    }

    private static void executeSovereignSlamImpact(ServerLevel sl, ServerPlayer player, IGuraData data) {
        Vec3 pos = player.position();
        BlockPos g = MaguSkillManager.findGround(sl, BlockPos.containing(pos.x, pos.y + 1.5, pos.z));
        Vec3 ground = new Vec3(pos.x, g.getY() + 1.0, pos.z);

        data.setFState(IGuraData.F_IDLE);
        data.setFStateTicks(0);
        data.setCdF(scaledCooldown(CD_F));
        player.setDeltaMovement(Vec3.ZERO);
        player.hurtMarked = true;

        TectonicTerrainDestroyer.carveSeismicCrater(sl, ground, 7.2, 2.5);
        for (int i = 0; i < 14; i++) {
            double a = (Math.PI * 2.0 * i) / 14.0;
            Vec3 dv = new Vec3(Math.cos(a) * 0.58, 0.70 + sl.random.nextDouble() * 0.45, Math.sin(a) * 0.58);
            BlockState bs = (i % 2 == 0) ? Blocks.COBBLED_DEEPSLATE.defaultBlockState() : Blocks.COBBLESTONE.defaultBlockState();
            MaguFakeDebrisEntity.spawnDebris(sl, ground.add(Math.cos(a) * 1.5, 0.4, Math.sin(a) * 1.5), dv, bs, 0.82F, 48);
        }

        MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_VORONOI_SHATTER, ground.x, ground.y + 1.4, ground.z, 9.5F, 28), sl, ground, 128.0);
        MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_QUAKE_RING, ground.x, ground.y + 0.14, ground.z, 12.0F, 20), sl, ground, 112.0);
        MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_QUAKE_RING, ground.x, ground.y + 0.28, ground.z, 8.5F, 15), sl, ground, 112.0);
        MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_CAMERA_SHAKE, ground.x, ground.y, ground.z, 2.4F, 18), sl, ground, 96.0);
        SpatialFractureEntity.spawn(sl, player, ground.add(0, 1.8, 0), player.getLookAngle(), 5.0F, 100, true, false);

        sl.playSound(null, ground.x, ground.y, ground.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 2.6F, 0.48F);
        sl.playSound(null, ground.x, ground.y, ground.z, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 2.0F, 0.54F);
        sl.playSound(null, ground.x, ground.y, ground.z, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 2.4F, 0.52F);
        sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, ground.x, ground.y + 0.8, ground.z, 3, 1.8, 0.8, 1.8, 0.0);

        AABB aoe = new AABB(ground, ground).inflate(12.2, 7.0, 12.2);
        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, aoe, en -> isEnemyTarget(player, en))) {
            double hDist = Math.hypot(e.getX() - ground.x, e.getZ() - ground.z);
            if (hDist > 12.0) continue;

            float dmg = (hDist <= 5.0) ? 22.0F : 15.4F;
            applyGuraDamage(sl, player, e, dmg, true);
            Vec3 out = e.position().subtract(ground);
            if (out.lengthSqr() < 0.05) out = new Vec3(0.4, 0, 0.4);
            e.setDeltaMovement(out.normalize().scale(1.85).add(0, 1.25, 0));
            e.hurtMarked = true;

            if (e instanceof ServerPlayer otherPlayer) {
                MaguNetwork.sendToPlayer(new GuraEffectS2C(GuraEffectS2C.FX_EXTREME_SHAKE, ground.x, ground.y, ground.z, 2.6F, 26), otherPlayer);
            }
        }
        GuraCapabilityEvents.syncToAll(player);
    }

    // =========================================================================
    // MAIN SERVER PLAYER TICK
    // =========================================================================
    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        if (player.isSpectator() || !player.isAlive()) return;

        player.getCapability(GuraDataProvider.GURA_DATA).ifPresent(data -> {
            if (!data.hasFruit()) return;

            boolean dirty = false;
            if (data.getCdM1() > 0) { data.setCdM1(data.getCdM1() - 1); dirty = true; }
            if (data.getCdZ() > 0) { data.setCdZ(data.getCdZ() - 1); dirty = true; }
            if (data.getCdX() > 0) { data.setCdX(data.getCdX() - 1); dirty = true; }
            if (data.getCdC() > 0) { data.setCdC(data.getCdC() - 1); dirty = true; }
            if (data.getCdG() > 0) { data.setCdG(data.getCdG() - 1); dirty = true; }
            if (data.getCdV() > 0) { data.setCdV(data.getCdV() - 1); dirty = true; }
            if (data.getCdR() > 0) { data.setCdR(data.getCdR() - 1); dirty = true; }
            if (data.getCdF() > 0) { data.setCdF(data.getCdF() - 1); dirty = true; }
            if (data.getCdCounter() > 0) { data.setCdCounter(data.getCdCounter() - 1); }
            if (data.getFallImmuneTicks() > 0) { data.setFallImmuneTicks(data.getFallImmuneTicks() - 1); }
            if (data.getM1AnimTicks() > 0) { data.setM1AnimTicks(data.getM1AnimTicks() - 1); dirty = true; }
            if (data.getRuptureAnimTicks() > 0) {
                data.setRuptureAnimTicks(data.getRuptureAnimTicks() - 1);
                if (data.getRuptureAnimTicks() == 0) data.setRuptureAnimMode(0);
                dirty = true;
            }
            if (data.getM1ResetTicks() > 0) {
                data.setM1ResetTicks(data.getM1ResetTicks() - 1);
                if (data.getM1ResetTicks() == 0) { data.setM1Combo(0); dirty = true; }
            }

            if (player.tickCount % 5 == 0) {
                int count = Math.min(5, getActiveAnchors(player.serverLevel(), player, 48.0).size());
                if (count != data.getActiveFractureCount()) {
                    data.setActiveFractureCount(count);
                    dirty = true;
                }
            }

            tickKaishin(player, data);
            tickSpatialClamp(player, data);
            tickHeavenSplitter(player, data);
            tickTwinTsunamis(player, data);
            tickShimaYurashi(player, data);
            tickSovereignLeap(player, data);

            boolean activelyCasting = data.isChargingZ() || data.getKaishinTicks() > 0 || data.getZCrackTicks() > 0
                    || data.getClampPhase() > 0 || data.getMeidoPhase() > 0
                    || data.getTsunamiTicks() > 0 || data.getShimaPhase() > 0
                    || data.getFState() != IGuraData.F_IDLE;
            if (dirty || activelyCasting || player.tickCount % 5 == 0) {
                GuraCapabilityEvents.syncToAll(player);
            }
        });
    }

    private static List<LivingEntity> hitLine(ServerLevel sl, ServerPlayer caster, Vec3 origin, Vec3 dir,
                                              double reach, double radius, float damage, double kb, double upKb,
                                              int slowTicks, boolean armorPierce) {
        List<LivingEntity> hits = hitLineFindOnly(sl, caster, origin, dir, reach, radius);
        for (LivingEntity e : hits) {
            applyGuraDamage(sl, caster, e, damage, armorPierce);
            if (slowTicks > 0) e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, slowTicks, 4));
            e.setDeltaMovement(dir.scale(kb).add(0, upKb, 0));
            e.hurtMarked = true;
        }
        return hits;
    }

    private static List<LivingEntity> hitLineFindOnly(ServerLevel sl, ServerPlayer caster, Vec3 origin, Vec3 dir,
                                                      double reach, double radius) {
        Vec3 end = origin.add(dir.scale(reach));
        AABB box = new AABB(origin, end).inflate(radius);
        return sl.getEntitiesOfClass(LivingEntity.class, box, en -> {
            if (!isEnemyTarget(caster, en)) return false;
            Vec3 rel = en.position().add(0, en.getBbHeight() * 0.5, 0).subtract(origin);
            double proj = rel.dot(dir);
            if (proj < -0.5 || proj > reach + 0.5) return false;
            Vec3 closest = origin.add(dir.scale(Math.max(0.0, proj)));
            return closest.distanceTo(en.position().add(0, en.getBbHeight() * 0.5, 0)) <= radius + en.getBbWidth() * 0.5;
        });
    }
}
