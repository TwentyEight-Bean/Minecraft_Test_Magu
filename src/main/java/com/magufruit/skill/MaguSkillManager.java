package com.magufruit.skill;

import com.magufruit.capability.IMaguData;
import com.magufruit.capability.MaguCapabilityEvents;
import com.magufruit.capability.MaguDataProvider;
import com.magufruit.config.MaguConfig;
import com.magufruit.entity.MaguFakeDebrisEntity;
import com.magufruit.entity.MaguProjectileEntity;
import com.magufruit.entity.MaguPuddleEntity;
import com.magufruit.entity.MaguVfxEntity;
import com.magufruit.network.MaguEffectS2C;
import com.magufruit.network.MaguInputC2S;
import com.magufruit.network.MaguNetwork;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.List;
import java.util.UUID;

/**
 * Bo xu ly trung tam toan bo 8 ky nang Magu Magu no Mi + Core Heat + Magma Walker + Volcanic Immunity.
 */
public final class MaguSkillManager {
    public static final int CD_M1 = 16;   // x2 cooldown
    public static final int CD_Z = 200;   // 10.0s (x2)
    public static final int CD_X = 300;   // 15.0s (x2)
    public static final int CD_C = 380;   // 19.0s (x2)
    public static final int CD_G = 440;   // 22.0s (x2)
    public static final int CD_V = 560;   // 28.0s (x2)
    public static final int CD_R = 800;   // 40.0s (x2)
    public static final int CD_F = 160;   // 8.0s (x2)

    public static final int Z_MAX_CHARGE = 24;   // 1.2s
    public static final int C_HOLD_THRESHOLD = 8; // 0.4s
    public static final int SURGE_MAX_TICKS = 360; // 18.0s
    public static final int DOMAIN_CAST_DURATION = 32; // 1.6s gong tu luc & dam dat
    public static final int DOMAIN_PULL_DURATION = 28; // 1.4s hut toan bo ke dich vao tam truoc khi no xoay lua
    public static final int DOMAIN_DURATION = 240; // 12.0s

    private static final UUID SKIM_STEP_UUID = UUID.fromString("a37d22f0-1b6e-4f10-89cd-41d2e890ab77");

    private MaguSkillManager() {}

    public static void handleInput(ServerPlayer player, int action) {
        if (player.isSpectator() || !player.isAlive()) return;
        player.getCapability(MaguDataProvider.MAGU_DATA).ifPresent(data -> {
            if (!data.hasFruit()) return;
            if (data.isInvulnerableSkillState()) return;

            switch (action) {
                case MaguInputC2S.ACTION_M1 -> triggerM1(player, data);
                case MaguInputC2S.ACTION_Z_PRESS -> startChargeZ(player, data);
                case MaguInputC2S.ACTION_Z_RELEASE -> releaseChargeZ(player, data);
                case MaguInputC2S.ACTION_X_PRESS -> triggerVolcanicEruption(player, data);
                case MaguInputC2S.ACTION_C_PRESS -> startChargeC(player, data);
                case MaguInputC2S.ACTION_C_RELEASE -> releaseChargeC(player, data);
                case MaguInputC2S.ACTION_G_PRESS -> startMeigo(player, data);
                case MaguInputC2S.ACTION_V_PRESS -> startRyuseiKazan(player, data);
                case MaguInputC2S.ACTION_R_PRESS -> triggerOrDetonatePunkHazard(player, data);
                case MaguInputC2S.ACTION_F_TOGGLE -> toggleMagmaSurge(player, data);
                default -> {}
            }
            MaguCapabilityEvents.syncToAll(player);
        });
    }

