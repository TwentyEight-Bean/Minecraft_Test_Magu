package com.magufruit.entity;

import com.magufruit.network.MaguEffectS2C;
import com.magufruit.network.MaguNetwork;
import com.magufruit.registry.MaguEntities;
import com.magufruit.skill.MaguSkillManager;
import com.magufruit.skill.VolcanicTerrainDestroyer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

import java.util.List;
import java.util.UUID;

/**
 * Thuc the dan dung nham 3D da nang:
 *  - TYPE_DAI_FUNKA     (0): Nam Dam Dung Nham ([Z] Hold) — vu no cuc dai
 *  - TYPE_INUGAMI_HOUND (1): Dau Cho Soi Dung Nham Khong Lo ([C] Tap) — CAN TRUNG -> LOI DI -> NO PHUN TRAO DUNG NHAM HAT TUNG!
 *  - TYPE_RYUSEI_METEOR (2): Nam Dam Dung Nham roi tu bau troi ([V] Ryusei Kazan)
 *  - TYPE_RYUSEI_MEGA   (3): Sieu Nam Dam Ket Lieu to gap 2.5x ([V] Pha 3)
 *  - TYPE_VOLCANO_ORB   (4): Cau dung nham ban ra tu ngon nui lua ([R] Punk Hazard)
 */
public class MaguProjectileEntity extends Entity {
    public static final int TYPE_DAI_FUNKA = 0;
    public static final int TYPE_INUGAMI_HOUND = 1;
    public static final int TYPE_RYUSEI_METEOR = 2;
    public static final int TYPE_RYUSEI_MEGA = 3;
    public static final int TYPE_VOLCANO_ORB = 4;

