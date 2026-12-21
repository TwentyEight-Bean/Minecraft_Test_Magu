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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * Bo dieu khien trung tam Gura Gura no Mi (TOTAL REWORK — True Emperor of the Sea Edition):
 *  - Co che doc ban Neo Vet Nut Khong Gian (Spatial Fracture Anchors, toi da 5 neo tren san)
 *  - [M1] Heavy Quake Strikes / Murakumogiri Arts (3 nhip nang tay)
 *  - [Z]  Kaishin — Reality Shatter Wall (10x10 Voronoi Anchor 6s + Song phang 9x26b cay hem dut gay)
 *  - [X]  Resonance Rupture (Nhanh 1: Kich no day chuyen toan bo Neo; Nhanh 2: 5 Phien da dia tang 3D)
 *  - [C]  Spatial Clamp (Mo 2 tuong 8x8 hai ben -> Vo tay ep nat -> Cot chan dong + Neo 6x6)
 *  - [G]  Murakumogiri: Heaven-Splitting Clash (Chem 180 do che troi + Haki 2-pass + Ap Che <=25 HP)
 *  - [V]  Seaquake: Twin Abyssal Tsunamis (2 tuong 12x12 -> 2 Song Than 15x21b -> Cot nuoc 22b)
 *  - [R]  Shima Yurashi — Tilting the World (Tum khong gian + Be nghieng dia tang Trai-Len/Phai-Xuong + Truot nghieng + Vo vom troi 36b)
 *  - [F]  Tectonic Vault (3 tich tru: Dap vo khong khi 5x5 Anchor phong 16b | Nhin xuong >55 do: Earthsplitter Dive!)
 */
public final class GuraSkillManager {
    public static final int CD_M1 = 11;   // Nhip danh dam, nang tay chuan Tu Hoang
    public static final int CD_Z = 95;    // 4.75s
    public static final int CD_X = 110;   // 5.5s
    public static final int CD_C = 170;   // 8.5s
    public static final int CD_G = 220;   // 11.0s
    public static final int CD_V = 280;   // 14.0s
    public static final int CD_R = 380;   // 19.0s
    public static final int VAULT_RECHARGE_TICKS = 70; // 3.5s / 1 tich tru

    public static final int SHIMA_LEAP_TICKS = 14;  // 0.7s nhay cao +10.5 block len khong trung!
    public static final int SHIMA_GRAB_TICKS = 46;  // 0.7s -> 2.3s lo lung tren khong tum bau troi 36b
    public static final int SHIMA_TILT_TICKS = 98;  // 2.3s -> 4.9s be nghieng the gioi tu tren cao!
    public static final int SHIMA_END_TICKS  = 128; // 4.9s -> 6.4s vo vom troi Haki & ha canh an toan

    private GuraSkillManager() {}

    public static void handleInput(ServerPlayer player, int action) {
        player.getCapability(GuraDataProvider.GURA_DATA).ifPresent(data -> {
            if (!data.hasFruit()) return;
            if (data.isInvulnerableSkillState()) return;

            switch (action) {
                case GuraInputC2S.ACTION_M1 -> triggerM1(player, data);
                case GuraInputC2S.ACTION_Z_PRESS -> startKaishin(player, data);
                case GuraInputC2S.ACTION_X_PRESS -> triggerResonanceRupture(player, data);
                case GuraInputC2S.ACTION_C_PRESS -> startSpatialClamp(player, data);
                case GuraInputC2S.ACTION_G_PRESS -> startHeavenSplitter(player, data);
                case GuraInputC2S.ACTION_V_PRESS -> startTwinTsunamis(player, data);
                case GuraInputC2S.ACTION_R_PRESS -> startShimaYurashi(player, data);
                case GuraInputC2S.ACTION_F_PRESS -> triggerTectonicVault(player, data);
                default -> {}
            }
            GuraCapabilityEvents.syncToAll(player);
        });
    }

