package com.gurafruit.skill;

import com.gurafruit.capability.GuraCapabilityEvents;
import com.gurafruit.capability.GuraDataProvider;
import com.gurafruit.capability.IGuraData;
import com.gurafruit.entity.GuraShockwaveEntity;
import com.gurafruit.entity.GuraVfxEntity;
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
import net.minecraft.tags.FluidTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.List;
import java.util.UUID;

/**
 * Bo dieu khien trung tam toan bo 8 ky nang Gura Gura no Mi (Awakened Yonko Whitebeard Edition):
 *  [M1] Quake Arts / Murakumogiri | [Z] Kaishin | [X] Gekishin | [C] Kabutowari
 *  [G] Tenchi Meido (Haki) | [V] Dual Tsunami | [R] Shima Yurashi | [F] Tremor Surge
 */
public final class GuraSkillManager {
    public static final int CD_M1 = 8;
    public static final int CD_Z = 95;    // 4.75s
    public static final int CD_X = 145;   // 7.25s
    public static final int CD_C = 185;   // 9.25s
    public static final int CD_G = 220;   // 11.0s
    public static final int CD_V = 280;   // 14.0s
    public static final int CD_R = 400;   // 20.0s
    public static final int CD_F = 70;    // 3.5s

    public static final int Z_MAX_CHARGE = 24;          // 1.2s
    public static final int SHIMA_CAST_TICKS = 34;      // 1.7s gong & be nghieng khong gian
    public static final int SHIMA_DOMAIN_TICKS = 120;   // 6.0s dau truong dut gay
    public static final int SHIMA_PULL_TICKS = 34;      // 1.7s hut gom toan bo ke dich vao tam
    public static final int SHIMA_SILENCE_TICKS = 5;    // 0.25s khoang lang nen ap suat truoc dai no
    public static final int SURGE_MAX_TICKS = 280;      // 14.0s

    private static final UUID GURA_STEP_UUID = UUID.fromString("c48a112d-55f9-4e1a-b882-09c441e82b19");

    private GuraSkillManager() {}

    public static void handleInput(ServerPlayer player, int action) {
        player.getCapability(GuraDataProvider.GURA_DATA).ifPresent(data -> {
            if (!data.hasFruit()) return;
            if (data.isInvulnerableSkillState()) return;

            switch (action) {
                case GuraInputC2S.ACTION_M1 -> triggerM1(player, data);
                case GuraInputC2S.ACTION_Z_PRESS -> startChargeZ(player, data);
                case GuraInputC2S.ACTION_Z_RELEASE -> releaseChargeZ(player, data);
                case GuraInputC2S.ACTION_X_PRESS -> startGekishin(player, data);
                case GuraInputC2S.ACTION_C_PRESS -> startKabutowari(player, data);
                case GuraInputC2S.ACTION_G_PRESS -> startTenchiMeido(player, data);
                case GuraInputC2S.ACTION_V_PRESS -> startDualTsunami(player, data);
                case GuraInputC2S.ACTION_R_PRESS -> triggerOrCollapseShima(player, data);
                case GuraInputC2S.ACTION_F_TOGGLE -> toggleTremorSurge(player, data);
                case GuraInputC2S.ACTION_F_AIR_HOP -> triggerAirShatterHop(player, data);
                default -> {}
            }
            GuraCapabilityEvents.syncToAll(player);
        });
    }

    // =========================================================================
    // SEISMIC PRESSURE, DAMAGE & COOLDOWN HELPERS
    // =========================================================================
    public static boolean isHoldingMurakumogiri(ServerPlayer player) {
        return player.getMainHandItem().is(GuraItems.MURAKUMOGIRI.get());
    }

    public static void addSeismicPressure(ServerPlayer player, float delta) {
        float mult = MaguConfig.HEAT_GAIN_MULTIPLIER.get().floatValue();
        player.getCapability(GuraDataProvider.GURA_DATA).ifPresent(data -> {
            if (!data.hasFruit()) return;
            data.setSeismicPressure(data.getSeismicPressure() + delta * mult);
            data.setCombatIdleTicks(0);
        });
    }

    public static boolean isInsideOwnShimaArena(ServerPlayer player, IGuraData data) {
        if (data.getShimaDomainTicks() <= 0) return false;
        double dx = player.getX() - data.getShimaX();
        double dz = player.getZ() - data.getShimaZ();
        return (dx * dx + dz * dz) <= 25.0 * 25.0;
    }

    public static float getDamageMultiplier(ServerPlayer player) {
        float cfg = MaguConfig.DAMAGE_MULTIPLIER.get().floatValue();
        float arena = player.getCapability(GuraDataProvider.GURA_DATA)
                .map(d -> isInsideOwnShimaArena(player, d) ? 1.25F : 1.0F)
                .orElse(1.0F);
        return cfg * arena;
    }

    private static int scaledCooldown(ServerPlayer player, IGuraData data, int baseTicks) {
        float cfg = MaguConfig.COOLDOWN_MULTIPLIER.get().floatValue();
        float arena = isInsideOwnShimaArena(player, data) ? 0.70F : 1.0F;
        return Math.max(2, Math.round(baseTicks * cfg * arena));
    }

    /**
     * Gay sat thuong Gura chuan:
     *  - Neu Seismic Pressure >= 50% hoac armorPierce = true -> xuyen 45-50% giap!
     *  - Kich hoat Noi tai Quake Resonance (Fractured mark -> bonus true dmg).
     */
    public static void applyGuraDamage(ServerLevel sl, ServerPlayer caster, LivingEntity target,
                                       float rawDamage, boolean forceArmorPierce, float pressureGain) {
        float mult = getDamageMultiplier(caster);
        float totalDmg = rawDamage * mult;
        boolean highPressure = caster.getCapability(GuraDataProvider.GURA_DATA)
                .map(d -> d.getSeismicPressure() >= 50.0F).orElse(false);

        if (forceArmorPierce || highPressure) {
            float pierceFrac = forceArmorPierce ? 0.50F : 0.30F;
            float pierce = totalDmg * pierceFrac;
            float normal = totalDmg - pierce;
            target.invulnerableTime = 0;
            target.hurt(sl.damageSources().playerAttack(caster), normal);
            if (target.isAlive() && pierce > 0.1F) {
                target.invulnerableTime = 0;
                target.hurt(sl.damageSources().indirectMagic(caster, caster), pierce);
            }
        } else {
            target.invulnerableTime = 0;
            target.hurt(sl.damageSources().playerAttack(caster), totalDmg);
        }

        if (target.isAlive()) {
            GuraCombatEvents.triggerOrMarkFractured(sl, caster, target, mult);
        }
        if (pressureGain > 0.0F) {
            addSeismicPressure(caster, pressureGain);
        }
    }

