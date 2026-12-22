package com.gurafruit.skill;

import com.gurafruit.capability.GuraDataProvider;
import com.gurafruit.capability.IGuraData;
import com.gurafruit.entity.SpatialFractureEntity;
import com.gurafruit.network.GuraEffectS2C;
import com.magufruit.config.MaguConfig;
import com.magufruit.network.MaguDamageNumberS2C;
import com.magufruit.network.MaguNetwork;
import com.magufruit.skill.VolcanicTerrainDestroyer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * 2 Noi Tai Gura Gura Rework + Hien So Dame 3D:
 *  1) Unshakable Emperor: Mien knockback + giam 35% sat thuong khi ra don nang;
 *     neu bi danh mat >20% mau trong 1 hit -> tu dong bat Vet Nut phan don day vang ke danh can chien!
 *  2) Tectonic Impact: Mien sat thuong roi sau [F]; roi >= 5 block tao song nut nhe don co/hoa.
 */
public final class GuraCombatEvents {
    private static final java.util.Map<java.util.UUID, Long> FRACTURE_MARKED_UNTIL = new java.util.concurrent.ConcurrentHashMap<>();

    private GuraCombatEvents() {}

    /** Danh dau muc tieu bi ep nat boi [C] Spatial Clamp (5 giay) -> [X] kich no cong huong +35% True Damage! */
    public static void markFractureTarget(ServerLevel sl, LivingEntity target) {
        FRACTURE_MARKED_UNTIL.put(target.getUUID(), sl.getGameTime() + 100L);
    }

    public static boolean consumeFractureMark(ServerLevel sl, LivingEntity target) {
        Long until = FRACTURE_MARKED_UNTIL.remove(target.getUUID());
        return until != null && sl.getGameTime() <= until;
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onLivingAttack(LivingAttackEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        player.getCapability(GuraDataProvider.GURA_DATA).ifPresent(data -> {
            if (data.hasFruit() && data.isInvulnerableSkillState()) {
                event.setCanceled(true);
            }
        });
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onLivingHurt(LivingHurtEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        player.getCapability(GuraDataProvider.GURA_DATA).ifPresent(data -> {
            if (!data.hasFruit()) return;
            if (data.isInvulnerableSkillState()) {
                event.setAmount(0.0F);
                event.setCanceled(true);
                return;
            }
            if (data.hasSuperArmor() && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
                event.setAmount(event.getAmount() * 0.65F);
            }
        });
    }

    @SubscribeEvent
    public static void onLivingFall(LivingFallEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        player.getCapability(GuraDataProvider.GURA_DATA).ifPresent(data -> {
            if (!data.hasFruit()) return;
            float dist = event.getDistance();

            if (data.getFState() == IGuraData.F_HOVER_AIM || data.getFState() == IGuraData.F_SLAM_DIVE || data.getFallImmuneTicks() > 0) {
                event.setDamageMultiplier(0.0F);
                event.setCanceled(true);
            }

            if (dist >= 5.0F && data.getFState() != IGuraData.F_SLAM_DIVE) {
                ServerLevel sl = player.serverLevel();
                Vec3 pos = player.position();
                VolcanicTerrainDestroyer.clearFoliageInRadius(sl, pos, 4.5);
                if (dist >= 8.0F) {
                    TectonicTerrainDestroyer.carveSeismicCrater(sl, pos, 3.0, 0.8);
                }
                MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_QUAKE_RING, pos.x, pos.y + 0.1, pos.z, 4.5F, 12), sl, pos, 56.0);
                sl.playSound(null, pos.x, pos.y, pos.z, SoundEvents.DEEPSLATE_BREAK, SoundSource.PLAYERS, 1.4F, 0.6F);
                sl.sendParticles(ParticleTypes.CLOUD, pos.x, pos.y + 0.2, pos.z, 18, 1.5, 0.2, 1.5, 0.08);
            }
        });
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onLivingDamage(LivingDamageEvent event) {
        if (event.isCanceled()) return;
        float amount = event.getAmount();
        if (amount <= 0.05F) return;

        LivingEntity target = event.getEntity();
        if (!(target.level() instanceof ServerLevel sl)) return;

        // 1) Noi tai Unshakable Emperor: Neu nguoi so huu Gura mat > 20% max HP trong 1 hit -> Phan don Vet Nut!
        if (target instanceof ServerPlayer victim && amount >= victim.getMaxHealth() * 0.20F) {
            victim.getCapability(GuraDataProvider.GURA_DATA).ifPresent(data -> {
                if (data.hasFruit() && data.getCdCounter() <= 0) {
                    data.setCdCounter(100); // 5 giay cooldown chong spam
                    Vec3 pos = victim.position().add(0, 1.1, 0);
                    SpatialFractureEntity.spawn(sl, victim, pos.add(victim.getLookAngle().scale(1.5)), victim.getLookAngle(), 5.0F, 36, false, false);
                    MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_QUAKE_RING, pos.x, victim.getY() + 0.12, pos.z, 6.5F, 14), sl, pos, 64.0);
                    AABB pushBox = new AABB(pos, pos).inflate(6.0, 3.5, 6.0);
                    for (LivingEntity attacker : sl.getEntitiesOfClass(LivingEntity.class, pushBox,
                            en -> en.isAlive() && !en.getUUID().equals(victim.getUUID()))) {
                        Vec3 out = attacker.position().subtract(pos);
                        if (out.lengthSqr() < 0.05) out = new Vec3(0.5, 0, 0.5);
                        attacker.setDeltaMovement(out.normalize().scale(1.65).add(0, 0.6, 0));
                        attacker.hurtMarked = true;
                    }
                }
            });
        }

        // 2) Hien thi so dame noi 3D (Damage Pop-up) cho nguoi so huu Gura Gura
        if (!MaguConfig.SHOW_DAMAGE_NUMBERS.get()) return;
        if (!(event.getSource().getEntity() instanceof ServerPlayer attacker) || attacker == target) return;

        boolean hasGura = attacker.getCapability(GuraDataProvider.GURA_DATA)
                .map(IGuraData::hasFruit)
                .orElse(false);
        if (!hasGura) return;

        int style = (amount >= 18.0F || event.getSource().is(DamageTypeTags.BYPASSES_ARMOR))
                ? MaguDamageNumberS2C.STYLE_CRITICAL_HAKI
                : (amount >= 8.0F ? MaguDamageNumberS2C.STYLE_HEAVY : MaguDamageNumberS2C.STYLE_NORMAL);

        Vec3 popPos = new Vec3(target.getX(), target.getY() + target.getBbHeight() * 0.85 + 0.15, target.getZ());
        MaguNetwork.sendNear(
                new MaguDamageNumberS2C(popPos.x, popPos.y, popPos.z, amount, style, attacker.getId()),
                sl, popPos, 48.0
        );
    }
}
