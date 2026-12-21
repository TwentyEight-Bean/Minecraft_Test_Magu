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
 * Luong Song Chan Dong hinh non / vong ap luc tron dong tam (TUYET DOI KHONG hinh ngoi sao):
 *  - MODE_KAISHIN_TAP  (0): Song xung kich hinh non 20 block thoi bay co/hoa & hat vang
 *  - MODE_KAISHIN_HOLD (1): Dai Xung Kich 30 block (5 vong song tron noi duoi) xe ranh dut gay that + ban 18 manh da!
 *  - MODE_MEIDO_WAVE   (2): Luoi song chan dong boc set Haki den-do 22 block cho [G] Tenchi Meido
 */
public class GuraShockwaveEntity extends Entity {
    public static final int MODE_KAISHIN_TAP = 0;
    public static final int MODE_KAISHIN_HOLD = 1;
    public static final int MODE_MEIDO_WAVE = 2;

    private static final EntityDataAccessor<Integer> MODE =
            SynchedEntityData.defineId(GuraShockwaveEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> RADIUS =
            SynchedEntityData.defineId(GuraShockwaveEntity.class, EntityDataSerializers.FLOAT);

    private UUID ownerUuid;
    private float damage = 14.0F;
    private int maxLife = 16;
    private int lifeTicks = 0;
    private final Set<UUID> hitEntities = new HashSet<>();

    public GuraShockwaveEntity(EntityType<? extends GuraShockwaveEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public static GuraShockwaveEntity launch(ServerLevel sl, ServerPlayer owner, int mode, Vec3 start, Vec3 dir,
                                             double speed, float radius, float damage, int maxLife) {
        GuraShockwaveEntity e = new GuraShockwaveEntity(GuraEntities.GURA_SHOCKWAVE.get(), sl);
        e.ownerUuid = owner != null ? owner.getUUID() : null;
        e.setMode(mode);
        e.setRadius(radius);
        e.damage = damage;
        e.maxLife = maxLife;
        e.setPos(start.x, start.y, start.z);
        e.setDeltaMovement(dir.normalize().scale(speed));
        sl.addFreshEntity(e);
        return e;
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(MODE, MODE_KAISHIN_TAP);
        this.entityData.define(RADIUS, 2.8F);
    }

    public int getMode() { return this.entityData.get(MODE); }
    public void setMode(int m) { this.entityData.set(MODE, m); }
    public float getRadius() { return this.entityData.get(RADIUS); }
    public void setRadius(float r) { this.entityData.set(RADIUS, r); }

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
            float rad = getRadius() * (0.75F + 0.55F * (lifeTicks / (float) Math.max(1, maxLife)));
            ServerPlayer owner = ownerUuid != null ? sl.getServer().getPlayerList().getPlayer(ownerUuid) : null;
            Vec3 dir = vel.lengthSqr() > 1e-5 ? vel.normalize() : new Vec3(0, 0, 1);

            // Hat ap luc khong khi & tinh the vo
            sl.sendParticles(ParticleTypes.CLOUD, next.x, next.y, next.z, m == MODE_KAISHIN_HOLD ? 10 : 5, rad * 0.45, rad * 0.35, rad * 0.45, 0.08);
            sl.sendParticles(ParticleTypes.END_ROD, next.x, next.y, next.z, m == MODE_KAISHIN_HOLD ? 8 : 4, rad * 0.4, rad * 0.35, rad * 0.4, 0.05);

            // Don sach co/hoa & xe ranh dut gay dia chat ben duoi duong di
            BlockPos g = MaguSkillManager.findGround(sl, BlockPos.containing(next.x, next.y + 2.0, next.z));
            if (Math.abs(next.y - g.getY()) < 9) {
                Vec3 groundPos = new Vec3(next.x, g.getY() + 1.0, next.z);
                if (m == MODE_KAISHIN_TAP) {
                    VolcanicTerrainDestroyer.clearFoliageInRadius(sl, groundPos, rad + 1.5);
                } else if (lifeTicks % 2 == 0) {
                    double depth = (m == MODE_MEIDO_WAVE) ? 2.4 : 2.1;
                    TectonicTerrainDestroyer.carveSeismicCrater(sl, groundPos, rad * 0.85, depth);
                    BlockState bs = sl.getBlockState(g);
                    if (!bs.blocksMotion()) bs = Blocks.COBBLED_DEEPSLATE.defaultBlockState();
                    for (int k = 0; k < 3; k++) {
                        double a = this.random.nextDouble() * Math.PI * 2.0;
                        Vec3 dv = new Vec3(Math.cos(a) * 0.42, 0.52 + this.random.nextDouble() * 0.38, Math.sin(a) * 0.42);
                        MaguFakeDebrisEntity.spawnDebris(sl, groundPos.add(0, 0.3, 0), dv, bs, 0.72F + this.random.nextFloat() * 0.35F, 44);
                    }
                }
            }

            // Gay sat thuong & hat vang toan bo ke dich trung luong xung kich (tru casterUuid)
            AABB box = new AABB(next, next).inflate(rad);
            for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, box,
                    en -> en.isAlive() && !en.getUUID().equals(ownerUuid) && !hitEntities.contains(en.getUUID()))) {
                hitEntities.add(e.getUUID());
                if (owner != null) {
                    boolean armorPierce = (m == MODE_MEIDO_WAVE) || (m == MODE_KAISHIN_HOLD);
                    GuraSkillManager.applyGuraDamage(sl, owner, e, damage, armorPierce, m == MODE_KAISHIN_HOLD ? 9.0F : 6.0F);
                } else {
                    e.hurt(sl.damageSources().magic(), damage);
                }
                double kb = (m == MODE_KAISHIN_HOLD) ? 2.1 : 1.55;
                e.setDeltaMovement(dir.scale(kb).add(0, 0.65, 0));
                e.hurtMarked = true;
            }

            if (lifeTicks >= maxLife) {
                if (m == MODE_KAISHIN_HOLD) {
                    MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_QUAKE_RING, next.x, g.getY() + 1.1, next.z, 7.5F, 18), sl, next, 96.0);
                    sl.playSound(null, next.x, next.y, next.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 1.8F, 0.6F);
                }
                this.discard();
            }
        }
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.hasUUID("Owner")) ownerUuid = tag.getUUID("Owner");
        setMode(tag.getInt("Mode"));
        setRadius(tag.getFloat("Radius"));
        damage = tag.getFloat("Dmg");
        maxLife = tag.getInt("MaxLife");
        lifeTicks = tag.getInt("Life");
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        if (ownerUuid != null) tag.putUUID("Owner", ownerUuid);
        tag.putInt("Mode", getMode());
        tag.putFloat("Radius", getRadius());
        tag.putFloat("Dmg", damage);
        tag.putInt("MaxLife", maxLife);
        tag.putInt("Life", lifeTicks);
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
