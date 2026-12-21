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
 * Buc Tuong Song Xung Kich Phang (rong 9b, dai 26b) cho [Z] Kaishin & [M1] Finisher (KHONG hinh ngoi sao!).
 * Cay lat mat dat thanh hem dut gay lom chom, don sach 100% co/hoa va ban 18 manh dia hinh xoay lon nhao.
 */
public class GuraShockwaveEntity extends Entity {
    public static final int MODE_M1_WAVE = 0;
    public static final int MODE_KAISHIN_WALL = 1;

    private static final EntityDataAccessor<Integer> MODE =
            SynchedEntityData.defineId(GuraShockwaveEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> WIDTH =
            SynchedEntityData.defineId(GuraShockwaveEntity.class, EntityDataSerializers.FLOAT);

    private UUID ownerUuid;
    private float damage = 18.0F;
    private int maxLife = 14;
    private int lifeTicks = 0;
    private final Set<UUID> hitEntities = new HashSet<>();

    public GuraShockwaveEntity(EntityType<? extends GuraShockwaveEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public static GuraShockwaveEntity launch(ServerLevel sl, ServerPlayer owner, int mode, Vec3 start, Vec3 dir,
                                             double speed, float width, float damage, int maxLife) {
        GuraShockwaveEntity e = new GuraShockwaveEntity(GuraEntities.GURA_SHOCKWAVE.get(), sl);
        e.ownerUuid = owner != null ? owner.getUUID() : null;
        e.setMode(mode);
        e.setWallWidth(width);
        e.damage = damage;
        e.maxLife = maxLife;
        e.setPos(start.x, start.y, start.z);
        e.setDeltaMovement(dir.normalize().scale(speed));
        sl.addFreshEntity(e);
        return e;
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(MODE, MODE_KAISHIN_WALL);
        this.entityData.define(WIDTH, 9.0F);
    }

    public int getMode() { return this.entityData.get(MODE); }
    public void setMode(int m) { this.entityData.set(MODE, m); }
    public float getWallWidth() { return this.entityData.get(WIDTH); }
    public void setWallWidth(float w) { this.entityData.set(WIDTH, w); }

    @Override
    public void tick() {
        super.tick();
        lifeTicks++;
        Vec3 pos = this.position();
        Vec3 vel = this.getDeltaMovement();
        Vec3 next = pos.add(vel);
        this.setPos(next.x, next.y, next.z);

        if (this.level() instanceof ServerLevel sl) {
            int m = getMode();
            float halfW = getWallWidth() * 0.5F;
            ServerPlayer owner = ownerUuid != null ? sl.getServer().getPlayerList().getPlayer(ownerUuid) : null;
            Vec3 dir = vel.lengthSqr() > 1e-5 ? vel.normalize() : new Vec3(0, 0, 1);

            sl.sendParticles(ParticleTypes.CLOUD, next.x, next.y, next.z, m == MODE_KAISHIN_WALL ? 12 : 5, halfW * 0.65, 1.2, halfW * 0.65, 0.1);
            sl.sendParticles(ParticleTypes.END_ROD, next.x, next.y, next.z, m == MODE_KAISHIN_WALL ? 8 : 3, halfW * 0.55, 1.0, halfW * 0.55, 0.05);

            BlockPos g = MaguSkillManager.findGround(sl, BlockPos.containing(next.x, next.y + 3.0, next.z));
            if (Math.abs(next.y - g.getY()) < 10) {
                Vec3 groundPos = new Vec3(next.x, g.getY() + 1.0, next.z);
                if (m == MODE_M1_WAVE) {
                    VolcanicTerrainDestroyer.clearFoliageInRadius(sl, groundPos, halfW + 1.2);
                } else {
                    // Cay hem dut gay lom chom rong 9 block + hat tung manh dia hinh!
                    if (lifeTicks % 2 == 0) {
                        TectonicTerrainDestroyer.carveSeismicCrater(sl, groundPos, halfW * 0.92, 2.3);
                        BlockState bs = sl.getBlockState(g);
                        if (!bs.blocksMotion()) bs = Blocks.COBBLED_DEEPSLATE.defaultBlockState();
                        for (int k = 0; k < 3; k++) {
                            double a = this.random.nextDouble() * Math.PI * 2.0;
                            Vec3 dv = new Vec3(Math.cos(a) * 0.45, 0.58 + this.random.nextDouble() * 0.42, Math.sin(a) * 0.45);
                            MaguFakeDebrisEntity.spawnDebris(sl, groundPos.add((this.random.nextDouble() - 0.5) * halfW, 0.4, (this.random.nextDouble() - 0.5) * halfW),
                                    dv, bs, 0.78F + this.random.nextFloat() * 0.35F, 48);
                        }
                    }
                }
            }

            AABB box = new AABB(next.x - halfW, next.y - 3.5, next.z - halfW,
                    next.x + halfW, next.y + 4.0, next.z + halfW);
            for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, box,
                    en -> en.isAlive() && !en.getUUID().equals(ownerUuid) && !hitEntities.contains(en.getUUID()))) {
                hitEntities.add(e.getUUID());
                if (owner != null) {
                    GuraSkillManager.applyGuraDamage(sl, owner, e, damage, m == MODE_KAISHIN_WALL);
                } else {
                    e.hurt(sl.damageSources().magic(), damage);
                }
                double kb = (m == MODE_KAISHIN_WALL) ? 2.25 : 1.5;
                e.setDeltaMovement(dir.scale(kb).add(0, 0.65, 0));
                e.hurtMarked = true;
            }

            if (lifeTicks >= maxLife) {
                if (m == MODE_KAISHIN_WALL) {
                    MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_QUAKE_RING, next.x, g.getY() + 1.1, next.z, 8.0F, 16), sl, next, 96.0);
                    sl.playSound(null, next.x, next.y, next.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 1.8F, 0.52F);
                }
                this.discard();
            }
        }
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.hasUUID("Owner")) ownerUuid = tag.getUUID("Owner");
        setMode(tag.getInt("Mode"));
        setWallWidth(tag.getFloat("Width"));
        damage = tag.getFloat("Dmg");
        maxLife = tag.getInt("MaxLife");
        lifeTicks = tag.getInt("Life");
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        if (ownerUuid != null) tag.putUUID("Owner", ownerUuid);
        tag.putInt("Mode", getMode());
        tag.putFloat("Width", getWallWidth());
        tag.putFloat("Dmg", damage);
        tag.putInt("MaxLife", maxLife);
        tag.putInt("Life", lifeTicks);
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
