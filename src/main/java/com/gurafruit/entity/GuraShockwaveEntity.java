package com.gurafruit.entity;

import com.gurafruit.network.GuraEffectS2C;
import com.gurafruit.registry.GuraEntities;
import com.gurafruit.skill.GuraSkillManager;
import com.gurafruit.skill.TectonicTerrainDestroyer;
import com.magufruit.entity.MaguFakeDebrisEntity;
import com.magufruit.network.MaguNetwork;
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
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Song Chan Dong HINH TAM GIAC / CANH QUAT MO RONG (Fan/Cone Shockwave — KHONG hinh ngoi sao!):
 *  - Xuat phat hep o nam dam (startWidth ~2.6b) va MO RONG DAN thanh hinh canh quat rong 18-24 block o cuoi tam!
 *  - Gay sat thuong & pha dia hinh theo dung be rong hinh canh quat mo rong phia truoc!
 */
public class GuraShockwaveEntity extends Entity {
    public static final int MODE_M1_WAVE = 0;
    public static final int MODE_KAISHIN_FAN = 1;

    private static final EntityDataAccessor<Integer> MODE =
            SynchedEntityData.defineId(GuraShockwaveEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> START_WIDTH =
            SynchedEntityData.defineId(GuraShockwaveEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> END_WIDTH =
            SynchedEntityData.defineId(GuraShockwaveEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> MAX_LIFE =
            SynchedEntityData.defineId(GuraShockwaveEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> SYNC_AGE =
            SynchedEntityData.defineId(GuraShockwaveEntity.class, EntityDataSerializers.INT);

    private UUID ownerUuid;
    private float damage = 18.0F;
    private int lifeTicks = 0;
    private final Set<UUID> hitEntities = new HashSet<>();

    public GuraShockwaveEntity(EntityType<? extends GuraShockwaveEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.noCulling = true;
    }

    public static GuraShockwaveEntity launchFan(ServerLevel sl, ServerPlayer owner, int mode, Vec3 start, Vec3 dir,
                                                double speed, float startWidth, float endWidth, float damage, int maxLife) {
        GuraShockwaveEntity e = new GuraShockwaveEntity(GuraEntities.GURA_SHOCKWAVE.get(), sl);
        e.ownerUuid = owner != null ? owner.getUUID() : null;
        e.setMode(mode);
        e.setStartWidth(startWidth);
        e.setEndWidth(endWidth);
        e.setMaxLife(maxLife);
        e.setSyncAge(0);
        e.damage = damage;
        e.setPos(start.x, start.y, start.z);
        e.setDeltaMovement(dir.normalize().scale(speed));
        sl.addFreshEntity(e);
        return e;
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(MODE, MODE_KAISHIN_FAN);
        this.entityData.define(START_WIDTH, 2.6F);
        this.entityData.define(END_WIDTH, 18.0F);
        this.entityData.define(MAX_LIFE, 14);
        this.entityData.define(SYNC_AGE, 0);
    }

    public int getMode() { return this.entityData.get(MODE); }
    public void setMode(int m) { this.entityData.set(MODE, m); }
    public float getStartWidth() { return this.entityData.get(START_WIDTH); }
    public void setStartWidth(float w) { this.entityData.set(START_WIDTH, w); }
    public float getEndWidth() { return this.entityData.get(END_WIDTH); }
    public void setEndWidth(float w) { this.entityData.set(END_WIDTH, w); }
    public int getMaxLife() { return this.entityData.get(MAX_LIFE); }
    public void setMaxLife(int m) { this.entityData.set(MAX_LIFE, m); }
    public int getSyncAge() { return this.entityData.get(SYNC_AGE); }
    public void setSyncAge(int a) { this.entityData.set(SYNC_AGE, a); }

    public float getCurrentFanWidth(float partialTick) {
        float age = (this.level().isClientSide ? getSyncAge() : lifeTicks) + partialTick;
        float prog = Mth.clamp(age / Math.max(1.0F, getMaxLife()), 0.0F, 1.0F);
        return Mth.lerp(prog, getStartWidth(), getEndWidth());
    }

    public float getProgress(float partialTick) {
        float age = (this.level().isClientSide ? getSyncAge() : lifeTicks) + partialTick;
        return Mth.clamp(age / Math.max(1.0F, getMaxLife()), 0.0F, 1.0F);
    }

    @Override
    public void tick() {
        super.tick();
        lifeTicks++;
        Vec3 pos = this.position();
        Vec3 vel = this.getDeltaMovement();
        Vec3 next = pos.add(vel);
        this.setPos(next.x, next.y, next.z);

        if (this.level() instanceof ServerLevel sl) {
            setSyncAge(lifeTicks);
            int m = getMode();
            float curW = getCurrentFanWidth(0.0F);
            float halfW = curW * 0.5F;
            ServerPlayer owner = ownerUuid != null ? sl.getServer().getPlayerList().getPlayer(ownerUuid) : null;
            Vec3 dir = vel.lengthSqr() > 1e-5 ? vel.normalize() : new Vec3(0, 0, 1);
            Vec3 horiz = new Vec3(dir.x, 0, dir.z);
            if (horiz.lengthSqr() < 1e-4) horiz = new Vec3(0, 0, 1);
            horiz = horiz.normalize();
            Vec3 side = new Vec3(-horiz.z, 0, horiz.x);

            // Rai hat ap suat & tinh the theo cung canh quat mo rong!
            int arcPts = m == MODE_KAISHIN_FAN ? 7 : 3;
            for (int i = 0; i < arcPts; i++) {
                float f = (arcPts == 1) ? 0.0F : ((i / (float) (arcPts - 1)) * 2.0F - 1.0F); // -1 .. +1
                double bowBack = -(f * f) * Math.min(3.5, halfW * 0.28);
                Vec3 pt = next.add(side.scale(f * halfW)).add(horiz.scale(bowBack));
                sl.sendParticles(ParticleTypes.CLOUD, pt.x, pt.y, pt.z, 2, 0.35, 0.5, 0.35, 0.08);
                if (i % 2 == 0) {
                    sl.sendParticles(ParticleTypes.END_ROD, pt.x, pt.y, pt.z, 1, 0.3, 0.4, 0.3, 0.04);
                }
            }

            // Pha dia hinh & don co/hoa theo dung be rong hinh tam giac / canh quat!
            if (m == MODE_M1_WAVE) {
                BlockPos g = MaguSkillManager.findGround(sl, BlockPos.containing(next.x, next.y + 3.0, next.z));
                VolcanicTerrainDestroyer.clearFoliageInRadius(sl, new Vec3(next.x, g.getY() + 1.0, next.z), halfW + 1.2);
            } else if (lifeTicks % 2 == 0) {
                int carveSteps = Math.max(1, (int) Math.ceil(curW / 4.2));
                for (int i = 0; i < carveSteps; i++) {
                    float f = (carveSteps == 1) ? 0.0F : ((i / (float) (carveSteps - 1)) * 2.0F - 1.0F);
                    double bowBack = -(f * f) * Math.min(3.0, halfW * 0.25);
                    Vec3 cp = next.add(side.scale(f * halfW * 0.90)).add(horiz.scale(bowBack));
                    BlockPos g = MaguSkillManager.findGround(sl, BlockPos.containing(cp.x, cp.y + 3.0, cp.z));
                    if (Math.abs(cp.y - g.getY()) < 10) {
                        Vec3 gp = new Vec3(cp.x, g.getY() + 1.0, cp.z);
                        TectonicTerrainDestroyer.carveSeismicCrater(sl, gp, 2.8, 1.9);
                        if (this.random.nextFloat() < 0.65F) {
                            BlockState bs = sl.getBlockState(g);
                            if (!bs.blocksMotion()) bs = Blocks.COBBLED_DEEPSLATE.defaultBlockState();
                            Vec3 dv = horiz.scale(0.35).add(side.scale(f * 0.35)).add(0, 0.55 + this.random.nextDouble() * 0.35, 0);
                            MaguFakeDebrisEntity.spawnDebris(sl, gp.add(0, 0.4, 0), dv, bs, 0.72F + this.random.nextFloat() * 0.32F, 44);
                        }
                    }
                }
            }

            // Quet sat thuong hinh cung canh quat (loc theo khoang cach ngang side & do day cung fwd!)
            AABB scanBox = new AABB(next.x - halfW - 1.5, next.y - 3.8, next.z - halfW - 1.5,
                    next.x + halfW + 1.5, next.y + 4.2, next.z + halfW + 1.5);
            for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, scanBox,
                    en -> en.isAlive() && !en.getUUID().equals(ownerUuid) && !hitEntities.contains(en.getUUID()))) {
                if (owner != null && !GuraSkillManager.isEnemyTarget(owner, e)) continue;
                Vec3 rel = e.position().add(0, e.getBbHeight() * 0.5, 0).subtract(next);
                double lat = rel.dot(side);
                double fwdProj = rel.dot(horiz);
                if (Math.abs(lat) <= halfW + e.getBbWidth() * 0.6 && fwdProj >= -4.2 && fwdProj <= 3.2) {
                    hitEntities.add(e.getUUID());
                    if (owner != null) {
                        GuraSkillManager.applyGuraDamage(sl, owner, e, damage, m == MODE_KAISHIN_FAN);
                    } else {
                        e.hurt(sl.damageSources().magic(), damage);
                    }
                    // Hat vang ra theo tia nan quat!
                    Vec3 fanPush = horiz.scale(1.0).add(side.scale((lat / Math.max(1.0, halfW)) * 0.48)).normalize();
                    double kb = (m == MODE_KAISHIN_FAN) ? 2.15 : 1.45;
                    e.setDeltaMovement(fanPush.scale(kb).add(0, 0.68, 0));
                    e.hurtMarked = true;
                }
            }

            if (lifeTicks >= getMaxLife()) {
                if (m == MODE_KAISHIN_FAN) {
                    BlockPos g = MaguSkillManager.findGround(sl, BlockPos.containing(next.x, next.y + 3.0, next.z));
                    MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_QUAKE_RING, next.x, g.getY() + 1.1, next.z, Math.min(10.0F, halfW * 0.8F), 16), sl, next, 96.0);
                    sl.playSound(null, next.x, next.y, next.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 1.8F, 0.52F);
                }
                this.discard();
            }
        }
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        double r = Math.max(5.0, getEndWidth() * 0.75 + 2.0);
        return new AABB(getX() - r, getY() - 5.0, getZ() - r, getX() + r, getY() + 6.0, getZ() + r);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distSqr) {
        return distSqr < 32400.0;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.hasUUID("Owner")) ownerUuid = tag.getUUID("Owner");
        setMode(tag.getInt("Mode"));
        setStartWidth(tag.getFloat("SW"));
        setEndWidth(tag.getFloat("EW"));
        setMaxLife(tag.getInt("MaxLife"));
        damage = tag.getFloat("Dmg");
        lifeTicks = tag.getInt("Life");
        setSyncAge(lifeTicks);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        if (ownerUuid != null) tag.putUUID("Owner", ownerUuid);
        tag.putInt("Mode", getMode());
        tag.putFloat("SW", getStartWidth());
        tag.putFloat("EW", getEndWidth());
        tag.putInt("MaxLife", getMaxLife());
        tag.putFloat("Dmg", damage);
        tag.putInt("Life", lifeTicks);
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
