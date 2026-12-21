package com.gurafruit.entity;

import com.gurafruit.registry.GuraEntities;
import com.gurafruit.skill.GuraSkillManager;
import com.gurafruit.skill.TectonicTerrainDestroyer;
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
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

import java.util.UUID;

/**
 * Thuc the VFX 3D chuyen biet cho Gura Rework:
 *  - TYPE_TSUNAMI_WAVE (0): Song Than 3D Khong Lo (cao 15b, rong 21b) cuon gom ke dich ([V])
 *  - TYPE_QUAKE_PILLAR (1): Cot Song Ap Luc Tron Dung Thang ([C] Clamp & [V] Collision)
 *  - TYPE_TECTONIC_RIFT (2): Khe Dut Gay Phat Sang ([G] & [R])
 *  - TYPE_SKY_SLASH    (3): Vet Rach Che Doi Bau Troi ([G] Heaven-Splitting Clash)
 */
public class GuraVfxEntity extends Entity {
    public static final int TYPE_TSUNAMI_WAVE = 0;
    public static final int TYPE_QUAKE_PILLAR = 1;
    public static final int TYPE_TECTONIC_RIFT = 2;
    public static final int TYPE_SKY_SLASH = 3;

    private static final EntityDataAccessor<Integer> VFX_TYPE =
            SynchedEntityData.defineId(GuraVfxEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DIR_X =
            SynchedEntityData.defineId(GuraVfxEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DIR_Y =
            SynchedEntityData.defineId(GuraVfxEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DIR_Z =
            SynchedEntityData.defineId(GuraVfxEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> PARAM_A =
            SynchedEntityData.defineId(GuraVfxEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> PARAM_B =
            SynchedEntityData.defineId(GuraVfxEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> MAX_LIFE =
            SynchedEntityData.defineId(GuraVfxEntity.class, EntityDataSerializers.INT);

    private UUID ownerUuid;
    private int ageTicks = 0;

    public GuraVfxEntity(EntityType<? extends GuraVfxEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public static GuraVfxEntity spawn(Level level, ServerPlayer owner, int vfxType, Vec3 pos, Vec3 dir,
                                      float paramA, float paramB, int maxLife) {
        GuraVfxEntity e = new GuraVfxEntity(GuraEntities.GURA_VFX.get(), level);
        e.ownerUuid = owner != null ? owner.getUUID() : null;
        e.setPos(pos.x, pos.y, pos.z);
        Vec3 n = dir.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : dir.normalize();
        e.setVfxType(vfxType);
        e.setDir((float) n.x, (float) n.y, (float) n.z);
        e.setParamA(paramA);
        e.setParamB(paramB);
        e.setMaxLife(maxLife);
        level.addFreshEntity(e);
        return e;
    }

    public static GuraVfxEntity spawnTsunamiWave(ServerLevel level, ServerPlayer owner, Vec3 startPos, Vec3 moveDir,
                                                 float width, float height, int travelTicks, double speed) {
        GuraVfxEntity e = spawn(level, owner, TYPE_TSUNAMI_WAVE, startPos, moveDir, width, height, travelTicks);
        e.setDeltaMovement(moveDir.normalize().scale(speed));
        return e;
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(VFX_TYPE, TYPE_QUAKE_PILLAR);
        this.entityData.define(DIR_X, 0.0F);
        this.entityData.define(DIR_Y, 0.0F);
        this.entityData.define(DIR_Z, 1.0F);
        this.entityData.define(PARAM_A, 6.0F);
        this.entityData.define(PARAM_B, 14.0F);
        this.entityData.define(MAX_LIFE, 40);
    }

    public int getVfxType() { return this.entityData.get(VFX_TYPE); }
    public void setVfxType(int v) { this.entityData.set(VFX_TYPE, v); }
    public Vec3 getDir() { return new Vec3(entityData.get(DIR_X), entityData.get(DIR_Y), entityData.get(DIR_Z)); }
    public void setDir(float x, float y, float z) { entityData.set(DIR_X, x); entityData.set(DIR_Y, y); entityData.set(DIR_Z, z); }
    public float getParamA() { return entityData.get(PARAM_A); }
    public void setParamA(float v) { entityData.set(PARAM_A, v); }
    public float getParamB() { return entityData.get(PARAM_B); }
    public void setParamB(float v) { entityData.set(PARAM_B, v); }
    public int getMaxLife() { return entityData.get(MAX_LIFE); }
    public void setMaxLife(int v) { entityData.set(MAX_LIFE, v); }
    public int getAgeTicks() { return ageTicks; }

    @Override
    public void tick() {
        super.tick();
        ageTicks++;
        if (getVfxType() == TYPE_TSUNAMI_WAVE) {
            Vec3 vel = this.getDeltaMovement();
            Vec3 next = this.position().add(vel);
            this.setPos(next.x, next.y, next.z);

            if (this.level() instanceof ServerLevel sl) {
                float width = getParamA();
                float height = getParamB();
                Vec3 dir = getDir();
                Vec3 side = new Vec3(-dir.z, 0, dir.x).normalize();

                for (int i = -4; i <= 4; i++) {
                    Vec3 sp = next.add(side.scale(i * (width * 0.115)));
                    sl.sendParticles(ParticleTypes.SPLASH, sp.x, sp.y + 1.4, sp.z, 5, 0.9, 1.3, 0.9, 0.28);
                    sl.sendParticles(ParticleTypes.CLOUD, sp.x, sp.y + height * 0.85, sp.z, 2, 1.0, 0.7, 1.0, 0.08);
                    if (ageTicks % 2 == 0) {
                        sl.sendParticles(ParticleTypes.BUBBLE_POP, sp.x, sp.y + 2.8, sp.z, 3, 1.0, 1.6, 1.0, 0.12);
                    }
                }

                if (ageTicks % 4 == 0) {
                    TectonicTerrainDestroyer.sweepTsunamiPath(sl, next, width * 0.44);
                }

                ServerPlayer owner = ownerUuid != null ? sl.getServer().getPlayerList().getPlayer(ownerUuid) : null;
                double halfW = width * 0.54;
                AABB box = new AABB(next.x - halfW, next.y - 2.0, next.z - halfW,
                        next.x + halfW, next.y + height + 1.5, next.z + halfW);
                for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, box,
                        en -> en.isAlive() && !en.getUUID().equals(ownerUuid))) {
                    e.setDeltaMovement(dir.x * 0.76, Math.max(0.16, e.getDeltaMovement().y), dir.z * 0.76);
                    e.hurtMarked = true;
                    e.fallDistance = 0;
                    if (ageTicks % 6 == 0) {
                        if (owner != null) {
                            GuraSkillManager.applyGuraDamage(sl, owner, e, 3.4F, false);
                        } else {
                            e.hurt(sl.damageSources().drown(), 3.4F);
                        }
                    }
                }

                if (ageTicks % 10 == 0) {
                    sl.playSound(null, next.x, next.y + 5.0, next.z, SoundEvents.GENERIC_SPLASH, SoundSource.PLAYERS, 2.4F, 0.52F);
                }
            }
        }
        if (!this.level().isClientSide && ageTicks >= getMaxLife()) {
            this.discard();
        }
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distSqr) {
        return distSqr < 36100.0;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.hasUUID("Owner")) ownerUuid = tag.getUUID("Owner");
        ageTicks = tag.getInt("Age");
        setVfxType(tag.getInt("Type"));
        setDir(tag.getFloat("Dx"), tag.getFloat("Dy"), tag.getFloat("Dz"));
        setParamA(tag.getFloat("A"));
        setParamB(tag.getFloat("B"));
        setMaxLife(tag.getInt("MaxLife"));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        if (ownerUuid != null) tag.putUUID("Owner", ownerUuid);
        tag.putInt("Age", ageTicks);
        tag.putInt("Type", getVfxType());
        Vec3 d = getDir();
        tag.putFloat("Dx", (float) d.x); tag.putFloat("Dy", (float) d.y); tag.putFloat("Dz", (float) d.z);
        tag.putFloat("A", getParamA()); tag.putFloat("B", getParamB());
        tag.putInt("MaxLife", getMaxLife());
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
