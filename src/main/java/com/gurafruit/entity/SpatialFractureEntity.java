package com.gurafruit.entity;

import com.gurafruit.network.GuraEffectS2C;
import com.gurafruit.registry.GuraEntities;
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
 * Thuc the VET NUT KHONG GIAN 3D VORONOI thuc su trong the gioi (Spatial Fracture Anchor):
 *  - Render 4-Pass: Void Fissure Core (den tuyen) + Prismatic Edge (trang choi tan sac)
 *    + 24 mang da giac kinh nghieng 3D + Pass 4 Shatter Burst!
 *  - Co che thuc chien:
 *     1) Chan & be gay toan bo dan (mui ten, cau lua, dan phep) bay xuyen qua tam vet nut!
 *     2) Cho phep kich no day chuyen dong loat bang chieu [X] Resonance Rupture!
 *     3) Xep tang am thanh anime: kinh/thach anh vo danh o tick 0 -> gam ha am o tick 2!
 */
public class SpatialFractureEntity extends Entity {
    private static final EntityDataAccessor<Float> SIZE =
            SynchedEntityData.defineId(SpatialFractureEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DIR_X =
            SynchedEntityData.defineId(SpatialFractureEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DIR_Y =
            SynchedEntityData.defineId(SpatialFractureEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DIR_Z =
            SynchedEntityData.defineId(SpatialFractureEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> MAX_LIFE =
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
    }

    public static SpatialFractureEntity spawn(ServerLevel sl, ServerPlayer owner, Vec3 pos, Vec3 normalDir,
                                              float size, int maxLife, boolean isAnchor, boolean playHeavyBoom) {
        SpatialFractureEntity e = new SpatialFractureEntity(GuraEntities.SPATIAL_FRACTURE.get(), sl);
        e.ownerUuid = owner != null ? owner.getUUID() : null;
        e.setPos(pos.x, pos.y, pos.z);
        Vec3 n = normalDir.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : normalDir.normalize();
        e.setDir((float) n.x, (float) n.y, (float) n.z);
        e.setSize(size);
        e.setMaxLife(maxLife);
        e.setAnchor(isAnchor);
        e.setFractureSeed(sl.random.nextInt(100000));
        e.setDelayedBoom(playHeavyBoom);
        sl.addFreshEntity(e);

        // Am thanh tang 1 (tick 0): kinh & thach anh vo choi danh
        sl.playSound(null, pos.x, pos.y, pos.z, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 2.0F, 0.72F);
        sl.playSound(null, pos.x, pos.y, pos.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 2.0F, 0.65F);

        if (isAnchor && owner != null) {
            GuraSkillManager.enforceAnchorLimit(sl, owner);
        }
        return e;
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(SIZE, 9.0F);
        this.entityData.define(DIR_X, 0.0F);
        this.entityData.define(DIR_Y, 0.0F);
        this.entityData.define(DIR_Z, 1.0F);
        this.entityData.define(MAX_LIFE, 120);
        this.entityData.define(IS_ANCHOR, true);
        this.entityData.define(SEED, 1337);
        this.entityData.define(DELAYED_BOOM, true);
    }

    public float getSize() { return this.entityData.get(SIZE); }
    public void setSize(float s) { this.entityData.set(SIZE, s); }
    public Vec3 getDir() { return new Vec3(entityData.get(DIR_X), entityData.get(DIR_Y), entityData.get(DIR_Z)); }
    public void setDir(float x, float y, float z) { entityData.set(DIR_X, x); entityData.set(DIR_Y, y); entityData.set(DIR_Z, z); }
    public int getMaxLife() { return this.entityData.get(MAX_LIFE); }
    public void setMaxLife(int m) { this.entityData.set(MAX_LIFE, m); }
    public boolean isAnchor() { return this.entityData.get(IS_ANCHOR); }
    public void setAnchor(boolean b) { this.entityData.set(IS_ANCHOR, b); }
    public int getFractureSeed() { return this.entityData.get(SEED); }
    public void setFractureSeed(int s) { this.entityData.set(SEED, s); }
    public boolean hasDelayedBoom() { return this.entityData.get(DELAYED_BOOM); }
    public void setDelayedBoom(boolean b) { this.entityData.set(DELAYED_BOOM, b); }
    public UUID getOwnerUuid() { return ownerUuid; }
    public int getAgeTicks() { return ageTicks; }

    @Override
    public void tick() {
        super.tick();
        ageTicks++;

        // Ho tro di chuyen (cho 2 tuong kep cua [C] Spatial Clamp!)
        Vec3 vel = this.getDeltaMovement();
        if (vel.lengthSqr() > 1e-6) {
            this.setPos(getX() + vel.x, getY() + vel.y, getZ() + vel.z);
        }

        if (this.level() instanceof ServerLevel sl) {
            // Am thanh tang 2 (tre 2 tick chuan anime): gam ha am chan dong!
            if (ageTicks == 2 && hasDelayedBoom()) {
                sl.playSound(null, getX(), getY(), getZ(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 1.4F, 0.55F);
                sl.playSound(null, getX(), getY(), getZ(), SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 1.5F, 0.50F);
                if (getSize() >= 9.0F) {
                    sl.playSound(null, getX(), getY(), getZ(), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 1.1F, 0.65F);
                }
            }

            // Tac dung thuc chien #1: Chan & be gay moi mui ten / cau lua / dan phep bay qua tam Vet Nut!
            if (isAnchor()) {
                float half = getSize() * 0.48F;
                AABB shieldBox = new AABB(getX() - half, getY() - half, getZ() - half,
                        getX() + half, getY() + half, getZ() + half);
                Vec3 normal = getDir();
                for (Projectile proj : sl.getEntitiesOfClass(Projectile.class, shieldBox, Projectile::isAlive)) {
                    if (ownerUuid != null && proj.getOwner() != null && ownerUuid.equals(proj.getOwner().getUUID())) {
                        continue;
                    }
                    // Kiem tra khoang cach den mat phang vet nut (< 1.5 block)
                    double planeDist = Math.abs(proj.position().subtract(this.position()).dot(normal));
                    if (planeDist <= 1.6) {
                        sl.sendParticles(ParticleTypes.END_ROD, proj.getX(), proj.getY(), proj.getZ(), 10, 0.25, 0.25, 0.25, 0.12);
                        sl.playSound(null, proj.getX(), proj.getY(), proj.getZ(), SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 1.1F, 1.4F);
                        proj.discard();
                    }
                }
            }

            if (ageTicks >= getMaxLife()) {
                shatterPeacefully(sl);
            }
        }
    }

    /**
     * Vo tan tu nhien khi het gio (Pass 4 Shatter Burst).
     */
    public void shatterPeacefully(ServerLevel sl) {
        MaguNetwork.sendNear(
                new GuraEffectS2C(GuraEffectS2C.FX_VORONOI_SHATTER, getX(), getY(), getZ(), getSize(), 24),
                sl, this.position(), 112.0
        );
        sl.playSound(null, getX(), getY(), getZ(), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.4F, 0.72F);
        this.discard();
    }

    /**
     * Kich no day chuyen boi [X] Resonance Rupture:
     *  - Vo tung hang chuc mang da giac Voronoi 3D + vu no chan dong ban kinh 7 block + ho da nut!
     */
    public void detonateResonance(ServerLevel sl, ServerPlayer caster) {
        Vec3 pos = this.position();
        float sz = getSize();

        MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_VORONOI_SHATTER, pos.x, pos.y, pos.z, sz * 1.25F, 28), sl, pos, 128.0);
        MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_QUAKE_RING, pos.x, pos.y, pos.z, 7.5F, 16), sl, pos, 112.0);
        MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_CAMERA_SHAKE, pos.x, pos.y, pos.z, 1.55F, 12), sl, pos, 64.0);

        sl.playSound(null, pos.x, pos.y, pos.z, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 2.2F, 0.55F);
        sl.playSound(null, pos.x, pos.y, pos.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 2.0F, 0.52F);
        sl.playSound(null, pos.x, pos.y, pos.z, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 1.2F, 0.72F);
        sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, pos.x, pos.y, pos.z, 2, 1.0, 1.0, 1.0, 0.0);
        sl.sendParticles(ParticleTypes.END_ROD, pos.x, pos.y, pos.z, 28, 2.2, 2.2, 2.2, 0.22);

        BlockPos g = MaguSkillManager.findGround(sl, BlockPos.containing(pos.x, pos.y + 1.0, pos.z));
        if (Math.abs(pos.y - g.getY()) < 9) {
            TectonicTerrainDestroyer.carveSeismicCrater(sl, new Vec3(pos.x, g.getY() + 1.0, pos.z), 6.2, 2.1);
            for (int i = 0; i < 8; i++) {
                double a = (Math.PI * 2.0 * i) / 8.0;
                Vec3 dv = new Vec3(Math.cos(a) * 0.5, 0.6 + sl.random.nextDouble() * 0.4, Math.sin(a) * 0.5);
                MaguFakeDebrisEntity.spawnDebris(sl, new Vec3(pos.x, g.getY() + 1.3, pos.z), dv, Blocks.COBBLED_DEEPSLATE.defaultBlockState(), 0.75F, 42);
            }
        }

        // Sat thuong cong huong chong sat thuong ban kinh 7.2 block (CHỈ mien cho casterUuid!)
        AABB aoe = new AABB(pos, pos).inflate(7.2);
        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, aoe,
                en -> en.isAlive() && (caster == null || !en.getUUID().equals(caster.getUUID())))) {
            if (caster != null) {
                GuraSkillManager.applyGuraDamage(sl, caster, e, 16.5F, true);
            } else {
                e.hurt(sl.damageSources().magic(), 16.5F);
            }
            Vec3 out = e.position().subtract(pos);
            if (out.lengthSqr() < 0.05) out = new Vec3(0.4, 0, 0.4);
            e.setDeltaMovement(out.normalize().scale(1.45).add(0, 0.85, 0));
            e.hurtMarked = true;
        }
        this.discard();
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distSqr) {
        return distSqr < 36100.0; // 190 block render range
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.hasUUID("Owner")) ownerUuid = tag.getUUID("Owner");
        ageTicks = tag.getInt("Age");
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
