package com.gurafruit.skill;

import com.gurafruit.capability.GuraDataProvider;
import com.gurafruit.capability.IGuraData;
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

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Xu ly 3 Noi Tai (Passives) & Hien So Dame 3D cho Gura Gura no Mi:
 *  1) Yonko's Tenacity (Super Armor): Giam 35% sat thuong + mien knockback khi dang gong/thi trien don nang.
 *  2) Quake Resonance (Fractured): Danh dau Fractured 4 giay -> don ke tiep kich no sat thuong chuan cong them.
 *  3) Tectonic Footing: Mien sat thuong roi sau [F] / don tren khong; tiep dat >= 5 block tao chan dong nho.
 *  4) I-frame 100% trong pha grab [C] Kabutowari va pha gong [R] Shima Yurashi.
 *  5) Hien so dame noi 3D (chuan xac sau giap) cho nguoi so huu Gura Gura.
 */
public final class GuraCombatEvents {
    private static final Map<UUID, Long> FRACTURED_UNTIL = new ConcurrentHashMap<>();

    private GuraCombatEvents() {}

    /**
     * Kiem tra va kich no Noi tai Quake Resonance tren muc tieu.
     * Tra ve true neu muc tieu da mang dau Fractured va vua duoc kich no!
     */
    public static boolean triggerOrMarkFractured(ServerLevel sl, ServerPlayer caster, LivingEntity target, float dmgMult) {
        long now = sl.getGameTime();
        Long until = FRACTURED_UNTIL.get(target.getUUID());
        if (until != null && now <= until) {
            FRACTURED_UNTIL.remove(target.getUUID());
            // Kich no cong huong sat thuong chuan!
            float bonus = 4.2F * dmgMult;
            target.invulnerableTime = 0;
            target.hurt(sl.damageSources().indirectMagic(caster, caster), bonus);
            sl.playSound(null, target.getX(), target.getY() + 1.0, target.getZ(),
                    SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.0F, 1.35F);
            sl.sendParticles(ParticleTypes.END_ROD, target.getX(), target.getY() + target.getBbHeight() * 0.5, target.getZ(),
                    14, 0.45, 0.55, 0.45, 0.14);
            return true;
        } else {
            FRACTURED_UNTIL.put(target.getUUID(), now + 80L); // 4 giay
            sl.sendParticles(ParticleTypes.END_ROD, target.getX(), target.getY() + target.getBbHeight() * 0.5, target.getZ(),
                    5, 0.35, 0.45, 0.35, 0.02);
            return false;
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onLivingAttack(LivingAttackEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        player.getCapability(GuraDataProvider.GURA_DATA).ifPresent(data -> {
            if (!data.hasFruit()) return;
            if (data.isInvulnerableSkillState()) {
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
            // Noi tai 1: Yonko's Tenacity — giam 35% sat thuong khi dang gong/danh don nang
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

            // Noi tai 3: Tectonic Footing — mien sat thuong roi khi dung [F] hoac sau don tren khong
            if (data.isSurgeActive() || data.getFallImmuneTicks() > 0) {
                event.setDamageMultiplier(0.0F);
                event.setCanceled(true);
            }

            // Tiep dat tu do cao >= 5 block tao vong chan dong nho don co/hoa & nut nhe mat dat
            if (dist >= 5.0F) {
                ServerLevel sl = player.serverLevel();
                Vec3 pos = player.position();
                VolcanicTerrainDestroyer.clearFoliageInRadius(sl, pos, 4.5);
                if (dist >= 8.0F) {
                    TectonicTerrainDestroyer.carveSeismicCrater(sl, pos, 3.2, 0.8);
                }
                MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_QUAKE_RING, pos.x, pos.y + 0.1, pos.z, 4.5F, 12), sl, pos, 56.0);
                sl.playSound(null, pos.x, pos.y, pos.z, SoundEvents.DEEPSLATE_BREAK, SoundSource.PLAYERS, 1.4F, 0.6F);
                sl.sendParticles(ParticleTypes.CLOUD, pos.x, pos.y + 0.2, pos.z, 18, 1.5, 0.2, 1.5, 0.08);

                AABB box = new AABB(pos, pos).inflate(4.2, 2.0, 4.2);
                for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, box, en -> en != player && en.isAlive())) {
                    e.hurt(sl.damageSources().playerAttack(player), 4.0F * GuraSkillManager.getDamageMultiplier(player));
                    e.setDeltaMovement(e.position().subtract(pos).normalize().scale(0.8).add(0, 0.45, 0));
                    e.hurtMarked = true;
                }
            }
        });
    }

    /**
     * Hien thi so sat thuong noi 3D (Damage Pop-up) cho nguoi so huu Gura Gura no Mi.
     */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onLivingDamage(LivingDamageEvent event) {
        if (event.isCanceled()) return;
        float amount = event.getAmount();
        if (amount <= 0.05F) return;

        LivingEntity target = event.getEntity();
        if (!(target.level() instanceof ServerLevel sl)) return;
        if (!MaguConfig.SHOW_DAMAGE_NUMBERS.get()) return;

        if (!(event.getSource().getEntity() instanceof ServerPlayer attacker) || attacker == target) return;

        boolean hasGura = attacker.getCapability(GuraDataProvider.GURA_DATA)
                .map(IGuraData::hasFruit)
                .orElse(false);
        if (!hasGura) return;

        int style;
        if (amount >= 18.0F || event.getSource().is(DamageTypeTags.BYPASSES_ARMOR)) {
            style = MaguDamageNumberS2C.STYLE_CRITICAL_HAKI;
        } else if (amount >= 8.0F) {
            style = MaguDamageNumberS2C.STYLE_HEAVY;
        } else {
            style = MaguDamageNumberS2C.STYLE_NORMAL;
        }

        Vec3 popPos = new Vec3(target.getX(), target.getY() + target.getBbHeight() * 0.85 + 0.15, target.getZ());
        MaguNetwork.sendNear(
                new MaguDamageNumberS2C(popPos.x, popPos.y, popPos.z, amount, style, attacker.getId()),
                sl, popPos, 48.0
        );
    }
}