    private static final EntityDataAccessor<Integer> PROJ_TYPE =
            SynchedEntityData.defineId(MaguProjectileEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> SCALE =
            SynchedEntityData.defineId(MaguProjectileEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> BITING_TARGET =
            SynchedEntityData.defineId(MaguProjectileEntity.class, EntityDataSerializers.BOOLEAN);

    private UUID ownerUuid;
    private float damage = 14.0F;
    private float blastRadius = 5.5F;
    private int maxLife = 36;
    private int lifeTicks = 0;

    // Trang thai ngoam & loi muc tieu cua Dau Cho Soi [C] Tap
    private int draggedTargetId = -1;
    private int dragTicks = 0;
    private static final int MAX_DRAG_TICKS = 18; // Loi di 0.9 giay truoc khi phun trao no hat tung!

    public MaguProjectileEntity(EntityType<? extends MaguProjectileEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public static MaguProjectileEntity spawn(ServerLevel level, ServerPlayer owner, int projType,
                                             Vec3 pos, Vec3 velocity, float scale, float damage,
                                             float blastRadius, int maxLife) {
        MaguProjectileEntity e = new MaguProjectileEntity(MaguEntities.PROJECTILE.get(), level);
        e.ownerUuid = owner != null ? owner.getUUID() : null;
        e.setProjType(projType);
        e.setScale(scale);
        e.damage = damage;
        e.blastRadius = blastRadius;
        e.maxLife = maxLife;
        e.setPos(pos.x, pos.y, pos.z);
        e.setDeltaMovement(velocity);
        level.addFreshEntity(e);
        return e;
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(PROJ_TYPE, TYPE_DAI_FUNKA);
        this.entityData.define(SCALE, 1.0F);
        this.entityData.define(BITING_TARGET, false);
    }

    public int getProjType() { return this.entityData.get(PROJ_TYPE); }
    public void setProjType(int t) { this.entityData.set(PROJ_TYPE, t); }
    public float getScale() { return this.entityData.get(SCALE); }
    public void setScale(float s) { this.entityData.set(SCALE, s); }
    public boolean isBitingTarget() { return this.entityData.get(BITING_TARGET); }
    public void setBitingTarget(boolean b) { this.entityData.set(BITING_TARGET, b); }

    @Override
    public void tick() {
        super.tick();
        lifeTicks++;
        Vec3 pos = this.position();
        Vec3 vel = this.getDeltaMovement();

        if (this.level() instanceof ServerLevel sl) {
            int pType = getProjType();
            ServerPlayer owner = ownerUuid != null ? sl.getServer().getPlayerList().getPlayer(ownerUuid) : null;

            // --- TRUONG HOP DAU CHO SOI [C] TAP DANG NGOAM & LOI MUC TIEU DI ---
            if (pType == TYPE_INUGAMI_HOUND && draggedTargetId != -1) {
                dragTicks++;
                Vec3 dir = vel.lengthSqr() > 1e-5 ? vel.normalize() : new Vec3(0, 0, 1);
                Vec3 next = pos.add(vel);

                Entity raw = sl.getEntity(draggedTargetId);
                LivingEntity victim = (raw instanceof LivingEntity le && le.isAlive()) ? le : null;

                if (victim != null) {
                    // Ep muc tieu bam chat trong ham cho soi & loi di cung toc do
                    Vec3 jawPos = next.add(dir.scale(1.65)).add(0, -0.35, 0);
                    victim.setDeltaMovement(Vec3.ZERO);
                    victim.teleportTo(jawPos.x, jawPos.y, jawPos.z);
                    victim.fallDistance = 0;
                    victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 12, 10, false, false));

                    // Gay sat thuong can xe nong chay lien tuc moi 4 tick
                    if (dragTicks % 4 == 0) {
                        victim.invulnerableTime = 0;
                        float biteDmg = 2.8F * (owner != null ? MaguSkillManager.getDamageMultiplier(owner) : 1.0F);
                        if (owner != null) {
                            victim.hurt(sl.damageSources().playerAttack(owner), biteDmg);
                            MaguSkillManager.addCoreHeat(owner, 2.5F);
                        } else {
                            victim.hurt(sl.damageSources().lava(), biteDmg);
                        }
                        victim.setSecondsOnFire(4);
                        sl.sendParticles(ParticleTypes.LAVA, jawPos.x, jawPos.y + 0.7, jawPos.z, 12, 0.5, 0.5, 0.5, 0.14);
                        sl.playSound(null, jawPos.x, jawPos.y, jawPos.z, SoundEvents.LAVA_POP, SoundSource.PLAYERS, 1.2F, 0.7F);
                    }
                }

                // Tao ranh chay xem & vung dung nham tren mat dat trong luc loi muc tieu di
                if (dragTicks % 4 == 0) {
                    BlockPos g = MaguSkillManager.findGround(sl, BlockPos.containing(next.x, next.y + 1.5, next.z));
                    if (Math.abs(next.y - g.getY()) < 8) {
                        Vec3 trail = new Vec3(next.x, g.getY() + 1.03, next.z);
                        VolcanicTerrainDestroyer.scorchVolcanicPatch(sl, trail, 2.2, 0.9, 0.22F);
                        MaguPuddleEntity.spawn(sl, owner, trail, 2.3F, 80, 1.8F);
                    }
                }

                sl.sendParticles(ParticleTypes.LAVA, next.x, next.y, next.z, 8, 0.6, 0.5, 0.6, 0.12);
                sl.sendParticles(ParticleTypes.FLAME, next.x, next.y, next.z, 14, 0.7, 0.6, 0.7, 0.08);
                sl.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, next.x, next.y, next.z, 4, 0.5, 0.4, 0.5, 0.03);

                HitResult wallHit = sl.clip(new ClipContext(pos, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
                this.setPos(next.x, next.y, next.z);

                if (wallHit.getType() != HitResult.Type.MISS || dragTicks >= MAX_DRAG_TICKS || victim == null) {
                    detonate(sl, owner, wallHit.getType() != HitResult.Type.MISS ? wallHit.getLocation() : next);
                }
                return;
            }

            // [C] Tap Inugami Guren: uon nhe theo huong nhin cua Caster trong 14 tick dau
            if (pType == TYPE_INUGAMI_HOUND && lifeTicks <= 14 && owner != null) {
                double spd = vel.length();
                Vec3 desired = owner.getLookAngle().normalize().scale(spd);
                vel = vel.lerp(desired, 0.16);
                this.setDeltaMovement(vel);
            }

            // [Z] Hold Dai Funka: rai vung dung nham + chay xem mat dat doc duong bay
            if (pType == TYPE_DAI_FUNKA && lifeTicks % 5 == 0) {
                BlockPos g = MaguSkillManager.findGround(sl, BlockPos.containing(pos.x, pos.y, pos.z));
                if (pos.y - g.getY() < 12) {
                    Vec3 trail = new Vec3(pos.x, g.getY() + 1.03, pos.z);
                    VolcanicTerrainDestroyer.scorchVolcanicPatch(sl, trail, 2.0, 0.8, 0.18F);
                    MaguPuddleEntity.spawn(sl, owner, trail, 2.1F, 75, 1.8F);
                }
            }

            sl.sendParticles(ParticleTypes.LAVA, pos.x, pos.y, pos.z, pType == TYPE_RYUSEI_MEGA ? 10 : 5, 0.4, 0.4, 0.4, 0.06);
            sl.sendParticles(ParticleTypes.FLAME, pos.x, pos.y, pos.z, pType == TYPE_RYUSEI_MEGA ? 16 : 7, 0.5, 0.5, 0.5, 0.04);
            sl.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, pos.x, pos.y, pos.z, pType == TYPE_DAI_FUNKA || pType == TYPE_RYUSEI_MEGA ? 6 : 2, 0.35, 0.35, 0.35, 0.02);

            Vec3 next = pos.add(vel);
            HitResult blockHit = sl.clip(new ClipContext(pos, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
            EntityHitResult entHit = ProjectileUtil.getEntityHitResult(
                    sl, this, pos, next,
                    this.getBoundingBox().expandTowards(vel).inflate(0.95 * getScale()),
                    e -> e instanceof LivingEntity && e.isAlive() && !e.getUUID().equals(ownerUuid)
            );

            if (entHit != null) {
                if (pType == TYPE_INUGAMI_HOUND && entHit.getEntity() instanceof LivingEntity hitLiving) {
                    // Ngoam chat muc tieu va bat dau loi di (khong no ngay!)
                    this.draggedTargetId = hitLiving.getId();
                    this.dragTicks = 0;
                    this.setBitingTarget(true);
                    // Dieu chinh van toc loi muot de nhin ro qua trinh cho soi loi ke dich
                    Vec3 dragDir = vel.lengthSqr() > 1e-5 ? vel.normalize() : new Vec3(0, 0, 1);
                    this.setDeltaMovement(dragDir.x * 0.78, Math.max(-0.08, dragDir.y * 0.35), dragDir.z * 0.78);
                    sl.playSound(null, hitLiving.getX(), hitLiving.getY(), hitLiving.getZ(),
                            SoundEvents.WOLF_GROWL, SoundSource.PLAYERS, 2.0F, 0.35F);
                    sl.sendParticles(ParticleTypes.LAVA, hitLiving.getX(), hitLiving.getY() + 1.0, hitLiving.getZ(),
                            20, 0.6, 0.6, 0.6, 0.16);
                    this.setPos(entHit.getLocation().x, entHit.getLocation().y, entHit.getLocation().z);
                    return;
                }
                detonate(sl, owner, entHit.getLocation());
                return;
            }
            if (blockHit.getType() != HitResult.Type.MISS) {
                detonate(sl, owner, blockHit.getLocation());
                return;
            }
            if (lifeTicks >= maxLife) {
                detonate(sl, owner, pos);
                return;
            }
            this.setPos(next.x, next.y, next.z);
        } else {
            this.setPos(pos.x + vel.x, pos.y + vel.y, pos.z + vel.z);
        }
    }

    private void detonate(ServerLevel sl, ServerPlayer owner, Vec3 center) {
        int pType = getProjType();
        float dmgMult = owner != null ? MaguSkillManager.getDamageMultiplier(owner) : 1.0F;
        float finalDmg = this.damage * dmgMult;
        boolean isGiantBlast = (pType == TYPE_RYUSEI_MEGA || pType == TYPE_DAI_FUNKA || pType == TYPE_INUGAMI_HOUND);

        // Am thanh no nui lua tram nang uy luc nhieu lop
        sl.playSound(null, center.x, center.y, center.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS,
                isGiantBlast ? 2.6F : 1.55F, isGiantBlast ? 0.48F : 0.70F);
        sl.playSound(null, center.x, center.y, center.z, SoundEvents.LAVA_EXTINGUISH, SoundSource.PLAYERS, 1.3F, 0.65F);
        if (isGiantBlast) {
            sl.playSound(null, center.x, center.y, center.z, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 1.25F, 0.55F);
            sl.playSound(null, center.x, center.y, center.z, SoundEvents.BASALT_BREAK, SoundSource.PLAYERS, 2.0F, 0.50F);
        }

        // Hat no, dai phun nham thach, lua & cot khoi hinh nam day dac
        sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, center.x, center.y + 0.8, center.z,
                isGiantBlast ? 5 : 2, isGiantBlast ? 1.8 : 0.8, 0.8, isGiantBlast ? 1.8 : 0.8, 0.0);
        sl.sendParticles(ParticleTypes.LAVA, center.x, center.y + 0.6, center.z,
                isGiantBlast ? 75 : 28, blastRadius * 0.42, 1.6, blastRadius * 0.42, 0.30);
        sl.sendParticles(ParticleTypes.FLAME, center.x, center.y + 0.8, center.z,
                isGiantBlast ? 120 : 48, blastRadius * 0.48, 2.0, blastRadius * 0.48, 0.22);
        sl.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, center.x, center.y + 1.4, center.z,
                isGiantBlast ? 65 : 22, blastRadius * 0.42, 2.8, blastRadius * 0.42, 0.06);
        sl.sendParticles(ParticleTypes.ASH, center.x, center.y + 2.0, center.z,
                isGiantBlast ? 60 : 18, blastRadius * 0.55, 2.0, blastRadius * 0.55, 0.04);

        // Client 3D Magma Fireball Explosion + Song nhiet + Camera Shake
        MaguNetwork.sendNear(
                new MaguEffectS2C(MaguEffectS2C.FX_MAGMA_EXPLOSION, center.x, center.y, center.z,
                        (pType == TYPE_DAI_FUNKA || pType == TYPE_INUGAMI_HOUND) ? blastRadius * 1.25F : blastRadius,
                        isGiantBlast ? 30 : 20),
                sl, center, 112.0
        );

        // PHA MAP THUC TE: Khoet ho tan du nui lua
        double craterRad = switch (pType) {
            case TYPE_DAI_FUNKA -> blastRadius * 0.92;
            case TYPE_RYUSEI_MEGA -> blastRadius * 1.05;
            case TYPE_INUGAMI_HOUND -> blastRadius * 0.92;
            case TYPE_RYUSEI_METEOR -> blastRadius * 0.78;
            default -> blastRadius * 0.70;
        };
        double craterDepth = switch (pType) {
            case TYPE_DAI_FUNKA -> 2.8;
            case TYPE_RYUSEI_MEGA -> 3.4;
            case TYPE_INUGAMI_HOUND -> 2.5;
            case TYPE_RYUSEI_METEOR -> 1.8;
            default -> 1.4;
        };
        float fireRate = isGiantBlast ? 0.30F : 0.22F;
        float lavaRate = isGiantBlast ? 0.055F : 0.025F;
        VolcanicTerrainDestroyer.carveVolcanicCrater(sl, center, craterRad, craterDepth, fireRate, lavaRate);

        BlockPos g = MaguSkillManager.findGround(sl, BlockPos.containing(center.x, center.y + 1.5, center.z));

        // Cot phun trao nham thach khong lo bung len cho ca [Z] Dai Funka & [C] Inugami Guren!
        if (pType == TYPE_DAI_FUNKA || pType == TYPE_INUGAMI_HOUND) {
            MaguVfxEntity.spawn(sl, MaguVfxEntity.TYPE_VOLCANO_PILLAR,
                    new Vec3(center.x, g.getY() + 1.0, center.z), new Vec3(0, 1, 0),
                    pType == TYPE_INUGAMI_HOUND ? 4.5F : 4.2F,
                    pType == TYPE_INUGAMI_HOUND ? 14.0F : 12.5F,
                    26);
        }

        // Manh da/dat 3D ban tung len troi
        BlockPos below = BlockPos.containing(center.x, center.y - 0.6, center.z);
        BlockState state = sl.getBlockState(below);
        if (!state.blocksMotion()) state = Blocks.BASALT.defaultBlockState();

        int debrisCount = switch (pType) {
            case TYPE_DAI_FUNKA -> 22;
            case TYPE_INUGAMI_HOUND -> 20;
            case TYPE_RYUSEI_MEGA -> 20;
            case TYPE_RYUSEI_METEOR -> 7;
            default -> 5;
        };
        for (int i = 0; i < debrisCount; i++) {
            double ang = this.random.nextDouble() * Math.PI * 2.0;
            double spd = 0.32 + this.random.nextDouble() * (isGiantBlast ? 0.75 : 0.55);
            Vec3 dVel = new Vec3(Math.cos(ang) * spd, (isGiantBlast ? 0.68 : 0.45) + this.random.nextDouble() * 0.55, Math.sin(ang) * spd);
            BlockState dState = (i % 3 == 0) ? Blocks.MAGMA_BLOCK.defaultBlockState()
                    : ((i % 2 == 0) ? Blocks.BLACKSTONE.defaultBlockState() : state);
            MaguFakeDebrisEntity.spawnDebris(sl, center.add(0, 0.5, 0), dVel, dState, 0.72F + this.random.nextFloat() * 0.45F, 52);
        }

        if (pType == TYPE_INUGAMI_HOUND) {
            Vec3 faceDir = this.getDeltaMovement().lengthSqr() > 1e-4 ? this.getDeltaMovement().normalize() : new Vec3(0, 0, 1);
            MaguVfxEntity.spawn(sl, MaguVfxEntity.TYPE_HOUND_CHOMP, center.add(0, 1.0, 0), faceDir, getScale() * 1.18F, 1.0F, 22);
        }

        if (pType == TYPE_RYUSEI_MEGA || pType == TYPE_DAI_FUNKA || pType == TYPE_INUGAMI_HOUND) {
            int ringCount = pType == TYPE_RYUSEI_MEGA ? 20 : 14;
            double ringR = pType == TYPE_RYUSEI_MEGA ? 6.5 : 5.2;
            for (int i = 0; i < ringCount; i++) {
                double a = (Math.PI * 2.0 * i) / ringCount;
                Vec3 cPos = new Vec3(center.x + Math.cos(a) * ringR, g.getY() + 0.55, center.z + Math.sin(a) * ringR);
                MaguFakeDebrisEntity.spawnCraterChunk(sl, cPos, Blocks.BASALT.defaultBlockState(), 1.2F, 80, (float) Math.toDegrees(-a));
            }
        }

        float puddleR = switch (pType) {
            case TYPE_RYUSEI_MEGA -> 6.8F;
            case TYPE_DAI_FUNKA -> 5.4F;
            case TYPE_INUGAMI_HOUND -> 5.6F;
            case TYPE_RYUSEI_METEOR -> 3.0F;
            default -> 2.3F;
        };
        MaguPuddleEntity.spawn(sl, owner, new Vec3(center.x, g.getY() + 1.03, center.z), puddleR, 125, 2.4F);

        // Sat thuong, dot chay & HAT TUNG CUC MANH LEN TROI (dac biet manh cho Inugami Hound!)
        AABB box = new AABB(center, center).inflate(blastRadius);
        List<LivingEntity> targets = sl.getEntitiesOfClass(LivingEntity.class, box,
                e -> e.isAlive() && !e.getUUID().equals(ownerUuid));
        for (LivingEntity t : targets) {
            t.invulnerableTime = 0;
            if (owner != null) {
                float boostedDmg = (pType == TYPE_DAI_FUNKA || pType == TYPE_INUGAMI_HOUND) ? MaguSkillManager.applyThermalIgnitionBonus(sl, t, finalDmg) : finalDmg;
                t.hurt(sl.damageSources().playerAttack(owner), boostedDmg);
                MaguSkillManager.addCoreHeat(owner, 6.5F);
            } else {
                t.hurt(sl.damageSources().lava(), finalDmg);
            }
            t.setSecondsOnFire(6);
            Vec3 out = t.position().subtract(center);
            if (out.lengthSqr() < 0.05) out = new Vec3(0.3, 0, 0.3);
            double kb = (pType == TYPE_RYUSEI_MEGA) ? 1.95 : (pType == TYPE_DAI_FUNKA ? 1.85 : (pType == TYPE_INUGAMI_HOUND ? 1.55 : 0.90));
            double upLaunch = (pType == TYPE_INUGAMI_HOUND) ? 1.42 : (isGiantBlast ? 0.92 : 0.60);
            t.setDeltaMovement(out.normalize().scale(kb).add(0, upLaunch, 0));
            t.hurtMarked = true;
        }

        this.discard();
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        double r = Math.max(3.0, getScale() * 2.5 + 1.5);
        return new AABB(getX() - r, getY() - r, getZ() - r, getX() + r, getY() + r, getZ() + r);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.hasUUID("Owner")) ownerUuid = tag.getUUID("Owner");
        setProjType(tag.getInt("ProjType"));
        setScale(tag.getFloat("Scale"));
        damage = tag.getFloat("Dmg");
        blastRadius = tag.getFloat("Blast");
        maxLife = tag.getInt("MaxLife");
        lifeTicks = tag.getInt("Life");
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        if (ownerUuid != null) tag.putUUID("Owner", ownerUuid);
        tag.putInt("ProjType", getProjType());
        tag.putFloat("Scale", getScale());
        tag.putFloat("Dmg", damage);
        tag.putFloat("Blast", blastRadius);
        tag.putInt("MaxLife", maxLife);
        tag.putInt("Life", lifeTicks);
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
