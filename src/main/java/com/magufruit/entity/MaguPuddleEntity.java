package com.magufruit.entity;

import com.magufruit.capability.MaguDataProvider;
import com.magufruit.config.MaguConfig;
import com.magufruit.registry.MaguEntities;
import com.magufruit.skill.MaguSkillManager;
import com.magufruit.skill.VolcanicTerrainDestroyer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

import java.util.UUID;

/**
 * Vung Dung Nham Soi 3D bam dia hinh:
 *  - Gay sat thuong dot chay DoT lien tuc (+20% khi Core Heat >= 50%) va lam cham ke dich.
 *  - Giup Caster khong bi tut Core Heat khi dung tren vung dung nham cua chinh minh.
 *  - Tu nguoi thanh da xam roi mo bien mat — khong pha block that cua map.
 */
public class MaguPuddleEntity extends Entity {
    private static final EntityDataAccessor<Float> RADIUS =
            SynchedEntityData.defineId(MaguPuddleEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> MAX_LIFE =
            SynchedEntityData.defineId(MaguPuddleEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> AGE =
            SynchedEntityData.defineId(MaguPuddleEntity.class, EntityDataSerializers.INT);

    private UUID ownerUuid;
    private float baseDotDamage = 2.0F;

    public MaguPuddleEntity(EntityType<? extends MaguPuddleEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public static MaguPuddleEntity spawn(ServerLevel level, ServerPlayer owner, Vec3 pos, float radius, int maxLife, float dotDmg) {
        MaguPuddleEntity e = new MaguPuddleEntity(MaguEntities.PUDDLE.get(), level);
        e.ownerUuid = owner != null ? owner.getUUID() : null;
        e.baseDotDamage = dotDmg;
        e.setPos(pos.x, pos.y, pos.z);
        e.setRadius(radius);
        e.setMaxLife(maxLife);
        e.setAgeTicks(0);
        VolcanicTerrainDestroyer.clearFoliageInRadius(level, pos, radius + 0.85);
        level.addFreshEntity(e);
        return e;
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(RADIUS, 2.5F);
        this.entityData.define(MAX_LIFE, 80);
        this.entityData.define(AGE, 0);
    }

    public float getRadius() { return this.entityData.get(RADIUS); }
    public void setRadius(float r) { this.entityData.set(RADIUS, r); }
    public int getMaxLife() { return this.entityData.get(MAX_LIFE); }
    public void setMaxLife(int m) { this.entityData.set(MAX_LIFE, m); }
    public int getAgeTicks() { return this.entityData.get(AGE); }
    public void setAgeTicks(int a) { this.entityData.set(AGE, a); }
    public UUID getOwnerUuid() { return ownerUuid; }

    @Override
    public void tick() {
        super.tick();
        int age = getAgeTicks() + 1;
        if (!this.level().isClientSide) {
            setAgeTicks(age);
            ServerLevel sl = (ServerLevel) this.level();
            float rad = getRadius();

            // Hat dung nham soi & khoi nong
            if (age % 5 == 0 && age < getMaxLife() - 15) {
                double ang = this.random.nextDouble() * Math.PI * 2.0;
                double d = this.random.nextDouble() * rad * 0.85;
                sl.sendParticles(ParticleTypes.LAVA, getX() + Math.cos(ang) * d, getY() + 0.15, getZ() + Math.sin(ang) * d, 1, 0, 0, 0, 0);
                sl.sendParticles(ParticleTypes.LARGE_SMOKE, getX() + Math.cos(ang) * d, getY() + 0.25, getZ() + Math.sin(ang) * d, 1, 0.1, 0.1, 0.1, 0.01);
            }

            // DoT moi 12 ticks (0.6s) + giu Core Heat cho Caster
            if (age % 12 == 0 && age < getMaxLife() - 12) {
                ServerPlayer owner = ownerUuid != null ? sl.getServer().getPlayerList().getPlayer(ownerUuid) : null;
                float heatMult = 1.0F;
                if (owner != null) {
                    heatMult = owner.getCapability(MaguDataProvider.MAGU_DATA)
                            .map(data -> data.getCoreHeat() >= 50.0F ? 1.20F : 1.0F)
                            .orElse(1.0F);
                    if (owner.distanceToSqr(this) <= (rad + 1.0) * (rad + 1.0)) {
                        owner.getCapability(MaguDataProvider.MAGU_DATA).ifPresent(d -> d.setCombatIdleTicks(0));
                    }
                }

                AABB box = new AABB(getX() - rad, getY() - 0.5, getZ() - rad, getX() + rad, getY() + 1.8, getZ() + rad);
                for (LivingEntity t : sl.getEntitiesOfClass(LivingEntity.class, box, en -> en.isAlive() && !en.getUUID().equals(ownerUuid))) {
                    float dmg = baseDotDamage * heatMult * MaguConfig.DAMAGE_MULTIPLIER.get().floatValue();
                    if (owner != null) {
                        t.hurt(sl.damageSources().playerAttack(owner), dmg);
                        MaguSkillManager.addCoreHeat(owner, 1.5F);
                    } else {
                        t.hurt(sl.damageSources().lava(), dmg);
                    }
                    t.setSecondsOnFire(3);
                    t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 22, 1, false, false));
                }
            }

            if (age >= getMaxLife()) {
                this.discard();
            }
        }
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        double r = Math.max(3.0, getRadius() + 2.0);
        return new AABB(getX() - r, getY() - 3.0, getZ() - r, getX() + r, getY() + 3.0, getZ() + r);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distSqr) {
        return distSqr < 16384.0;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.hasUUID("Owner")) ownerUuid = tag.getUUID("Owner");
        baseDotDamage = tag.getFloat("Dot");
        setRadius(tag.getFloat("Radius"));
        setMaxLife(tag.getInt("MaxLife"));
        setAgeTicks(tag.getInt("Age"));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        if (ownerUuid != null) tag.putUUID("Owner", ownerUuid);
        tag.putFloat("Dot", baseDotDamage);
        tag.putFloat("Radius", getRadius());
        tag.putInt("MaxLife", getMaxLife());
        tag.putInt("Age", getAgeTicks());
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
