package com.magufruit.entity;

import com.magufruit.config.MaguConfig;
import com.magufruit.network.MaguEffectS2C;
import com.magufruit.network.MaguNetwork;
import com.magufruit.registry.MaguEntities;
import com.magufruit.skill.MaguSkillManager;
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
 *  - TYPE_DAI_FUNKA     (0): Nam Dam Dung Nham Khong Lo ([Z] Hold) — rai vung dung nham doc duong bay
 *  - TYPE_INUGAMI_HOUND (1): Dau Cho Soi Dung Nham Khong Lo ([C] Tap) — uon nhe theo tam nhin luc dau
 *  - TYPE_RYUSEI_METEOR (2): Nam Dam Dung Nham roi tu bau troi ([V] Ryusei Kazan)
 *  - TYPE_RYUSEI_MEGA   (3): Sieu Nam Dam Ket Lieu to gap 2.5x ([V] Pha 3) + mieng ho da bazan gia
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

    private UUID ownerUuid;
    private float damage = 14.0F;
    private float blastRadius = 5.5F;
    private int maxLife = 36;
    private int lifeTicks = 0;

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
    }

    public int getProjType() { return this.entityData.get(PROJ_TYPE); }
    public void setProjType(int t) { this.entityData.set(PROJ_TYPE, t); }
    public float getScale() { return this.entityData.get(SCALE); }
    public void setScale(float s) { this.entityData.set(SCALE, s); }

    @Override
    public void tick() {
        super.tick();
        lifeTicks++;
        Vec3 pos = this.position();
        Vec3 vel = this.getDeltaMovement();

        if (this.level() instanceof ServerLevel sl) {
            int pType = getProjType();
            ServerPlayer owner = ownerUuid != null ? sl.getServer().getPlayerList().getPlayer(ownerUuid) : null;

            // [C] Tap Inugami Guren: uon nhe theo huong nhin cua Caster trong 8 tick dau
            if (pType == TYPE_INUGAMI_HOUND && lifeTicks <= 14 && owner != null) {
                double spd = vel.length();
                Vec3 desired = owner.getLookAngle().normalize().scale(spd);
                vel = vel.lerp(desired, 0.16);
                this.setDeltaMovement(vel);
            }

            // [Z] Hold Dai Funka: rai 3-4 vung dung nham nho xuong mat dat doc duong bay
            if (pType == TYPE_DAI_FUNKA && lifeTicks % 5 == 0) {
                BlockPos g = MaguSkillManager.findGround(sl, BlockPos.containing(pos.x, pos.y, pos.z));
                if (pos.y - g.getY() < 12) {
                    MaguPuddleEntity.spawn(sl, owner, new Vec3(pos.x, g.getY() + 1.03, pos.z), 1.9F, 70, 1.8F);
                }
            }

            // Hat khoi den + lua + giot nham thach theo duoi
            sl.sendParticles(ParticleTypes.LAVA, pos.x, pos.y, pos.z, pType == TYPE_RYUSEI_MEGA ? 10 : 4, 0.4, 0.4, 0.4, 0.05);
            sl.sendParticles(ParticleTypes.FLAME, pos.x, pos.y, pos.z, pType == TYPE_RYUSEI_MEGA ? 14 : 6, 0.5, 0.5, 0.5, 0.04);
            sl.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, pos.x, pos.y, pos.z, pType == TYPE_DAI_FUNKA || pType == TYPE_RYUSEI_MEGA ? 5 : 2, 0.35, 0.35, 0.35, 0.02);

            Vec3 next = pos.add(vel);
            HitResult blockHit = sl.clip(new ClipContext(pos, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
            EntityHitResult entHit = ProjectileUtil.getEntityHitResult(
                    sl, this, pos, next,
                    this.getBoundingBox().expandTowards(vel).inflate(0.9 * getScale()),
                    e -> e instanceof LivingEntity && e.isAlive() && !e.getUUID().equals(ownerUuid)
            );

            if (entHit != null) {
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

        // Am thanh no tram nang
        sl.playSound(null, center.x, center.y, center.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS,
                pType == TYPE_RYUSEI_MEGA ? 2.4F : 1.45F, pType == TYPE_RYUSEI_MEGA ? 0.52F : 0.72F);
        sl.playSound(null, center.x, center.y, center.z, SoundEvents.LAVA_EXTINGUISH, SoundSource.PLAYERS, 1.0F, 0.75F);

        // Hat no, lua, tro & khoi
        sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, center.x, center.y + 0.5, center.z,
                pType == TYPE_RYUSEI_MEGA ? 4 : 1, 0.8, 0.5, 0.8, 0.0);
        sl.sendParticles(ParticleTypes.LAVA, center.x, center.y + 0.5, center.z,
                pType == TYPE_RYUSEI_MEGA ? 55 : 22, blastRadius * 0.35, 0.9, blastRadius * 0.35, 0.2);
        sl.sendParticles(ParticleTypes.FLAME, center.x, center.y + 0.6, center.z,
                pType == TYPE_RYUSEI_MEGA ? 90 : 40, blastRadius * 0.4, 1.2, blastRadius * 0.4, 0.16);
        sl.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, center.x, center.y + 1.0, center.z,
                pType == TYPE_RYUSEI_MEGA ? 50 : 18, blastRadius * 0.35, 1.6, blastRadius * 0.35, 0.04);

        // Client 3D Magma Fireball Explosion + Camera Shake
        MaguNetwork.sendNear(
                new MaguEffectS2C(MaguEffectS2C.FX_MAGMA_EXPLOSION, center.x, center.y, center.z, blastRadius,
                        pType == TYPE_RYUSEI_MEGA ? 28 : 18),
                sl, center, 96.0
        );

        // Manh da/dat 3D gia (khong pha map)
        BlockPos below = BlockPos.containing(center.x, center.y - 0.6, center.z);
        BlockState state = sl.getBlockState(below);
        if (state.isAir()) state = Blocks.BASALT.defaultBlockState();

        int debrisCount = switch (pType) {
            case TYPE_DAI_FUNKA -> 14;
            case TYPE_INUGAMI_HOUND -> 15;
            case TYPE_RYUSEI_MEGA -> 16;
            case TYPE_RYUSEI_METEOR -> 6;
            default -> 4;
        };
        for (int i = 0; i < debrisCount; i++) {
            double ang = this.random.nextDouble() * Math.PI * 2.0;
            double spd = 0.25 + this.random.nextDouble() * 0.55;
            Vec3 dVel = new Vec3(Math.cos(ang) * spd, 0.45 + this.random.nextDouble() * 0.45, Math.sin(ang) * spd);
            MaguFakeDebrisEntity.spawnDebris(sl, center.add(0, 0.4, 0), dVel, state, 0.65F + this.random.nextFloat() * 0.4F, 48);
        }

        // [V] Pha 3 Mega Fist: Mieng ho da bazan 3D gia gom 20 khoi
        if (pType == TYPE_INUGAMI_HOUND) {
            // Nan lai Dau Cho Soi Khong Lo ngoam no ~0.9s (18 ticks) de ca nguoi choi & ke dich ngam ro uy luc
            Vec3 faceDir = this.getDeltaMovement().lengthSqr() > 1e-4 ? this.getDeltaMovement().normalize() : new Vec3(0, 0, 1);
            MaguVfxEntity.spawn(sl, MaguVfxEntity.TYPE_HOUND_CHOMP, center.add(0, 0.8, 0), faceDir, getScale() * 1.15F, 1.0F, 20);
        }

        if (pType == TYPE_RYUSEI_MEGA) {
            for (int i = 0; i < 20; i++) {
                double a = (Math.PI * 2.0 * i) / 20.0;
                Vec3 cPos = center.add(Math.cos(a) * 6.2, -0.5, Math.sin(a) * 6.2);
                MaguFakeDebrisEntity.spawnCraterChunk(sl, cPos, Blocks.BASALT.defaultBlockState(), 1.25F, 85, (float) Math.toDegrees(-a));
            }
        }

        // Vung dung nham soi 3D dong lai sau vu no
        BlockPos g = MaguSkillManager.findGround(sl, BlockPos.containing(center.x, center.y + 1.0, center.z));
        float puddleR = switch (pType) {
            case TYPE_RYUSEI_MEGA -> 6.5F;
            case TYPE_INUGAMI_HOUND -> 4.6F;
            case TYPE_DAI_FUNKA -> 3.8F;
            case TYPE_RYUSEI_METEOR -> 2.8F;
            default -> 2.2F;
        };
        MaguPuddleEntity.spawn(sl, owner, new Vec3(center.x, g.getY() + 1.03, center.z), puddleR, 110, 2.2F);

        // Tuy chon config realFire: dat lua that rai rac neu nguoi choi bat
        if (MaguConfig.REAL_FIRE.get()) {
            for (int i = 0; i < 5; i++) {
                BlockPos fp = g.offset(this.random.nextInt(5) - 2, 1, this.random.nextInt(5) - 2);
                if (sl.getBlockState(fp).isAir() && !sl.getBlockState(fp.below()).isAir()) {
                    sl.setBlockAndUpdate(fp, Blocks.FIRE.defaultBlockState());
                }
            }
        }

        // Sat thuong, dot chay & hat vang (CHỈ miễn cho casterUuid)
        AABB box = new AABB(center, center).inflate(blastRadius);
        List<LivingEntity> targets = sl.getEntitiesOfClass(LivingEntity.class, box,
                e -> e.isAlive() && !e.getUUID().equals(ownerUuid));
        for (LivingEntity t : targets) {
            t.invulnerableTime = 0;
            if (owner != null) {
                t.hurt(sl.damageSources().playerAttack(owner), finalDmg);
                MaguSkillManager.addCoreHeat(owner, 6.0F);
            } else {
                t.hurt(sl.damageSources().lava(), finalDmg);
            }
            t.setSecondsOnFire(5);
            Vec3 out = t.position().subtract(center);
            if (out.lengthSqr() < 0.05) out = new Vec3(0.3, 0, 0.3);
            double kb = (pType == TYPE_RYUSEI_MEGA) ? 1.85 : (pType == TYPE_DAI_FUNKA ? 1.45 : 0.85);
            t.setDeltaMovement(out.normalize().scale(kb).add(0, 0.65, 0));
            t.hurtMarked = true;
        }

        this.discard();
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
