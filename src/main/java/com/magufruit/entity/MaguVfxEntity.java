package com.magufruit.entity;

import com.magufruit.registry.MaguEntities;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

/**
 * Thuc the VFX 3D dong bo cho cac hinh khoi dung nham dac trung:
 *  - TYPE_MAGMA_CLAP     (0): 2 ban tay dung nham khong lo vo kep ([Z] Tap)
 *  - TYPE_VOLCANO_PILLAR (1): Cot dung nham xoan phun trao len troi ([X] & [R] Pha 3)
 *  - TYPE_FISSURE_LINE   (2): Duong nut dia chat phat sang cam-vang ([X] Pha 1)
 *  - TYPE_MINI_VOLCANO   (3): Ngon nui lua 3D da giac quanh lanh dia ([R] Punk Hazard)
 *  - TYPE_MINI_DAI_FUNKA (4): Cu dam dung nham tam trung ([M1] Nhip 4)
 *  - TYPE_HOUND_CHOMP    (5): Dau Cho Soi Dung Nham Khong Lo ngoam no nan lai ~0.9s ([C] Tap impact)
 */
public class MaguVfxEntity extends Entity {
    public static final int TYPE_MAGMA_CLAP = 0;
    public static final int TYPE_VOLCANO_PILLAR = 1;
    public static final int TYPE_FISSURE_LINE = 2;
    public static final int TYPE_MINI_VOLCANO = 3;
    public static final int TYPE_MINI_DAI_FUNKA = 4;
    public static final int TYPE_HOUND_CHOMP = 5;

    private static final EntityDataAccessor<Integer> VFX_TYPE =
            SynchedEntityData.defineId(MaguVfxEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DIR_X =
            SynchedEntityData.defineId(MaguVfxEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DIR_Y =
            SynchedEntityData.defineId(MaguVfxEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DIR_Z =
            SynchedEntityData.defineId(MaguVfxEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> PARAM_A =
            SynchedEntityData.defineId(MaguVfxEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> PARAM_B =
            SynchedEntityData.defineId(MaguVfxEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> MAX_LIFE =
            SynchedEntityData.defineId(MaguVfxEntity.class, EntityDataSerializers.INT);

    private int ageTicks = 0;

    public MaguVfxEntity(EntityType<? extends MaguVfxEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public static MaguVfxEntity spawn(Level level, int vfxType, Vec3 pos, Vec3 dir, float paramA, float paramB, int maxLife) {
        MaguVfxEntity e = new MaguVfxEntity(MaguEntities.VFX.get(), level);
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

    @Override
    protected void defineSynchedData() {
        this.entityData.define(VFX_TYPE, TYPE_VOLCANO_PILLAR);
        this.entityData.define(DIR_X, 0.0F);
        this.entityData.define(DIR_Y, 0.0F);
        this.entityData.define(DIR_Z, 1.0F);
        this.entityData.define(PARAM_A, 3.0F);
        this.entityData.define(PARAM_B, 10.0F);
        this.entityData.define(MAX_LIFE, 30);
    }

    public int getVfxType() { return this.entityData.get(VFX_TYPE); }
    public void setVfxType(int v) { this.entityData.set(VFX_TYPE, v); }
    public Vec3 getDir() { return new Vec3(entityData.get(DIR_X), entityData.get(DIR_Y), entityData.get(DIR_Z)); }
    public void setDir(float x, float y, float z) { entityData.set(DIR_X, x); entityData.set(DIR_Y, y); entityData.set(DIR_Z, z); }
    public float getParamA() { return entityData.get(PARAM_A); }
    public void setParamA(float v) { this.entityData.set(PARAM_A, v); }
    public float getParamB() { return entityData.get(PARAM_B); }
    public void setParamB(float v) { this.entityData.set(PARAM_B, v); }
    public int getMaxLife() { return this.entityData.get(MAX_LIFE); }
    public void setMaxLife(int v) { this.entityData.set(MAX_LIFE, v); }
    public int getAgeTicks() { return ageTicks; }

    @Override
    public void tick() {
        super.tick();
        ageTicks++;
        if (!this.level().isClientSide && ageTicks >= getMaxLife()) {
            this.discard();
        }
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        double rx = Math.max(4.0, getParamA() + 4.0);
        double ry = Math.max(4.0, getParamB() + 4.0);
        return new AABB(getX() - rx, getY() - 3.0, getZ() - rx, getX() + rx, getY() + ry, getZ() + rx);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distSqr) {
        return distSqr < 22500.0;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        ageTicks = tag.getInt("Age");
        setVfxType(tag.getInt("Type"));
        setDir(tag.getFloat("Dx"), tag.getFloat("Dy"), tag.getFloat("Dz"));
        setParamA(tag.getFloat("A"));
        setParamB(tag.getFloat("B"));
        setMaxLife(tag.getInt("MaxLife"));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("Age", ageTicks);
        tag.putInt("Type", getVfxType());
        Vec3 d = getDir();
        tag.putFloat("Dx", (float) d.x);
        tag.putFloat("Dy", (float) d.y);
        tag.putFloat("Dz", (float) d.z);
        tag.putFloat("A", getParamA());
        tag.putFloat("B", getParamB());
        tag.putInt("MaxLife", getMaxLife());
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