    // =========================================================================
    // SPATIAL FRACTURE ANCHOR MANAGEMENT & DAMAGE HELPERS
    // =========================================================================
    public static boolean isHoldingMurakumogiri(ServerPlayer player) {
        return player.getMainHandItem().is(GuraItems.MURAKUMOGIRI.get());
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
    // 1. [M1] HEAVY QUAKE STRIKES / MURAKUMOGIRI ARTS (Combo 3 nhip nang tay)
    // =========================================================================
    private static void triggerM1(ServerPlayer player, IGuraData data) {
        if (data.getCdM1() > 0 || data.getKaishinTicks() > 0 || data.getClampPhase() > 0 || data.getMeidoPhase() > 0) return;

        ServerLevel sl = player.serverLevel();
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle().normalize();
        boolean bisento = isHoldingMurakumogiri(player);
        int step = data.getM1Combo();

        if (!bisento) {
            if (step == 0 || step == 1) {
                // Nhip 1 & 2: Dam moc nang tay boc Bong Chan Dong (4.5b) -> no vet nut kinh 2.5b ngay tren nguc muc tieu!
                List<LivingEntity> hitList = hitLine(sl, player, eye, look, 4.7, 2.0, 7.2F, 0.55, 0.22, 10, false);
                Vec3 fxPos = hitList.isEmpty() ? eye.add(look.scale(2.5)) : hitList.get(0).position().add(0, hitList.get(0).getBbHeight() * 0.55, 0);
                SpatialFractureEntity.spawn(sl, player, fxPos, look, 2.5F, 14, false, false);
                MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_CAMERA_SHAKE, fxPos.x, fxPos.y, fxPos.z, 0.45F, 4), sl, fxPos, 32.0);
                data.setM1Combo(step + 1);
                data.setCdM1(CD_M1);
            } else {
                // Nhip 3 (Air-Punch Finisher): Xe toac Tam Vet Nut Voronoi 5x5 (1.4s) + song ap luc 11 block!
                Vec3 crackPos = eye.add(look.scale(2.2));
                SpatialFractureEntity.spawn(sl, player, crackPos, look, 5.0F, 28, false, true);
                GuraShockwaveEntity.launch(sl, player, GuraShockwaveEntity.MODE_M1_WAVE, crackPos, look, 1.85, 4.4F, 11.5F, 6);
                MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_CAMERA_SHAKE, crackPos.x, crackPos.y, crackPos.z, 0.95F, 8), sl, crackPos, 48.0);
                data.setM1Combo(0);
                data.setCdM1(CD_M1 + 7);
            }
        } else {
            if (step == 0 || step == 1) {
                // Nhip 1 & 2 Murakumogiri: Quet vong cung dai dao rong 6 block keo vet ran trang-den
                Vec3 slashPos = eye.add(look.scale(3.1));
                hitLine(sl, player, eye, look, 6.0, 3.1, 9.2F, 0.72, 0.25, 10, false);
                MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_BLADE_ARC, slashPos.x, slashPos.y - 0.1, slashPos.z, 4.2F, 9, player.getYRot() + (step == 0 ? -18F : 22F)), sl, slashPos, 56.0);
                sl.playSound(null, slashPos.x, slashPos.y, slashPos.z, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.4F, step == 0 ? 0.62F : 0.76F);
                sl.playSound(null, slashPos.x, slashPos.y, slashPos.z, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 0.9F, 0.85F);
                data.setM1Combo(step + 1);
                data.setCdM1(CD_M1 + 1);
            } else {
                // Nhip 3 (Bisento Quake Thrust): Dam thang xuyen hang ke dich + xe toac vet nut 5.5x5.5 dau luoi dao!
                Vec3 tipPos = eye.add(look.scale(3.2));
                SpatialFractureEntity.spawn(sl, player, tipPos, look, 5.5F, 30, false, true);
                hitLine(sl, player, eye, look, 10.5, 2.4, 13.5F, 1.45, 0.50, 14, true);
                BlockPos g = MaguSkillManager.findGround(sl, BlockPos.containing(tipPos.x, tipPos.y, tipPos.z));
                VolcanicTerrainDestroyer.clearFoliageInRadius(sl, new Vec3(tipPos.x, g.getY() + 1.0, tipPos.z), 5.5);
                MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_QUAKE_RING, tipPos.x, g.getY() + 1.1, tipPos.z, 5.5F, 12), sl, tipPos, 64.0);
                data.setM1Combo(0);
                data.setCdM1(CD_M1 + 8);
            }
        }
        data.setM1AnimTicks(9);
        data.setM1ResetTicks(52);
    }

    // =========================================================================
    // 2. [Z] KAISHIN — REALITY SHATTER WALL (10x10 Voronoi Anchor 6s + 9x26b Flat Shockwave Wall)
    // =========================================================================
    private static void startKaishin(ServerPlayer player, IGuraData data) {
        if (data.getCdZ() > 0 || data.getKaishinTicks() > 0 || data.getClampPhase() > 0 || data.getMeidoPhase() > 0) return;

        data.setCdZ(scaledCooldown(CD_Z));
        data.setKaishinTicks(1);
        ServerLevel sl = player.serverLevel();
        sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.3F, 0.55F);
    }

    private static void tickKaishin(ServerPlayer player, IGuraData data) {
        int t = data.getKaishinTicks();
        if (t <= 0) return;
        t++;
        data.setKaishinTicks(t);

        // Tick 7: Dam thoc vao khong khi -> Xe toac 10x10 Voronoi + Buc tuong song phang 9x26b!
        if (t == 7) {
            ServerLevel sl = player.serverLevel();
            Vec3 look = player.getLookAngle().normalize();
            Vec3 punchPos = player.getEyePosition().add(look.scale(2.4));

            MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_CAMERA_SHAKE, punchPos.x, punchPos.y, punchPos.z, 1.9F, 12), sl, punchPos, 72.0);
            SpatialFractureEntity.spawn(sl, player, punchPos, look, 10.0F, 120, true, true);
            GuraShockwaveEntity.launch(sl, player, GuraShockwaveEntity.MODE_KAISHIN_WALL,
                    punchPos, look, 1.95, 9.0F, 21.0F, 14);
            GuraCapabilityEvents.syncToAll(player);
        } else if (t >= 13) {
            data.setKaishinTicks(0);
            GuraCapabilityEvents.syncToAll(player);
        }
    }

    // =========================================================================
    // 3. [X] RESONANCE RUPTURE — 2 SMART BRANCHES (Chain Detonate Anchors OR 5 Tectonic Stone Slabs)
    // =========================================================================
    private static void triggerResonanceRupture(ServerPlayer player, IGuraData data) {
        if (data.getCdX() > 0 || data.getClampPhase() > 0 || data.getMeidoPhase() > 0) return;

        ServerLevel sl = player.serverLevel();
        List<SpatialFractureEntity> anchors = getActiveAnchors(sl, player, 36.0);
        data.setCdX(scaledCooldown(CD_X));

        if (!anchors.isEmpty()) {
            // --- NHANH 1: KICH NO DAY CHUYEN TOAN BO NEO VET NUT TRONG BAN KINH 36 BLOCK! ---
            data.setRuptureAnimMode(1); // Bop tay rut manh
            data.setRuptureAnimTicks(12);
            sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 1.3F, 0.65F);

            for (SpatialFractureEntity f : anchors) {
                f.detonateResonance(sl, player);
            }
            data.setActiveFractureCount(0);
        } else {
            // --- NHANH 2: DON DIA CHAN — DAY TROI 5 PHIEN DA DIA TANG KHONG LO 3D NGHIENG GOC! ---
            data.setRuptureAnimMode(2); // Giam manh chan xuong dat
            data.setRuptureAnimTicks(14);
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

            // 5 Phien Da Dia Tang 3D nghieng vao tam (cao 4-5 block) kep hat tung ke dich!
            for (int i = 0; i < 5; i++) {
                double a = (Math.PI * 2.0 * i) / 5.0 + sl.random.nextDouble() * 0.25;
                double rad = 2.6 + sl.random.nextDouble() * 1.1;
                Vec3 sPos = center.add(Math.cos(a) * rad, -0.4, Math.sin(a) * rad);
                float yaw = (float) Math.toDegrees(Math.atan2(-Math.cos(a), -Math.sin(a)));
                float h = 4.2F + (i % 2) * 0.9F;
                TectonicSlabEntity.spawn(sl, sPos, groundSt, h, yaw, 24.0F + (i % 3) * 4.0F, 48);
            }

            AABB aoe = new AABB(center, center).inflate(5.8, 5.0, 5.8);
            for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, aoe,
                    en -> en.isAlive() && !en.getUUID().equals(player.getUUID()))) {
                applyGuraDamage(sl, player, e, 16.5F, true);
                e.setDeltaMovement(e.getDeltaMovement().x * 0.2, 1.38, e.getDeltaMovement().z * 0.2);
                e.hurtMarked = true;
            }
        }
    }

    // =========================================================================
    // 4. [C] SPATIAL CLAMP — TWIN-WALL REALITY CRUSH (2 Tuong 8x8 -> Vo Tay Ep Nat -> Neo 6x6!)
    // =========================================================================
    private static void startSpatialClamp(ServerPlayer player, IGuraData data) {
        if (data.getCdC() > 0 || data.getClampPhase() > 0 || data.getMeidoPhase() > 0) return;

        ServerLevel sl = player.serverLevel();
        Vec3 aim = MaguSkillManager.raycastPoint(sl, player, 20.0);
        // Uu tien khoa vao muc tieu gan tam ngam trong 20 block
        Vec3 look = player.getLookAngle().normalize();
        List<LivingEntity> aimed = hitLineFindOnly(sl, player, player.getEyePosition(), look, 20.0, 2.8);
        Vec3 center = aimed.isEmpty() ? aim : aimed.get(0).position().add(0, 1.2, 0);
        BlockPos g = MaguSkillManager.findGround(sl, BlockPos.containing(center.x, center.y + 1.0, center.z));
        Vec3 clampPos = new Vec3(center.x, Math.max(g.getY() + 3.2, center.y), center.z);

        Vec3 horiz = new Vec3(look.x, 0, look.z);
        if (horiz.lengthSqr() < 1e-4) horiz = new Vec3(0, 0, 1);
        Vec3 right = horiz.normalize().cross(new Vec3(0, 1, 0)).normalize();

        data.setCdC(scaledCooldown(CD_C));
        data.setClampPhase(1);
        data.setClampTicks(0);
        data.setClampCenter(clampPos.x, clampPos.y, clampPos.z, right.x, right.z);

        // Pha 1: Mo 2 Buc Tuong Vet Nut Voronoi 8x8 song song o Trai & Phai (+-6 block)
        SpatialFractureEntity.spawn(sl, player, clampPos.add(right.scale(-6.0)), right, 8.0F, 14, false, false);
        SpatialFractureEntity.spawn(sl, player, clampPos.add(right.scale(6.0)), right.scale(-1), 8.0F, 14, false, false);

        AABB slowBox = new AABB(clampPos, clampPos).inflate(6.8, 5.0, 6.8);
        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, slowBox,
                en -> en.isAlive() && !en.getUUID().equals(player.getUUID()))) {
            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 24, 5, false, false));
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

        // Pha 1 -> Pha 2 tai tick 13 (0.65s): Vo manh 2 tay -> 2 tuong 8x8 lao sap vao giua trong 10 ticks!
        if (phase == 1 && t >= 13) {
            data.setClampPhase(2);
            SpatialFractureEntity leftW = SpatialFractureEntity.spawn(sl, player, center.add(right.scale(-6.0)), right, 8.0F, 11, false, false);
            SpatialFractureEntity rightW = SpatialFractureEntity.spawn(sl, player, center.add(right.scale(6.0)), right.scale(-1), 8.0F, 11, false, false);
            leftW.setDeltaMovement(right.scale(0.60));
            rightW.setDeltaMovement(right.scale(-0.60));
            sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 1.5F, 0.72F);
            GuraCapabilityEvents.syncToAll(player);
            return;
        }

        if (phase == 2) {
            // Ep gom toan bo mob vao chinh giua tam trong luc 2 tuong lao sap
            AABB box = new AABB(center, center).inflate(6.6, 5.0, 6.6);
            for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, box,
                    en -> en.isAlive() && !en.getUUID().equals(player.getUUID()))) {
                Vec3 pull = center.subtract(e.position()).scale(0.32);
                e.setDeltaMovement(pull.x, 0.05, pull.z);
                e.hurtMarked = true;
            }

            // Pha 3 tai tick 23: Hai tuong dam sam vao nhau -> No cot chan dong doc + de lai Neo 6x6!
            if (t >= 23) {
                BlockPos g = MaguSkillManager.findGround(sl, BlockPos.containing(center.x, center.y + 1.0, center.z));
                Vec3 groundCenter = new Vec3(center.x, g.getY() + 1.0, center.z);

                TectonicTerrainDestroyer.carveSeismicCrater(sl, groundCenter, 6.5, 2.4);
                GuraVfxEntity.spawn(sl, player, GuraVfxEntity.TYPE_QUAKE_PILLAR, groundCenter, new Vec3(0, 1, 0), 4.5F, 17.0F, 26);
                MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_VORONOI_SHATTER, center.x, center.y, center.z, 10.0F, 28), sl, center, 112.0);
                MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_QUAKE_RING, groundCenter.x, groundCenter.y + 0.12, groundCenter.z, 9.5F, 18), sl, groundCenter, 96.0);
                MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_CAMERA_SHAKE, center.x, center.y, center.z, 2.1F, 16), sl, center, 80.0);

                sl.playSound(null, center.x, center.y, center.z, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 2.4F, 0.50F);
                sl.playSound(null, center.x, center.y, center.z, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 1.8F, 0.55F);
                sl.playSound(null, center.x, center.y, center.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 2.2F, 0.48F);

                for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(6.8, 6.0, 6.8),
                        en -> en.isAlive() && !en.getUUID().equals(player.getUUID()))) {
                    applyGuraDamage(sl, player, e, 23.0F, true);
                    e.setDeltaMovement(0, 1.62, 0);
                    e.hurtMarked = true;
                }

                // De lai 1 Neo Vet Nut 6x6 ngay tam vu no trong 6 giay (120 ticks)
                SpatialFractureEntity.spawn(sl, player, center, player.getLookAngle(), 6.0F, 120, true, false);

                data.setClampPhase(0);
                data.setClampTicks(0);
                GuraCapabilityEvents.syncToAll(player);
            }
        }
    }

    // =========================================================================
    // 5. [G] MURAKUMOGIRI: HEAVEN-SPLITTING CLASH (180° Cleave + Sky Split + 2-Pass Haki + <=25 HP Suppression)
    // =========================================================================
    private static void startHeavenSplitter(ServerPlayer player, IGuraData data) {
        if (data.getCdG() > 0 || data.getMeidoPhase() > 0 || data.getClampPhase() > 0) return;

        data.setCdG(scaledCooldown(CD_G));
        data.setMeidoPhase(1);
        data.setMeidoTicks(0);

        ServerLevel sl = player.serverLevel();
        sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 2.2F, 0.55F);
        sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 1.5F, 0.58F);
    }

    private static void tickHeavenSplitter(ServerPlayer player, IGuraData data) {
        int phase = data.getMeidoPhase();
        if (phase <= 0) return;

        ServerLevel sl = player.serverLevel();
        int t = data.getMeidoTicks() + 1;
        data.setMeidoTicks(t);

        if (phase == 1) {
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 4, 4, false, false));
            if (t >= 13) {
                // Pha 2: Bo ngang/cheo cuc dai 180 do (ban kinh 18 block) + Che doi may troi!
                data.setMeidoPhase(2);
                Vec3 look = player.getLookAngle();
                Vec3 horiz = new Vec3(look.x, 0, look.z);
                if (horiz.lengthSqr() < 1e-4) horiz = new Vec3(0, 0, 1);
                horiz = horiz.normalize();
                Vec3 right = horiz.cross(new Vec3(0, 1, 0)).normalize();

                // Vet rach che doi bau troi (+28 block cao)
                GuraVfxEntity.spawn(sl, player, GuraVfxEntity.TYPE_SKY_SLASH,
                        player.position().add(horiz.scale(14.0)).add(0, 28.0, 0), horiz, 44.0F, 3.8F, 54);

                // 3 tam vet nut Voronoi tao thanh vong cung 16 block truoc mat!
                for (int k = -1; k <= 1; k++) {
                    Vec3 arcDir = horiz.add(right.scale(k * 0.65)).normalize();
                    Vec3 p = player.getEyePosition().add(arcDir.scale(5.2));
                    SpatialFractureEntity.spawn(sl, player, p, arcDir, 6.5F, 38, false, false);
                    TectonicTerrainDestroyer.carveSeismicTrench(sl, player.position().add(arcDir.scale(2.0)), arcDir, 15.0, 2.4, 2.0);
                }

                sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 2.4F, 0.42F);
                sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 2.0F, 0.68F);
                GuraCapabilityEvents.syncToAll(player);
            }
            return;
        }

        // Pha 3 tai tick 20: BUNG NO HAKI BA VUONG 2-PASS + AP CHE BA VUONG <= 25 HP!
        if (phase == 2 && t >= 20) {
            Vec3 look = player.getLookAngle();
            Vec3 horiz = new Vec3(look.x, 0, look.z);
            if (horiz.lengthSqr() < 1e-4) horiz = new Vec3(0, 0, 1);
            horiz = horiz.normalize();

            Vec3 impact = player.position().add(horiz.scale(7.5));
            BlockPos g = MaguSkillManager.findGround(sl, BlockPos.containing(impact.x, impact.y + 3.0, impact.z));
            Vec3 center = new Vec3(impact.x, g.getY() + 1.0, impact.z);

            VolcanicTerrainDestroyer.clearFoliageInRadius(sl, center, 18.0);
            TectonicTerrainDestroyer.carveSeismicCrater(sl, center, 8.2, 2.6);
            MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_CONQUEROR_HAKI, center.x, center.y + 1.2, center.z, 18.0F, 32), sl, center, 150.0);

            sl.playSound(null, center.x, center.y, center.z, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 2.8F, 0.46F);
            sl.playSound(null, center.x, center.y, center.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 2.5F, 0.55F);
            sl.playSound(null, center.x, center.y, center.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 2.4F, 0.46F);

            // Vong cung 180 do phia truoc (ban kinh 18 block) gay sat thuong xuyen 50% giap + Ap Che mob <= 25 HP!
            AABB aoe = new AABB(player.position(), player.position()).inflate(18.5, 10.0, 18.5);
            for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, aoe,
                    en -> en.isAlive() && !en.getUUID().equals(player.getUUID()))) {
                // Khong ap che pet/dong doi cua minh
                if (e instanceof TamableAnimal pet && player.getUUID().equals(pet.getOwnerUUID())) continue;

                Vec3 toE = e.position().subtract(player.position());
                double dist = toE.length();
                if (dist > 18.5) continue;

                boolean inFrontArc = dist < 4.5 || new Vec3(toE.x, 0, toE.z).normalize().dot(horiz) >= -0.05;
                if (inFrontArc) {
                    applyGuraDamage(sl, player, e, 26.0F, true);
                    Vec3 out = toE.lengthSqr() < 0.05 ? horiz : toE.normalize();
                    e.setDeltaMovement(out.scale(2.15).add(0, 0.95, 0));
                    e.hurtMarked = true;
                }

                // Hieu ung Ap Che Ba Vuong: mob thuong <= 25 HP trong ban kinh 18 block bi choang bat tinh 3s!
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
    // 6. [V] SEAQUAKE: TWIN ABYSSAL TSUNAMIS (2 Tuong 12x12 -> 2 Song Than 15x21b -> Cot nuoc 22b)
    // =========================================================================
    private static void startTwinTsunamis(ServerPlayer player, IGuraData data) {
        if (data.getCdV() > 0 || data.getTsunamiTicks() > 0 || data.getClampPhase() > 0) return;

        ServerLevel sl = player.serverLevel();
        Vec3 aim = MaguSkillManager.raycastPoint(sl, player, 22.0);
        BlockPos g = MaguSkillManager.findGround(sl, BlockPos.containing(aim.x, aim.y + 2.0, aim.z));
        Vec3 look = player.getLookAngle();
        Vec3 horiz = new Vec3(look.x, 0, look.z);
        if (horiz.lengthSqr() < 1e-4) horiz = new Vec3(0, 0, 1);
        Vec3 right = horiz.normalize().cross(new Vec3(0, 1, 0)).normalize();

        data.setCdV(scaledCooldown(CD_V));
        data.setTsunamiTicks(1);
        data.setTsunamiOrigin(aim.x, g.getY() + 1.0, aim.z, right.x, right.z);

        sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 1.9F, 0.62F);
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
            // Dam bung 2 canh -> 2 Tuong Vet Nut Voronoi KHONG LO 12x12 block moi ben (lo lung 2.5s)!
            Vec3 leftWall = player.getEyePosition().add(right.scale(-4.5)).add(0, 1.2, 0);
            Vec3 rightWall = player.getEyePosition().add(right.scale(4.5)).add(0, 1.2, 0);
            SpatialFractureEntity.spawn(sl, player, leftWall, right.scale(-1), 12.0F, 50, false, true);
            SpatialFractureEntity.spawn(sl, player, rightWall, right, 12.0F, 50, false, true);
            MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_CAMERA_SHAKE, player.getX(), player.getY(), player.getZ(), 1.8F, 16), sl, player.position(), 96.0);
        } else if (t == 18) {
            // Pha 2: 2 Dai Song Than 3D (cao 15b, rong 21b) tu +-24b lao ap vao nhau suot 3.3s (66 ticks)!
            Vec3 leftStart = center.add(right.scale(-24.0));
            Vec3 rightStart = center.add(right.scale(24.0));
            int travelTicks = 66;
            double speed = 24.0 / travelTicks;
            GuraVfxEntity.spawnTsunamiWave(sl, player, leftStart, right, 21.0F, 15.0F, travelTicks, speed);
            GuraVfxEntity.spawnTsunamiWave(sl, player, rightStart, right.scale(-1), 21.0F, 15.0F, travelTicks, speed);
            sl.playSound(null, center.x, center.y + 5.0, center.z, SoundEvents.GENERIC_SPLASH, SoundSource.PLAYERS, 3.0F, 0.44F);
        } else if (t == 84) {
            // Pha 3: DAI VA CHAM SONG THAN — Cot nuoc 22 block + Song ap luc tron + Hat tung cuc dai!
            MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_WATER_COLLISION, center.x, center.y, center.z, 13.5F, 28), sl, center, 160.0);
            MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_QUAKE_RING, center.x, center.y + 0.2, center.z, 16.5F, 24), sl, center, 144.0);
            MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_CAMERA_SHAKE, center.x, center.y, center.z, 2.5F, 22), sl, center, 128.0);
            GuraVfxEntity.spawn(sl, player, GuraVfxEntity.TYPE_QUAKE_PILLAR, center, new Vec3(0, 1, 0), 6.8F, 22.0F, 28);

            sl.playSound(null, center.x, center.y + 5.0, center.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 3.0F, 0.45F);
            sl.playSound(null, center.x, center.y + 5.0, center.z, SoundEvents.GENERIC_SPLASH, SoundSource.PLAYERS, 3.2F, 0.40F);
            sl.sendParticles(ParticleTypes.SPLASH, center.x, center.y + 6.0, center.z, 150, 6.0, 7.0, 6.0, 0.48);
            sl.sendParticles(ParticleTypes.CLOUD, center.x, center.y + 7.0, center.z, 100, 6.0, 5.5, 6.0, 0.20);

            TectonicTerrainDestroyer.carveSeismicCrater(sl, center, 9.0, 2.2);
            AABB aoe = new AABB(center, center).inflate(14.0, 15.0, 14.0);
            for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, aoe,
                    en -> en.isAlive() && !en.getUUID().equals(player.getUUID()))) {
                applyGuraDamage(sl, player, e, 25.0F, true);
                Vec3 out = e.position().subtract(center);
                if (out.lengthSqr() < 0.05) out = new Vec3(0.4, 0, 0.4);
                e.setDeltaMovement(out.normalize().scale(1.6).add(0, 1.60, 0));
                e.hurtMarked = true;
            }
            data.setTsunamiTicks(0);
            GuraCapabilityEvents.syncToAll(player);
        }
    }

    // =========================================================================
    // 7. [R] SHIMA YURASHI — TILTING THE WORLD (BE NGHIENG THE GIOI DOC BAN MARINEFORD!)
    //    KHONG san phang, KHONG hut tam! Be nghieng Trai-Nang / Phai-Sup + Truot trong luc nghieng!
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
        data.setShimaPhase(1); // Pha 1: NHAY CAO +10.5 BLOCK LEN KHONG TRUNG!
        data.setShimaTicks(0);
        data.setFallImmuneTicks(240);
        data.setShimaOrigin(center.x, center.y, center.z, horiz.x, horiz.z);

        // Tat creative flight de nhay len muot ma, dap vo vet nut 6x6 duoi chan!
        if (player.getAbilities().flying) {
            player.getAbilities().flying = false;
            player.onUpdateAbilities();
        }
        player.setOnGround(false);
        SpatialFractureEntity.spawn(sl, player, center.add(0, 0.15, 0), new Vec3(0, 1, 0), 6.0F, 34, false, false);
        MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_QUAKE_RING, center.x, center.y + 0.12, center.z, 7.5F, 14), sl, center, 96.0);
        MaguNetwork.sendToPlayer(new GuraEffectS2C(GuraEffectS2C.FX_PLAYER_IMPULSE, 0.0, 1.35, 0.0, 1.0F, 1), player);
        sl.playSound(null, center.x, center.y, center.z, SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 2.5F, 0.52F);
        sl.playSound(null, center.x, center.y, center.z, SoundEvents.TRIDENT_RIPTIDE_3, SoundSource.PLAYERS, 1.8F, 0.58F);
    }

    private static void tickShimaYurashi(ServerPlayer player, IGuraData data) {
        int phase = data.getShimaPhase();
        if (phase <= 0) return;

        ServerLevel sl = player.serverLevel();
        int t = data.getShimaTicks() + 1;
        data.setShimaTicks(t);

        Vec3 center = new Vec3(data.getShimaX(), data.getShimaY(), data.getShimaZ());
        Vec3 fwd = new Vec3(data.getShimaDirX(), 0, data.getShimaDirZ()).normalize();
        Vec3 right = new Vec3(-fwd.z, 0, fwd.x).normalize();
        double hoverY = center.y + 10.5;
        player.fallDistance = 0;
        data.setFallImmuneTicks(160);

        // --- PHA 1 (1..14 ticks / 0.7s): NHAY CAO +10.5 BLOCK LEN KHONG TRUNG VOI VONG SONG AP LUC! ---
        if (phase == 1) {
            double p = Math.min(1.0, t / (double) SHIMA_LEAP_TICKS);
            double easeOut = 1.0 - (1.0 - p) * (1.0 - p);
            double curY = center.y + easeOut * 10.5;
            player.setDeltaMovement(Vec3.ZERO);
            player.teleportTo(center.x, curY, center.z);
            player.setNoGravity(true);

            if (t % 4 == 0) {
                MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_QUAKE_RING, center.x, curY - 0.3, center.z, 3.2F + (float) p * 2.5F, 10), sl, center, 96.0);
                sl.sendParticles(ParticleTypes.CLOUD, center.x, curY - 0.5, center.z, 10, 0.7, 0.3, 0.7, 0.08);
            }

            if (t >= SHIMA_LEAP_TICKS) {
                // Chuyen sang PHA 2: LO LUNG TREN CAO (+10.5b) & XE TOAC MANG NHEN BAU TROI 36 BLOCK!
                data.setShimaPhase(2);
                MaguNetwork.sendNear(
                        new GuraEffectS2C(GuraEffectS2C.FX_SKY_VORONOI_WEB, center.x, hoverY + 11.0, center.z, 36.0F, SHIMA_TILT_TICKS - SHIMA_LEAP_TICKS + 12, player.getYRot()),
                        sl, center, 192.0
                );
                sl.playSound(null, center.x, hoverY, center.z, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 3.0F, 0.42F);
                sl.playSound(null, center.x, hoverY, center.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 3.0F, 0.40F);
                GuraCapabilityEvents.syncToAll(player);
            }
            return;
        }

        // --- PHA 2 (15..46 ticks / 1.6s): LO LUNG TREN KHONG TUM CHAT 2 MANG BAU TROI (I-FRAME 100%) ---
        if (phase == 2) {
            player.setNoGravity(true);
            player.setDeltaMovement(Vec3.ZERO);
            player.teleportTo(center.x, hoverY, center.z);

            if (t % 7 == 0) {
                MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_CAMERA_SHAKE, center.x, hoverY, center.z, 0.9F + (t - 14) * 0.04F, 9), sl, center, 128.0);
                sl.playSound(null, center.x, hoverY, center.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 2.0F, 0.46F);
            }

            if (t >= SHIMA_GRAB_TICKS) {
                // --- PHA 3 (47..98 ticks / 2.55s): BE NGHIENG THE GIOI TU TREN KHONG TRUNG! ---
                data.setShimaPhase(3);

                MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_WORLD_TILT, center.x, center.y, center.z, 20.0F, 56), sl, center, 112.0);
                MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_CAMERA_SHAKE, center.x, hoverY, center.z, 2.5F, 48), sl, center, 160.0);

                // Bien dang dia tang that ben duoi: Nua TRAI troi cao +3..6b, Nua PHAI sup sau -3..5b!
                TectonicTerrainDestroyer.tiltTectonicWorld(sl, center, fwd, 24.0);

                for (int i = 0; i < 24; i++) {
                    double a = (Math.PI * 2.0 * i) / 24.0;
                    double r = 4.0 + sl.random.nextDouble() * 16.0;
                    Vec3 p = center.add(Math.cos(a) * r, 2.5, Math.sin(a) * r);
                    Vec3 dv = right.scale(0.58 + sl.random.nextDouble() * 0.5).add(0, 0.72 + sl.random.nextDouble() * 0.55, 0);
                    MaguFakeDebrisEntity.spawnDebris(sl, p, dv, Blocks.COBBLED_DEEPSLATE.defaultBlockState(), 1.0F + sl.random.nextFloat() * 0.45F, 58);
                }

                sl.playSound(null, center.x, center.y, center.z, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 3.0F, 0.40F);
                sl.playSound(null, center.x, center.y, center.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 3.0F, 0.42F);
                sl.playSound(null, center.x, center.y, center.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 2.8F, 0.50F);
                GuraCapabilityEvents.syncToAll(player);
            }
            return;
        }

        // --- PHA 3 (47..98 ticks): GIU LO LUNG NHIN TOAN CANH CHIẾN TRUONG NGHIENG + QUANG TRUOT KE DICH ---
        if (phase == 3) {
            player.setNoGravity(true);
            player.setDeltaMovement(Vec3.ZERO);
            player.teleportTo(center.x, hoverY, center.z);

            AABB tiltBox = new AABB(center, center).inflate(26.0, 20.0, 26.0);
            for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, tiltBox,
                    en -> en.isAlive() && !en.getUUID().equals(player.getUUID()))) {
                double slideForce = (t < 72) ? 0.65 : -0.48;
                Vec3 cur = e.getDeltaMovement();
                e.setDeltaMovement(cur.x * 0.65 + right.x * slideForce, Math.max(0.12, cur.y * 0.7), cur.z * 0.65 + right.z * slideForce);
                e.hurtMarked = true;
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 14, 3, false, false));
                if (t % 10 == 0) {
                    applyGuraDamage(sl, player, e, 4.4F, false);
                    sl.sendParticles(ParticleTypes.CLOUD, e.getX(), e.getY() + 0.5, e.getZ(), 5, 0.4, 0.3, 0.4, 0.08);
                }
            }

            if (t % 12 == 0) {
                sl.playSound(null, center.x, center.y, center.z, SoundEvents.DEEPSLATE_BREAK, SoundSource.PLAYERS, 2.2F, 0.48F);
            }

            if (t >= SHIMA_TILT_TICKS) {
                // --- PHA 4 (99..128 ticks): TRA KHOP -> VO VOM TROI 36B THANH MUA LANG KINH + HAKI 2-PASS CUC DAI! ---
                data.setShimaPhase(4);
                player.setNoGravity(false);
                MaguNetwork.sendToPlayer(new GuraEffectS2C(GuraEffectS2C.FX_PLAYER_IMPULSE, 0.0, -0.35, 0.0, 1.0F, 1), player);

                MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_SKY_RAIN_SHARDS, center.x, hoverY + 10.0, center.z, 36.0F, 52), sl, center, 192.0);
                sl.playSound(null, center.x, hoverY, center.z, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 3.2F, 0.38F);
                sl.playSound(null, center.x, hoverY, center.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 3.2F, 0.38F);

                for (int k = -2; k <= 2; k++) {
                    Vec3 fp = center.add(fwd.scale(k * 7.5));
                    BlockPos fg = MaguSkillManager.findGround(sl, BlockPos.containing(fp.x, fp.y + 6.0, fp.z));
                    Vec3 groundF = new Vec3(fp.x, fg.getY() + 1.0, fp.z);
                    TectonicTerrainDestroyer.carveSeismicCrater(sl, groundF, 6.2, 2.8);
                    GuraVfxEntity.spawn(sl, player, GuraVfxEntity.TYPE_QUAKE_PILLAR, groundF, new Vec3(0, 1, 0), 5.2F, 26.0F, 36);
                }
                GuraVfxEntity.spawn(sl, player, GuraVfxEntity.TYPE_TECTONIC_RIFT, center.add(fwd.scale(-16.0)), fwd, 32.0F, 3.4F, 64);

                MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_CONQUEROR_HAKI, center.x, center.y + 3.0, center.z, 26.0F, 38), sl, center, 192.0);
                sl.playSound(null, center.x, center.y, center.z, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 3.2F, 0.40F);
                sl.playSound(null, center.x, center.y, center.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 3.2F, 0.40F);
                sl.playSound(null, center.x, center.y, center.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 3.0F, 0.48F);
                sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, center.x, center.y + 2.5, center.z, 8, 6.0, 2.5, 6.0, 0.0);

                AABB finBox = new AABB(center, center).inflate(26.0, 22.0, 26.0);
                for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, finBox,
                        en -> en.isAlive() && !en.getUUID().equals(player.getUUID()))) {
                    applyGuraDamage(sl, player, e, 34.0F, true);
                    Vec3 out = e.position().subtract(center);
                    if (out.lengthSqr() < 0.05) out = fwd;
                    e.setDeltaMovement(out.normalize().scale(2.4).add(0, 1.55, 0));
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
    // 8. [F] TECTONIC VAULT — AIR-SHATTER PROPULSION (3 Tich Tru | Dap Khong 5x5 Anchor | Earthsplitter Dive!)
    // =========================================================================
    private static void triggerTectonicVault(ServerPlayer player, IGuraData data) {
        if (data.getVaultCharges() <= 0 || data.isDiving()) return;

        ServerLevel sl = player.serverLevel();
        data.setVaultCharges(data.getVaultCharges() - 1);
        data.setFallImmuneTicks(130);
        player.fallDistance = 0;

        // Tat tam thoi bay Creative de khong bi luc can flight an mat cu phong!
        if (player.getAbilities().flying) {
            player.getAbilities().flying = false;
            player.onUpdateAbilities();
        }
        player.setOnGround(false);

        Vec3 look = player.getLookAngle().normalize();

        // Kiem tra Earthsplitter Dive: dang tren khong VA (nhin chui xuong > 48 do HOAC giu Shift)!
        if (!player.onGround() && (player.getXRot() > 48.0F || player.isShiftKeyDown())) {
            data.setDiving(true);
            data.setVaultDashTicks(0);
            double vx = look.x * 1.45;
            double vy = Math.min(-1.85, look.y * 2.2 - 0.35);
            double vz = look.z * 1.45;
            player.setDeltaMovement(vx, vy, vz);
            player.hurtMarked = true;
            MaguNetwork.sendToPlayer(new GuraEffectS2C(GuraEffectS2C.FX_PLAYER_IMPULSE, vx, vy, vz, 1.0F, 1), player);
            sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.TRIDENT_RIPTIDE_3, SoundSource.PLAYERS, 1.8F, 0.55F);
            return;
        }

        // BAT PHONG PHAN LUC [F] TECTONIC VAULT (Ben vung 6 ticks + dong bo Client Impulse tuc thi!)
        // Dat tam Vet Nut Voronoi 5x5 o PHIA SAU & DUOI CHAN de khong bao gio chan tam nhin truoc mat!
        Vec3 behindPos = player.position().add(0, 0.45, 0).subtract(look.scale(1.85));
        SpatialFractureEntity.spawn(sl, player, behindPos, look, 5.0F, 100, true, false);
        MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_QUAKE_RING, behindPos.x, behindPos.y, behindPos.z, 4.2F, 12), sl, behindPos, 64.0);
        MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_CAMERA_SHAKE, behindPos.x, behindPos.y, behindPos.z, 0.75F, 6), sl, behindPos, 48.0);

        double launchY = Math.max(0.56, look.y * 1.45 + 0.42);
        double vx = look.x * 1.85;
        double vy = launchY;
        double vz = look.z * 1.85;

        data.setVaultDir(vx, vy, vz);
        data.setVaultDashTicks(6); // Duy tri luc phong 6 tick de ma sat mat dat khong bao gio triet tieu!
        player.setDeltaMovement(vx, vy, vz);
        player.hurtMarked = true;
        // Gui xung luc truc tiep cho Client LocalPlayer de phan hoi tuc thi 0ms lag!
        MaguNetwork.sendToPlayer(new GuraEffectS2C(GuraEffectS2C.FX_PLAYER_IMPULSE, vx, vy, vz, 1.0F, 1), player);
        sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.TRIDENT_RIPTIDE_2, SoundSource.PLAYERS, 1.4F, 0.78F);
    }

    private static void tickVaultDash(ServerPlayer player, IGuraData data) {
        int dt = data.getVaultDashTicks();
        if (dt <= 0) return;

        ServerLevel sl = player.serverLevel();
        dt--;
        data.setVaultDashTicks(dt);
        player.fallDistance = 0;
        player.setOnGround(false);

        // Duy tri xung luc em muot giam dan o 5 tick tiep theo (di chuyen tron ven 16-18 block!)
        double scale = 0.74 + (dt / 6.0) * 0.28;
        double vx = data.getVaultDirX() * scale;
        double vy = Math.max(-0.10, data.getVaultDirY() * (0.55 + (dt / 6.0) * 0.45));
        double vz = data.getVaultDirZ() * scale;
        player.setDeltaMovement(vx, vy, vz);
        player.hurtMarked = true;
        MaguNetwork.sendToPlayer(new GuraEffectS2C(GuraEffectS2C.FX_PLAYER_IMPULSE, vx, vy, vz, 1.0F, 1), player);

        sl.sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY() + 0.5, player.getZ(), 5, 0.35, 0.25, 0.35, 0.04);
        sl.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 0.6, player.getZ(), 4, 0.3, 0.3, 0.3, 0.03);
        if (dt == 3) {
            MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_QUAKE_RING, player.getX(), player.getY() + 0.3, player.getZ(), 2.6F, 8), sl, player.position(), 56.0);
        }
    }

    private static void tickEarthsplitterDive(ServerPlayer player, IGuraData data) {
        if (!data.isDiving()) return;
        ServerLevel sl = player.serverLevel();
        player.fallDistance = 0;

        Vec3 dm = player.getDeltaMovement();
        if (dm.y > -1.45) {
            double vy = -1.85;
            player.setDeltaMovement(dm.x, vy, dm.z);
            player.hurtMarked = true;
            MaguNetwork.sendToPlayer(new GuraEffectS2C(GuraEffectS2C.FX_PLAYER_IMPULSE, dm.x, vy, dm.z, 1.0F, 1), player);
        }
        sl.sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY() + 0.8, player.getZ(), 6, 0.4, 0.4, 0.4, 0.05);
        sl.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 0.6, player.getZ(), 5, 0.35, 0.35, 0.35, 0.04);

        if (player.onGround() || player.isInWater()) {
            data.setDiving(false);
            Vec3 pos = player.position();
            TectonicTerrainDestroyer.carveSeismicCrater(sl, pos, 8.2, 2.6);
            MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_QUAKE_RING, pos.x, pos.y + 0.12, pos.z, 9.5F, 18), sl, pos, 96.0);
            MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_CAMERA_SHAKE, pos.x, pos.y, pos.z, 2.2F, 16), sl, pos, 80.0);
            sl.playSound(null, pos.x, pos.y, pos.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 2.4F, 0.50F);
            sl.playSound(null, pos.x, pos.y, pos.z, SoundEvents.DEEPSLATE_BREAK, SoundSource.PLAYERS, 2.4F, 0.46F);

            for (int i = 0; i < 14; i++) {
                double a = (Math.PI * 2.0 * i) / 14.0;
                Vec3 dv = new Vec3(Math.cos(a) * 0.55, 0.68 + sl.random.nextDouble() * 0.42, Math.sin(a) * 0.55);
                MaguFakeDebrisEntity.spawnDebris(sl, pos.add(0, 0.4, 0), dv, Blocks.COBBLESTONE.defaultBlockState(), 0.78F, 44);
            }

            AABB box = new AABB(pos, pos).inflate(8.5, 5.5, 8.5);
            for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, box,
                    en -> en.isAlive() && !en.getUUID().equals(player.getUUID()))) {
                applyGuraDamage(sl, player, e, 19.0F, true);
                Vec3 out = e.position().subtract(pos);
                if (out.lengthSqr() < 0.05) out = new Vec3(0.4, 0, 0.4);
                e.setDeltaMovement(out.normalize().scale(1.75).add(0, 1.25, 0));
                e.hurtMarked = true;
            }
            GuraCapabilityEvents.syncToAll(player);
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
            if (data.getCdCounter() > 0) { data.setCdCounter(data.getCdCounter() - 1); }
            if (data.getFallImmuneTicks() > 0) { data.setFallImmuneTicks(data.getFallImmuneTicks() - 1); }
            if (data.getM1AnimTicks() > 0) { data.setM1AnimTicks(data.getM1AnimTicks() - 1); dirty = true; }
            if (data.getRuptureAnimTicks() > 0) {
                data.setRuptureAnimTicks(data.getRuptureAnimTicks() - 1);
                if (data.getRuptureAnimTicks() == 0) data.setRuptureAnimMode(0);
                dirty = true;
            }

            // Hoi tung diem tich tru [F] Tectonic Vault (3.5s / diem, tinh theo Cooldown Multiplier)
            if (data.getVaultCharges() < 3) {
                int req = Math.max(10, scaledCooldown(VAULT_RECHARGE_TICKS));
                int rt = data.getVaultRechargeTicks() + 1;
                if (rt >= req) {
                    data.setVaultCharges(data.getVaultCharges() + 1);
                    data.setVaultRechargeTicks(0);
                } else {
                    data.setVaultRechargeTicks(rt);
                }
                dirty = true;
            }

            if (data.getM1ResetTicks() > 0) {
                data.setM1ResetTicks(data.getM1ResetTicks() - 1);
                if (data.getM1ResetTicks() == 0) { data.setM1Combo(0); dirty = true; }
            }

            // Cap nhat bo dem Active Fractures (0..5) moi 5 tick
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
            tickVaultDash(player, data);
            tickEarthsplitterDive(player, data);

            if (dirty || player.tickCount % 5 == 0) {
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
            if (!en.isAlive() || en.getUUID().equals(caster.getUUID())) return false;
            Vec3 rel = en.position().add(0, en.getBbHeight() * 0.5, 0).subtract(origin);
            double proj = rel.dot(dir);
            if (proj < -0.5 || proj > reach + 0.5) return false;
            Vec3 closest = origin.add(dir.scale(Math.max(0.0, proj)));
            return closest.distanceTo(en.position().add(0, en.getBbHeight() * 0.5, 0)) <= radius + en.getBbWidth() * 0.5;
        });
    }
}