    // =========================================================================
    // 1. [M1] QUAKE ARTS / MURAKUMOGIRI COMBO (4 nhip thich ung)
    // =========================================================================
    private static void triggerM1(ServerPlayer player, IGuraData data) {
        if (data.getCdM1() > 0 || data.getKabutoPhase() > 0 || data.getMeidoPhase() > 0) return;

        ServerLevel sl = player.serverLevel();
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle().normalize();
        boolean bisento = isHoldingMurakumogiri(player);
        int step = data.getM1Combo();

        if (!bisento) {
            // --- TAY KHONG: Quake Sphere Hooks + Air Crack Stun + Glass Shatter Finisher ---
            if (step == 0 || step == 1) {
                Vec3 hitPos = eye.add(look.scale(2.4));
                hitLine(sl, player, eye, look, 4.6, 2.0, 6.2F, 0.55, 0.25, 0, false, 4.0F);
                MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_QUAKE_RING, hitPos.x, hitPos.y - 0.1, hitPos.z, 2.2F, 8), sl, hitPos, 48.0);
                sl.playSound(null, hitPos.x, hitPos.y, hitPos.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 0.9F, step == 0 ? 0.72F : 0.85F);
                sl.sendParticles(ParticleTypes.CLOUD, hitPos.x, hitPos.y, hitPos.z, 8, 0.4, 0.4, 0.4, 0.08);
                data.setM1Combo(step + 1);
                data.setCdM1(CD_M1);
            } else if (step == 2) {
                Vec3 crackPos = eye.add(look.scale(2.8));
                GuraVfxEntity.spawn(sl, player, GuraVfxEntity.TYPE_AIR_CRACK, crackPos, look, 2.0F, 2.0F, 14);
                hitLine(sl, player, eye, look, 5.2, 2.4, 7.6F, 0.35, 0.2, 16, false, 5.0F);
                sl.playSound(null, crackPos.x, crackPos.y, crackPos.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.2F, 0.58F);
                data.setM1Combo(3);
                data.setCdM1(CD_M1);
            } else {
                // Finisher: Dam vo manh kinh khong gian 8 block + day lui manh + nut nhe mat dat
                Vec3 end = eye.add(look.scale(6.8));
                GuraVfxEntity.spawn(sl, player, GuraVfxEntity.TYPE_AIR_CRACK, eye.add(look.scale(2.5)), look, 2.9F, 2.9F, 24);
                hitLine(sl, player, eye, look, 8.2, 2.6, 10.5F, 1.45, 0.45, 0, true, 7.0F);
                BlockPos g = MaguSkillManager.findGround(sl, BlockPos.containing(end.x, end.y, end.z));
                TectonicTerrainDestroyer.carveSeismicCrater(sl, new Vec3(end.x, g.getY() + 1.0, end.z), 2.8, 1.0);
                MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_QUAKE_RING, end.x, g.getY() + 1.1, end.z, 4.4F, 12), sl, end, 64.0);
                sl.playSound(null, end.x, end.y, end.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 1.2F, 0.8F);
                sl.playSound(null, end.x, end.y, end.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.4F, 0.5F);
                data.setM1Combo(0);
                data.setCdM1(CD_M1 + 6);
            }
        } else {
            // --- DAI DAO MURAKUMOGIRI: Chem vong cung 5.8b -> Dam xuyen -> Bo doc xe ranh 9b! ---
            if (step == 0 || step == 1) {
                Vec3 slashPos = eye.add(look.scale(3.0));
                hitLine(sl, player, eye, look, 5.8, 3.0, 8.2F, 0.65, 0.25, 0, false, 4.8F);
                MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_BLADE_ARC, slashPos.x, slashPos.y - 0.15, slashPos.z, 3.6F, 8, player.getYRot() + (step == 0 ? -15F : 25F)), sl, slashPos, 56.0);
                sl.playSound(null, slashPos.x, slashPos.y, slashPos.z, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.3F, step == 0 ? 0.68F : 0.82F);
                sl.playSound(null, slashPos.x, slashPos.y, slashPos.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 0.7F, 0.9F);
                data.setM1Combo(step + 1);
                data.setCdM1(CD_M1 + 1);
            } else if (step == 2) {
                // Xoay dai dao dam thang phong song rung xuyen nhieu muc tieu
                hitLine(sl, player, eye, look, 9.2, 2.1, 9.6F, 0.95, 0.30, 14, true, 5.5F);
                Vec3 thrustPos = eye.add(look.scale(4.5));
                MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_QUAKE_RING, thrustPos.x, thrustPos.y, thrustPos.z, 3.0F, 10), sl, thrustPos, 56.0);
                sl.sendParticles(ParticleTypes.END_ROD, thrustPos.x, thrustPos.y, thrustPos.z, 18, 1.2, 0.5, 1.2, 0.15);
                sl.playSound(null, thrustPos.x, thrustPos.y, thrustPos.z, SoundEvents.TRIDENT_THUNDER, SoundSource.PLAYERS, 0.75F, 1.1F);
                data.setM1Combo(3);
                data.setCdM1(CD_M1 + 1);
            } else {
                // Bo doc Dai Dao dap dat tao ranh chan dong 9 block don co/hoa, nut da & hat tung!
                Vec3 horiz = new Vec3(look.x, 0, look.z);
                if (horiz.lengthSqr() < 1e-4) horiz = new Vec3(0, 0, 1);
                horiz = horiz.normalize();
                BlockPos g = MaguSkillManager.findGround(sl, player.blockPosition());
                Vec3 startPos = new Vec3(player.getX(), g.getY() + 1.0, player.getZ()).add(horiz.scale(1.5));

                GuraVfxEntity.spawn(sl, player, GuraVfxEntity.TYPE_TECTONIC_RIFT, startPos, horiz, 9.0F, 1.6F, 34);
                TectonicTerrainDestroyer.carveSeismicTrench(sl, startPos, horiz, 9.0, 2.2, 1.4);
                hitLine(sl, player, startPos.add(0, 0.8, 0), horiz, 9.5, 2.8, 12.8F, 0.85, 0.95, 0, true, 8.0F);
                MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_QUAKE_RING, startPos.x + horiz.x * 4.5, startPos.y + 0.1, startPos.z + horiz.z * 4.5, 5.2F, 14), sl, startPos, 72.0);
                sl.playSound(null, startPos.x, startPos.y, startPos.z, SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 1.4F, 0.55F);
                sl.playSound(null, startPos.x, startPos.y, startPos.z, SoundEvents.DEEPSLATE_BREAK, SoundSource.PLAYERS, 1.8F, 0.55F);
                data.setM1Combo(0);
                data.setCdM1(CD_M1 + 8);
            }
        }
        data.setM1ResetTicks(50);
    }

    // =========================================================================
    // 2. [Z] KAISHIN — QUAKE PUNCH (Tap: 3x3 Crack + 20b Cone / Hold: 5.5x5.5 Crack + 30b Great Shockwave)
    // =========================================================================
    private static void startChargeZ(ServerPlayer player, IGuraData data) {
        if (data.getCdZ() > 0 || data.getKabutoPhase() > 0 || data.getMeidoPhase() > 0) return;
        data.setChargingSkill(IGuraData.CHARGE_Z);
        data.setChargeTicks(1);
    }

    private static void releaseChargeZ(ServerPlayer player, IGuraData data) {
        if (data.getChargingSkill() != IGuraData.CHARGE_Z) return;
        int held = data.getChargeTicks();
        data.setChargingSkill(IGuraData.CHARGE_NONE);
        data.setChargeTicks(0);
        data.setCdZ(scaledCooldown(player, data, CD_Z));

        ServerLevel sl = player.serverLevel();
        Vec3 look = player.getLookAngle().normalize();
        Vec3 crackPos = player.getEyePosition().add(look.scale(2.4));

        if (held < 8) {
            // TAP: Tam Vet Nut 3x3 lo lung 1.6s + Luong xung kich hinh non 20 block
            GuraVfxEntity.spawn(sl, player, GuraVfxEntity.TYPE_AIR_CRACK, crackPos, look, 3.0F, 3.0F, 32);
            GuraShockwaveEntity.launch(sl, player, GuraShockwaveEntity.MODE_KAISHIN_TAP,
                    crackPos, look, 1.85, 2.8F, 13.5F, 11);
            sl.playSound(null, crackPos.x, crackPos.y, crackPos.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.8F, 0.52F);
            sl.playSound(null, crackPos.x, crackPos.y, crackPos.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 1.3F, 0.85F);
            MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_CAMERA_SHAKE, crackPos.x, crackPos.y, crackPos.z, 0.9F, 10), sl, crackPos, 48.0);
        } else {
            // HOLD: Tam Vet Nut Khong Lo 5.5x5.5 lo lung 2.1s + Dai Xung Kich 30 block xe ranh dut gay!
            float ratio = Math.min(1.0F, (held - 8) / (float) (Z_MAX_CHARGE - 8));
            GuraVfxEntity.spawn(sl, player, GuraVfxEntity.TYPE_AIR_CRACK, crackPos, look, 5.5F, 5.5F, 42);
            GuraShockwaveEntity.launch(sl, player, GuraShockwaveEntity.MODE_KAISHIN_HOLD,
                    crackPos, look, 2.0, 4.2F + ratio * 1.2F, 19.0F + ratio * 9.0F, 15);
            sl.playSound(null, crackPos.x, crackPos.y, crackPos.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 2.2F, 0.42F);
            sl.playSound(null, crackPos.x, crackPos.y, crackPos.z, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 1.6F, 0.62F);
            sl.playSound(null, crackPos.x, crackPos.y, crackPos.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 1.8F, 0.55F);
            MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_CAMERA_SHAKE, crackPos.x, crackPos.y, crackPos.z, 1.75F, 16), sl, crackPos, 64.0);
        }
    }

    // =========================================================================
    // 3. [X] GEKISHIN — SPATIAL SHATTER (Vom Kinh Khong Gian 12 block -> Vo Tung & Ho Chan Dong)
    // =========================================================================
    private static void startGekishin(ServerPlayer player, IGuraData data) {
        if (data.getCdX() > 0 || data.getGekishinTicks() > 0 || data.getKabutoPhase() > 0 || data.getMeidoPhase() > 0) return;

        data.setCdX(scaledCooldown(player, data, CD_X));
        data.setGekishinTicks(1);
        data.setFallImmuneTicks(60);
        // Bat nhe len trong Pha 1 roi nen xuong dat
        player.setDeltaMovement(player.getDeltaMovement().x * 0.3, 0.52, player.getDeltaMovement().z * 0.3);
        player.hurtMarked = true;

        ServerLevel sl = player.serverLevel();
        sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.DEEPSLATE_BREAK, SoundSource.PLAYERS, 1.4F, 0.7F);
    }

    private static void tickGekishin(ServerPlayer player, IGuraData data) {
        int t = data.getGekishinTicks();
        if (t <= 0) return;
        ServerLevel sl = player.serverLevel();
        t++;
        data.setGekishinTicks(t);

        if (t == 9) {
            // Pha 2: Nen xuong dat -> Bung Vom Ban Cau Kinh Nut Khong Lo 12 block lo lung 1.15s!
            BlockPos g = MaguSkillManager.findGround(sl, player.blockPosition());
            Vec3 center = new Vec3(player.getX(), g.getY() + 1.0, player.getZ());
            data.setGekishinCenter(center.x, center.y, center.z);
            player.setDeltaMovement(Vec3.ZERO);
            player.hurtMarked = true;

            GuraVfxEntity.spawn(sl, player, GuraVfxEntity.TYPE_FRACTURE_DOME, center, new Vec3(0, 1, 0), 12.0F, 1.0F, 24);
            sl.playSound(null, center.x, center.y, center.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 2.2F, 0.45F);
            sl.playSound(null, center.x, center.y, center.z, SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 1.8F, 0.48F);
            MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_CAMERA_SHAKE, center.x, center.y, center.z, 1.2F, 14), sl, center, 64.0);

            // Lam khung toan bo ke dich ben trong vom kinh
            AABB box = new AABB(center, center).inflate(12.2, 8.0, 12.2);
            for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, box, en -> en != player && en.isAlive())) {
                applyGuraDamage(sl, player, e, 5.5F, false, 3.0F);
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 26, 6, false, false));
                e.setDeltaMovement(Vec3.ZERO);
                e.hurtMarked = true;
            }
        } else if (t == 33) {
            // Pha 3: Vo vom kinh + vong song ap luc tron sat dat + ho da nut dia chat + hat tung!
            Vec3 center = new Vec3(data.getGekishinX(), data.getGekishinY(), data.getGekishinZ());
            TectonicTerrainDestroyer.carveSeismicCrater(sl, center, 10.5, 2.5);
            MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_QUAKE_RING, center.x, center.y + 0.12, center.z, 13.0F, 20), sl, center, 96.0);
            MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_CAMERA_SHAKE, center.x, center.y, center.z, 2.0F, 18), sl, center, 80.0);

            sl.playSound(null, center.x, center.y, center.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 2.2F, 0.52F);
            sl.playSound(null, center.x, center.y, center.z, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 1.5F, 0.65F);
            sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, center.x, center.y + 1.0, center.z, 3, 3.0, 1.0, 3.0, 0.0);

            for (int i = 0; i < 16; i++) {
                double a = (Math.PI * 2.0 * i) / 16.0;
                Vec3 dv = new Vec3(Math.cos(a) * 0.55, 0.62 + sl.random.nextDouble() * 0.45, Math.sin(a) * 0.55);
                MaguFakeDebrisEntity.spawnDebris(sl, center.add(Math.cos(a) * 2.5, 0.4, Math.sin(a) * 2.5),
                        dv, Blocks.COBBLED_DEEPSLATE.defaultBlockState(), 0.85F, 50);
            }

            AABB box = new AABB(center, center).inflate(12.5, 9.0, 12.5);
            for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, box, en -> en.isAlive() && !en.getUUID().equals(player.getUUID()))) {
                applyGuraDamage(sl, player, e, 16.0F, true, 5.0F);
                Vec3 out = e.position().subtract(center);
                if (out.lengthSqr() < 0.05) out = new Vec3(0.4, 0, 0.4);
                e.setDeltaMovement(out.normalize().scale(1.5).add(0, 1.25, 0));
                e.hurtMarked = true;
            }
            data.setGekishinTicks(0);
        }
    }

    // =========================================================================
    // 4. [C] KABUTOWARI — SKULL CRUSHING QUAKE (Lao boc Cau 2.2b -> Tom keo dap -> No Hat Tung!)
    // =========================================================================
    private static void startKabutowari(ServerPlayer player, IGuraData data) {
        if (data.getCdC() > 0 || data.getKabutoPhase() > 0 || data.getMeidoPhase() > 0) return;

        data.setCdC(scaledCooldown(player, data, CD_C));
        data.setKabutoPhase(1);
        data.setKabutoTicks(0);
        data.setKabutoTargetId(-1);
        data.setFallImmuneTicks(70);

        ServerLevel sl = player.serverLevel();
        sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.TRIDENT_RIPTIDE_3, SoundSource.PLAYERS, 1.3F, 0.72F);
    }

    private static void tickKabutowari(ServerPlayer player, IGuraData data) {
        int phase = data.getKabutoPhase();
        if (phase <= 0) return;

        ServerLevel sl = player.serverLevel();
        int ticks = data.getKabutoTicks() + 1;
        data.setKabutoTicks(ticks);

        Vec3 look = player.getLookAngle();
        Vec3 horiz = new Vec3(look.x, 0, look.z);
        if (horiz.lengthSqr() < 1e-4) horiz = new Vec3(0, 0, 1);
        horiz = horiz.normalize();

        // Pha 1 (0..11 ticks / 0.55s): Lao vot 13 block boc Qua Cau Chan Dong 2.2 block tren tay phai
        if (phase == 1) {
            player.setDeltaMovement(horiz.x * 1.28, Math.max(player.getDeltaMovement().y, -0.05), horiz.z * 1.28);
            player.hurtMarked = true;
            player.fallDistance = 0;
            sl.sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY() + 1.0, player.getZ(), 6, 0.4, 0.3, 0.4, 0.05);
            sl.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.1, player.getZ(), 4, 0.4, 0.4, 0.4, 0.04);

            AABB box = player.getBoundingBox().inflate(1.75);
            List<LivingEntity> hits = sl.getEntitiesOfClass(LivingEntity.class, box, e -> e != player && e.isAlive());
            if (!hits.isEmpty()) {
                LivingEntity target = hits.get(0);
                data.setKabutoPhase(2);
                data.setKabutoTicks(11);
                data.setKabutoTargetId(target.getId());
                sl.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.6F, 0.55F);
                GuraCapabilityEvents.syncToAll(player);
                return;
            }
            if (ticks >= 11) {
                data.setKabutoPhase(0);
                data.setKabutoTicks(0);
                GuraCapabilityEvents.syncToAll(player);
            }
            return;
        }

        // Pha 2 (11..35 ticks): Keo le 6 block (11..21) -> Nen cam dau xuong dat & Cau phong to 3.5b rung 0.7s (21..35)
        if (phase == 2) {
            Entity raw = sl.getEntity(data.getKabutoTargetId());
            LivingEntity target = (raw instanceof LivingEntity le && le.isAlive()) ? le : null;

            if (ticks <= 21) {
                // Keo le 6 block tao ranh da nut
                player.setDeltaMovement(horiz.x * 0.60, Math.max(player.getDeltaMovement().y, -0.08), horiz.z * 0.60);
                player.hurtMarked = true;
                if (ticks % 4 == 0) {
                    BlockPos g = MaguSkillManager.findGround(sl, player.blockPosition());
                    TectonicTerrainDestroyer.carveSeismicCrater(sl, new Vec3(player.getX(), g.getY() + 1.0, player.getZ()), 2.4, 1.1);
                }
            } else {
                // Nen cam xuong dat: giu dung im, Qua Cau phinh to 3.5b rung sang choi mat!
                player.setDeltaMovement(Vec3.ZERO);
                player.hurtMarked = true;
                if (ticks == 22) {
                    sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 1.8F, 0.45F);
                    MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_CAMERA_SHAKE, player.getX(), player.getY(), player.getZ(), 1.3F, 14), sl, player.position(), 56.0);
                }
            }

            Vec3 grabPos = player.position().add(horiz.scale(2.1)).add(0, ticks > 21 ? 0.15 : 0.75, 0);
            if (target != null) {
                target.setDeltaMovement(Vec3.ZERO);
                target.teleportTo(grabPos.x, grabPos.y, grabPos.z);
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 14, 10, false, false));

                // 4 hit rung chan don dap trong luc bop qua cau
                if (ticks == 16 || ticks == 21 || ticks == 26 || ticks == 31) {
                    applyGuraDamage(sl, player, target, 3.6F, false, 3.0F);
                    sl.playSound(null, grabPos.x, grabPos.y, grabPos.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.2F, 0.75F);
                    sl.sendParticles(ParticleTypes.END_ROD, grabPos.x, grabPos.y + 0.8, grabPos.z, 14, 0.7, 0.6, 0.7, 0.14);
                }
            }

            // Pha 3 (tick 35): DAI NO CHAN DONG TU BEN TRONG & HAT TUNG TROI!
            if (ticks >= 35) {
                BlockPos g = MaguSkillManager.findGround(sl, BlockPos.containing(grabPos.x, grabPos.y + 1.0, grabPos.z));
                Vec3 blastPos = new Vec3(grabPos.x, g.getY() + 1.0, grabPos.z);

                TectonicTerrainDestroyer.carveSeismicCrater(sl, blastPos, 7.5, 2.8);
                GuraVfxEntity.spawn(sl, player, GuraVfxEntity.TYPE_FRACTURE_DOME, blastPos, new Vec3(0, 1, 0), 7.8F, 1.0F, 12);
                GuraVfxEntity.spawn(sl, player, GuraVfxEntity.TYPE_QUAKE_PILLAR, blastPos, new Vec3(0, 1, 0), 4.6F, 16.0F, 26);
                MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_QUAKE_RING, blastPos.x, blastPos.y + 0.15, blastPos.z, 10.5F, 20), sl, blastPos, 96.0);
                MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_CAMERA_SHAKE, blastPos.x, blastPos.y, blastPos.z, 2.3F, 18), sl, blastPos, 80.0);

                sl.playSound(null, blastPos.x, blastPos.y, blastPos.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 2.4F, 0.48F);
                sl.playSound(null, blastPos.x, blastPos.y, blastPos.z, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 1.8F, 0.55F);
                sl.playSound(null, blastPos.x, blastPos.y, blastPos.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 2.2F, 0.45F);
                sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, blastPos.x, blastPos.y + 0.8, blastPos.z, 3, 1.2, 0.8, 1.2, 0.0);

                for (int i = 0; i < 16; i++) {
                    double a = (Math.PI * 2.0 * i) / 16.0;
                    Vec3 dv = new Vec3(Math.cos(a) * 0.6, 0.72 + sl.random.nextDouble() * 0.45, Math.sin(a) * 0.6);
                    MaguFakeDebrisEntity.spawnDebris(sl, blastPos.add(0, 0.5, 0), dv, Blocks.COBBLESTONE.defaultBlockState(), 0.82F, 50);
                }

                AABB aoe = new AABB(blastPos, blastPos).inflate(8.5);
                for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, aoe,
                        en -> en.isAlive() && !en.getUUID().equals(player.getUUID()))) {
                    float dmg = (e == target) ? 24.0F : 13.5F;
                    applyGuraDamage(sl, player, e, dmg, true, 6.0F);
                    Vec3 out = e.position().subtract(blastPos);
                    if (out.lengthSqr() < 0.05) out = horiz;
                    e.setDeltaMovement(out.normalize().scale(2.15).add(0, 1.55, 0));
                    e.hurtMarked = true;
                }

                data.setKabutoPhase(0);
                data.setKabutoTicks(0);
                data.setKabutoTargetId(-1);
                GuraCapabilityEvents.syncToAll(player);
            }
        }
    }

    // =========================================================================
    // 5. [G] TENCHI MEIDO — HEAVEN & EARTH CONQUEROR'S SPLIT (HAKI BA VUONG 2-PASS)
    // =========================================================================
    private static void startTenchiMeido(ServerPlayer player, IGuraData data) {
        if (data.getCdG() > 0 || data.getMeidoPhase() > 0 || data.getKabutoPhase() > 0) return;

        data.setCdG(scaledCooldown(player, data, CD_G));
        data.setMeidoPhase(1);
        data.setMeidoTicks(0);

        ServerLevel sl = player.serverLevel();
        sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 2.0F, 0.6F);
        sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.4F, 0.52F);
    }

    private static void tickTenchiMeido(ServerPlayer player, IGuraData data) {
        int phase = data.getMeidoPhase();
        if (phase <= 0) return;

        ServerLevel sl = player.serverLevel();
        int ticks = data.getMeidoTicks() + 1;
        data.setMeidoTicks(ticks);

        // Pha 1 (0..10 ticks / 0.5s): Vung cao Murakumogiri + Quake Sphere + Set Haki den-do
        if (phase == 1) {
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 4, 3, false, false));
            sl.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.8, player.getZ(), 5, 0.6, 0.6, 0.6, 0.04);
            if (ticks >= 10) {
                // Pha 2: Nhat bo che doi bau troi & mat dat 22 block!
                data.setMeidoPhase(2);
                Vec3 look = player.getLookAngle();
                Vec3 horiz = new Vec3(look.x, 0, look.z);
                if (horiz.lengthSqr() < 1e-4) horiz = new Vec3(0, 0, 1);
                horiz = horiz.normalize();

                // Vet rach che may tren bau troi (+26 block cao)
                Vec3 skyPos = player.position().add(horiz.scale(14.0)).add(0, 26.0, 0);
                GuraVfxEntity.spawn(sl, player, GuraVfxEntity.TYPE_SKY_SLASH, skyPos, horiz, 36.0F, 3.2F, 48);

                // Luoi song chan dong boc set den-do xe ranh sau 22 block
                Vec3 start = player.getEyePosition().add(horiz.scale(1.6));
                GuraShockwaveEntity.launch(sl, player, GuraShockwaveEntity.MODE_MEIDO_WAVE,
                        start, horiz, 2.1, 4.2F, 18.0F, 11);

                sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 2.0F, 0.45F);
                sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 1.8F, 0.72F);
                GuraCapabilityEvents.syncToAll(player);
            }
            return;
        }

        // Pha 3 (tick 16): BUNG NO HAKI BA VUONG 2-PASS CUC DAI!
        if (phase == 2 && ticks >= 16) {
            Vec3 look = player.getLookAngle();
            Vec3 horiz = new Vec3(look.x, 0, look.z);
            if (horiz.lengthSqr() < 1e-4) horiz = new Vec3(0, 0, 1);
            horiz = horiz.normalize();

            Vec3 impact = player.position().add(horiz.scale(10.5));
            BlockPos g = MaguSkillManager.findGround(sl, BlockPos.containing(impact.x, impact.y + 3.0, impact.z));
            Vec3 center = new Vec3(impact.x, g.getY() + 1.0, impact.z);

            boolean empowered = data.getSeismicPressure() >= 100.0F;
            float hakiRad = empowered ? 18.5F : 15.5F;

            TectonicTerrainDestroyer.carveSeismicCrater(sl, center, empowered ? 9.0 : 7.0, 2.8);
            MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_CONQUEROR_HAKI, center.x, center.y + 1.2, center.z, hakiRad, 30), sl, center, 144.0);
            sl.playSound(null, center.x, center.y, center.z, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 2.6F, 0.48F);
            sl.playSound(null, center.x, center.y, center.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 2.4F, 0.58F);
            sl.playSound(null, center.x, center.y, center.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 2.2F, 0.48F);
            sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, center.x, center.y + 1.0, center.z, 3, 2.0, 1.0, 2.0, 0.0);

            AABB aoe = new AABB(center, center).inflate(hakiRad, 10.0, hakiRad);
            for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, aoe,
                    en -> en.isAlive() && !en.getUUID().equals(player.getUUID()))) {
                applyGuraDamage(sl, player, e, empowered ? 28.0F : 22.0F, true, 8.0F);
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 6));
                Vec3 out = e.position().subtract(center);
                if (out.lengthSqr() < 0.05) out = horiz;
                e.setDeltaMovement(out.normalize().scale(2.1).add(0, 0.95, 0));
                e.hurtMarked = true;
            }

            data.setMeidoPhase(0);
            data.setMeidoTicks(0);
            GuraCapabilityEvents.syncToAll(player);
        }
    }

    // =========================================================================
    // 6. [V] DUAL TSUNAMI — MARINEFORD SEA QUAKE (2 Tam Kinh 6x6 -> 2 Song Than 14b x 18b -> Dai Va Cham!)
    // =========================================================================
    private static void startDualTsunami(ServerPlayer player, IGuraData data) {
        if (data.getCdV() > 0 || data.getTsunamiTicks() > 0 || data.getKabutoPhase() > 0) return;

        ServerLevel sl = player.serverLevel();
        Vec3 aim = MaguSkillManager.raycastPoint(sl, player, 20.0);
        BlockPos g = MaguSkillManager.findGround(sl, BlockPos.containing(aim.x, aim.y + 2.0, aim.z));
        Vec3 look = player.getLookAngle();
        Vec3 horiz = new Vec3(look.x, 0, look.z);
        if (horiz.lengthSqr() < 1e-4) horiz = new Vec3(0, 0, 1);
        Vec3 right = horiz.normalize().cross(new Vec3(0, 1, 0)).normalize();

        data.setCdV(scaledCooldown(player, data, CD_V));
        data.setTsunamiTicks(1);
        data.setTsunamiOrigin(aim.x, g.getY() + 1.0, aim.z, right.x, right.z);

        sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 1.8F, 0.65F);
    }

    private static void tickDualTsunami(ServerPlayer player, IGuraData data) {
        int t = data.getTsunamiTicks();
        if (t <= 0) return;
        ServerLevel sl = player.serverLevel();
        t++;
        data.setTsunamiTicks(t);

        Vec3 center = new Vec3(data.getTsunamiX(), data.getTsunamiY(), data.getTsunamiZ());
        Vec3 right = new Vec3(data.getTsunamiRightX(), 0, data.getTsunamiRightZ()).normalize();

        if (t == 10) {
            // Dam bung 2 ben hong -> 2 Tam Vet Nut Khong Gian 6x6 sang ruc 1.7s!
            Vec3 leftCrack = player.getEyePosition().add(right.scale(-3.2));
            Vec3 rightCrack = player.getEyePosition().add(right.scale(3.2));
            GuraVfxEntity.spawn(sl, player, GuraVfxEntity.TYPE_AIR_CRACK, leftCrack, right.scale(-1), 6.0F, 6.0F, 34);
            GuraVfxEntity.spawn(sl, player, GuraVfxEntity.TYPE_AIR_CRACK, rightCrack, right, 6.0F, 6.0F, 34);
            sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 2.4F, 0.42F);
            sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 1.6F, 0.58F);
            MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_CAMERA_SHAKE, player.getX(), player.getY(), player.getZ(), 1.6F, 14), sl, player.position(), 80.0);
        } else if (t == 16) {
            // Pha 2: 2 Buc Tuong Song Than 3D Khong Lo (cao 14b, rong 18b) troi len o +-22b lao vao nhau suot 3.2s!
            Vec3 leftStart = center.add(right.scale(-22.0));
            Vec3 rightStart = center.add(right.scale(22.0));
            int travelTicks = 64; // 3.2 giay de ngam tron uy luc!
            double speed = 22.0 / travelTicks;
            GuraVfxEntity.spawnTsunamiWave(sl, player, leftStart, right, 18.0F, 14.0F, travelTicks, speed);
            GuraVfxEntity.spawnTsunamiWave(sl, player, rightStart, right.scale(-1), 18.0F, 14.0F, travelTicks, speed);
            sl.playSound(null, center.x, center.y + 4.0, center.z, SoundEvents.GENERIC_SPLASH, SoundSource.PLAYERS, 2.8F, 0.45F);
        } else if (t == 80) {
            // Pha 3: DAI VA CHAM SONG THAN tai tam -> Cot nuoc 20 block + AoE cuc lon + Hat tung!
            MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_WATER_COLLISION, center.x, center.y, center.z, 12.0F, 26), sl, center, 144.0);
            MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_QUAKE_RING, center.x, center.y + 0.2, center.z, 15.0F, 22), sl, center, 128.0);
            MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_CAMERA_SHAKE, center.x, center.y, center.z, 2.4F, 22), sl, center, 112.0);
            GuraVfxEntity.spawn(sl, player, GuraVfxEntity.TYPE_QUAKE_PILLAR, center, new Vec3(0, 1, 0), 6.2F, 20.0F, 28);

            sl.playSound(null, center.x, center.y + 4.0, center.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 2.8F, 0.48F);
            sl.playSound(null, center.x, center.y + 4.0, center.z, SoundEvents.GENERIC_SPLASH, SoundSource.PLAYERS, 3.0F, 0.42F);
            sl.sendParticles(ParticleTypes.SPLASH, center.x, center.y + 5.0, center.z, 140, 5.5, 6.0, 5.5, 0.45);
            sl.sendParticles(ParticleTypes.CLOUD, center.x, center.y + 6.0, center.z, 90, 5.5, 5.0, 5.5, 0.18);

            TectonicTerrainDestroyer.carveSeismicCrater(sl, center, 8.5, 2.0);
            AABB aoe = new AABB(center, center).inflate(13.0, 14.0, 13.0);
            for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, aoe,
                    en -> en.isAlive() && !en.getUUID().equals(player.getUUID()))) {
                applyGuraDamage(sl, player, e, 24.0F, true, 7.0F);
                Vec3 out = e.position().subtract(center);
                if (out.lengthSqr() < 0.05) out = new Vec3(0.4, 0, 0.4);
                e.setDeltaMovement(out.normalize().scale(1.5).add(0, 1.55, 0));
                e.hurtMarked = true;
            }
            data.setTsunamiTicks(0);
            GuraCapabilityEvents.syncToAll(player);
        }
    }

    // =========================================================================
    // 7. [R] SHIMA YURASHI — WORLD SHATTER AWAKENING (ULTIMATE — 100% SEISMIC PRESSURE)
    // =========================================================================
    private static void triggerOrCollapseShima(ServerPlayer player, IGuraData data) {
        if (data.getShimaCastTicks() > 0 || data.getShimaPullTicks() > 0 || data.getShimaSilenceTicks() > 0) return;

        // Bam R lan 2 khi dau truong dang hoat dong -> kich hoat ngay Pha 3 Hut Gom Toan Bo Ke Dich!
        if (data.getShimaDomainTicks() > 0) {
            startShimaPull(player, data);
            return;
        }
        if (data.getCdR() > 0 || data.getSeismicPressure() < 100.0F) return;
        if (data.isSurgeActive()) stopTremorSurge(player, data, true);

        ServerLevel sl = player.serverLevel();
        BlockPos g = MaguSkillManager.findGround(sl, player.blockPosition());
        Vec3 center = new Vec3(player.getX(), g.getY() + 1.0, player.getZ());

        data.setSeismicPressure(0.0F);
        data.setCdR(Math.max(20, Math.round(CD_R * MaguConfig.COOLDOWN_MULTIPLIER.get().floatValue())));
        data.setShimaCenter(center.x, center.y, center.z);
        data.setShimaCastTicks(1);

        // Nghieng The Gioi + Bau Troi Ran Nut + Am thanh nen luc Tu Hoang
        MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_WORLD_TILT, center.x, center.y, center.z, 14.0F, SHIMA_CAST_TICKS + 12), sl, center, 128.0);
        MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_SHATTERED_SKY, center.x, center.y, center.z, 1.0F, SHIMA_CAST_TICKS + SHIMA_DOMAIN_TICKS + SHIMA_PULL_TICKS + 40), sl, center, 160.0);
        sl.playSound(null, center.x, center.y, center.z, SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 2.5F, 0.50F);
        sl.playSound(null, center.x, center.y, center.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 2.0F, 0.42F);
    }

    private static void tickShimaYurashi(ServerPlayer player, IGuraData data) {
        ServerLevel sl = player.serverLevel();
        Vec3 center = new Vec3(data.getShimaX(), data.getShimaY(), data.getShimaZ());

        // --- PHA 1 (1..34 ticks / 1.7s): Hoan anh nam keo khong gian & be nghieng Marineford ---
        int ct = data.getShimaCastTicks();
        if (ct > 0) {
            ct++;
            data.setShimaCastTicks(ct);
            player.setDeltaMovement(Vec3.ZERO);
            player.teleportTo(center.x, center.y, center.z);
            player.fallDistance = 0;

            if (ct % 6 == 0) {
                MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_CAMERA_SHAKE, center.x, center.y, center.z, 0.85F + ct * 0.04F, 8), sl, center, 96.0);
                sl.playSound(null, center.x, center.y, center.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.5F, 0.48F);
            }
            if (ct == 20) {
                // Khoanh khac nam 2 ben khong gian giat manh nghieng xuong!
                sl.playSound(null, center.x, center.y, center.z, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 2.4F, 0.45F);
            }

            if (ct >= SHIMA_CAST_TICKS) {
                // --- BAT DAU PHA 2: SAN PHANG DAU TRUONG DUT GAY 23 BLOCK! ---
                data.setShimaCastTicks(0);
                data.setShimaDomainTicks(1);

                TectonicTerrainDestroyer.flattenTectonicArena(sl, center, 23.0);
                MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_QUAKE_RING, center.x, center.y + 0.2, center.z, 24.0F, 28), sl, center, 160.0);
                MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_CAMERA_SHAKE, center.x, center.y, center.z, 2.6F, 24), sl, center, 144.0);
                sl.playSound(null, center.x, center.y, center.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 2.8F, 0.44F);
                sl.playSound(null, center.x, center.y, center.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 2.5F, 0.55F);

                // 6 khe nut huong tam phat sang trang-xanh 3D chay khap mat dau truong
                for (int i = 0; i < 6; i++) {
                    double a = (Math.PI * 2.0 * i) / 6.0;
                    Vec3 rDir = new Vec3(Math.cos(a), 0, Math.sin(a));
                    GuraVfxEntity.spawn(sl, player, GuraVfxEntity.TYPE_TECTONIC_RIFT,
                            center.add(rDir.scale(2.0)), rDir, 21.0F, 1.8F, SHIMA_DOMAIN_TICKS + SHIMA_PULL_TICKS + 12);
                }

                // Sat thuong khoi dau + lam choang nhe toan bo ke dich (tru casterUuid)
                AABB box = new AABB(center, center).inflate(24.0, 14.0, 24.0);
                for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, box,
                        en -> en.isAlive() && !en.getUUID().equals(player.getUUID()))) {
                    applyGuraDamage(sl, player, e, 16.0F, true, 0.0F);
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 55, 3));
                    e.setDeltaMovement(0, 0.65, 0);
                    e.hurtMarked = true;
                }
                GuraCapabilityEvents.syncToAll(player);
            }
            return;
        }

        // --- PHA 2 (6 giay / 120 ticks): Dau Truong Dut Gay tu dong bung cot chan dong moi 1.2s ---
        int dt = data.getShimaDomainTicks();
        if (dt > 0 && data.getShimaPullTicks() == 0 && data.getShimaSilenceTicks() == 0) {
            dt++;
            data.setShimaDomainTicks(dt);

            if (dt % 24 == 0) {
                AABB box = new AABB(center, center).inflate(23.5, 12.0, 23.5);
                List<LivingEntity> enemies = sl.getEntitiesOfClass(LivingEntity.class, box,
                        en -> en.isAlive() && !en.getUUID().equals(player.getUUID()));
                for (int i = 0; i < Math.min(3, enemies.size()); i++) {
                    LivingEntity t = enemies.get(i);
                    Vec3 pPos = new Vec3(t.getX(), center.y, t.getZ());
                    GuraVfxEntity.spawn(sl, player, GuraVfxEntity.TYPE_QUAKE_PILLAR, pPos, new Vec3(0, 1, 0), 3.0F, 11.0F, 18);
                    applyGuraDamage(sl, player, t, 8.5F, true, 0.0F);
                    t.setDeltaMovement(0, 0.95, 0);
                    t.hurtMarked = true;
                    sl.playSound(null, pPos.x, pPos.y, pPos.z, SoundEvents.DEEPSLATE_BREAK, SoundSource.PLAYERS, 1.5F, 0.52F);
                }
            }
            if (dt >= SHIMA_DOMAIN_TICKS) {
                startShimaPull(player, data);
            }
            return;
        }

        // --- PHA 3 (1.7s / 34 ticks): TECTONIC COLLAPSE PULL — Hut gom toan bo ke dich vao tam! ---
        int pt = data.getShimaPullTicks();
        if (pt > 0) {
            pt++;
            data.setShimaPullTicks(pt);
            float prog = Math.min(1.0F, pt / (float) SHIMA_PULL_TICKS);
            Vec3 eyeCenter = center.add(0, 2.2, 0);

            AABB pullBox = new AABB(center, center).inflate(26.0, 18.0, 26.0);
            for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, pullBox,
                    en -> en.isAlive() && !en.getUUID().equals(player.getUUID()))) {
                Vec3 toCenter = eyeCenter.subtract(e.position());
                double horizDist = Math.sqrt(toCenter.x * toCenter.x + toCenter.z * toCenter.z);
                if (horizDist > 1.8) {
                    Vec3 hd = new Vec3(toCenter.x, 0, toCenter.z).normalize();
                    Vec3 swirl = new Vec3(-hd.z, 0, hd.x).scale(0.35);
                    double spd = 0.52 + prog * 0.58 + Math.min(0.45, horizDist * 0.03);
                    double vy = (e.getY() < eyeCenter.y) ? Math.min(0.38, (eyeCenter.y - e.getY()) * 0.28 + 0.14) : -0.05;
                    e.setDeltaMovement(hd.scale(spd).add(swirl).add(0, vy, 0));
                } else {
                    double spin = pt * 0.55 + e.getId();
                    e.setDeltaMovement(
                            (eyeCenter.x + Math.cos(spin) * 0.9 - e.getX()) * 0.45,
                            (eyeCenter.y + 0.5 - e.getY()) * 0.35,
                            (eyeCenter.z + Math.sin(spin) * 0.9 - e.getZ()) * 0.45
                    );
                }
                e.fallDistance = 0;
                e.hurtMarked = true;
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 12, 6, false, false));
                if (pt % 8 == 0) {
                    applyGuraDamage(sl, player, e, 2.4F, false, 0.0F);
                }
            }

            if (pt % 6 == 0) {
                MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_CAMERA_SHAKE, center.x, center.y, center.z, 0.85F + prog * 1.0F, 8), sl, center, 96.0);
                sl.playSound(null, center.x, center.y, center.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.6F, 0.55F + prog * 0.35F);
            }

            if (pt >= SHIMA_PULL_TICKS) {
                data.setShimaPullTicks(0);
                data.setShimaSilenceTicks(1); // Khoang lang 0.25s nen ap suat cuc dai
                GuraCapabilityEvents.syncToAll(player);
            }
            return;
        }

        // --- PHA 4: 0.25s KHOANG LANG NEN AP SUAT -> DAI NO VO THE GIOI + HAKI BA VUONG CUC DAI! ---
        int st = data.getShimaSilenceTicks();
        if (st > 0) {
            st++;
            data.setShimaSilenceTicks(st);
            if (st >= SHIMA_SILENCE_TICKS) {
                detonateShimaYurashi(player, data);
            }
        }
    }

    private static void startShimaPull(ServerPlayer player, IGuraData data) {
        if (data.getShimaPullTicks() > 0) return;
        data.setShimaPullTicks(1);
        ServerLevel sl = player.serverLevel();
        Vec3 center = new Vec3(data.getShimaX(), data.getShimaY(), data.getShimaZ());
        sl.playSound(null, center.x, center.y, center.z, SoundEvents.WITHER_AMBIENT, SoundSource.PLAYERS, 2.2F, 0.52F);
        GuraCapabilityEvents.syncToAll(player);
    }

    private static void detonateShimaYurashi(ServerPlayer player, IGuraData data) {
        ServerLevel sl = player.serverLevel();
        Vec3 center = new Vec3(data.getShimaX(), data.getShimaY(), data.getShimaZ());

        // Ho tam chan sau giua dau truong
        TectonicTerrainDestroyer.carveSeismicCrater(sl, center, 15.0, 3.8);

        // Vo tan vom kinh 3D + Cot chan dong xuyen troi + Vu No Haki Ba Vuong 2-pass quy mo TOI DA 24 block!
        MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_GLASS_SHATTER, center.x, center.y + 3.0, center.z, 18.0F, 34), sl, center, 160.0);
        MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_CONQUEROR_HAKI, center.x, center.y + 2.2, center.z, 25.0F, 38), sl, center, 176.0);
        GuraVfxEntity.spawn(sl, player, GuraVfxEntity.TYPE_QUAKE_PILLAR, center, new Vec3(0, 1, 0), 8.5F, 32.0F, 40);

        sl.playSound(null, center.x, center.y, center.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 3.2F, 0.40F);
        sl.playSound(null, center.x, center.y, center.z, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 3.0F, 0.44F);
        sl.playSound(null, center.x, center.y, center.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 2.8F, 0.50F);
        sl.playSound(null, center.x, center.y, center.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 3.0F, 0.38F);
        sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, center.x, center.y + 2.0, center.z, 6, 4.5, 2.5, 4.5, 0.0);

        AABB finBox = new AABB(center, center).inflate(26.0, 20.0, 26.0);
        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, finBox,
                en -> en.isAlive() && !en.getUUID().equals(player.getUUID()))) {
            applyGuraDamage(sl, player, e, 34.0F, true, 0.0F);
            Vec3 out = e.position().subtract(center);
            if (out.lengthSqr() < 0.05) out = new Vec3(0.4, 0, 0.4);
            e.setDeltaMovement(out.normalize().scale(2.4).add(0, 1.55, 0));
            e.hurtMarked = true;
        }

        data.setShimaDomainTicks(0);
        data.setShimaPullTicks(0);
        data.setShimaSilenceTicks(0);
        GuraCapabilityEvents.syncToAll(player);
    }

    // =========================================================================
    // 8. [F] TREMOR SURGE — QUAKE AURA & AIR SHATTER (Toggle + Luot nuoc + Dap vo khong khi!)
    // =========================================================================
    private static void toggleTremorSurge(ServerPlayer player, IGuraData data) {
        if (data.isSurgeActive()) {
            stopTremorSurge(player, data, true);
            return;
        }
        if (data.getCdF() > 0 || data.getKabutoPhase() > 0) return;

        data.setSurgeActive(true);
        data.setSurgeTicks(0);
        data.setAirHopsUsed(0);
        data.setFallImmuneTicks(100);
        setGuraStepHeight(player, true);

        ServerLevel sl = player.serverLevel();
        sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.2F, 0.88F);
        sl.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.0, player.getZ(), 18, 0.6, 0.7, 0.6, 0.1);
    }

    public static void stopTremorSurge(ServerPlayer player, IGuraData data, boolean applyCooldown) {
        if (!data.isSurgeActive()) return;
        data.setSurgeActive(false);
        data.setSurgeTicks(0);
        data.setAirHopsUsed(0);
        data.setFallImmuneTicks(60); // Giu mien sat thuong roi khi vua ha canh
        setGuraStepHeight(player, false);
        if (applyCooldown) {
            data.setCdF(scaledCooldown(player, data, CD_F));
        }
    }

    /**
     * Dap Vo Khong Khi khi bam Space tren khong luc dang bat [F] (toi da 5 lan lien tiep).
     */
    private static void triggerAirShatterHop(ServerPlayer player, IGuraData data) {
        if (!data.isSurgeActive() || player.onGround() || data.getAirHopsUsed() >= 5) return;

        data.setAirHopsUsed(data.getAirHopsUsed() + 1);
        data.setFallImmuneTicks(80);

        ServerLevel sl = player.serverLevel();
        Vec3 feet = player.position();
        Vec3 look = player.getLookAngle().normalize();

        // Tam kinh khong gian tron 2.5 block nut toac duoi ban chan!
        GuraVfxEntity.spawn(sl, player, GuraVfxEntity.TYPE_AIR_HOP_CRACK, feet.add(0, -0.05, 0), new Vec3(0, 1, 0), 2.5F, 1.0F, 18);
        MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_QUAKE_RING, feet.x, feet.y, feet.z, 2.8F, 10), sl, feet, 48.0);
        sl.playSound(null, feet.x, feet.y, feet.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.4F, 0.78F);
        sl.sendParticles(ParticleTypes.CLOUD, feet.x, feet.y, feet.z, 12, 0.5, 0.1, 0.5, 0.08);
        sl.sendParticles(ParticleTypes.END_ROD, feet.x, feet.y, feet.z, 8, 0.5, 0.1, 0.5, 0.06);

        player.setDeltaMovement(look.x * 1.12, Math.max(0.72, look.y * 0.85 + 0.55), look.z * 1.12);
        player.hurtMarked = true;
        player.fallDistance = 0;
    }

    private static void tickTremorSurge(ServerPlayer player, IGuraData data) {
        if (!data.isSurgeActive()) return;

        ServerLevel sl = player.serverLevel();
        int st = data.getSurgeTicks() + 1;
        data.setSurgeTicks(st);
        data.setFallImmuneTicks(40);
        player.fallDistance = 0;

        if (st >= SURGE_MAX_TICKS) {
            stopTremorSurge(player, data, true);
            return;
        }
        if (player.onGround()) {
            data.setAirHopsUsed(0);
        }

        Vec3 look = player.getLookAngle();
        Vec3 horiz = new Vec3(look.x, 0, look.z);
        if (horiz.lengthSqr() < 1e-4) horiz = new Vec3(0, 0, 1);
        horiz = horiz.normalize();
        Vec3 side = horiz.cross(new Vec3(0, 1, 0)).normalize();

        BlockPos feet = player.blockPosition();
        BlockPos below = feet.below();
        boolean onWater = sl.getFluidState(feet).is(FluidTags.WATER) || sl.getFluidState(below).is(FluidTags.WATER);

        double speed = 0.88;
        double vy = player.getDeltaMovement().y;
        if (onWater) {
            double surfY = sl.getFluidState(feet).is(FluidTags.WATER) ? feet.getY() + 0.92 : below.getY() + 0.92;
            vy = (player.getY() < surfY) ? Math.min(0.28, (surfY - player.getY()) * 0.65) : 0.0;
            player.setOnGround(true);
            data.setAirHopsUsed(0);

            Vec3 lw = player.position().add(side.scale(-0.9)).add(0, 0.15, 0);
            Vec3 rw = player.position().add(side.scale(0.9)).add(0, 0.15, 0);
            sl.sendParticles(ParticleTypes.SPLASH, lw.x, lw.y, lw.z, 5, 0.2, 0.15, 0.2, 0.12);
            sl.sendParticles(ParticleTypes.SPLASH, rw.x, rw.y, rw.z, 5, 0.2, 0.15, 0.2, 0.12);
            sl.sendParticles(ParticleTypes.BUBBLE_POP, player.getX() - horiz.x * 0.8, player.getY() + 0.15, player.getZ() - horiz.z * 0.8, 4, 0.35, 0.1, 0.35, 0.05);
        } else if (player.onGround()) {
            // Tu dong don co/hoa duoi buoc chan & de lai vong chan dong nhe
            if (st % 4 == 0) {
                VolcanicTerrainDestroyer.clearFoliageInRadius(sl, player.position(), 2.0);
                MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_QUAKE_RING, player.getX(), player.getY() + 0.08, player.getZ(), 1.9F, 7), sl, player.position(), 40.0);
            }
        }

        // Di chuyen sieu toc tren mat dat / mat nuoc, giu luot muot tren khong
        if (player.onGround() || onWater) {
            player.setDeltaMovement(horiz.x * speed, vy, horiz.z * speed);
        } else {
            player.setDeltaMovement(player.getDeltaMovement().x * 0.92 + horiz.x * 0.09, Math.max(-0.22, vy), player.getDeltaMovement().z * 0.92 + horiz.z * 0.09);
        }
        player.hurtMarked = true;

        if (st % 3 == 0) {
            sl.sendParticles(ParticleTypes.END_ROD, player.getX() - horiz.x * 0.5, player.getY() + 0.7, player.getZ() - horiz.z * 0.5, 2, 0.3, 0.4, 0.3, 0.02);
        }

        // Can qua mob: sat thuong rung chan nhe & hat vang sang hai ben
        if (st % 5 == 0) {
            AABB box = player.getBoundingBox().inflate(1.2);
            for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, box, en -> en != player && en.isAlive())) {
                applyGuraDamage(sl, player, e, 3.2F, false, 1.5F);
                double sgn = e.position().subtract(player.position()).dot(side) >= 0 ? 1.0 : -1.0;
                e.setDeltaMovement(side.scale(sgn * 0.95).add(horiz.scale(0.35)).add(0, 0.4, 0));
                e.hurtMarked = true;
            }
        }
    }

    // =========================================================================
    // MAIN SERVER PLAYER TICK
    // =========================================================================
    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;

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
            if (data.getFallImmuneTicks() > 0) data.setFallImmuneTicks(data.getFallImmuneTicks() - 1);

            if (data.getM1ResetTicks() > 0) {
                data.setM1ResetTicks(data.getM1ResetTicks() - 1);
                if (data.getM1ResetTicks() == 0) { data.setM1Combo(0); dirty = true; }
            }

            // Seismic Pressure nguoi dan sau 8s (160 ticks) khong giao tranh
            if (isInsideOwnShimaArena(player, data)) {
                data.setCombatIdleTicks(0);
            } else {
                data.setCombatIdleTicks(data.getCombatIdleTicks() + 1);
                if (data.getCombatIdleTicks() > 160 && data.getSeismicPressure() > 0.0F) {
                    data.setSeismicPressure(data.getSeismicPressure() - 0.12F);
                    dirty = true;
                }
            }

            // Tu luc [Z] Kaishin
            if (data.getChargingSkill() == IGuraData.CHARGE_Z) {
                int ct = data.getChargeTicks() + 1;
                data.setChargeTicks(Math.min(ct, Z_MAX_CHARGE));
                dirty = true;
                ServerLevel sl = player.serverLevel();
                Vec3 hand = player.getEyePosition().add(player.getLookAngle().scale(0.9)).add(0, -0.25, 0);
                sl.sendParticles(ParticleTypes.CLOUD, hand.x, hand.y, hand.z, 3, 0.5, 0.5, 0.5, 0.02);
                sl.sendParticles(ParticleTypes.END_ROD, hand.x, hand.y, hand.z, 3, 0.45, 0.45, 0.45, 0.01);
                if (ct >= Z_MAX_CHARGE + 6) releaseChargeZ(player, data);
            }

            tickGekishin(player, data);
            tickKabutowari(player, data);
            tickTenchiMeido(player, data);
            tickDualTsunami(player, data);
            tickShimaYurashi(player, data);
            tickTremorSurge(player, data);

            if (dirty || player.tickCount % 4 == 0) {
                GuraCapabilityEvents.syncToAll(player);
            }
        });
    }

    private static void hitLine(ServerLevel sl, ServerPlayer caster, Vec3 origin, Vec3 dir,
                                double reach, double radius, float damage, double kb, double upKb,
                                int slowTicks, boolean armorPierce, float pressureGain) {
        Vec3 end = origin.add(dir.scale(reach));
        AABB box = new AABB(origin, end).inflate(radius);
        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, box,
                en -> en.isAlive() && !en.getUUID().equals(caster.getUUID()))) {
            Vec3 rel = e.position().add(0, e.getBbHeight() * 0.5, 0).subtract(origin);
            double proj = rel.dot(dir);
            if (proj >= -0.5 && proj <= reach + 0.5) {
                Vec3 closest = origin.add(dir.scale(Math.max(0.0, proj)));
                if (closest.distanceTo(e.position().add(0, e.getBbHeight() * 0.5, 0)) <= radius + e.getBbWidth() * 0.5) {
                    applyGuraDamage(sl, caster, e, damage, armorPierce, pressureGain);
                    if (slowTicks > 0) e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, slowTicks, 4));
                    e.setDeltaMovement(dir.scale(kb).add(0, upKb, 0));
                    e.hurtMarked = true;
                }
            }
        }
    }

    private static void setGuraStepHeight(ServerPlayer player, boolean active) {
        AttributeInstance attr = player.getAttribute(ForgeMod.STEP_HEIGHT_ADDITION.get());
        if (attr == null) return;
        if (active) {
            if (attr.getModifier(GURA_STEP_UUID) == null) {
                attr.addTransientModifier(new AttributeModifier(GURA_STEP_UUID, "GuraSurgeStep", 0.65, AttributeModifier.Operation.ADDITION));
            }
        } else {
            attr.removeModifier(GURA_STEP_UUID);
        }
    }
}
