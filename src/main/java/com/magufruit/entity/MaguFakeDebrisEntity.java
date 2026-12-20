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
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

/**
 * Manh da/dat 3D gia (lay dung BlockState mat dat noi va cham):
 * nay tung xoay lon nhao theo vat ly roi chim xuong bien mat — khong pha block that cua map.
 */
public class MaguFakeDebrisEntity extends Entity {
    private static final EntityDataAccessor<Integer> STATE_ID =
            SynchedEntityData.defineId(MaguFakeDebrisEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> SCALE =
            SynchedEntityData.defineId(MaguFakeDebrisEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> CRATER_MODE =
            SynchedEntityData.defineId(MaguFakeDebrisEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> MAX_LIFE =
            SynchedEntityData.defineId(MaguFakeDebrisEntity.class, EntityDataSerializers.INT);

    public float rotX, rotY, rotZ;
    public float prevRotX, prevRotY, prevRotZ;
    private float spinX, spinY, spinZ;
    private int lifeTicks = 0;

    public MaguFakeDebrisEntity(EntityType<? extends MaguFakeDebrisEntity> type, Level level) {
        super(type, level);
        this.spinX = (this.random.nextFloat() - 0.5F) * 28.0F;
        this.spinY = (this.random.nextFloat() - 0.5F) * 28.0F;
        this.spinZ = (this.random.nextFloat() - 0.5F) * 28.0F;
    }

    public static MaguFakeDebrisEntity spawnDebris(Level level, Vec3 pos, Vec3 vel, BlockState state, float scale, int maxLife) {
        MaguFakeDebrisEntity e = new MaguFakeDebrisEntity(MaguEntities.FAKE_DEBRIS.get(), level);
        e.setPos(pos.x, pos.y, pos.z);
        e.setDeltaMovement(vel);
        e.setBlockState(state == null || state.isAir() ? Blocks.BASALT.defaultBlockState() : state);
        e.setScale(scale);
        e.setCraterMode(false);
        e.setMaxLife(maxLife);
        level.addFreshEntity(e);
        return e;
    }

    public static MaguFakeDebrisEntity spawnCraterChunk(Level level, Vec3 pos, BlockState state, float scale, int maxLife, float tiltYaw) {
        MaguFakeDebrisEntity e = new MaguFakeDebrisEntity(MaguEntities.FAKE_DEBRIS.get(), level);
        e.setPos(pos.x, pos.y, pos.z);
        e.setDeltaMovement(Vec3.ZERO);
        e.setBlockState(state == null || state.isAir() ? Blocks.BASALT.defaultBlockState() : state);
        e.setScale(scale);
        e.setCraterMode(true);
        e.setMaxLife(maxLife);
        e.rotY = tiltYaw;
        e.rotX = 26.0F + e.random.nextFloat() * 18.0F;
        e.prevRotX = e.rotX;
        e.prevRotY = e.rotY;
        level.addFreshEntity(e);
        return e;
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(STATE_ID, Block.getId(Blocks.BASALT.defaultBlockState()));
        this.entityData.define(SCALE, 0.85F);
        this.entityData.define(CRATER_MODE, false);
        this.entityData.define(MAX_LIFE, 50);
    }

    public BlockState getBlockState() { return Block.stateById(this.entityData.get(STATE_ID)); }
    public void setBlockState(BlockState state) { this.entityData.set(STATE_ID, Block.getId(state)); }
    public float getScale() { return this.entityData.get(SCALE); }
    public void setScale(float s) { this.entityData.set(SCALE, s); }
    public boolean isCraterMode() { return this.entityData.get(CRATER_MODE); }
    public void setCraterMode(boolean b) { this.entityData.set(CRATER_MODE, b); }
    public int getMaxLife() { return this.entityData.get(MAX_LIFE); }
    public void setMaxLife(int m) { this.entityData.set(MAX_LIFE, m); }

    @Override
    public void tick() {
        super.tick();
        lifeTicks++;
        int max = getMaxLife();
        prevRotX = rotX; prevRotY = rotY; prevRotZ = rotZ;

        if (isCraterMode()) {
            if (lifeTicks <= 5) {
                this.setPos(getX(), getY() + 0.16, getZ());
            } else if (lifeTicks > max - 16) {
                this.setPos(getX(), getY() - 0.08, getZ());
            }
        } else {
            if (lifeTicks > max - 14) {
                this.noPhysics = true;
                this.setDeltaMovement(0, -0.07, 0);
                this.setPos(getX(), getY() - 0.07, getZ());
            } else {
                Vec3 dm = this.getDeltaMovement().add(0, -0.055, 0);
                this.setDeltaMovement(dm);
                this.move(MoverType.SELF, dm);
                if (this.onGround()) {
                    if (Math.abs(dm.y) > 0.25) {
                        this.setDeltaMovement(dm.x * 0.45, -dm.y * 0.26, dm.z * 0.45);
                    } else {
                        this.setDeltaMovement(dm.x * 0.62, 0, dm.z * 0.62);
                    }
                    spinX *= 0.6F; spinY *= 0.6F; spinZ *= 0.6F;
                }
                rotX += spinX; rotY += spinY; rotZ += spinZ;
            }
        }

        if (!this.level().isClientSide && lifeTicks >= max) {
            this.discard();
        }
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        lifeTicks = tag.getInt("Life");
        setBlockState(Block.stateById(tag.getInt("StateId")));
        setScale(tag.getFloat("Scale"));
        setCraterMode(tag.getBoolean("Crater"));
        setMaxLife(tag.getInt("MaxLife"));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("Life", lifeTicks);
        tag.putInt("StateId", Block.getId(getBlockState()));
        tag.putFloat("Scale", getScale());
        tag.putBoolean("Crater", isCraterMode());
        tag.putInt("MaxLife", getMaxLife());
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
