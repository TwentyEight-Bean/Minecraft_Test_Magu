package com.gurafruit.entity;

import com.gurafruit.registry.GuraEntities;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

/**
 * Phien Da Dia Tang Khong Lo 3D nghieng goc (cao 4-5 block, lay dung BlockState mat dat)
 * troi len tu long dat trong Nhanh 2 cua [X] Resonance Rupture (khi khong co Neo Vet Nut).
 */
public class TectonicSlabEntity extends Entity {
    private static final EntityDataAccessor<Integer> STATE_ID =
            SynchedEntityData.defineId(TectonicSlabEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> HEIGHT =
            SynchedEntityData.defineId(TectonicSlabEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> TILT_YAW =
            SynchedEntityData.defineId(TectonicSlabEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> TILT_PITCH =
            SynchedEntityData.defineId(TectonicSlabEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> MAX_LIFE =
            SynchedEntityData.defineId(TectonicSlabEntity.class, EntityDataSerializers.INT);

    private int ageTicks = 0;

    public TectonicSlabEntity(EntityType<? extends TectonicSlabEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public static TectonicSlabEntity spawn(Level level, Vec3 pos, BlockState state, float height,
                                           float yawDeg, float pitchDeg, int maxLife) {
        TectonicSlabEntity e = new TectonicSlabEntity(GuraEntities.TECTONIC_SLAB.get(), level);
        e.setPos(pos.x, pos.y, pos.z);
        e.setBlockState(state == null || !state.blocksMotion() ? Blocks.COBBLED_DEEPSLATE.defaultBlockState() : state);
        e.setSlabHeight(height);
        e.setTiltYaw(yawDeg);
        e.setTiltPitch(pitchDeg);
        e.setMaxLife(maxLife);
        level.addFreshEntity(e);
        return e;
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(STATE_ID, Block.getId(Blocks.COBBLED_DEEPSLATE.defaultBlockState()));
        this.entityData.define(HEIGHT, 4.5F);
        this.entityData.define(TILT_YAW, 0.0F);
        this.entityData.define(TILT_PITCH, 22.0F);
        this.entityData.define(MAX_LIFE, 46);
    }

    public BlockState getBlockState() { return Block.stateById(entityData.get(STATE_ID)); }
    public void setBlockState(BlockState s) { entityData.set(STATE_ID, Block.getId(s)); }
    public float getSlabHeight() { return entityData.get(HEIGHT); }
    public void setSlabHeight(float h) { entityData.set(HEIGHT, h); }
    public float getTiltYaw() { return entityData.get(TILT_YAW); }
    public void setTiltYaw(float y) { entityData.set(TILT_YAW, y); }
    public float getTiltPitch() { return entityData.get(TILT_PITCH); }
    public void setTiltPitch(float p) { entityData.set(TILT_PITCH, p); }
    public int getMaxLife() { return entityData.get(MAX_LIFE); }
    public void setMaxLife(int m) { entityData.set(MAX_LIFE, m); }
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
        double h = Math.max(4.0, getSlabHeight() + 2.0);
        return new AABB(getX() - 3.5, getY() - 1.0, getZ() - 3.5, getX() + 3.5, getY() + h, getZ() + 3.5);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        ageTicks = tag.getInt("Age");
        setBlockState(Block.stateById(tag.getInt("StateId")));
        setSlabHeight(tag.getFloat("H"));
        setTiltYaw(tag.getFloat("Yaw"));
        setTiltPitch(tag.getFloat("Pitch"));
        setMaxLife(tag.getInt("MaxLife"));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("Age", ageTicks);
        tag.putInt("StateId", Block.getId(getBlockState()));
        tag.putFloat("H", getSlabHeight());
        tag.putFloat("Yaw", getTiltYaw());
        tag.putFloat("Pitch", getTiltPitch());
        tag.putInt("MaxLife", getMaxLife());
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
