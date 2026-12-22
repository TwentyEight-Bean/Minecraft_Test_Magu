package com.gurafruit.entity;

import com.gurafruit.registry.GuraEntities;
import com.gurafruit.skill.GuraSkillManager;
import com.gurafruit.skill.TectonicTerrainDestroyer;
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
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

import java.util.UUID;

/**
 * Thuc the VFX 3D (v4.0):
 *  - Sua dut diem loi song bien [V] lau lau bi bien mat:
 *     1) noCulling = true chong frustum culling tuyet doi o moi goc nhin.
 *     2) Dong bo SYNC_AGE & WAVE_SPEED qua SynchedEntityData de Client KHONG bao gio lech nhip/vuot maxLife!
 *     3) Client tu noi suy vi tri muot theo dir * waveSpeed cung cao do server gui ve.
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
    private static final EntityDataAccessor<Float> WAVE_SPEED =
            SynchedEntityData.defineId(GuraVfxEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> MAX_LIFE =
            SynchedEntityData.defineId(GuraVfxEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> SYNC_AGE =
            SynchedEntityData.defineId(GuraVfxEntity.class, EntityDataSerializers.INT);

    private UUID ownerUuid;
    private int ageTicks = 0;

    public GuraVfxEntity(EntityType<? extends GuraVfxEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.noCulling = true;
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
        e.setWaveSpeed(0.0F);
        e.setMaxLife(maxLife);
        e.setSyncAge(0);
        level.addFreshEntity(e);
        return e;
    }

    public static GuraVfxEntity spawnTsunamiWave(ServerLevel level, ServerPlayer owner, Vec3 startPos, Vec3 moveDir,
                                                 float width, float height, int travelTicks, double speed) {
        GuraVfxEntity e = new GuraVfxEntity(GuraEntities.GURA_VFX.get(), level);
        e.ownerUuid = owner != null ? owner.getUUID() : null;
        Vec3 n = moveDir.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : moveDir.normalize();
        e.setPos(startPos.x, startPos.y, startPos.z);
        e.setDeltaMovement(n.scale(speed));
        e.setVfxType(TYPE_TSUNAMI_WAVE);
        e.setDir((float) n.x, (float) n.y, (float) n.z);
        e.setParamA(width);
        e.setParamB(height);
        e.setWaveSpeed((float) speed);
        e.setMaxLife(travelTicks);
        e.setSyncAge(0);
        level.addFreshEntity(e);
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
        this.entityData.define(WAVE_SPEED, 0.0F);
        this.entityData.define(MAX_LIFE, 40);
        this.entityData.define(SYNC_AGE, 0);
    }

    public int getVfxType() { return this.entityData.get(VFX_TYPE); }
    public void setVfxType(int v) { this.entityData.set(VFX_TYPE, v); }
    public Vec3 getDir() { return new Vec3(entityData.get(DIR_X), entityData.get(DIR_Y), entityData.get(DIR_Z)); }
    public void setDir(float x, float y, float z) { entityData.set(DIR_X, x); entityData.set(DIR_Y, y); entityData.set(DIR_Z, z); }
    public float getParamA() { return entityData.get(PARAM_A); }
    public void setParamA(float v) { entityData.set(PARAM_A, v); }
    public float getParamB() { return entityData.get(PARAM_B); }
    public void setParamB(float v) { entityData.set(PARAM_B, v); }
    public float getWaveSpeed() { return entityData.get(WAVE_SPEED); }
    public void setWaveSpeed(float s) { entityData.set(WAVE_SPEED, s); }
    public int getMaxLife() { return entityData.get(MAX_LIFE); }
    public void setMaxLife(int v) { entityData.set(MAX_LIFE, v); }
    public int getSyncAge() { return entityData.get(SYNC_AGE); }
    public void setSyncAge(int a) { entityData.set(SYNC_AGE, a); }
    public int getAgeTicks() { return this.level().isClientSide ? getSyncAge() : ageTicks; }

    @Override
    public void tick() {
        super.tick();
        ageTicks++;

        if (getVfxType() == TYPE_TSUNAMI_WAVE) {
            Vec3 dir = getDir();
            float spd = getWaveSpeed();
            double nx = this.getX() + dir.x * spd;
            double nz = this.getZ() + dir.z * spd;
            double ny = this.getY();

            if (this.level() instanceof ServerLevel sl) {
                setSyncAge(ageTicks);
                BlockPos g = MaguSkillManager.findGround(sl, BlockPos.containing(nx, ny + 5.0, nz));
                double targetY = g.getY() + 1.0;
                if (Math.abs(targetY - ny) <= 9.0) {
                    ny = Mth.lerp(0.35, ny, targetY);
                }
                this.setPos(nx, ny, nz);

                Vec3 next = new Vec3(nx, ny, nz);
                float width = getParamA();
                float height = getParamB();
                Vec3 side = new Vec3(-dir.z, 0, dir.x).normalize();

                if (ageTicks % 2 == 0) {
                    TectonicTerrainDestroyer.sweepTsunamiPath(sl, next, dir, width);
                }

                for (int i = -4; i <= 4; i++) {
                    Vec3 sp = next.add(side.scale(i * (width * 0.115)));
                    sl.sendParticles(ParticleTypes.SPLASH, sp.x, sp.y + 1.4, sp.z, 5, 0.9, 1.3, 0.9, 0.28);
                    sl.sendParticles(ParticleTypes.CLOUD, sp.x, sp.y + height * 0.85, sp.z, 2, 1.0, 0.7, 1.0, 0.08);
                    if (ageTicks % 2 == 0) {
                        sl.sendParticles(ParticleTypes.BUBBLE_POP, sp.x, sp.y + 2.6, sp.z, 3, 1.0, 1.4, 1.0, 0.12);
                    }
                }

                ServerPlayer owner = ownerUuid != null ? sl.getServer().getPlayerList().getPlayer(ownerUuid) : null;
                double halfW = width * 0.54;
                AABB box = new AABB(next.x - halfW, next.y - 3.5, next.z - halfW,
                        next.x + halfW, next.y + height + 2.0, next.z + halfW);
                for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, box,
                        en -> en.isAlive() && (owner == null || GuraSkillManager.isEnemyTarget(owner, en)))) {
                    e.setDeltaMovement(dir.x * 0.78, Math.max(0.18, e.getDeltaMovement().y), dir.z * 0.78);
                    e.hurtMarked = true;
                    e.fallDistance = 0;
                    if (ageTicks % 6 == 0) {
                        if (owner != null) {
                            GuraSkillManager.applyGuraDamage(sl, owner, e, 3.6F, false);
                        } else {
                            e.hurt(sl.damageSources().drown(), 3.6F);
                        }
                    }
                }

                if (ageTicks % 10 == 0) {
                    sl.playSound(null, next.x, next.y + 5.0, next.z, SoundEvents.GENERIC_SPLASH, SoundSource.PLAYERS, 2.4F, 0.52F);
                }
            } else {
                // Client-side smooth position progression synced with server dir & speed
                this.setPos(nx, ny, nz);
            }
        } else if (!this.level().isClientSide) {
            setSyncAge(ageTicks);
        }

        if (!this.level().isClientSide && ageTicks >= getMaxLife()) {
            this.discard();
        }
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        double rx = Math.max(8.0, getParamA() * 0.85 + 8.0);
        double ry = Math.max(8.0, getParamB() + 8.0);
        return new AABB(getX() - rx, getY() - 8.0, getZ() - rx, getX() + rx, getY() + ry, getZ() + rx);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distSqr) {
        return distSqr < 48400.0; // 220 blocks
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.hasUUID("Owner")) ownerUuid = tag.getUUID("Owner");
        ageTicks = tag.getInt("Age");
        setSyncAge(ageTicks);
        setVfxType(tag.getInt("Type"));
        setDir(tag.getFloat("Dx"), tag.getFloat("Dy"), tag.getFloat("Dz"));
        setParamA(tag.getFloat("A"));
        setParamB(tag.getFloat("B"));
        setWaveSpeed(tag.getFloat("Spd"));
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
        tag.putFloat("Spd", getWaveSpeed());
        tag.putInt("MaxLife", getMaxLife());
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
