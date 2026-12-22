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
 * Bo dieu khien trung tam Gura Gura no Mi (v4.0 — Heavy Emperor Feel & Sovereign's Leap):
 *  - [M1] Heavy Quake Strikes / Murakumogiri Arts (+1.8b reach & +25% armor-piercing crescent cleave!)
 *  - [Z]  Kaishin — Expanding Fan/Triangle Cone Shockwave (2.6b -> 18..24b wide!) + Progressive Voronoi Anchor
 *  - [X]  Resonance Rupture — Chain Detonate Anchors (+35% on Marked) OR 5 Inclined 3D Tectonic Slabs
 *  - [C]  Spatial Clamp — 2 Parallel 8x8 Palms gliding inward -> Fused COLOSSAL 13.5x13.5 Anchor!
 *  - [G]  Murakumogiri: Heaven-Splitting Clash (0.95s heavy wind-up -> 180° Sky Split + 2-Pass Haki)
 *  - [V]  Seaquake: Twin Abyssal Tsunamis (1.0s wind-up -> 2 Terrain-Following 3D Tsunamis, zero vanish!)
 *  - [R]  Shima Yurashi — Slow Heavy Ultimate (3.7s cast/slam -> 360° Deep Hemispherical Meteor Crater R=22, D=13!)
 *  - [F]  Sovereign's Leap — Clean 2-Beat State Machine (Stomp PvE Stun/PvP Shake -> Feather Hover 30b Aim -> Meteor Slam!)
 */
public final class GuraSkillManager {
    public static final int CD_M1 = 14;   // Nhip danh dam nang tay chuan Tu Hoang
    public static final int CD_Z = 110;   // 5.5s
    public static final int CD_X = 120;   // 6.0s
    public static final int CD_C = 190;   // 9.5s
    public static final int CD_G = 240;   // 12.0s
    public static final int CD_V = 300;   // 15.0s
    public static final int CD_R = 440;   // 22.0s
    public static final int CD_F = 220;   // 11.0s cho [F] Sovereign's Leap

    // Heavy deliberate wind-up & timing constants
    public static final int Z_HOLD_THRESHOLD = 9;    // 0.45s
    public static final int Z_MAX_CHARGE = 28;       // 1.40s
    public static final int CLAMP_WINDUP = 17;       // 0.85s mo 2 tuong song song
    public static final int CLAMP_CLAP_END = 29;     // 1.45s va cham hop nhat thanh 13.5x13.5!
    public static final int MEIDO_WINDUP = 19;       // 0.95s gong dai dao + Haki
    public static final int MEIDO_IMPACT = 26;       // 1.30s bung no Haki 2-Pass

    // Slow, Heavy Ultimate [R] Shima Yurashi timings (total 3.7s cast -> meteor crater!)
    public static final int SHIMA_CROUCH_TICKS = 8;  // 0.4s ha trong tam rung dat
    public static final int SHIMA_LEAP_TICKS   = 24; // 0.4s -> 1.2s nhay vot len +18 block!
    public static final int SHIMA_CHARGE_TICKS = 60; // 1.2s -> 3.0s lo lung gong bau troi 38b (1.8s!)
    public static final int SHIMA_SLAM_TICKS   = 74; // 3.0s -> 3.7s lao cam sao bang dap xuong dat!
    public static final int SHIMA_END_TICKS    = 94; // 3.7s -> 4.7s hoi the sau dai no thien thach

    // [F] Sovereign's Leap 4-State Machine exact timings (ZERO setNoGravity!)
    public static final int F_STOMP_TICKS = 16;      // 0.80s ran dam
    public static final int F_RECAST_TICKS = 100;    // 5.00s cua so bam lan 2
    public static final int F_HOVER_MIN_LAUNCH = 35; // 1.75s moc duoc phep phong som
    public static final int F_HOVER_MAX_TICKS = 56;  // 2.80s tu dong phong
    public static final int F_DIVE_MAX_TICKS = 35;   // 1.75s thoi gian lao toi da
    public static final double F_AIM_MAX_RANGE = 30.0;

    private GuraSkillManager() {}

    public static void handleInput(ServerPlayer player, int action) {
        if (player.isSpectator() || !player.isAlive()) return;
        player.getCapability(GuraDataProvider.GURA_DATA).ifPresent(data -> {
            if (!data.hasFruit()) return;
            if (data.isInvulnerableSkillState()) return;

            // Khi dang trong pha HOVER_AIM cua [F]: chi cho phep bam F hoac M1 (khi >= 1.75s) de phong som!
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
                case GuraInputC2S.ACTION_F_PRESS -> handleSovereignLeapInput(player, data);
                default -> {}
            }
            GuraCapabilityEvents.syncToAll(player);
        });
    }

    // =========================================================================
    // SHARED HELPERS (30-BLOCK RAYCAST, ANCHORS, DAMAGE, PET GUARD)
    // =========================================================================
    public static boolean isEnemyTarget(ServerPlayer caster, LivingEntity entity) {
        if (!entity.isAlive() || entity.getUUID().equals(caster.getUUID())) return false;
        if (entity instanceof TamableAnimal pet && caster.getUUID().equals(pet.getOwnerUUID())) return false;
        return true;
    }

    public static boolean isHoldingMurakumogiri(ServerPlayer player) {
        return player.getMainHandItem().is(GuraItems.MURAKUMOGIRI.get());
    }

    /**
     * Thuat toan Raycast 30 block dung CHUNG cho ca Client (LandingIndicatorRenderer) & Server (SLAM_DIVE):
     *  - Ban tia tu mat theo huong nhin toi da 30.0 block.
     *  - Neu cham block dac trong 30b -> chot diem tai do.
     *  - Neu nhin ra khong trung hoac > 30b -> kep cung o moc 30.0 block roi raycast thang xuong duoi (toi da 45b) bam block ran!
     */
    public static Vec3 computeSovereignAimPoint(Level level, Player player) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle().normalize();
        Vec3 maxEnd = eye.add(look.scale(F_AIM_MAX_RANGE));

        BlockHitResult hit = level.clip(new ClipContext(eye, maxEnd, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        if (hit.getType() != HitResult.Type.MISS) {
            return hit.getLocation();
        }
        // Kep cung tai 30.0 block -> chieu thang xuong duoi toi da 45 block bam mat block ran (bo qua co/hoa)!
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
    // 1. [M1] HEAVY QUAKE STRIKES / MURAKUMOGIRI BISENTO ARTS (Combo 3 nhip nang tay!)
    //    Noi tai Murakumogiri: +1.8b tam danh, +25% sat thuong xuyen giap, dai chem luoi liem 3D khong lo!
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
                // Nhip 3: Dam vo khong khi 5.5x5.5 + song canh quat nho 12 block!
                Vec3 crackPos = eye.add(look.scale(2.3));
                SpatialFractureEntity.spawn(sl, player, crackPos, look, 5.5F, 34, false, true);
                GuraShockwaveEntity.launchFan(sl, player, GuraShockwaveEntity.MODE_M1_WAVE, crackPos, look, 1.75, 2.5F, 8.5F, 12.0F, 7);
                MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_CAMERA_SHAKE, crackPos.x, crackPos.y, crackPos.z, 1.0F, 9), sl, crackPos, 48.0);
                data.setM1Combo(0);
                data.setCdM1(CD_M1 + 8);
            }
        } else {
            // --- NOI TAI DAI DAO MURAKUMOGIRI: Tam chem 6.8 block + Xuyen giap + Luoi liem 3D cuc uy luc! ---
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
                // Nhip 3 (Bisento Quake Smash): Bo doc Dai Dao xe toac vet nut 6.5x6.5 + song canh quat 13b!
                Vec3 tipPos = eye.add(look.scale(3.6));
                SpatialFractureEntity.spawn(sl, player, tipPos, look, 6.5F, 36, false, true);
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
    // 2. [Z] KAISHIN — FAN / TRIANGLE CONE REALITY SHATTER (Hinh Canh Quat Mo Rong!)
    // =========================================================================
    private static void startChargeZ(ServerPlayer player, IGuraData data) {
        if (data.getCdZ() > 0 || data.isChargingZ() || data.getKaishinTicks() > 0
                || data.getClampPhase() > 0 || data.getMeidoPhase() > 0) return;
        data.setChargingZ(true);
        data.setZChargeTicks(1);
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 12, 2, false, false));
        ServerLevel sl = player.serverLevel();
        sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.3F, 0.52F);
    }

    private static void releaseChargeZ(ServerPlayer player, IGuraData data) {
        if (!data.isChargingZ()) return;
        int held = data.getZChargeTicks();
        data.setChargingZ(false);
        data.setZChargeTicks(0);
        data.setCdZ(scaledCooldown(CD_Z));
        // Tao do tre/nang nhe truoc cu dam (dam tai tick 4 -> follow-through den tick 12)
        data.setKaishinTicks(held >= Z_HOLD_THRESHOLD ? 100 + Math.min(28, held) : 1);
    }

    private static void tickKaishin(ServerPlayer player, IGuraData data) {
        if (data.isChargingZ()) {
            int ct = data.getZChargeTicks() + 1;
            data.setZChargeTicks(ct);
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 4, 2, false, false));
            ServerLevel sl = player.serverLevel();
            Vec3 hand = player.getEyePosition().add(player.getLookAngle().scale(0.8)).add(0, -0.22, 0);
            sl.sendParticles(ParticleTypes.END_ROD, hand.x, hand.y, hand.z, 2, 0.35, 0.35, 0.35, 0.015);
            if (ct == Z_HOLD_THRESHOLD) {
                sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_CLUSTER_HIT, SoundSource.PLAYERS, 1.2F, 1.15F);
            }
            if (ct >= Z_MAX_CHARGE + 4) {
                releaseChargeZ(player, data);
            }
            return;
        }

        int kt = data.getKaishinTicks();
        if (kt <= 0) return;
        boolean wasOvercharged = kt >= 100;
        int rawHeld = wasOvercharged ? (kt - 100) : 0;
        int step = wasOvercharged ? 4 : kt;

        // Tick 4: Dam bung hinh CANH QUAT / TAM GIAC MO RONG phia truoc!
        if (step == 4) {
            ServerLevel sl = player.serverLevel();
            Vec3 look = player.getLookAngle().normalize();
            Vec3 punchPos = player.getEyePosition().add(look.scale(2.4));

            if (!wasOvercharged) {
                // TAP: Tuong Voronoi 9x9 (Neo 6s) + Song Hinh Canh Quat (2.6b -> 18.0b rong, tam 22b)!
                MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_CAMERA_SHAKE, punchPos.x, punchPos.y, punchPos.z, 1.7F, 12), sl, punchPos, 72.0);
                SpatialFractureEntity.spawn(sl, player, punchPos, look, 9.0F, 120, true, true);
                GuraShockwaveEntity.launchFan(sl, player, GuraShockwaveEntity.MODE_KAISHIN_FAN,
                        punchPos, look, 1.85, 2.6F, 18.0F, 19.0F, 12);
            } else {
                // HOLD OVERCHARGE: Tuong Voronoi 12x12 (Neo 7s) + Dai Song Canh Quat (3.2b -> 24.5b rong, tam 30b)!
                float ratio = Math.min(1.0F, (rawHeld - Z_HOLD_THRESHOLD) / (float) (Z_MAX_CHARGE - Z_HOLD_THRESHOLD));
                float wallSize = 10.5F + ratio * 2.0F;
                float endW = 20.0F + ratio * 4.5F;
                float dmg = 23.0F + ratio * 9.0F;
                MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_CAMERA_SHAKE, punchPos.x, punchPos.y, punchPos.z, 2.3F, 15), sl, punchPos, 88.0);
                SpatialFractureEntity.spawn(sl, player, punchPos, look, wallSize, 140, true, true);
                GuraShockwaveEntity.launchFan(sl, player, GuraShockwaveEntity.MODE_KAISHIN_FAN,
                        punchPos, look, 1.95, 3.2F, endW, dmg, 15);
            }
            data.setKaishinTicks(5);
            GuraCapabilityEvents.syncToAll(player);
        } else {
            int next = step + 1;
            data.setKaishinTicks(next >= 12 ? 0 : next);
        }
    }

    // =========================================================================
    // 3. [X] RESONANCE RUPTURE — Chain Detonate Anchors (+35% Marked) OR 5 Tectonic Stone Slabs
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
    // 4. [C] SPATIAL CLAMP — 2 Parallel 8x8 Palms Clap Together -> Fused 13.5x13.5 MEGA-FRACTURE!
    // =========================================================================
    private static void startSpatialClamp(ServerPlayer player, IGuraData data) {
        if (data.getCdC() > 0 || data.getClampPhase() > 0 || data.getMeidoPhase() > 0) return;

        ServerLevel sl = player.serverLevel();
        Vec3 aim = MaguSkillManager.raycastPoint(sl, player, 20.0);
        Vec3 look = player.getLookAngle().normalize();
        List<LivingEntity> aimed = hitLineFindOnly(sl, player, player.getEyePosition(), look, 20.0, 2.8);
        Vec3 center = aimed.isEmpty() ? aim : aimed.get(0).position().add(0, 1.4, 0);
        BlockPos g = MaguSkillManager.findGround(sl, BlockPos.containing(center.x, center.y + 1.0, center.z));
        Vec3 clampPos = new Vec3(center.x, Math.max(g.getY() + 3.6, center.y), center.z);

        Vec3 horiz = new Vec3(look.x, 0, look.z);
        if (horiz.lengthSqr() < 1e-4) horiz = new Vec3(0, 0, 1);
        Vec3 right = horiz.normalize().cross(new Vec3(0, 1, 0)).normalize();

        data.setCdC(scaledCooldown(CD_C));
        data.setClampPhase(1);
        data.setClampTicks(0);
        data.setClampCenter(clampPos.x, clampPos.y, clampPos.z, right.x, right.z);

        // Tao DUNG 1 cap tuong 8x8 doi mat song song nhu 2 long ban tay (+-6.5b), ton tai xuyen suot Pha 1 + Pha 2!
        SpatialFractureEntity leftW = SpatialFractureEntity.spawn(sl, player, clampPos.add(right.scale(-6.5)), right, 8.0F, CLAMP_CLAP_END + 4, false, false);
        SpatialFractureEntity rightW = SpatialFractureEntity.spawn(sl, player, clampPos.add(right.scale(6.5)), right.scale(-1), 8.0F, CLAMP_CLAP_END + 4, false, false);
        data.setClampLeftId(leftW.getId());
        data.setClampRightId(rightW.getId());

        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 22, 3, false, false));
        AABB slowBox = new AABB(clampPos, clampPos).inflate(7.2, 5.5, 7.2);
        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, slowBox, en -> isEnemyTarget(player, en))) {
            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 5, false, false));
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

        // Pha 1 (0..17t / 0.85s) -> Pha 2: VO TAY -> Di chuyen CHINH 2 TUONG DO lao sap vao giua!
        if (phase == 1 && t >= CLAMP_WINDUP) {
            data.setClampPhase(2);
            double clapSpeed = 6.5 / (CLAMP_CLAP_END - CLAMP_WINDUP); // cham nhau dung tam o tick 29!
            Entity lEnt = sl.getEntity(data.getClampLeftId());
            Entity rEnt = sl.getEntity(data.getClampRightId());
            if (lEnt instanceof SpatialFractureEntity lw && lw.isAlive()) {
                lw.setSyncedVelocity(right.scale(clapSpeed));
            }
            if (rEnt instanceof SpatialFractureEntity rw && rw.isAlive()) {
                rw.setSyncedVelocity(right.scale(-clapSpeed));
            }
            sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 1.6F, 0.68F);
            GuraCapabilityEvents.syncToAll(player);
            return;
        }

        if (phase == 2) {
            AABB box = new AABB(center, center).inflate(7.0, 5.5, 7.0);
            for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, box, en -> isEnemyTarget(player, en))) {
                Vec3 pull = center.subtract(e.position()).scale(0.32);
                e.setDeltaMovement(pull.x, 0.06, pull.z);
                e.hurtMarked = true;
            }

            // Pha 3 (tick 29): 2 long ban tay va cham nhau -> HOP NHAT THANH 1 SIEU VET NUT 13.5x13.5 KHONG LO!
            if (t >= CLAMP_CLAP_END) {
                Entity lEnt = sl.getEntity(data.getClampLeftId());
                Entity rEnt = sl.getEntity(data.getClampRightId());
                if (lEnt != null) lEnt.discard();
                if (rEnt != null) rEnt.discard();

                BlockPos g = MaguSkillManager.findGround(sl, BlockPos.containing(center.x, center.y + 1.0, center.z));
                Vec3 groundCenter = new Vec3(center.x, g.getY() + 1.0, center.z);

                TectonicTerrainDestroyer.carveSeismicCrater(sl, groundCenter, 7.5, 2.6);
                GuraVfxEntity.spawn(sl, player, GuraVfxEntity.TYPE_QUAKE_PILLAR, groundCenter, new Vec3(0, 1, 0), 5.2F, 19.0F, 28);
                MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_VORONOI_SHATTER, center.x, center.y, center.z, 13.5F, 30), sl, center, 128.0);
                MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_QUAKE_RING, groundCenter.x, groundCenter.y + 0.12, groundCenter.z, 11.0F, 20), sl, groundCenter, 112.0);
                MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_CAMERA_SHAKE, center.x, center.y, center.z, 2.3F, 18), sl, center, 96.0);

                sl.playSound(null, center.x, center.y, center.z, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 2.6F, 0.45F);
                sl.playSound(null, center.x, center.y, center.z, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 2.0F, 0.50F);
                sl.playSound(null, center.x, center.y, center.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 2.4F, 0.46F);

                for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(7.5, 6.5, 7.5),
                        en -> isEnemyTarget(player, en))) {
                    applyGuraDamage(sl, player, e, 24.5F, true);
                    GuraCombatEvents.markFractureTarget(sl, e);
                    e.setDeltaMovement(0, 1.65, 0);
                    e.hurtMarked = true;
                }

                // Hop nhat 2 tuong 8x8 -> 1 SIEU NEO VET NUT 13.5x13.5 KHONG LO (ro rang lon hon han 1 vet nut thuong!)
                SpatialFractureEntity.spawn(sl, player, center, right, 13.5F, 130, true, false);

                data.setClampPhase(0);
                data.setClampTicks(0);
                data.setClampLeftId(-1);
                data.setClampRightId(-1);
                GuraCapabilityEvents.syncToAll(player);
            }
        }
    }

    // =========================================================================
    // 5. [G] MURAKUMOGIRI: HEAVEN-SPLITTING CLASH (0.95s Heavy Wind-up -> 180° Cleave + 2-Pass Haki)
    // =========================================================================
    private static void startHeavenSplitter(ServerPlayer player, IGuraData data) {
        if (data.getCdG() > 0 || data.getMeidoPhase() > 0 || data.getClampPhase() > 0) return;

        data.setCdG(scaledCooldown(CD_G));
        data.setMeidoPhase(1);
        data.setMeidoTicks(0);
        if (data.getTsunamiTicks() > 0) {
            data.setTsunamiHakiEmpowered(true);
        }

        ServerLevel sl = player.serverLevel();
        sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 2.2F, 0.52F);
        sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 1.5F, 0.55F);
    }

    private static void tickHeavenSplitter(ServerPlayer player, IGuraData data) {
        int phase = data.getMeidoPhase();
        if (phase <= 0) return;

        ServerLevel sl = player.serverLevel();
        int t = data.getMeidoTicks() + 1;
        data.setMeidoTicks(t);

        if (phase == 1) {
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 4, 4, false, false));
            if (t >= MEIDO_WINDUP) {
                data.setMeidoPhase(2);
                Vec3 look = player.getLookAngle();
                Vec3 horiz = new Vec3(look.x, 0, look.z);
                if (horiz.lengthSqr() < 1e-4) horiz = new Vec3(0, 0, 1);
                horiz = horiz.normalize();
                Vec3 right = horiz.cross(new Vec3(0, 1, 0)).normalize();

                GuraVfxEntity.spawn(sl, player, GuraVfxEntity.TYPE_SKY_SLASH,
                        player.position().add(horiz.scale(14.0)).add(0, 28.0, 0), horiz, 44.0F, 3.8F, 54);

                for (int k = -1; k <= 1; k++) {
                    Vec3 arcDir = horiz.add(right.scale(k * 0.65)).normalize();
                    Vec3 p = player.getEyePosition().add(arcDir.scale(5.4));
                    SpatialFractureEntity.spawn(sl, player, p, arcDir, 7.0F, 42, false, false);
                    TectonicTerrainDestroyer.carveSeismicTrench(sl, player.position().add(arcDir.scale(2.0)), arcDir, 15.0, 2.4, 2.0);
                }

                sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 2.4F, 0.42F);
                sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 2.0F, 0.68F);
                GuraCapabilityEvents.syncToAll(player);
            }
            return;
        }

        if (phase == 2 && t >= MEIDO_IMPACT) {
            Vec3 look = player.getLookAngle();
            Vec3 horiz = new Vec3(look.x, 0, look.z);
            if (horiz.lengthSqr() < 1e-4) horiz = new Vec3(0, 0, 1);
            horiz = horiz.normalize();

            Vec3 impact = player.position().add(horiz.scale(7.5));
            BlockPos g = MaguSkillManager.findGround(sl, BlockPos.containing(impact.x, impact.y + 3.0, impact.z));
            Vec3 center = new Vec3(impact.x, g.getY() + 1.0, impact.z);

            VolcanicTerrainDestroyer.clearFoliageInRadius(sl, center, 18.0);
            TectonicTerrainDestroyer.carveSeismicCrater(sl, center, 8.2, 2.6);
            MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_CONQUEROR_HAKI, center.x, center.y + 1.2, center.z, 18.5F, 34), sl, center, 150.0);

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
                    applyGuraDamage(sl, player, e, 27.0F, true);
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
    // 6. [V] SEAQUAKE: TWIN ABYSSAL TSUNAMIS (Rock-Solid Waves, Heavy 1.0s Wind-up!)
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

        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 22, 4, false, false));
        sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 1.9F, 0.58F);
    }

    private static void tickTwinTsunamis(ServerPlayer player, IGuraData data) {
        int t = data.getTsunamiTicks();
        if (t <= 0) return;
        ServerLevel sl = player.serverLevel();
        t++;
        data.setTsunamiTicks(t);

        Vec3 center = new Vec3(data.getTsunamiX(), data.getTsunamiY(), data.getTsunamiZ());
        Vec3 right = new Vec3(data.getTsunamiRightX(), 0, data.getTsunamiRightZ()).normalize();

        if (t == 11) {
            Vec3 leftHandCrack = player.getEyePosition().add(right.scale(-4.2));
            Vec3 rightHandCrack = player.getEyePosition().add(right.scale(4.2));
            SpatialFractureEntity.spawn(sl, player, leftHandCrack, right.scale(-1), 10.5F, 48, false, true);
            SpatialFractureEntity.spawn(sl, player, rightHandCrack, right, 10.5F, 48, false, true);
            MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_CAMERA_SHAKE, player.getX(), player.getY(), player.getZ(), 1.85F, 16), sl, player.position(), 96.0);
        } else if (t == 18) {
            Vec3 leftPos = center.add(right.scale(-20.0));
            Vec3 rightPos = center.add(right.scale(20.0));
            BlockPos lg = MaguSkillManager.findGround(sl, BlockPos.containing(leftPos.x, leftPos.y + 6.0, leftPos.z));
            BlockPos rg = MaguSkillManager.findGround(sl, BlockPos.containing(rightPos.x, rightPos.y + 6.0, rightPos.z));

            int travelTicks = 64;
            double speed = 20.0 / travelTicks;
            GuraVfxEntity.spawnTsunamiWave(sl, player, new Vec3(leftPos.x, lg.getY() + 1.0, leftPos.z), right, 20.0F, 14.5F, travelTicks, speed);
            GuraVfxEntity.spawnTsunamiWave(sl, player, new Vec3(rightPos.x, rg.getY() + 1.0, rightPos.z), right.scale(-1), 20.0F, 14.5F, travelTicks, speed);
            sl.playSound(null, center.x, center.y + 5.0, center.z, SoundEvents.GENERIC_SPLASH, SoundSource.PLAYERS, 3.0F, 0.44F);
        } else if (t == 82) {
            BlockPos cg = MaguSkillManager.findGround(sl, BlockPos.containing(center.x, center.y + 5.0, center.z));
            Vec3 exactCenter = new Vec3(center.x, cg.getY() + 1.0, center.z);

            boolean hakiStorm = data.isTsunamiHakiEmpowered();
            data.setTsunamiHakiEmpowered(false);
            if (hakiStorm) {
                MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_CONQUEROR_HAKI, exactCenter.x, exactCenter.y + 3.0, exactCenter.z, 20.0F, 34), sl, exactCenter, 160.0);
                sl.playSound(null, exactCenter.x, exactCenter.y + 5.0, exactCenter.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 2.8F, 0.55F);
            }

            MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_WATER_COLLISION, exactCenter.x, exactCenter.y, exactCenter.z, 13.5F, 28), sl, exactCenter, 160.0);
            MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_QUAKE_RING, exactCenter.x, exactCenter.y + 0.2, exactCenter.z, 16.5F, 24), sl, exactCenter, 144.0);
            MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_CAMERA_SHAKE, exactCenter.x, exactCenter.y, exactCenter.z, 2.5F, 22), sl, exactCenter, 128.0);
            GuraVfxEntity.spawn(sl, player, GuraVfxEntity.TYPE_QUAKE_PILLAR, exactCenter, new Vec3(0, 1, 0), 6.8F, 22.0F, 28);

            sl.playSound(null, exactCenter.x, exactCenter.y + 5.0, exactCenter.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 3.0F, 0.45F);
            sl.playSound(null, exactCenter.x, exactCenter.y + 5.0, exactCenter.z, SoundEvents.GENERIC_SPLASH, SoundSource.PLAYERS, 3.2F, 0.40F);
            sl.sendParticles(ParticleTypes.SPLASH, exactCenter.x, exactCenter.y + 6.0, exactCenter.z, 150, 6.0, 7.0, 6.0, 0.48);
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
    // 7. [R] SHIMA YURASHI — SLOW, HEAVY YONKO ULTIMATE -> 360° DEEP SPHERICAL METEOR CRATER!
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

        // --- PHA 1 (1..24t / 1.2s): 0.4s ha trong tam rung dat -> 0.8s nhay vot len +18 block! ---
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

        // --- PHA 2 (25..60t / 1.8s): GONG ULTIMATE CHAM RAI & DAY UY LUC TREN DINH +18B! ---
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

        // --- PHA 3 (61..74t / 0.7s): LAO CAM SAO BANG THIEN THACH TU +18B XUONG TAM! ---
        if (phase == 3) {
            double p = Math.min(1.0, (t - SHIMA_CHARGE_TICKS) / (double) (SHIMA_SLAM_TICKS - SHIMA_CHARGE_TICKS));
            double curY = apexY - (p * p * p) * 18.0; // Gia toc tang manh cuc suong!
            player.setNoGravity(true);
            player.setDeltaMovement(Vec3.ZERO);
            player.teleportTo(center.x, Math.max(center.y, curY), center.z);
            sl.sendParticles(ParticleTypes.CLOUD, center.x, curY + 1.0, center.z, 14, 0.9, 1.2, 0.9, 0.10);
            sl.sendParticles(ParticleTypes.END_ROD, center.x, curY + 0.8, center.z, 10, 0.8, 1.0, 0.8, 0.08);

            if (t >= SHIMA_SLAM_TICKS) {
                // --- PHA 4 (CHAM DAT): HO CAU LOM 360 DO (R=22, D=13) + AOE HINH TRON DUONG KINH 48B + HAKI! ---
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

                // No dame AOE HINH TRON 360 DO ban kinh 24 block (duong kinh 48 block!)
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
    // 8. [F] SOVEREIGN'S LEAP — DIA CHAN TUNG HOANH (2 NHIP STATE MACHINE, ZERO setNoGravity!)
    //    IDLE -> STOMP_WINDUP (16t) -> RECAST_READY (100t) -> HOVER_AIM (56t) -> SLAM_DIVE (35t)
    // =========================================================================
    private static void handleSovereignLeapInput(ServerPlayer player, IGuraData data) {
        int state = data.getFState();
        if (state == IGuraData.F_IDLE) {
            // NHIP 1: Dam Chan Dia Chan (chi kich hoat khi dang dung tren mat dat va het cooldown)
            if (data.getCdF() > 0 || !player.onGround()) return;
            data.setFState(IGuraData.F_STOMP_WINDUP);
            data.setFStateTicks(0);
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, F_STOMP_TICKS + 2, 4, false, false));
            ServerLevel sl = player.serverLevel();
            sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.DEEPSLATE_BREAK, SoundSource.PLAYERS, 1.3F, 0.62F);
        } else if (state == IGuraData.F_RECAST_READY) {
            // NHIP 2: Bat nhay thang dung len cao ~10 block -> roi nhe nhu cong long & ngam 30 block!
            if (player.getAbilities().flying) {
                player.getAbilities().flying = false;
                player.onUpdateAbilities();
            }
            player.setOnGround(false);
            player.fallDistance = 0;
            data.setFState(IGuraData.F_HOVER_AIM);
            data.setFStateTicks(0);
            data.setFallImmuneTicks(140);

            ServerLevel sl = player.serverLevel();
            Vec3 feet = player.position();
            MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_QUAKE_RING, feet.x, feet.y + 0.08, feet.z, 4.2F, 12), sl, feet, 64.0);
            sl.sendParticles(ParticleTypes.CLOUD, feet.x, feet.y + 0.1, feet.z, 18, 0.7, 0.1, 0.7, 0.10);
            sl.playSound(null, feet.x, feet.y, feet.z, SoundEvents.TRIDENT_RIPTIDE_3, SoundSource.PLAYERS, 1.5F, 0.85F);

            player.setDeltaMovement(0.0, 1.35, 0.0);
            player.hurtMarked = true;
            MaguNetwork.sendToPlayer(new GuraEffectS2C(GuraEffectS2C.FX_PLAYER_IMPULSE, 0.0, 1.35, 0.0, 1.0F, 1), player);
        }
    }

    private static void launchSovereignDive(ServerPlayer player, IGuraData data) {
        ServerLevel sl = player.serverLevel();
        Vec3 target = computeSovereignAimPoint(sl, player);
        data.setFTarget(target.x, target.y, target.z);
        data.setFState(IGuraData.F_SLAM_DIVE);
        data.setFStateTicks(0);
        data.setFallImmuneTicks(100);
        player.fallDistance = 0;

        Vec3 dir = target.subtract(player.position());
        Vec3 norm = dir.lengthSqr() < 1e-4 ? new Vec3(0, -1, 0) : dir.normalize();

        // Ngay sau ban chan tren khong no bung 1 Tam Vet Nut Voronoi 5x5 + tieng kinh vo danh!
        Vec3 kickPos = player.position().subtract(norm.scale(1.2));
        SpatialFractureEntity.spawn(sl, player, kickPos, norm, 5.0F, 36, false, false);
        MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_QUAKE_RING, kickPos.x, kickPos.y, kickPos.z, 3.8F, 10), sl, kickPos, 64.0);
        sl.playSound(null, kickPos.x, kickPos.y, kickPos.z, SoundEvents.TRIDENT_RIPTIDE_3, SoundSource.PLAYERS, 1.8F, 0.52F);

        double spd = 1.75;
        Vec3 vel = norm.scale(spd);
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

        // --- STATE 1: STOMP_WINDUP (0..16 ticks / 0.8s) ---
        if (state == IGuraData.F_STOMP_WINDUP) {
            if (t % 5 == 0) {
                MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_CAMERA_SHAKE, player.getX(), player.getY(), player.getZ(), 0.45F, 5), sl, player.position(), 24.0);
            }
            if (t >= F_STOMP_TICKS) {
                executeSovereignStomp(sl, player, data);
            }
            return;
        }

        // --- STATE 2: RECAST_READY (0..100 ticks / 5.0s cua so bam lan 2) ---
        if (state == IGuraData.F_RECAST_READY) {
            if (t >= F_RECAST_TICKS) {
                data.setFState(IGuraData.F_IDLE);
                data.setFStateTicks(0);
                data.setCdF(scaledCooldown(CD_F));
                GuraCapabilityEvents.syncToAll(player);
            }
            return;
        }

        // --- STATE 3: HOVER_AIM (0..56 ticks / 2.8s — KHONG DUNG setNoGravity! Roi nhe nhu cong long!) ---
        if (state == IGuraData.F_HOVER_AIM) {
            player.fallDistance = 0;
            data.setFallImmuneTicks(60);

            if (t >= 8) {
                // Giữ trọng lực vanilla hoạt động bình thường, chỉ kìm tốc độ rơi cực chậm (-0.045) & giảm trượt ngang!
                Vec3 vel = player.getDeltaMovement();
                double vx = vel.x * 0.65;
                double vy = Math.max(vel.y, -0.045);
                if (vy > 0.12) vy *= 0.65; // ham da len em ai khi len toi dinh ~10 block!
                double vz = vel.z * 0.65;
                player.setDeltaMovement(vx, vy, vz);
                player.hurtMarked = true;
                MaguNetwork.sendToPlayer(new GuraEffectS2C(GuraEffectS2C.FX_PLAYER_IMPULSE, vx, vy, vz, 1.0F, 1), player);
            }

            if (t == F_HOVER_MIN_LAUNCH) {
                // Am bao nhe da co the phong som (1.75s)!
                sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.3F, 1.35F);
            }

            if (t >= F_HOVER_MAX_TICKS) {
                launchSovereignDive(player, data);
                GuraCapabilityEvents.syncToAll(player);
            }
            return;
        }

        // --- STATE 4: SLAM_DIVE (0..35 ticks / 1.75s — Lao co kiem soat 1.75 b/t bam dich 30 block!) ---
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

            // Dieu huong nhe bam sat muc tieu (1.75 b/t -> tuyet doi khong moved too quickly!)
            Vec3 steered = toTarget.normalize().scale(1.75);
            player.setDeltaMovement(steered);
            player.hurtMarked = true;
            MaguNetwork.sendToPlayer(new GuraEffectS2C(GuraEffectS2C.FX_PLAYER_IMPULSE, steered.x, steered.y, steered.z, 1.0F, 1), player);

            sl.sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY() + 0.6, player.getZ(), 5, 0.35, 0.35, 0.35, 0.04);
            sl.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 0.5, player.getZ(), 4, 0.3, 0.3, 0.3, 0.03);
        }
    }

    private static void executeSovereignStomp(ServerLevel sl, ServerPlayer player, IGuraData data) {
        Vec3 pos = player.position();
        VolcanicTerrainDestroyer.clearFoliageInRadius(sl, pos, 14.0);
        if (MaguConfig.isMapDestructionEnabled()) {
            TectonicTerrainDestroyer.carveSeismicCrater(sl, pos, 12.0, 1.2);
        }

        // Vong song chan dong sat dat 14b (KHONG hinh ngoi sao!) + am thanh nen tram
        MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_QUAKE_RING, pos.x, pos.y + 0.12, pos.z, 14.0F, 18), sl, pos, 112.0);
        MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_CAMERA_SHAKE, pos.x, pos.y, pos.z, 1.4F, 12), sl, pos, 64.0);
        sl.playSound(null, pos.x, pos.y, pos.z, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 1.8F, 0.60F);
        sl.playSound(null, pos.x, pos.y, pos.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 2.0F, 0.55F);
        sl.sendParticles(ParticleTypes.CLOUD, pos.x, pos.y + 0.25, pos.z, 40, 4.5, 0.3, 4.5, 0.14);

        // Quet ban kinh 14 block: Phan tach PvE (Choang nang 2.2s) vs PvP (Rung man hinh cuc manh 1.8s)!
        AABB aoe = new AABB(pos, pos).inflate(14.0, 5.0, 14.0);
        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, aoe, en -> isEnemyTarget(player, en))) {
            if (Math.hypot(e.getX() - pos.x, e.getZ() - pos.z) > 14.0) continue;

            applyGuraDamage(sl, player, e, 10.5F, false);
            e.setDeltaMovement(e.getDeltaMovement().x * 0.4, 0.72, e.getDeltaMovement().z * 0.4);
            e.hurtMarked = true;

            if (e instanceof ServerPlayer otherPlayer) {
                // PvP: KHONG khoa cung; gui Rung Lac Man Hinh Du Doi 1.8 giay (36 ticks)!
                MaguNetwork.sendToPlayer(new GuraEffectS2C(GuraEffectS2C.FX_EXTREME_SHAKE, pos.x, pos.y, pos.z, 3.2F, 36), otherPlayer);
            } else {
                // PvE (NPC/Mob): Choang nang 2.2 giay (44 ticks) — Slowness 5 + Weakness 2 + Mining Fatigue 3!
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 44, 4, false, true));
                e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 44, 1, false, true));
                e.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 44, 2, false, true));
            }
        }

        // Mo cua so RECAST_READY 5.0 giay (100 ticks)
        data.setFState(IGuraData.F_RECAST_READY);
        data.setFStateTicks(0);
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

        // 1. Don 100% co/hoa + duc ho chan dong lom chom + 14 manh da gia 3D
        TectonicTerrainDestroyer.carveSeismicCrater(sl, ground, 7.2, 2.5);
        for (int i = 0; i < 14; i++) {
            double a = (Math.PI * 2.0 * i) / 14.0;
            Vec3 dv = new Vec3(Math.cos(a) * 0.58, 0.70 + sl.random.nextDouble() * 0.45, Math.sin(a) * 0.58);
            BlockState bs = (i % 2 == 0) ? Blocks.COBBLED_DEEPSLATE.defaultBlockState() : Blocks.COBBLESTONE.defaultBlockState();
            MaguFakeDebrisEntity.spawnDebris(sl, ground.add(Math.cos(a) * 1.5, 0.4, Math.sin(a) * 1.5), dv, bs, 0.82F, 48);
        }

        // 2. No Vom Vet Nut Voronoi 8x8 + 2 vong song tron 12b (KHONG hinh ngoi sao!) + Neo 5x5 (5s)
        MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_VORONOI_SHATTER, ground.x, ground.y + 1.4, ground.z, 9.5F, 28), sl, ground, 128.0);
        MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_QUAKE_RING, ground.x, ground.y + 0.14, ground.z, 12.0F, 20), sl, ground, 112.0);
        MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_QUAKE_RING, ground.x, ground.y + 0.28, ground.z, 8.5F, 15), sl, ground, 112.0);
        MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_CAMERA_SHAKE, ground.x, ground.y, ground.z, 2.4F, 18), sl, ground, 96.0);
        SpatialFractureEntity.spawn(sl, player, ground.add(0, 1.8, 0), player.getLookAngle(), 5.0F, 100, true, false);

        sl.playSound(null, ground.x, ground.y, ground.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 2.6F, 0.48F);
        sl.playSound(null, ground.x, ground.y, ground.z, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 2.0F, 0.54F);
        sl.playSound(null, ground.x, ground.y, ground.z, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 2.4F, 0.52F);
        sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, ground.x, ground.y + 0.8, ground.z, 3, 1.8, 0.8, 1.8, 0.0);

        // 3. Sat thuong AoE: tam 5b = 100% (22.0), ria 5..12b = 70% (15.4) + PvP rung man hinh manh!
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

            boolean activelyCasting = data.isChargingZ() || data.getKaishinTicks() > 0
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
