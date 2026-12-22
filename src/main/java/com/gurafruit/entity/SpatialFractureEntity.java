package com.gurafruit.entity;

import com.gurafruit.network.GuraEffectS2C;
import com.gurafruit.registry.GuraEntities;
import com.gurafruit.skill.GuraCombatEvents;
import com.gurafruit.skill.GuraSkillManager;
import com.gurafruit.skill.TectonicTerrainDestroyer;
import com.magufruit.entity.MaguFakeDebrisEntity;
import com.magufruit.network.MaguNetwork;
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
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

import java.util.UUID;

/**
 * Thuc the VET NUT KHONG GIAN 3D VORONOI (v4.0):
 *  - Lan rong vet nut tu tu nhu kinh/bang dang ran toat ra duoi ap suat roi moi vo tan!
 *  - Xep tang am thanh (SFX) nut ran tang dan cang thang: tieng ran kinh/thach anh -> tieng keo ran -> vo no chan dong!
 *  - Dong bo van toc qua SynchedEntityData de [C] Spatial Clamp di chuyen dung 2 tuong goc (khong spawn trung!).
 */
public class SpatialFractureEntity extends Entity {
    private static final EntityDataAccessor<Float> SIZE =
            SynchedEntityData.defineId(SpatialFractureEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> END_SIZE =
            SynchedEntityData.defineId(SpatialFractureEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DIR_X =
            SynchedEntityData.defineId(SpatialFractureEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DIR_Y =
            SynchedEntityData.defineId(SpatialFractureEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DIR_Z =
            SynchedEntityData.defineId(SpatialFractureEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> VEL_X =
            SynchedEntityData.defineId(SpatialFractureEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> VEL_Y =
            SynchedEntityData.defineId(SpatialFractureEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> VEL_Z =
            SynchedEntityData.defineId(SpatialFractureEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> MAX_LIFE =
            SynchedEntityData.defineId(SpatialFractureEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> SYNC_AGE =
            SynchedEntityData.defineId(SpatialFractureEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> IS_ANCHOR =
            SynchedEntityData.defineId(SpatialFractureEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> SEED =
            SynchedEntityData.defineId(SpatialFractureEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DELAYED_BOOM =
            SynchedEntityData.defineId(SpatialFractureEntity.class, EntityDataSerializers.BOOLEAN);

    private UUID ownerUuid;
    private int ageTicks = 0;

    public SpatialFractureEntity(EntityType<? extends SpatialFractureEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.noCulling = true;
    }

    public static SpatialFractureEntity spawn(ServerLevel sl, ServerPlayer owner, Vec3 pos, Vec3 normalDir,
                                              float size, int maxLife, boolean isAnchor, boolean playHeavyBoom) {
        return spawnMoving(sl, owner, pos, normalDir, Vec3.ZERO, size, maxLife, isAnchor, playHeavyBoom);
    }

    public static SpatialFractureEntity spawnMoving(ServerLevel sl, ServerPlayer owner, Vec3 pos, Vec3 normalDir,
                                                    Vec3 velocity, float size, int maxLife, boolean isAnchor, boolean playHeavyBoom) {
        SpatialFractureEntity e = new SpatialFractureEntity(GuraEntities.SPATIAL_FRACTURE.get(), sl);
        e.ownerUuid = owner != null ? owner.getUUID() : null;
        e.setPos(pos.x, pos.y, pos.z);
        e.setSyncedVelocity(velocity);
        Vec3 n = normalDir.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : normalDir.normalize();
        e.setDir((float) n.x, (float) n.y, (float) n.z);
        e.setSize(size);
        e.setEndSize(size * 1.42F);
        e.setMaxLife(maxLife);
        e.setSyncAge(0);
        e.setAnchor(isAnchor);
        e.setFractureSeed(sl.random.nextInt(100000));
        e.setDelayedBoom(playHeavyBoom);
        sl.addFreshEntity(e);

        // Tang am thanh 1 (tick 0): Cham diem nut danh sac nhu dam vao kinh pha le day!
        sl.playSound(null, pos.x, pos.y, pos.z, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 1.9F, 0.78F);
        sl.playSound(null, pos.x, pos.y, pos.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.8F, 0.68F);

        if (isAnchor && owner != null) {
            GuraSkillManager.enforceAnchorLimit(sl, owner);
        }
        return e;
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(SIZE, 9.0F);
        this.entityData.define(END_SIZE, 12.8F);
        this.entityData.define(DIR_X, 0.0F);
        this.entityData.define(DIR_Y, 0.0F);
        this.entityData.define(DIR_Z, 1.0F);
        this.entityData.define(VEL_X, 0.0F);
        this.entityData.define(VEL_Y, 0.0F);
        this.entityData.define(VEL_Z, 0.0F);
        this.entityData.define(MAX_LIFE, 120);
        this.entityData.define(SYNC_AGE, 0);
        this.entityData.define(IS_ANCHOR, true);
        this.entityData.define(SEED, 1337);
        this.entityData.define(DELAYED_BOOM, true);
    }

    public float getSize() { return this.entityData.get(SIZE); }
    public void setSize(float s) { this.entityData.set(SIZE, s); }
    public float getEndSize() { return this.entityData.get(END_SIZE); }
    public void setEndSize(float s) { this.entityData.set(END_SIZE, s); }
    public float getCurrentExpandedSize(float partialTick) {
        float p = Math.min(1.0F, (getAgeTicks() + partialTick) / Math.max(1.0F, getMaxLife()));
        return getSize() + (getEndSize() - getSize()) * (p * (2.0F - p));
    }
    public Vec3 getDir() { return new Vec3(entityData.get(DIR_X), entityData.get(DIR_Y), entityData.get(DIR_Z)); }
    public void setDir(float x, float y, float z) { entityData.set(DIR_X, x); entityData.set(DIR_Y, y); entityData.set(DIR_Z, z); }
    public Vec3 getSyncedVelocity() { return new Vec3(entityData.get(VEL_X), entityData.get(VEL_Y), entityData.get(VEL_Z)); }
    public void setSyncedVelocity(Vec3 v) {
        entityData.set(VEL_X, (float) v.x);
        entityData.set(VEL_Y, (float) v.y);
        entityData.set(VEL_Z, (float) v.z);
        this.setDeltaMovement(v);
    }
    public int getMaxLife() { return this.entityData.get(MAX_LIFE); }
    public void setMaxLife(int m) { this.entityData.set(MAX_LIFE, m); }
    public int getSyncAge() { return this.entityData.get(SYNC_AGE); }
    public void setSyncAge(int a) { this.entityData.set(SYNC_AGE, a); }
    public boolean isAnchor() { return this.entityData.get(IS_ANCHOR); }
    public void setAnchor(boolean b) { this.entityData.set(IS_ANCHOR, b); }
    public int getFractureSeed() { return this.entityData.get(SEED); }
    public void setFractureSeed(int s) { this.entityData.set(SEED, s); }
    public boolean hasDelayedBoom() { return this.entityData.get(DELAYED_BOOM); }
    public void setDelayedBoom(boolean b) { this.entityData.set(DELAYED_BOOM, b); }
    public UUID getOwnerUuid() { return ownerUuid; }
    public int getAgeTicks() { return this.level().isClientSide ? getSyncAge() : ageTicks; }

    @Override
    public void tick() {
        super.tick();
        ageTicks++;

        // Di chuyen muot tren ca Server & Client bang van toc dong bo (dung cho [C] Spatial Clamp!)
        Vec3 vel = getSyncedVelocity();
        if (vel.lengthSqr() > 1e-6) {
            this.setPos(getX() + vel.x, getY() + vel.y, getZ() + vel.z);
        }

        if (this.level() instanceof ServerLevel sl) {
            setSyncAge(ageTicks);
            int maxL = Math.max(1, getMaxLife());
            float prog = ageTicks / (float) maxL;

            // Tang am thanh 2 (tre 2 tick): Gam ha am chan dong sau tieng kinh vo!
            if (ageTicks == 2 && hasDelayedBoom()) {
                sl.playSound(null, getX(), getY(), getZ(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 1.45F, 0.54F);
                sl.playSound(null, getX(), getY(), getZ(), SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 1.55F, 0.48F);
                if (getSize() >= 9.0F) {
                    sl.playSound(null, getX(), getY(), getZ(), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 1.15F, 0.62F);
                }
            }

            // TIENG RAN KINH / BANG LAN RONG TU TU (Progressive Creaking & Cracking SFX!)
            int crackInterval = maxL <= 35 ? 6 : 12;
            if (ageTicks >= 5 && ageTicks < maxL - 4 && ageTicks % crackInterval == 0) {
                float pitch = 0.58F + prog * 0.78F; // Cao do tang dan bao hieu sap vo tung!
                sl.playSound(null, getX(), getY(), getZ(), SoundEvents.AMETHYST_CLUSTER_HIT, SoundSource.PLAYERS, 1.15F, pitch);
                sl.playSound(null, getX(), getY(), getZ(), SoundEvents.GLASS_HIT, SoundSource.PLAYERS, 1.25F, pitch * 0.92F);
                if (prog > 0.60F) {
                    // Can vo: tieng thach anh cang nut sac lanh
                    sl.playSound(null, getX(), getY(), getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0F, 1.2F + prog * 0.4F);
                }
            }
            // Am thanh canh bao 3 tick truoc khi vo tan
            if (ageTicks == maxL - 3 && maxL >= 16) {
                sl.playSound(null, getX(), getY(), getZ(), SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 1.5F, 1.25F);
            }

            // Chan & be gay dan bay xuyen qua Neo Vet Nut
            if (isAnchor()) {
                float half = getSize() * 0.52F;
                AABB shieldBox = new AABB(getX() - half, getY() - half, getZ() - half,
                        getX() + half, getY() + half, getZ() + half);
                Vec3 normal = getDir();
                for (Projectile proj : sl.getEntitiesOfClass(Projectile.class, shieldBox, Projectile::isAlive)) {
                    if (ownerUuid != null && proj.getOwner() != null && ownerUuid.equals(proj.getOwner().getUUID())) continue;
                    double planeDist = Math.abs(proj.position().subtract(this.position()).dot(normal));
                    if (planeDist <= 1.65) {
                        sl.sendParticles(ParticleTypes.END_ROD, proj.getX(), proj.getY(), proj.getZ(), 10, 0.25, 0.25, 0.25, 0.12);
                        sl.playSound(null, proj.getX(), proj.getY(), proj.getZ(), SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 1.2F, 1.4F);
                        proj.discard();
                    }
                }
            }

            if (ageTicks >= maxL) {
                shatterPeacefully(sl);
            }
        }
    }

    public void shatterPeacefully(ServerLevel sl) {
        MaguNetwork.sendNear(
                new GuraEffectS2C(GuraEffectS2C.FX_VORONOI_SHATTER, getX(), getY(), getZ(), getSize() * 1.15F, 26),
                sl, this.position(), 120.0
        );
        // Am thanh vo vun 3 tang giau chieu sau (kinh vo + thach anh vo + vang tram)
        sl.playSound(null, getX(), getY(), getZ(), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.85F, 0.62F);
        sl.playSound(null, getX(), getY(), getZ(), SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 1.75F, 0.85F);
        sl.playSound(null, getX(), getY(), getZ(), SoundEvents.DEEPSLATE_BREAK, SoundSource.PLAYERS, 1.1F, 0.55F);
        this.discard();
    }

    public void detonateResonance(ServerLevel sl, ServerPlayer caster) {
        Vec3 pos = this.position();
        float sz = getSize();

        MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_VORONOI_SHATTER, pos.x, pos.y, pos.z, sz * 1.35F, 28), sl, pos, 128.0);
        MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_QUAKE_RING, pos.x, pos.y, pos.z, Math.max(7.5F, sz * 0.78F), 18), sl, pos, 112.0);
        MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_CAMERA_SHAKE, pos.x, pos.y, pos.z, 1.65F, 14), sl, pos, 64.0);

        sl.playSound(null, pos.x, pos.y, pos.z, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 2.4F, 0.52F);
        sl.playSound(null, pos.x, pos.y, pos.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 2.4F, 0.48F);
        sl.playSound(null, pos.x, pos.y, pos.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 2.1F, 0.50F);
        sl.playSound(null, pos.x, pos.y, pos.z, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 1.3F, 0.68F);
        sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, pos.x, pos.y, pos.z, 2, 1.0, 1.0, 1.0, 0.0);
        sl.sendParticles(ParticleTypes.END_ROD, pos.x, pos.y, pos.z, 28, 2.2, 2.2, 2.2, 0.22);

        BlockPos g = MaguSkillManager.findGround(sl, BlockPos.containing(pos.x, pos.y + 1.0, pos.z));
        if (Math.abs(pos.y - g.getY()) < 10) {
            TectonicTerrainDestroyer.carveSeismicCrater(sl, new Vec3(pos.x, g.getY() + 1.0, pos.z), Math.max(6.2, sz * 0.65), 2.2);
            for (int i = 0; i < 8; i++) {
                double a = (Math.PI * 2.0 * i) / 8.0;
                Vec3 dv = new Vec3(Math.cos(a) * 0.5, 0.6 + sl.random.nextDouble() * 0.4, Math.sin(a) * 0.5);
                MaguFakeDebrisEntity.spawnDebris(sl, new Vec3(pos.x, g.getY() + 1.3, pos.z), dv, Blocks.COBBLED_DEEPSLATE.defaultBlockState(), 0.75F, 42);
            }
        }

        double rad = Math.max(7.5, sz * 0.75);
        AABB aoe = new AABB(pos, pos).inflate(rad);
        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, aoe,
                en -> en.isAlive() && (caster == null || GuraSkillManager.isEnemyTarget(caster, en)))) {
            if (caster != null) {
                boolean marked = GuraCombatEvents.consumeFractureMark(sl, e);
                // Neo khong lo tu [C] (size >= 12) gay dame cong huong cao hon!
                float base = (sz >= 12.0F) ? 20.0F : 16.5F;
                float dmg = marked ? base * 1.35F : base;
                GuraSkillManager.applyGuraDamage(sl, caster, e, dmg, true);
                if (marked) {
                    sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, e.getX(), e.getY() + 1.0, e.getZ(), 18, 0.5, 0.6, 0.5, 0.2);
                }
            } else {
                e.hurt(sl.damageSources().magic(), 16.5F);
            }
            Vec3 out = e.position().subtract(pos);
            if (out.lengthSqr() < 0.05) out = new Vec3(0.4, 0, 0.4);
            e.setDeltaMovement(out.normalize().scale(1.5).add(0, 0.9, 0));
            e.hurtMarked = true;
        }
        this.discard();
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        double r = Math.max(4.0, getSize() * 0.85);
        return new AABB(getX() - r, getY() - r, getZ() - r, getX() + r, getY() + r, getZ() + r);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distSqr) {
        return distSqr < 40000.0;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.hasUUID("Owner")) ownerUuid = tag.getUUID("Owner");
        ageTicks = tag.getInt("Age");
        setSyncAge(ageTicks);
        setSize(tag.getFloat("Size"));
        setDir(tag.getFloat("Dx"), tag.getFloat("Dy"), tag.getFloat("Dz"));
        setMaxLife(tag.getInt("MaxLife"));
        setAnchor(tag.getBoolean("Anchor"));
        setFractureSeed(tag.getInt("Seed"));
        setDelayedBoom(tag.getBoolean("Boom"));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        if (ownerUuid != null) tag.putUUID("Owner", ownerUuid);
        tag.putInt("Age", ageTicks);
        tag.putFloat("Size", getSize());
        Vec3 d = getDir();
        tag.putFloat("Dx", (float) d.x); tag.putFloat("Dy", (float) d.y); tag.putFloat("Dz", (float) d.z);
        tag.putInt("MaxLife", getMaxLife());
        tag.putBoolean("Anchor", isAnchor());
        tag.putInt("Seed", getFractureSeed());
        tag.putBoolean("Boom", hasDelayedBoom());
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