    // =========================================================================
    // CORE HEAT & DOMAIN BUFF HELPERS
    // =========================================================================
    /**
     * COMBO MAGU — THERMAL IGNITION:
     * Muc tieu dang bi dot chay (hoac dung tren Vung Dung Nham) se nhan +20% sat thuong kich no nhiet!
     */
    public static float applyThermalIgnitionBonus(ServerLevel sl, LivingEntity target, float baseDamage) {
        if (target.isOnFire() || !sl.getEntitiesOfClass(MaguPuddleEntity.class, target.getBoundingBox().inflate(2.5)).isEmpty()) {
            MaguNetwork.sendNear(
                    new MaguEffectS2C(MaguEffectS2C.FX_THERMAL_IGNITION, target.getX(), target.getY() + 0.5, target.getZ(), 2.6F, 12),
                    sl, target.position(), 56.0
            );
            sl.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 0.9F, 1.35F);
            return baseDamage * 1.20F;
        }
        return baseDamage;
    }

    public static boolean isEnemyTarget(ServerPlayer caster, LivingEntity entity) {
        if (!entity.isAlive() || entity.getUUID().equals(caster.getUUID())) return false;
        if (entity instanceof TamableAnimal pet && caster.getUUID().equals(pet.getOwnerUUID())) return false;
        return true;
    }

    public static void addCoreHeat(ServerPlayer player, float delta) {
        float heatMult = MaguConfig.HEAT_GAIN_MULTIPLIER.get().floatValue();
        player.getCapability(MaguDataProvider.MAGU_DATA).ifPresent(data -> {
            if (!data.hasFruit()) return;
            data.setCoreHeat(data.getCoreHeat() + delta * heatMult);
            data.setCombatIdleTicks(0);
        });
    }

    public static boolean isInsideOwnDomain(ServerPlayer player, IMaguData data) {
        if (data.getDomainTicks() <= 0) return false;
        double dx = player.getX() - data.getDomainX();
        double dz = player.getZ() - data.getDomainZ();
        return (dx * dx + dz * dz) <= 26.0 * 26.0;
    }

    public static float getDamageMultiplier(ServerPlayer player) {
        float cfgMult = MaguConfig.DAMAGE_MULTIPLIER.get().floatValue();
        float domainMult = player.getCapability(MaguDataProvider.MAGU_DATA)
                .map(d -> isInsideOwnDomain(player, d) ? 1.25F : 1.0F)
                .orElse(1.0F);
        return cfgMult * domainMult;
    }

    private static int scaledCooldown(ServerPlayer player, IMaguData data, int baseTicks) {
        float cfgCd = MaguConfig.COOLDOWN_MULTIPLIER.get().floatValue();
        float domainFactor = isInsideOwnDomain(player, data) ? 0.70F : 1.0F;
        return Math.max(2, Math.round(baseTicks * cfgCd * domainFactor));
    }

    private static void dealArmorPiercingDamage(ServerLevel sl, ServerPlayer caster, LivingEntity target, float totalDmg, float pierceFraction) {
        // Phan xuyen giap 50% (magic/indirect bypass armor) + phan vat ly playerAttack
        float piercePart = totalDmg * pierceFraction;
        float normalPart = totalDmg - piercePart;
        target.invulnerableTime = 0;
        target.hurt(sl.damageSources().playerAttack(caster), normalPart);
        if (target.isAlive() && piercePart > 0.1F) {
            target.invulnerableTime = 0;
            target.hurt(sl.damageSources().indirectMagic(caster, caster), piercePart);
        }
    }

    // =========================================================================
    // 1. [M1] MAGMA KNUCKLE (Combo 4 nhip)
    // =========================================================================
    private static void triggerM1(ServerPlayer player, IMaguData data) {
        if (data.getCdM1() > 0 || data.getHoundPhase() > 0 || data.getMeigoPhase() > 0) return;

        ServerLevel sl = player.serverLevel();
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle().normalize();
        int step = data.getM1Combo();
        float mult = getDamageMultiplier(player);

        if (step == 0) {
            // Nhip 1: Dam thang tay phai (4.5 block) + vet chem ho quang cam-do
            hitCone(sl, player, eye, look, 4.8, 2.0, 6.0F * mult, 0.45, 2, 0, 4.0F);
            MaguNetwork.sendNear(new MaguEffectS2C(MaguEffectS2C.FX_MELEE_ARC, eye.x + look.x * 2.2, eye.y - 0.2, eye.z + look.z * 2.2, 2.2F, 7, player.getYRot()), sl, eye, 48.0);
            sl.playSound(null, eye.x, eye.y, eye.z, SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 0.85F, 0.9F);
            data.setM1Combo(1);
            data.setCdM1(CD_M1);
        } else if (step == 1) {
            // Nhip 2: Quat tay trai hat song nham thach ngang quet nhieu muc tieu
            hitCone(sl, player, eye, look, 5.2, 3.0, 6.8F * mult, 0.55, 3, 0, 4.5F);
            MaguNetwork.sendNear(new MaguEffectS2C(MaguEffectS2C.FX_MELEE_ARC, eye.x + look.x * 2.5, eye.y - 0.1, eye.z + look.z * 2.5, 3.1F, 8, player.getYRot() + 25F), sl, eye, 48.0);
            sl.sendParticles(ParticleTypes.FLAME, eye.x + look.x * 2.5, eye.y - 0.2, eye.z + look.z * 2.5, 20, 1.3, 0.3, 1.3, 0.08);
            sl.playSound(null, eye.x, eye.y, eye.z, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.1F, 0.75F);
            data.setM1Combo(2);
            data.setCdM1(CD_M1);
        } else if (step == 2) {
            // Nhip 3: Dam lien hoan hai tay hinh chu X boc lua, gay khung nhe
            hitCone(sl, player, eye, look, 5.2, 2.4, 8.0F * mult, 0.35, 3, 12, 5.0F);
            sl.sendParticles(ParticleTypes.LAVA, eye.x + look.x * 2.4, eye.y - 0.1, eye.z + look.z * 2.4, 18, 0.9, 0.6, 0.9, 0.14);
            sl.sendParticles(ParticleTypes.FLAME, eye.x + look.x * 2.4, eye.y - 0.1, eye.z + look.z * 2.4, 24, 0.8, 0.8, 0.8, 0.1);
            sl.playSound(null, eye.x, eye.y, eye.z, SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 1.0F, 0.85F);
            data.setM1Combo(3);
            data.setCdM1(CD_M1);
        } else {
            // Nhip 4 (Mini Dai Funka Finisher): Tay phai phong to gap 2, tam 9 block + day lui manh + vung dung nham nho 3.5s
            Vec3 end = eye.add(look.scale(9.0));
            MaguVfxEntity.spawn(sl, MaguVfxEntity.TYPE_MINI_DAI_FUNKA, eye.add(look.scale(1.0)), look, 9.0F, 1.12F, 12);
            hitCone(sl, player, eye, look, 9.5, 2.6, 11.5F * mult, 1.45, 4, 0, 7.0F);
            BlockPos g = findGround(sl, BlockPos.containing(end.x, end.y, end.z));
            Vec3 finPos = new Vec3(end.x, g.getY() + 1.03, end.z);
            VolcanicTerrainDestroyer.scorchVolcanicPatch(sl, finPos, 2.6, 1.1, 0.18F);
            MaguNetwork.sendNear(new MaguEffectS2C(MaguEffectS2C.FX_MAGMA_EXPLOSION, finPos.x, finPos.y, finPos.z, 3.8F, 15), sl, finPos, 64.0);
            MaguPuddleEntity.spawn(sl, player, finPos, 2.4F, 75, 2.0F);
            sl.playSound(null, finPos.x, finPos.y, finPos.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 1.3F, 0.90F);
            data.setM1Combo(0);
            data.setCdM1(CD_M1 + 6);
        }
        data.setM1ResetTicks(48);
    }

    // =========================================================================
    // 2. [Z] DAI FUNKA — GREAT ERUPTION (Tap: Magma Clap / Hold: Dai Phun Hoa)
    // =========================================================================
    private static void startChargeZ(ServerPlayer player, IMaguData data) {
        if (data.getCdZ() > 0 || data.getHoundPhase() > 0 || data.getMeigoPhase() > 0) return;
        data.setChargingSkill(IMaguData.CHARGE_Z);
        data.setChargeTicks(1);
    }

    private static void releaseChargeZ(ServerPlayer player, IMaguData data) {
        if (data.getChargingSkill() != IMaguData.CHARGE_Z) return;
        int held = data.getChargeTicks();
        data.setChargingSkill(IMaguData.CHARGE_NONE);
        data.setChargeTicks(0);
        data.setCdZ(scaledCooldown(player, data, CD_Z));

        ServerLevel sl = player.serverLevel();
        float mult = getDamageMultiplier(player);

        if (held < 8) {
            // TAP: Magma Clap — 2 ban tay dung nham vo kep + vu no lon & khoet ho tan du nui lua
            Vec3 aim = raycastPoint(sl, player, 16.0);
            MaguVfxEntity.spawn(sl, MaguVfxEntity.TYPE_MAGMA_CLAP, aim, player.getLookAngle(), 2.6F, 1.0F, 16);
            sl.playSound(null, aim.x, aim.y, aim.z, SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 1.4F, 0.55F);
            sl.playSound(null, aim.x, aim.y, aim.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 1.85F, 0.65F);
            sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, aim.x, aim.y + 0.6, aim.z, 2, 0.8, 0.6, 0.8, 0.0);
            sl.sendParticles(ParticleTypes.LAVA, aim.x, aim.y + 0.5, aim.z, 42, 1.8, 1.1, 1.8, 0.22);
            sl.sendParticles(ParticleTypes.FLAME, aim.x, aim.y + 0.5, aim.z, 65, 2.0, 1.3, 2.0, 0.16);
            sl.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, aim.x, aim.y + 1.0, aim.z, 24, 1.5, 1.6, 1.5, 0.05);
            MaguNetwork.sendNear(new MaguEffectS2C(MaguEffectS2C.FX_MAGMA_EXPLOSION, aim.x, aim.y, aim.z, 6.4F, 20), sl, aim, 88.0);

            VolcanicTerrainDestroyer.carveVolcanicCrater(sl, aim, 4.8, 1.8, 0.24F, 0.03F);

            AABB box = new AABB(aim, aim).inflate(5.2);
            for (LivingEntity t : sl.getEntitiesOfClass(LivingEntity.class, box, e -> e != player && e.isAlive())) {
                t.hurt(sl.damageSources().playerAttack(player), applyThermalIgnitionBonus(sl, t, 14.5F * mult));
                t.setSecondsOnFire(5);
                t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 32, 3));
                Vec3 pull = aim.subtract(t.position()).scale(0.45);
                t.setDeltaMovement(pull.x, 0.35, pull.z);
                t.hurtMarked = true;
                addCoreHeat(player, 7.0F);
            }
            BlockPos g = findGround(sl, BlockPos.containing(aim.x, aim.y + 1.0, aim.z));
            MaguPuddleEntity.spawn(sl, player, new Vec3(aim.x, g.getY() + 1.03, aim.z), 4.0F, 100, 2.2F);
        } else {
            // HOLD: Dai Phun Hoa chuan Akainu — nam dam bo gon dep nhung vu no cuc to 8.4-10.8 block!
            if (data.isSurgeActive()) stopMagmaSurge(player, data, true);
            float ratio = Math.min(1.0F, (held - 8) / (float) (Z_MAX_CHARGE - 8));
            Vec3 look = player.getLookAngle().normalize();
            Vec3 origin = player.getEyePosition().add(look.scale(1.5));
            double speed = 1.70 + ratio * 0.45;
            float fistScale = 1.14F + ratio * 0.34F;
            float blastRad = 8.4F + ratio * 2.4F;
            MaguProjectileEntity.spawn(sl, player, MaguProjectileEntity.TYPE_DAI_FUNKA,
                    origin, look.scale(speed), fistScale, 20.0F + ratio * 10.0F, blastRad, 24);
            sl.playSound(null, origin.x, origin.y, origin.z, SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 1.8F, 0.52F);
            sl.playSound(null, origin.x, origin.y, origin.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 1.3F, 0.78F);
        }
    }

    // =========================================================================
    // 3. [X] VOLCANIC ERUPTION (Dia Chan Nham Thach — Nut mach + 4 tru phun trao)
    // =========================================================================
    private static void triggerVolcanicEruption(ServerPlayer player, IMaguData data) {
        if (data.getCdX() > 0 || data.getEruptionTicks() > 0 || data.getHoundPhase() > 0 || data.getMeigoPhase() > 0) return;
        if (data.isSurgeActive()) stopMagmaSurge(player, data, true);

        ServerLevel sl = player.serverLevel();
        Vec3 look = player.getLookAngle();
        Vec3 horiz = new Vec3(look.x, 0, look.z);
        if (horiz.lengthSqr() < 1e-4) horiz = new Vec3(0, 0, 1);
        horiz = horiz.normalize();

        data.setCdX(scaledCooldown(player, data, CD_X));
        data.setEruptionOrigin(player.getX(), player.getY(), player.getZ(), horiz.x, horiz.z);
        data.setEruptionTicks(1);

        // Pha 1: Duong nut dia chat phat sang 18 block phia truoc (don sach co/hoa doc duong nut)
        for (int step = 2; step <= 18; step += 2) {
            VolcanicTerrainDestroyer.clearFoliageInRadius(sl, player.position().add(horiz.scale(step)), 2.2);
        }
        MaguVfxEntity.spawn(sl, MaguVfxEntity.TYPE_FISSURE_LINE,
                player.position().add(horiz.scale(1.5)).add(0, 0.05, 0), horiz, 18.0F, 1.4F, 36);
        sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BASALT_BREAK, SoundSource.PLAYERS, 1.8F, 0.55F);
        sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 1.1F, 0.5F);
        MaguNetwork.sendNear(new MaguEffectS2C(MaguEffectS2C.FX_CAMERA_SHAKE, player.getX(), player.getY(), player.getZ(), 0.9F, 10), sl, player.position(), 40.0);
    }

    private static void tickVolcanicEruption(ServerPlayer player, IMaguData data) {
        int t = data.getEruptionTicks();
        if (t <= 0) return;
        t++;
        data.setEruptionTicks(t);

        // Pha 2: 4 cot dung nham xoan phun trao tai ticks 8, 13, 18, 23 (cach nhau 4 block, cao 11 block)
        if (t == 8 || t == 13 || t == 18 || t == 23) {
            int idx = (t - 8) / 5; // 0..3
            ServerLevel sl = player.serverLevel();
            double dist = 4.0 + idx * 4.2;
            double px = data.getEruptionStartX() + data.getEruptionDirX() * dist;
            double pz = data.getEruptionStartZ() + data.getEruptionDirZ() * dist;
            BlockPos g = findGround(sl, BlockPos.containing(px, data.getEruptionStartY() + 2.0, pz));
            Vec3 pillarPos = new Vec3(px, g.getY() + 1.0, pz);

            float height = 9.5F + idx * 0.8F;
            VolcanicTerrainDestroyer.carveVolcanicCrater(sl, pillarPos, 3.8, 1.9, 0.24F, 0.03F);
            MaguVfxEntity.spawn(sl, MaguVfxEntity.TYPE_VOLCANO_PILLAR, pillarPos, new Vec3(0, 1, 0), 3.0F, height, 28);
            MaguPuddleEntity.spawn(sl, player, pillarPos.add(0, 0.03, 0), 3.6F, 115, 2.4F);

            sl.playSound(null, pillarPos.x, pillarPos.y, pillarPos.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 1.5F, 0.65F);
            sl.sendParticles(ParticleTypes.LAVA, pillarPos.x, pillarPos.y + 3.0, pillarPos.z, 24, 1.3, 3.5, 1.3, 0.18);
            sl.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, pillarPos.x, pillarPos.y + 5.0, pillarPos.z, 18, 1.2, 3.0, 1.2, 0.05);
            MaguNetwork.sendNear(new MaguEffectS2C(MaguEffectS2C.FX_CAMERA_SHAKE, pillarPos.x, pillarPos.y, pillarPos.z, 0.85F, 8), sl, pillarPos, 48.0);

            // Mua da bazan gia ban len tu tru
            for (int i = 0; i < 6; i++) {
                double ang = sl.random.nextDouble() * Math.PI * 2.0;
                Vec3 dv = new Vec3(Math.cos(ang) * 0.35, 0.75 + sl.random.nextDouble() * 0.45, Math.sin(ang) * 0.35);
                MaguFakeDebrisEntity.spawnDebris(sl, pillarPos.add(0, 1.2, 0), dv, Blocks.BASALT.defaultBlockState(), 0.7F, 44);
            }

            float dmg = 11.5F * getDamageMultiplier(player);
            // COMBO [X] + Vung Dung Nham co san: Kich no phun trao phu cac vung dung nham trong 6 block!
            for (MaguPuddleEntity pud : sl.getEntitiesOfClass(MaguPuddleEntity.class, new AABB(pillarPos, pillarPos).inflate(6.0, 2.0, 6.0))) {
                if (pud.getAgeTicks() > 6 && player.getUUID().equals(pud.getOwnerUuid())) {
                    MaguNetwork.sendNear(new MaguEffectS2C(MaguEffectS2C.FX_THERMAL_IGNITION, pud.getX(), pud.getY() + 0.2, pud.getZ(), 3.2F, 14), sl, pud.position(), 64.0);
                    sl.sendParticles(ParticleTypes.LAVA, pud.getX(), pud.getY() + 1.0, pud.getZ(), 14, 0.9, 1.5, 0.9, 0.2);
                    pud.setAgeTicks(Math.max(0, pud.getAgeTicks() - 35)); // Keo dai thoi gian ton tai vung dung nham
                }
            }

            AABB box = new AABB(pillarPos.x - 3.2, pillarPos.y - 1.0, pillarPos.z - 3.2,
                    pillarPos.x + 3.2, pillarPos.y + height, pillarPos.z + 3.2);
            for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, box, en -> en != player && en.isAlive())) {
                e.invulnerableTime = 0;
                e.hurt(sl.damageSources().playerAttack(player), dmg);
                e.setSecondsOnFire(5);
                e.setDeltaMovement(e.getDeltaMovement().x * 0.3, 1.15, e.getDeltaMovement().z * 0.3);
                e.hurtMarked = true;
                addCoreHeat(player, 5.5F);
            }
        }
        if (t >= 30) {
            data.setEruptionTicks(0);
        }
    }

    // =========================================================================
    // 4. [C] INUGAMI GUREN (Tap: Phong Dau Cho / Hold: Lao Ngoam Keo Le & No)
    // =========================================================================
    private static void startChargeC(ServerPlayer player, IMaguData data) {
        if (data.getCdC() > 0 || data.getHoundPhase() > 0 || data.getMeigoPhase() > 0) return;
        data.setChargingSkill(IMaguData.CHARGE_C);
        data.setChargeTicks(1);
    }

    private static void releaseChargeC(ServerPlayer player, IMaguData data) {
        if (data.getChargingSkill() != IMaguData.CHARGE_C) return;
        int held = data.getChargeTicks();
        data.setChargingSkill(IMaguData.CHARGE_NONE);
        data.setChargeTicks(0);
        data.setCdC(scaledCooldown(player, data, CD_C));

        ServerLevel sl = player.serverLevel();
        if (held < C_HOLD_THRESHOLD) {
            // TAP: Phong Dau Cho Soi Dung Nham tam xa 24 block
            Vec3 look = player.getLookAngle().normalize();
            Vec3 origin = player.getEyePosition().add(look.scale(1.5));
            MaguProjectileEntity.spawn(sl, player, MaguProjectileEntity.TYPE_INUGAMI_HOUND,
                    origin, look.scale(0.95), 2.85F, 18.0F, 7.5F, 38);
            sl.playSound(null, origin.x, origin.y, origin.z, SoundEvents.WOLF_GROWL, SoundSource.PLAYERS, 1.5F, 0.55F);
            sl.playSound(null, origin.x, origin.y, origin.z, SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 1.4F, 0.65F);
        } else {
            // HOLD: Lao Ngoam Keo Le & Kep No
            if (data.isSurgeActive()) stopMagmaSurge(player, data, true);
            data.setHoundPhase(1);
            data.setHoundTicks(0);
            data.setHoundTargetId(-1);
            sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.WOLF_GROWL, SoundSource.PLAYERS, 1.8F, 0.45F);
        }
    }

    private static void tickInugamiHold(ServerPlayer player, IMaguData data) {
        int phase = data.getHoundPhase();
        if (phase <= 0) return;

        ServerLevel sl = player.serverLevel();
        int ticks = data.getHoundTicks() + 1;
        data.setHoundTicks(ticks);

        Vec3 look = player.getLookAngle();
        Vec3 horiz = new Vec3(look.x, 0, look.z);
        if (horiz.lengthSqr() < 1e-4) horiz = new Vec3(0, 0, 1);
        horiz = horiz.normalize();

        // Pha 1 (0..22 ticks / 1.1s): Lao vot boc trong Dau Cho Soi Dung Nham Khong Lo de nhin ro uy luc
        if (phase == 1) {
            player.setDeltaMovement(horiz.x * 1.12, Math.max(player.getDeltaMovement().y, -0.05), horiz.z * 1.12);
            player.hurtMarked = true;
            player.fallDistance = 0;
            sl.sendParticles(ParticleTypes.FLAME, player.getX(), player.getY() + 1.4, player.getZ(), 14, 1.1, 0.9, 1.1, 0.08);
            sl.sendParticles(ParticleTypes.LAVA, player.getX(), player.getY() + 1.2, player.getZ(), 6, 0.9, 0.7, 0.9, 0.12);
            sl.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, player.getX(), player.getY() + 1.0, player.getZ(), 6, 0.8, 0.6, 0.8, 0.03);

            AABB hitBox = player.getBoundingBox().inflate(2.2);
            List<LivingEntity> hits = sl.getEntitiesOfClass(LivingEntity.class, hitBox, e -> e != player && e.isAlive());
            if (!hits.isEmpty()) {
                LivingEntity target = hits.get(0);
                data.setHoundPhase(2);
                data.setHoundTicks(22);
                data.setHoundTargetId(target.getId());
                sl.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.WOLF_GROWL, SoundSource.PLAYERS, 2.0F, 0.35F);
                MaguCapabilityEvents.syncToAll(player);
                return;
            }
            if (ticks >= 22) {
                // Khong ngoam trung ai van nan lai ham soi gam no cuoi tam trong 16 tick
                MaguVfxEntity.spawn(sl, MaguVfxEntity.TYPE_HOUND_CHOMP,
                        player.position().add(horiz.scale(2.8)).add(0, 1.4, 0), horiz, 3.1F, 1.0F, 18);
                data.setHoundPhase(0);
                data.setHoundTicks(0);
                MaguCapabilityEvents.syncToAll(player);
            }
            return;
        }

        // Pha 2 (22..52 ticks / 1.5s): Ham Soi Khong Lo ngoam chat muc tieu (True Stun) + Caster I-frame, keo le qua bien lua
        if (phase == 2) {
            player.setDeltaMovement(horiz.x * 0.48, Math.max(player.getDeltaMovement().y, -0.08), horiz.z * 0.48);
            player.hurtMarked = true;
            player.fallDistance = 0;

            Entity raw = sl.getEntity(data.getHoundTargetId());
            LivingEntity target = (raw instanceof LivingEntity le && le.isAlive()) ? le : null;
            Vec3 jawPos = player.position().add(horiz.scale(3.1)).add(0, 0.45, 0);

            if (target != null) {
                target.setDeltaMovement(Vec3.ZERO);
                target.teleportTo(jawPos.x, jawPos.y, jawPos.z);
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 14, 10, false, false));

                // 5-6 hit nghien nong lien thanh trong ham soi
                if (ticks % 5 == 0) {
                    target.invulnerableTime = 0;
                    target.hurt(sl.damageSources().playerAttack(player), 3.4F * getDamageMultiplier(player));
                    target.setSecondsOnFire(4);
                    addCoreHeat(player, 3.0F);
                    sl.sendParticles(ParticleTypes.LAVA, jawPos.x, jawPos.y + 0.8, jawPos.z, 14, 0.7, 0.6, 0.7, 0.14);
                }
            }

            if (ticks % 6 == 0) {
                BlockPos g = findGround(sl, player.blockPosition());
                Vec3 trailPos = new Vec3(player.getX(), g.getY() + 1.03, player.getZ());
                VolcanicTerrainDestroyer.scorchVolcanicPatch(sl, trailPos, 2.3, 1.0, 0.20F);
                MaguPuddleEntity.spawn(sl, player, trailPos, 2.5F, 80, 1.8F);
            }

            if (ticks >= 52) {
                // Chuyen sang Pha 3: Phong ruc vang trang truoc khi no (0.65s)
                data.setHoundPhase(3);
                sl.playSound(null, jawPos.x, jawPos.y, jawPos.z, SoundEvents.WOLF_GROWL, SoundSource.PLAYERS, 2.2F, 0.30F);
                MaguCapabilityEvents.syncToAll(player);
            }
            return;
        }

        // Pha 3 (52..65 ticks / 0.65s): Dau Soi Khong Lo phong cuc dai ruc vang trang roi PHAT NO CHAN DONG!
        if (phase == 3) {
            player.setDeltaMovement(Vec3.ZERO);
            player.hurtMarked = true;
            Entity raw = sl.getEntity(data.getHoundTargetId());
            LivingEntity target = (raw instanceof LivingEntity le && le.isAlive()) ? le : null;
            Vec3 blastPos = player.position().add(horiz.scale(3.2)).add(0, 0.55, 0);

            if (target != null) {
                target.setDeltaMovement(Vec3.ZERO);
                target.teleportTo(blastPos.x, blastPos.y, blastPos.z);
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 14, 10, false, false));
            }
            sl.sendParticles(ParticleTypes.LAVA, blastPos.x, blastPos.y + 1.0, blastPos.z, 10, 1.2, 1.0, 1.2, 0.16);

            if (ticks >= 65) {
                boolean hakiEmpowered = data.getCoreHeat() >= 100.0F;
                float mult = getDamageMultiplier(player);

                sl.playSound(null, blastPos.x, blastPos.y, blastPos.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 2.4F, 0.50F);
                sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, blastPos.x, blastPos.y + 0.6, blastPos.z, 3, 1.2, 0.8, 1.2, 0.0);
                sl.sendParticles(ParticleTypes.LAVA, blastPos.x, blastPos.y + 0.8, blastPos.z, 55, 2.8, 1.4, 2.8, 0.28);
                MaguNetwork.sendNear(new MaguEffectS2C(MaguEffectS2C.FX_MAGMA_EXPLOSION, blastPos.x, blastPos.y, blastPos.z, 9.5F, 28), sl, blastPos, 108.0);

                if (hakiEmpowered) {
                    MaguNetwork.sendNear(new MaguEffectS2C(MaguEffectS2C.FX_CONQUEROR_HAKI, blastPos.x, blastPos.y + 0.8, blastPos.z, 14.5F, 26), sl, blastPos, 112.0);
                    sl.playSound(null, blastPos.x, blastPos.y, blastPos.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 1.8F, 0.65F);
                }

                VolcanicTerrainDestroyer.carveVolcanicCrater(sl, blastPos, hakiEmpowered ? 8.5 : 7.0, 2.7, 0.28F, 0.05F);
                BlockPos g = findGround(sl, BlockPos.containing(blastPos.x, blastPos.y + 1.0, blastPos.z));
                // Bung vot cot phun trao nhung nham khong lo + nan lai ham soi gam no!
                MaguVfxEntity.spawn(sl, MaguVfxEntity.TYPE_VOLCANO_PILLAR,
                        new Vec3(blastPos.x, g.getY() + 1.0, blastPos.z), new Vec3(0, 1, 0), 4.8F, 15.5F, 28);
                MaguPuddleEntity.spawn(sl, player, new Vec3(blastPos.x, g.getY() + 1.03, blastPos.z), 7.6F, 130, 2.6F);

                AABB aoe = new AABB(blastPos, blastPos).inflate(hakiEmpowered ? 10.0 : 8.5);
                for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, aoe, en -> isEnemyTarget(player, en))) {
                    float dmg = applyThermalIgnitionBonus(sl, e, ((e == target) ? 23.0F : 14.0F) * mult * (hakiEmpowered ? 1.25F : 1.0F));
                    e.invulnerableTime = 0;
                    e.hurt(sl.damageSources().playerAttack(player), dmg);
                    e.setSecondsOnFire(7);
                    Vec3 out = e.position().subtract(blastPos);
                    if (out.lengthSqr() < 0.05) out = horiz;
                    // Hat tung cuc cao len khong trung giua cot phun trao dung nham!
                    e.setDeltaMovement(out.normalize().scale(1.95).add(0, 1.48, 0));
                    e.hurtMarked = true;
                    addCoreHeat(player, 6.0F);
                }

                data.setHoundPhase(0);
                data.setHoundTicks(0);
                data.setHoundTargetId(-1);
                MaguCapabilityEvents.syncToAll(player);
            }
        }
    }

    // =========================================================================
    // 5. [G] MEIGO: HELL HOUND — CONQUEROR'S INFUSION (HAKI BA VUONG)
    // =========================================================================
    private static void startMeigo(ServerPlayer player, IMaguData data) {
        if (data.getCdG() > 0 || data.getMeigoPhase() > 0 || data.getHoundPhase() > 0) return;
        if (data.isSurgeActive()) stopMagmaSurge(player, data, true);

        data.setCdG(scaledCooldown(player, data, CD_G));
        data.setMeigoPhase(1);
        data.setMeigoTicks(0);
        data.setMeigoTargetId(-1);

        ServerLevel sl = player.serverLevel();
        sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 1.5F, 0.65F);
        sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BLAZE_AMBIENT, SoundSource.PLAYERS, 1.2F, 0.6F);
    }

    private static void tickMeigo(ServerPlayer player, IMaguData data) {
        int phase = data.getMeigoPhase();
        if (phase <= 0) return;

        ServerLevel sl = player.serverLevel();
        int ticks = data.getMeigoTicks() + 1;
        data.setMeigoTicks(ticks);

        // Pha 1 (0..7 ticks / 0.35s): Nen nhiet & boc set Haki Ba Vuong quanh tay phai
        if (phase == 1) {
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 4, 3, false, false));
            sl.sendParticles(ParticleTypes.LAVA, player.getX(), player.getY() + 1.2, player.getZ(), 6, 0.4, 0.4, 0.4, 0.08);
            if (ticks >= 7) {
                data.setMeigoPhase(2);
                MaguCapabilityEvents.syncToAll(player);
                sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.TRIDENT_RIPTIDE_3, SoundSource.PLAYERS, 1.3F, 0.7F);
            }
            return;
        }

        // Pha 2 (7..14 ticks / 0.35s - 0.7s): Luot chop nhoang 13 block (tu dong bam doc len troi don muc tieu dang chay sau [C]!)
        if (phase == 2) {
            final Vec3 lookDir = player.getLookAngle().normalize();
            Vec3 dashDir = lookDir;
            AABB airScan = player.getBoundingBox().inflate(14.0, 10.0, 14.0);
            List<LivingEntity> burningAir = sl.getEntitiesOfClass(LivingEntity.class, airScan,
                    en -> isEnemyTarget(player, en) && en.isOnFire() && !en.onGround()
                            && en.position().subtract(player.getEyePosition()).normalize().dot(lookDir) > 0.65);
            if (!burningAir.isEmpty()) {
                dashDir = burningAir.get(0).position().add(0, 0.6, 0).subtract(player.getEyePosition()).normalize();
            }
            player.setDeltaMovement(dashDir.x * 1.98, Math.max(-0.35, dashDir.y * 1.35), dashDir.z * 1.98);
            player.hurtMarked = true;
            player.fallDistance = 0;

            AABB box = player.getBoundingBox().inflate(1.65);
            List<LivingEntity> hits = sl.getEntitiesOfClass(LivingEntity.class, box,
                    e -> e.isAlive() && !e.getUUID().equals(player.getUUID()));
            if (!hits.isEmpty() || ticks >= 14) {
                LivingEntity primary = hits.isEmpty() ? null : hits.get(0);
                data.setMeigoPhase(3);
                data.setMeigoTicks(14);
                data.setMeigoTargetId(primary != null ? primary.getId() : -1);
                player.setDeltaMovement(Vec3.ZERO);
                player.hurtMarked = true;
                MaguCapabilityEvents.syncToAll(player);
            }
            return;
        }

        // Pha 3 (14..21 ticks): Hitstop 0.35s (khoa cung + I-frame) -> Bung no Haki Ba Vuong cuc dai!
        if (phase == 3) {
            player.setDeltaMovement(Vec3.ZERO);
            Entity raw = sl.getEntity(data.getMeigoTargetId());
            LivingEntity primary = (raw instanceof LivingEntity le && le.isAlive()) ? le : null;
            if (primary != null) {
                Vec3 inFront = player.position().add(player.getLookAngle().normalize().scale(1.9));
                primary.teleportTo(inFront.x, player.getY(), inFront.z);
                primary.setDeltaMovement(Vec3.ZERO);
                primary.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 10, 10, false, false));
            }

            if (ticks >= 21) {
                Vec3 impactPos = primary != null
                        ? primary.position().add(0, primary.getBbHeight() * 0.55, 0)
                        : player.getEyePosition().add(player.getLookAngle().normalize().scale(2.2));
                boolean empowered = data.getCoreHeat() >= 100.0F;
                float mult = getDamageMultiplier(player) * (empowered ? 1.25F : 1.0F);
                float hakiRadius = empowered ? 16.0F : 13.0F;

                // Sat thuong cuc lon xuyen 50% giap len muc tieu chinh
                if (primary != null) {
                    dealArmorPiercingDamage(sl, player, primary, applyThermalIgnitionBonus(sl, primary, 28.0F * mult), 0.50F);
                    primary.setSecondsOnFire(7);
                    primary.setDeltaMovement(player.getLookAngle().normalize().scale(2.2).add(0, 0.75, 0));
                    primary.hurtMarked = true;
                    addCoreHeat(player, 14.0F);
                }

                // Song ap luc day vang & choang 1.2s toan bo mob khac trong ban kinh 12 block (CHỈ miễn casterUuid)
                AABB aoe = new AABB(impactPos, impactPos).inflate(empowered ? 14.5 : 12.0);
                for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, aoe,
                        en -> isEnemyTarget(player, en))) {
                    if (e != primary) {
                        dealArmorPiercingDamage(sl, player, e, 12.0F * mult, 0.50F);
                        e.setSecondsOnFire(4);
                        e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 24, 6));
                        Vec3 push = e.position().subtract(impactPos);
                        if (push.lengthSqr() < 0.05) push = new Vec3(0.5, 0, 0.5);
                        e.setDeltaMovement(push.normalize().scale(1.9).add(0, 0.65, 0));
                        e.hurtMarked = true;
                        addCoreHeat(player, 4.0F);
                    }
                }

                VolcanicTerrainDestroyer.carveVolcanicCrater(sl, impactPos, empowered ? 7.5 : 5.8, 2.4, 0.26F, 0.04F);
                // ConquerorHakiBurstRenderer chuan 100% + Anime Impact Frame + Camera Shake + Sam ren Haki
                MaguNetwork.sendNear(
                        new MaguEffectS2C(MaguEffectS2C.FX_CONQUEROR_HAKI, impactPos.x, impactPos.y, impactPos.z, hakiRadius, 28),
                        sl, impactPos, 128.0
                );
                sl.playSound(null, impactPos.x, impactPos.y, impactPos.z, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 2.2F, 0.55F);
                sl.playSound(null, impactPos.x, impactPos.y, impactPos.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 2.0F, 0.65F);
                sl.playSound(null, impactPos.x, impactPos.y, impactPos.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 1.8F, 0.5F);
                sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, impactPos.x, impactPos.y, impactPos.z, 2, 0.6, 0.6, 0.6, 0.0);
                sl.sendParticles(ParticleTypes.LAVA, impactPos.x, impactPos.y, impactPos.z, 35, 1.8, 1.2, 1.8, 0.25);

                data.setMeigoPhase(0);
                data.setMeigoTicks(0);
                data.setMeigoTargetId(-1);
                MaguCapabilityEvents.syncToAll(player);
            }
        }
    }

    // =========================================================================
    // 6. [V] RYUSEI KAZAN — VOLCANIC STORM (Mua 20 Nam Dam Dung Nham)
    // =========================================================================
    private static void startRyuseiKazan(ServerPlayer player, IMaguData data) {
        if (data.getCdV() > 0 || data.getStormTicks() > 0 || data.getHoundPhase() > 0 || data.getMeigoPhase() > 0) return;

        ServerLevel sl = player.serverLevel();
        Vec3 aim = raycastPoint(sl, player, 28.0);
        BlockPos g = findGround(sl, BlockPos.containing(aim.x, aim.y, aim.z));

        data.setCdV(scaledCooldown(player, data, CD_V));
        data.setStormTicks(1);
        data.setStormDrops(0);
        data.setStormCenter(aim.x, g.getY() + 1.0, aim.z);

        // Nhuom bau troi nui lua nhe trong suot thoi gian mua roi
        MaguNetwork.sendNear(
                new MaguEffectS2C(MaguEffectS2C.FX_VOLCANIC_SKY, aim.x, g.getY(), aim.z, 0.45F, 125),
                sl, aim, 112.0
        );
        sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.WITHER_SPAWN, SoundSource.PLAYERS, 0.7F, 0.6F);
    }

    private static void tickRyuseiKazan(ServerPlayer player, IMaguData data) {
        int t = data.getStormTicks();
        if (t <= 0) return;
        ServerLevel sl = player.serverLevel();
        t++;
        data.setStormTicks(t);

        // Pha 1 (ticks 1..20): Xa nam dam len troi + khoi den boc thang
        if (t <= 20) {
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 6, 3, false, false));
            if (t % 4 == 0) {
                sl.sendParticles(ParticleTypes.LAVA, player.getX(), player.getY() + 2.4, player.getZ(), 12, 0.8, 1.5, 0.8, 0.35);
                sl.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, player.getX(), player.getY() + 3.0, player.getZ(), 10, 0.7, 2.0, 0.7, 0.12);
                sl.playSound(null, player.getX(), player.getY() + 2.0, player.getZ(), SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 1.2F, 0.65F);
            }
            return;
        }

        // Bam muot cham theo huong nhin cua Caster
        Vec3 aim = raycastPoint(sl, player, 28.0);
        Vec3 cur = new Vec3(data.getStormX(), data.getStormY(), data.getStormZ());
        Vec3 next = cur.lerp(aim, 0.08);
        BlockPos g = findGround(sl, BlockPos.containing(next.x, next.y + 4.0, next.z));
        Vec3 center = new Vec3(next.x, g.getY() + 1.0, next.z);
        data.setStormCenter(center.x, center.y, center.z);

        // Pha 2 (ticks 21..104): 20 cu roi nam dam dung nham moi 4 tick
        if (t <= 104 && (t - 21) % 4 == 0 && data.getStormDrops() < 20) {
            double ang = sl.random.nextDouble() * Math.PI * 2.0;
            double rad = Math.sqrt(sl.random.nextDouble()) * 13.5;
            double tx = center.x + Math.cos(ang) * rad;
            double tz = center.z + Math.sin(ang) * rad;
            BlockPos tg = findGround(sl, BlockPos.containing(tx, center.y + 6.0, tz));
            Vec3 targetPos = new Vec3(tx, tg.getY() + 1.02, tz);

            // Vong tron nut do canh bao tren mat dat
            MaguNetwork.sendNear(
                    new MaguEffectS2C(MaguEffectS2C.FX_WARNING_RING, targetPos.x, targetPos.y, targetPos.z, 3.6F, 14),
                    sl, targetPos, 96.0
            );

            // Nam dam dung nham lao cheo tu bau troi giang thang xuong
            Vec3 spawnPos = targetPos.add((sl.random.nextDouble() - 0.5) * 8.0, 24.0, (sl.random.nextDouble() - 0.5) * 8.0);
            Vec3 vel = targetPos.subtract(spawnPos).normalize().scale(1.95);
            MaguProjectileEntity.spawn(sl, player, MaguProjectileEntity.TYPE_RYUSEI_METEOR,
                    spawnPos, vel, 1.35F, 9.5F, 4.4F, 26);
            data.setStormDrops(data.getStormDrops() + 1);
        }

        // Pha 3 (tick 108): Sieu Nam Dam Ket Lieu to gap 2.5x giang thang tam
        if (t == 108) {
            MaguNetwork.sendNear(
                    new MaguEffectS2C(MaguEffectS2C.FX_WARNING_RING, center.x, center.y, center.z, 7.2F, 18),
                    sl, center, 112.0
            );
            Vec3 spawnPos = center.add(2.0, 28.0, 2.0);
            Vec3 vel = center.subtract(spawnPos).normalize().scale(2.15);
            MaguProjectileEntity.spawn(sl, player, MaguProjectileEntity.TYPE_RYUSEI_MEGA,
                    spawnPos, vel, 2.6F, 24.0F, 8.5F, 28);
            sl.playSound(null, center.x, center.y + 10.0, center.z, SoundEvents.WITHER_SHOOT, SoundSource.PLAYERS, 2.0F, 0.5F);
        }

        if (t >= 120) {
            data.setStormTicks(0);
            data.setStormDrops(0);
            MaguCapabilityEvents.syncToAll(player);
        }
    }

    // =========================================================================
    // 7. [R] PUNK HAZARD: MOLTEN AWAKENING (ULTIMATE — Core Heat 100%)
    // =========================================================================
    private static void triggerOrDetonatePunkHazard(ServerPlayer player, IMaguData data) {
        if (data.getDomainCastTicks() > 0 || data.getDomainPullTicks() > 0) return;
        // Bam R lan 2 khi lanh dia dang hoat dong -> Bat dau ngay Pha Hut Toan Bo Ke Dich vao tam roi No Xoay Lua!
        if (data.getDomainTicks() > 0) {
            startPunkHazardPull(player, data);
            return;
        }
        if (data.getCdR() > 0 || data.getCoreHeat() < 100.0F || data.getDomainTicks() > 0) return;
        if (data.isSurgeActive()) stopMagmaSurge(player, data, true);

        ServerLevel sl = player.serverLevel();
        BlockPos g = findGround(sl, player.blockPosition());
        Vec3 center = new Vec3(player.getX(), g.getY() + 1.0, player.getZ());

        // Bat dau PHA 0: GONG TU LUC & DAM DAT THI TRIEN ULTIMATE (32 ticks = 1.6 giay)
        data.setCoreHeat(0.0F);
        data.setCdR(Math.max(20, Math.round(CD_R * MaguConfig.COOLDOWN_MULTIPLIER.get().floatValue())));
        data.setDomainCenter(center.x, center.y, center.z);
        data.setDomainCastTicks(1);

        // Bau troi bat dau toi do ngay luc gong tu luc + tieng tim dap Haki & am thanh nen luc
        MaguNetwork.sendNear(
                new MaguEffectS2C(MaguEffectS2C.FX_VOLCANIC_SKY, center.x, center.y, center.z, 0.85F, DOMAIN_CAST_DURATION + DOMAIN_DURATION + 35),
                sl, center, 144.0
        );
        sl.playSound(null, center.x, center.y, center.z, SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 2.2F, 0.55F);
        sl.playSound(null, center.x, center.y, center.z, SoundEvents.WITHER_SPAWN, SoundSource.PLAYERS, 1.1F, 0.50F);
    }

    /**
     * Pha Gong Tu Luc & Nen 2 Tay Xuong Dat cua Ultimate [R] Punk Hazard (32 ticks):
     *  - Ticks 1..20 : Caster lo lung nhe (+0.85 block), gong 2 tay boc dung nham & set Haki Ba Vuong,
     *                  hut hat lua + tro + rung camera tang dan, ap dao ke dich xung quanh.
     *  - Ticks 21..31: Caster ha xuong dam manh 2 nam dam dung nham xuong mat dat.
     *  - Tick 32     : SAN BANG TOAN BO BAN KINH 23 BLOCK THANH 1 MAT PHANG NHUNG NHAM + KICH HOAT LANH DIA!
     */
    private static void tickPunkHazardCast(ServerPlayer player, IMaguData data) {
        int ct = data.getDomainCastTicks();
        if (ct <= 0) return;

        ServerLevel sl = player.serverLevel();
        ct++;
        data.setDomainCastTicks(ct);

        Vec3 center = new Vec3(data.getDomainX(), data.getDomainY(), data.getDomainZ());
        player.fallDistance = 0;

        if (ct <= 20) {
            // Gong tu luc: nang nhe nguoi choi len (+0.85 block) tao than thai Do Doc
            double lift = Math.sin((ct / 20.0) * (Math.PI * 0.5)) * 0.85;
            player.setDeltaMovement(Vec3.ZERO);
            player.teleportTo(center.x, center.y + lift, center.z);

            // Hat dung nham, lua & tro cuon xoay quanh nguoi luc gong
            double ang = ct * 0.65;
            for (int k = 0; k < 3; k++) {
                double a = ang + k * 2.094;
                double rad = 2.8 - (ct / 20.0) * 1.6;
                sl.sendParticles(ParticleTypes.LAVA, center.x + Math.cos(a) * rad, center.y + 0.5 + lift, center.z + Math.sin(a) * rad, 2, 0.15, 0.3, 0.15, 0.08);
                sl.sendParticles(ParticleTypes.FLAME, center.x + Math.cos(a) * rad, center.y + 0.4 + lift, center.z + Math.sin(a) * rad, 4, 0.2, 0.4, 0.2, 0.06);
                sl.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, center.x + Math.cos(a) * (rad + 0.6), center.y + 0.3, center.z + Math.sin(a) * (rad + 0.6), 2, 0.2, 0.2, 0.2, 0.02);
            }
            if (ct % 6 == 0) {
                MaguNetwork.sendNear(new MaguEffectS2C(MaguEffectS2C.FX_CAMERA_SHAKE, center.x, center.y, center.z, 0.55F + ct * 0.035F, 8), sl, center, 64.0);
                sl.playSound(null, center.x, center.y, center.z, SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 1.3F, 0.50F + ct * 0.015F);
            }
            if (ct == 12) {
                sl.playSound(null, center.x, center.y, center.z, SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 2.4F, 0.72F);
            }
        } else if (ct < DOMAIN_CAST_DURATION) {
            // Ticks 21..31: Lao xuong dam manh 2 tay dung nham xuong mat dat!
            double dropProg = (ct - 20) / 11.0;
            double lift = (1.0 - dropProg * dropProg) * 0.85;
            player.setDeltaMovement(Vec3.ZERO);
            player.teleportTo(center.x, center.y + lift, center.z);
            sl.sendParticles(ParticleTypes.FLAME, center.x, center.y + 0.5, center.z, 12, 0.9, 0.4, 0.9, 0.15);
            if (ct == 22) {
                sl.playSound(null, center.x, center.y, center.z, SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 1.6F, 0.45F);
            }
        } else {
            // TICK 32: CU DAM CHAM DAT -> SAN BANG TOAN BO MAT PHANG 23 BLOCK + BUNG NO LANH DIA PUNK HAZARD!
            player.setDeltaMovement(Vec3.ZERO);
            player.teleportTo(center.x, center.y, center.z);
            data.setDomainCastTicks(0);
            data.setDomainTicks(1);

            // 1. SAN BANG TOAN BO BLOCK XUNG QUANH THANH 1 MAT PHANG NHUNG NHAM & DA NUI LUA TUYET DEP!
            VolcanicTerrainDestroyer.flattenVolcanicArena(sl, center, 23.0);

            // 2. Song Haki Ba Vuong cuc dai ban kinh 25 block + Vu no dung nham trung tam + Bau troi tan the
            MaguNetwork.sendNear(
                    new MaguEffectS2C(MaguEffectS2C.FX_VOLCANIC_SKY, center.x, center.y, center.z, 1.0F, DOMAIN_DURATION + 30),
                    sl, center, 160.0
            );
            MaguNetwork.sendNear(
                    new MaguEffectS2C(MaguEffectS2C.FX_CONQUEROR_HAKI, center.x, center.y + 1.2, center.z, 25.0F, 36),
                    sl, center, 160.0
            );
            MaguNetwork.sendNear(
                    new MaguEffectS2C(MaguEffectS2C.FX_MAGMA_EXPLOSION, center.x, center.y + 0.5, center.z, 11.0F, 26),
                    sl, center, 160.0
            );

            sl.playSound(null, center.x, center.y, center.z, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 2.8F, 0.42F);
            sl.playSound(null, center.x, center.y, center.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 2.6F, 0.52F);
            sl.playSound(null, center.x, center.y, center.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 2.6F, 0.45F);
            sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, center.x, center.y + 1.2, center.z, 6, 4.0, 1.0, 4.0, 0.0);
            sl.sendParticles(ParticleTypes.LAVA, center.x, center.y + 1.5, center.z, 85, 6.0, 2.5, 6.0, 0.30);

            // Sat thuong khoi dau + lam cham cuc manh toan bo ke dich trong ban kinh 24 block (tru casterUuid)
            AABB initBox = new AABB(center, center).inflate(24.0, 16.0, 24.0);
            for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, initBox,
                    en -> isEnemyTarget(player, en))) {
                dealArmorPiercingDamage(sl, player, e, 18.0F * getDamageMultiplier(player), 0.45F);
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 65, 4));
                e.setSecondsOnFire(6);
                Vec3 out = e.position().subtract(center);
                if (out.lengthSqr() < 0.05) out = new Vec3(0.4, 0, 0.4);
                e.setDeltaMovement(out.normalize().scale(1.4).add(0, 0.85, 0));
                e.hurtMarked = true;
            }

            // 3. Moc vot len 7 Ngon Nui Lua 3D Da Tang dung thang hang dep mat tren mat san phang!
            for (int i = 0; i < 7; i++) {
                double ang = (Math.PI * 2.0 * i) / 7.0;
                double vx = center.x + Math.cos(ang) * 19.5;
                double vz = center.z + Math.sin(ang) * 19.5;
                float vh = 7.8F + (i % 3) * 1.2F;
                MaguVfxEntity.spawn(sl, MaguVfxEntity.TYPE_MINI_VOLCANO,
                        new Vec3(vx, center.y, vz), new Vec3(0, 1, 0), 3.8F, vh, DOMAIN_DURATION + 24);
            }
            MaguCapabilityEvents.syncToAll(player);
        }
    }

    private static void tickPunkHazardDomain(ServerPlayer player, IMaguData data) {
        int t = data.getDomainTicks();
        if (t <= 0) return;

        ServerLevel sl = player.serverLevel();
        t++;
        data.setDomainTicks(t);
        Vec3 center = new Vec3(data.getDomainX(), data.getDomainY(), data.getDomainZ());

        // Hat tro den & tan lua roi day dac trong lanh dia
        if (t % 3 == 0) {
            for (int i = 0; i < 5; i++) {
                double a = sl.random.nextDouble() * Math.PI * 2.0;
                double r = sl.random.nextDouble() * 23.0;
                sl.sendParticles(ParticleTypes.ASH, center.x + Math.cos(a) * r, center.y + 8.0 + sl.random.nextDouble() * 6.0, center.z + Math.sin(a) * r, 3, 0.5, 0.5, 0.5, 0.02);
                sl.sendParticles(ParticleTypes.LAVA, center.x + Math.cos(a) * r, center.y + 0.4, center.z + Math.sin(a) * r, 1, 0.2, 0.2, 0.2, 0.05);
            }
        }

        // Moi 20 ticks (1.0s): Sat thuong thieu dot DoT + lam cham ke dich trong lanh dia 24 block
        if (t % 20 == 0) {
            AABB domainBox = new AABB(center, center).inflate(24.0, 10.0, 24.0);
            for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, domainBox,
                    en -> isEnemyTarget(player, en))) {
                e.hurt(sl.damageSources().playerAttack(player), 3.5F * getDamageMultiplier(player));
                e.setSecondsOnFire(3);
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 26, 1, false, false));
            }
        }

        // Moi 36 ticks (~1.8s): Cac ngon nui lua tu dong phun cau dung nham nham vao ke dich trong lanh dia
        if (t > 20 && t % 36 == 0) {
            AABB domainBox = new AABB(center, center).inflate(23.0, 12.0, 23.0);
            List<LivingEntity> enemies = sl.getEntitiesOfClass(LivingEntity.class, domainBox,
                    en -> isEnemyTarget(player, en));
            if (!enemies.isEmpty()) {
                for (int i = 0; i < 2; i++) {
                    LivingEntity chosen = enemies.get(sl.random.nextInt(enemies.size()));
                    int volIdx = sl.random.nextInt(7);
                    double ang = (Math.PI * 2.0 * volIdx) / 7.0;
                    Vec3 mouth = new Vec3(center.x + Math.cos(ang) * 19.5, center.y + 8.8, center.z + Math.sin(ang) * 19.5);
                    Vec3 targetPos = chosen.position().add(0, 0.8, 0);
                    Vec3 vel = targetPos.subtract(mouth).normalize().scale(1.45);
                    MaguProjectileEntity.spawn(sl, player, MaguProjectileEntity.TYPE_VOLCANO_ORB,
                            mouth, vel, 1.0F, 9.0F, 3.8F, 34);
                    sl.playSound(null, mouth.x, mouth.y, mouth.z, SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 1.4F, 0.6F);
                }
            }
        }

        // Khi dang trong Pha Hut Tụ Luc (domainPullTicks > 0), tam dung bo dem lanh dia de giu mat san
        if (data.getDomainPullTicks() > 0) {
            data.setDomainTicks(Math.min(t, DOMAIN_DURATION - 1));
            return;
        }

        if (t >= DOMAIN_DURATION) {
            startPunkHazardPull(player, data);
        }
    }

    /**
     * Pha 2.5 — HUT XOAY TOAN BO KE DICH TRONG PHAM VI LANH DIA VAO TRUNG TAM (1.4s / 28 ticks)
     * Truoc khi bung no Sieu Loc Xoay Lua & Haki Ba Vuong!
     */
    private static void startPunkHazardPull(ServerPlayer player, IMaguData data) {
        if (data.getDomainPullTicks() > 0) return;
        data.setDomainPullTicks(1);
        ServerLevel sl = player.serverLevel();
        Vec3 center = new Vec3(data.getDomainX(), data.getDomainY(), data.getDomainZ());
        sl.playSound(null, center.x, center.y, center.z, SoundEvents.WITHER_AMBIENT, SoundSource.PLAYERS, 2.0F, 0.55F);
        sl.playSound(null, center.x, center.y, center.z, SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 2.4F, 0.65F);
        MaguCapabilityEvents.syncToAll(player);
    }

    private static void tickPunkHazardPull(ServerPlayer player, IMaguData data) {
        int pt = data.getDomainPullTicks();
        if (pt <= 0) return;

        ServerLevel sl = player.serverLevel();
        pt++;
        data.setDomainPullTicks(pt);
        Vec3 center = new Vec3(data.getDomainX(), data.getDomainY(), data.getDomainZ());
        Vec3 eyeCenter = center.add(0, 1.45, 0);
        float progress = Math.min(1.0F, pt / (float) DOMAIN_PULL_DURATION);

        // 1) Hut xoay manh toan bo ke dich trong ban kinh 26 block vao trung tam lanh dia (CHI mien cho casterUuid!)
        AABB pullBox = new AABB(center, center).inflate(26.0, 18.0, 26.0);
        List<LivingEntity> victims = sl.getEntitiesOfClass(LivingEntity.class, pullBox,
                en -> isEnemyTarget(player, en));
        for (LivingEntity e : victims) {
            Vec3 toCenter = eyeCenter.subtract(e.position());
            double horizDist = Math.sqrt(toCenter.x * toCenter.x + toCenter.z * toCenter.z);

            if (horizDist > 1.8) {
                Vec3 horizDir = new Vec3(toCenter.x, 0, toCenter.z).normalize();
                // Luc xoay xoan oc + hut manh dan vao tam
                Vec3 swirl = new Vec3(-horizDir.z, 0, horizDir.x).scale(0.32);
                double pullSpeed = 0.48 + progress * 0.52 + Math.min(0.45, horizDist * 0.03);
                // Nang nhe len de khong bi vuong bac block khi bi hut
                double vy = (e.getY() < eyeCenter.y) ? Math.min(0.34, (eyeCenter.y - e.getY()) * 0.28 + 0.12) : -0.05;
                e.setDeltaMovement(horizDir.scale(pullSpeed).add(swirl).add(0, vy, 0));
            } else {
                // Da vao tam: giu xoay chat trong mat bao cho den khoanh khac phat no!
                double spinAng = pt * 0.55 + e.getId();
                Vec3 holdVel = new Vec3(
                        (eyeCenter.x + Math.cos(spinAng) * 0.85 - e.getX()) * 0.45,
                        (eyeCenter.y + 0.4 - e.getY()) * 0.35,
                        (eyeCenter.z + Math.sin(spinAng) * 0.85 - e.getZ()) * 0.45
                );
                e.setDeltaMovement(holdVel);
            }
            e.fallDistance = 0;
            e.hurtMarked = true;
            e.setSecondsOnFire(3);
            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 12, 4, false, false));

            if (pt % 7 == 0) {
                e.invulnerableTime = 0;
                e.hurt(sl.damageSources().playerAttack(player), 2.2F * getDamageMultiplier(player));
            }
        }

        // 2) Hat lua, nham thach & tro cuon xoan oc chay vao tam
        for (int i = 0; i < 6; i++) {
            double ang = pt * 0.52 + (Math.PI * 2.0 * i) / 6.0;
            double r = Math.max(1.5, 21.0 * (1.0 - progress * 0.82) + (i % 2) * 2.5);
            double px = center.x + Math.cos(ang) * r;
            double pz = center.z + Math.sin(ang) * r;
            sl.sendParticles(ParticleTypes.FLAME, px, center.y + 0.6 + progress * 2.5, pz, 4, 0.3, 0.3, 0.3, 0.08);
            sl.sendParticles(ParticleTypes.LAVA, px, center.y + 0.8 + progress * 1.8, pz, 2, 0.25, 0.25, 0.25, 0.1);
        }
        sl.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, center.x, center.y + 1.5, center.z, 5, 1.2, 1.2, 1.2, 0.04);

        if (pt % 6 == 0) {
            MaguNetwork.sendNear(new MaguEffectS2C(MaguEffectS2C.FX_CAMERA_SHAKE, center.x, center.y, center.z, 0.65F + progress * 0.9F, 8), sl, center, 80.0);
            sl.playSound(null, center.x, center.y, center.z, SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 1.5F, 0.55F + progress * 0.45F);
        }

        if (pt >= DOMAIN_PULL_DURATION) {
            data.setDomainPullTicks(0);
            detonatePunkHazard(player, data);
        }
    }

    private static void detonatePunkHazard(ServerPlayer player, IMaguData data) {
        ServerLevel sl = player.serverLevel();
        Vec3 center = new Vec3(data.getDomainX(), data.getDomainY(), data.getDomainZ());
        float mult = getDamageMultiplier(player);

        // Pha 3: Pha huy sau trung tam lanh dia + Sieu Loc Xoay Lua Dung Nham xuyen troi + Vu No Haki Ba Vuong!
        VolcanicTerrainDestroyer.carveVolcanicCrater(sl, center, 15.5, 3.5, 0.32F, 0.06F);
        MaguVfxEntity.spawn(sl, MaguVfxEntity.TYPE_VOLCANO_PILLAR, center, new Vec3(0, 1, 0), 8.2F, 30.0F, 42);
        MaguNetwork.sendNear(
                new MaguEffectS2C(MaguEffectS2C.FX_CONQUEROR_HAKI, center.x, center.y + 2.0, center.z, 26.0F, 34),
                sl, center, 160.0
        );
        MaguNetwork.sendNear(
                new MaguEffectS2C(MaguEffectS2C.FX_MAGMA_EXPLOSION, center.x, center.y + 1.0, center.z, 14.5F, 32),
                sl, center, 160.0
        );

        sl.playSound(null, center.x, center.y, center.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 3.0F, 0.42F);
        sl.playSound(null, center.x, center.y, center.z, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 2.6F, 0.48F);
        sl.playSound(null, center.x, center.y, center.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 2.6F, 0.55F);

        sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, center.x, center.y + 2.0, center.z, 6, 4.0, 2.0, 4.0, 0.0);
        sl.sendParticles(ParticleTypes.LAVA, center.x, center.y + 4.0, center.z, 90, 6.0, 6.0, 6.0, 0.35);

        AABB finBox = new AABB(center, center).inflate(25.0, 18.0, 25.0);
        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, finBox,
                en -> isEnemyTarget(player, en))) {
            dealArmorPiercingDamage(sl, player, e, 30.0F * mult, 0.50F);
            e.setSecondsOnFire(8);
            Vec3 out = e.position().subtract(center);
            if (out.lengthSqr() < 0.05) out = new Vec3(0.4, 0, 0.4);
            e.setDeltaMovement(out.normalize().scale(2.2).add(0, 1.35, 0));
            e.hurtMarked = true;
        }

        data.setDomainTicks(0);
        data.setDomainPullTicks(0);
        MaguCapabilityEvents.syncToAll(player);
    }

    // =========================================================================
    // 8. [F] MAGMA SURGE (Bay phan luc & Luot dia hinh/mat nuoc)
    // =========================================================================
    private static void toggleMagmaSurge(ServerPlayer player, IMaguData data) {
        if (data.isSurgeActive()) {
            stopMagmaSurge(player, data, true);
            return;
        }
        if (data.getCdF() > 0 || data.getHoundPhase() > 0 || data.getMeigoPhase() > 0) return;
        data.setSurgeActive(true);
        data.setSurgeTicks(0);
        setSkimStepHeight(player, true);

        ServerLevel sl = player.serverLevel();
        sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 1.3F, 0.75F);
        sl.sendParticles(ParticleTypes.FLAME, player.getX(), player.getY() + 0.3, player.getZ(), 24, 0.5, 0.3, 0.5, 0.12);
    }

    public static void stopMagmaSurge(ServerPlayer player, IMaguData data, boolean applyCooldown) {
        if (!data.isSurgeActive()) return;
        data.setSurgeActive(false);
        data.setSurgeTicks(0);
        setSkimStepHeight(player, false);
        if (applyCooldown) {
            data.setCdF(scaledCooldown(player, data, CD_F));
        }
    }

    private static void tickMagmaSurge(ServerPlayer player, IMaguData data) {
        if (!data.isSurgeActive()) return;

        ServerLevel sl = player.serverLevel();
        int st = data.getSurgeTicks() + 1;
        data.setSurgeTicks(st);

        if (st >= SURGE_MAX_TICKS) {
            stopMagmaSurge(player, data, true);
            return;
        }

        // Kiem tra do cao cach mat dat/nuoc (< 2.5 block -> tang toc luot ~2.7x)
        BlockPos feet = player.blockPosition();
        boolean nearSurface = false;
        boolean overWater = false;
        for (int dy = 0; dy <= 2; dy++) {
            BlockPos check = feet.below(dy);
            if (sl.getFluidState(check).is(FluidTags.WATER)) {
                nearSurface = true;
                overWater = true;
                break;
            }
            if (!sl.getBlockState(check).isAir()) {
                nearSurface = true;
                break;
            }
        }

        // Da giam 50% toc do bay (0.59 sat dat / 0.47 tren khong) & dong bo truc tiep xuong Client de bay tu do len troi!
        double speed = nearSurface ? 0.59 : 0.47;
        Vec3 look = player.getLookAngle().normalize();
        double vx = look.x * speed;
        // Bay len troi muot khi nhin len, luon giu do nang nhe (+0.04) de khong bi trong luc keo roi khi nhin ngang!
        double vy = (look.y >= -0.05) ? (look.y * speed + 0.045) : (look.y * speed * 0.85);
        double vz = look.z * speed;
        player.setOnGround(false);
        player.setDeltaMovement(vx, vy, vz);
        player.hurtMarked = true;
        player.fallDistance = 0;
        MaguNetwork.sendToPlayer(new MaguEffectS2C(MaguEffectS2C.FX_SURGE_VELOCITY, vx, vy, vz, 1.0F, 1), player);

        // Hat Aura dung nham Logia: giot dung nham ri, tia lua, tro nui lua & manh magma
        sl.sendParticles(ParticleTypes.LAVA, player.getX(), player.getY() + 0.6, player.getZ(), 4, 0.55, 0.65, 0.55, 0.06);
        sl.sendParticles(ParticleTypes.DRIPPING_LAVA, player.getX(), player.getY() + 0.9, player.getZ(), 5, 0.45, 0.5, 0.45, 0.02);
        sl.sendParticles(ParticleTypes.FLAME, player.getX(), player.getY() + 0.4, player.getZ(), 7, 0.5, 0.65, 0.5, 0.05);
        sl.sendParticles(ParticleTypes.ASH, player.getX(), player.getY() + 0.8, player.getZ(), 6, 0.7, 0.7, 0.7, 0.02);
        sl.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, player.getX(), player.getY() - 0.4, player.getZ(), 3, 0.3, 0.35, 0.3, 0.02);

        if (overWater) {
            sl.sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY() - 0.6, player.getZ(), 5, 0.45, 0.15, 0.45, 0.05);
        } else if (nearSurface && st % 6 == 0) {
            BlockPos g = findGround(sl, feet);
            MaguPuddleEntity.spawn(sl, player, new Vec3(player.getX(), g.getY() + 1.03, player.getZ()), 1.45F, 45, 1.5F);
        }

        // Giot dung nham nong chay roi xuong gay sat thuong dot nhe mob ben duoi duong bay
        if (st % 8 == 0) {
            AABB belowBox = new AABB(player.getX() - 1.8, player.getY() - 7.5, player.getZ() - 1.8,
                    player.getX() + 1.8, player.getY(), player.getZ() + 1.8);
            for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, belowBox, en -> en != player && en.isAlive())) {
                e.hurt(sl.damageSources().playerAttack(player), 2.5F);
                e.setSecondsOnFire(2);
            }
        }
    }

    // =========================================================================
    // PASSIVE: MAGMA WALKER (Di tren mat nuoc bang mang da bazan / magma tam thoi)
    // =========================================================================
    private static void tickMagmaWalker(ServerPlayer player, IMaguData data) {
        if (data.isSurgeActive() || player.isShiftKeyDown()) return;
        ServerLevel sl = player.serverLevel();
        BlockPos feet = player.blockPosition();
        BlockPos below = feet.below();

        boolean waterNearby = sl.getFluidState(below).is(FluidTags.WATER)
                || sl.getFluidState(feet).is(FluidTags.WATER);
        if (!waterNearby) return;

        int centerY = sl.getFluidState(feet).is(FluidTags.WATER) ? feet.getY() : below.getY();
        boolean placedAny = false;
        // Mang duong kinh ~4-5 block (ban kinh 2.2) ket dong da bazan + khe nut magma tam thoi 2.0s (40 ticks)
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                double distSq = dx * dx + dz * dz;
                if (distSq > 4.8) continue;
                BlockPos p = new BlockPos(feet.getX() + dx, centerY, feet.getZ() + dz);
                if (sl.getFluidState(p).is(FluidTags.WATER) && sl.getFluidState(p).isSource() && sl.getBlockState(p.above()).isAir()) {
                    BlockState crust = ((dx + dz) & 1) == 0 ? Blocks.BASALT.defaultBlockState() : Blocks.MAGMA_BLOCK.defaultBlockState();
                    TemporaryBlockManager.placeTemporary(sl, p, crust, 42);
                    placedAny = true;
                }
            }
        }
        if (placedAny) {
            if (player.getY() < centerY + 1.0) {
                player.setPos(player.getX(), centerY + 1.02, player.getZ());
                player.setDeltaMovement(player.getDeltaMovement().x, Math.max(0.0, player.getDeltaMovement().y), player.getDeltaMovement().z);
            }
            if (player.tickCount % 5 == 0) {
                sl.sendParticles(ParticleTypes.CLOUD, player.getX(), centerY + 1.15, player.getZ(), 4, 0.9, 0.15, 0.9, 0.03);
            }
        }
    }

    // =========================================================================
    // MAIN SERVER PLAYER TICK
    // =========================================================================
    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        if (player.isSpectator() || !player.isAlive()) return;

        player.getCapability(MaguDataProvider.MAGU_DATA).ifPresent(data -> {
            if (!data.hasFruit()) return;

            boolean dirty = false;

            // Volcanic Immunity: luon dap tat lua tren than nguoi choi
            if (player.isOnFire()) player.clearFire();

            // Cooldown ticks
            if (data.getCdM1() > 0) { data.setCdM1(data.getCdM1() - 1); dirty = true; }
            if (data.getCdZ() > 0) { data.setCdZ(data.getCdZ() - 1); dirty = true; }
            if (data.getCdX() > 0) { data.setCdX(data.getCdX() - 1); dirty = true; }
            if (data.getCdC() > 0) { data.setCdC(data.getCdC() - 1); dirty = true; }
            if (data.getCdG() > 0) { data.setCdG(data.getCdG() - 1); dirty = true; }
            if (data.getCdV() > 0) { data.setCdV(data.getCdV() - 1); dirty = true; }
            if (data.getCdR() > 0) { data.setCdR(data.getCdR() - 1); dirty = true; }
            if (data.getCdF() > 0) { data.setCdF(data.getCdF() - 1); dirty = true; }
            if (data.getCdReflex() > 0) { data.setCdReflex(data.getCdReflex() - 1); dirty = true; }
            if (data.getReflexFlashTicks() > 0) { data.setReflexFlashTicks(data.getReflexFlashTicks() - 1); dirty = true; }

            if (data.getM1ResetTicks() > 0) {
                data.setM1ResetTicks(data.getM1ResetTicks() - 1);
                if (data.getM1ResetTicks() == 0) { data.setM1Combo(0); dirty = true; }
            }

            // Core Heat nguoi dan sau 8 giay (160 ticks) khong giao tranh (tru khi dung trong Lanh Dia Punk Hazard)
            if (isInsideOwnDomain(player, data)) {
                data.setCombatIdleTicks(0);
            } else {
                data.setCombatIdleTicks(data.getCombatIdleTicks() + 1);
                if (data.getCombatIdleTicks() > 160 && data.getCoreHeat() > 0.0F) {
                    data.setCoreHeat(data.getCoreHeat() - 0.12F);
                    dirty = true;
                }
            }

            // Tu luc [Z] & [C] (Da sua bug clamp Z -> auto-release chuan o 1.2s + 0.2s!)
            if (data.getChargingSkill() == IMaguData.CHARGE_Z) {
                int ct = data.getChargeTicks() + 1;
                data.setChargeTicks(ct);
                dirty = true;
                ServerLevel sl = player.serverLevel();
                Vec3 h = player.getEyePosition().add(player.getLookAngle().scale(1.1)).add(0, -0.25, 0);
                sl.sendParticles(ParticleTypes.FLAME, h.x, h.y, h.z, 4, 0.45, 0.45, 0.45, 0.03);
                sl.sendParticles(ParticleTypes.ASH, h.x, h.y, h.z, 3, 0.5, 0.5, 0.5, 0.02);
                if (ct >= Z_MAX_CHARGE + 4) releaseChargeZ(player, data);
            } else if (data.getChargingSkill() == IMaguData.CHARGE_C) {
                int ct = data.getChargeTicks() + 1;
                data.setChargeTicks(ct);
                dirty = true;
                if (ct >= 18) releaseChargeC(player, data);
            }

            // Khoi tro nhe tren tay phai khi tay khong (chong vector 0 khi nhin thang len/xuong)
            if (player.getMainHandItem().isEmpty() && player.tickCount % 6 == 0 && !data.isSurgeActive()) {
                Vec3 rawRight = player.getLookAngle().cross(new Vec3(0, 1, 0));
                Vec3 right = rawRight.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : rawRight.normalize();
                Vec3 arm = player.position().add(0, 1.05, 0).add(right.scale(0.42));
                player.serverLevel().sendParticles(ParticleTypes.ASH, arm.x, arm.y, arm.z, 1, 0.08, 0.08, 0.08, 0.01);
                player.serverLevel().sendParticles(ParticleTypes.FLAME, arm.x, arm.y, arm.z, 1, 0.05, 0.05, 0.05, 0.005);
            }

            tickMagmaWalker(player, data);
            tickVolcanicEruption(player, data);
            tickInugamiHold(player, data);
            tickMeigo(player, data);
            tickRyuseiKazan(player, data);
            tickPunkHazardCast(player, data);
            tickPunkHazardDomain(player, data);
            tickPunkHazardPull(player, data);
            tickMagmaSurge(player, data);

            boolean activelyCasting = data.getChargingSkill() != IMaguData.CHARGE_NONE
                    || data.getHoundPhase() > 0 || data.getMeigoPhase() > 0
                    || data.getStormTicks() > 0 || data.getDomainCastTicks() > 0
                    || data.getDomainPullTicks() > 0 || data.getEruptionTicks() > 0;
            if (dirty || activelyCasting || player.tickCount % 4 == 0) {
                MaguCapabilityEvents.syncToAll(player);
            }
        });
    }

    // =========================================================================
    // UTILITY METHODS
    // =========================================================================
    private static void hitCone(ServerLevel sl, ServerPlayer caster, Vec3 origin, Vec3 dir,
                                double reach, double radius, float damage, double knockback,
                                int burnSec, int slowTicks, float heatGain) {
        Vec3 end = origin.add(dir.scale(reach));
        AABB box = new AABB(origin, end).inflate(radius);
        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, box,
                en -> isEnemyTarget(caster, en))) {
            Vec3 rel = e.position().add(0, e.getBbHeight() * 0.5, 0).subtract(origin);
            double proj = rel.dot(dir);
            if (proj >= -0.5 && proj <= reach + 0.5) {
                Vec3 closest = origin.add(dir.scale(Math.max(0.0, proj)));
                if (closest.distanceTo(e.position().add(0, e.getBbHeight() * 0.5, 0)) <= radius + e.getBbWidth() * 0.5) {
                    e.hurt(sl.damageSources().playerAttack(caster), damage);
                    if (burnSec > 0) e.setSecondsOnFire(burnSec);
                    if (slowTicks > 0) e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, slowTicks, 3));
                    e.setDeltaMovement(dir.scale(knockback).add(0, 0.25, 0));
                    e.hurtMarked = true;
                    addCoreHeat(caster, heatGain);
                }
            }
        }
    }

    private static void setSkimStepHeight(ServerPlayer player, boolean active) {
        AttributeInstance attr = player.getAttribute(ForgeMod.STEP_HEIGHT_ADDITION.get());
        if (attr == null) return;
        if (active) {
            if (attr.getModifier(SKIM_STEP_UUID) == null) {
                attr.addTransientModifier(new AttributeModifier(SKIM_STEP_UUID, "MaguSkimStep", 0.65, AttributeModifier.Operation.ADDITION));
            }
        } else {
            attr.removeModifier(SKIM_STEP_UUID);
        }
    }

    public static Vec3 raycastPoint(ServerLevel level, ServerPlayer player, double maxDist) {
        Vec3 start = player.getEyePosition();
        Vec3 end = start.add(player.getLookAngle().scale(maxDist));
        BlockHitResult hit = level.clip(new ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        return hit.getType() == HitResult.Type.MISS ? end : hit.getLocation();
    }

    public static BlockPos findGround(ServerLevel level, BlockPos start) {
        BlockPos.MutableBlockPos p = start.mutable();
        for (int i = 0; i < 30; i++) {
            if (level.getBlockState(p).blocksMotion() && !level.getBlockState(p.above()).blocksMotion()) {
                return p.immutable();
            }
            p.move(0, -1, 0);
        }
        return start.below();
    }
}
