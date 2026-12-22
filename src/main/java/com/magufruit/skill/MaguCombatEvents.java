package com.magufruit.skill;

import com.magufruit.capability.IMaguData;
import com.magufruit.capability.MaguCapabilityEvents;
import com.magufruit.capability.MaguDataProvider;
import com.magufruit.config.MaguConfig;
import com.magufruit.network.MaguDamageNumberS2C;
import com.magufruit.network.MaguNetwork;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * Xu ly:
 *  1) Uong xo sua (Items.MILK_BUCKET) de go bo hoan toan nang luc Magu Magu no Mi.
 *  2) Noi tai Volcanic Immunity: mien 100% sat thuong lua, dung nham (Lava), Magma Block.
 *  3) I-frame mien sat thuong trong pha ngoam [C] Hold, [G] Meigo va pha gong [R] Punk Hazard.
 *  4) Noi tai Logia Elemental Reflex: ne don can chien thuong + phan dot chay ke tan cong 2 giay.
 *  5) Hien thi so sat thuong noi 3D (Damage Numbers) chuan xac sau giap qua LivingDamageEvent.
 */
public final class MaguCombatEvents {
    public static final int REFLEX_COOLDOWN = 180; // 9.0 giay (x2)

    private MaguCombatEvents() {}

    @SubscribeEvent
    public static void onFinishUseItem(LivingEntityUseItemEvent.Finish event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (event.getItem().is(Items.MILK_BUCKET)) {
            boolean removedAny = false;
            var maguOpt = player.getCapability(MaguDataProvider.MAGU_DATA).resolve();
            if (maguOpt.isPresent() && maguOpt.get().hasFruit()) {
                com.magufruit.network.QuickFruitActionC2S.clearMagu(player);
                removedAny = true;
            }
            var guraOpt = player.getCapability(com.gurafruit.capability.GuraDataProvider.GURA_DATA).resolve();
            if (guraOpt.isPresent() && guraOpt.get().hasFruit()) {
                com.magufruit.network.QuickFruitActionC2S.clearGura(player);
                removedAny = true;
            }
            if (removedAny) {
                player.displayClientMessage(
                        Component.literal("Ban da uong sua va go bo hoan toan nang luc Trai Ac Quy.")
                                .withStyle(ChatFormatting.YELLOW),
                        false);
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onLivingAttack(LivingAttackEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;

        player.getCapability(MaguDataProvider.MAGU_DATA).ifPresent(data -> {
            if (!data.hasFruit()) return;

            if (event.getSource().is(DamageTypeTags.IS_FIRE)) {
                player.clearFire();
                event.setCanceled(true);
                return;
            }

            if (data.isInvulnerableSkillState()) {
                event.setCanceled(true);
                return;
            }

            Entity attacker = event.getSource().getDirectEntity();
            if (data.getCdReflex() <= 0
                    && attacker != null
                    && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                    && !event.getSource().is(DamageTypeTags.IS_PROJECTILE)
                    && !event.getSource().is(DamageTypeTags.IS_EXPLOSION)
                    && !event.getSource().is(DamageTypeTags.IS_FALL)) {

                event.setCanceled(true);
                data.setCdReflex(REFLEX_COOLDOWN);
                data.setReflexFlashTicks(12);
                MaguCapabilityEvents.syncToAll(player);

                attacker.setSecondsOnFire(2);

                ServerLevel sl = player.serverLevel();
                sl.playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.LAVA_POP, SoundSource.PLAYERS, 1.3F, 0.85F);
                sl.playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 0.65F, 1.35F);
                sl.sendParticles(ParticleTypes.LAVA, player.getX(), player.getY() + 1.0, player.getZ(),
                        16, 0.45, 0.65, 0.45, 0.12);
                sl.sendParticles(ParticleTypes.FLAME, player.getX(), player.getY() + 1.0, player.getZ(),
                        14, 0.4, 0.6, 0.4, 0.08);
            }
        });
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onLivingHurt(LivingHurtEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;

        player.getCapability(MaguDataProvider.MAGU_DATA).ifPresent(data -> {
            if (!data.hasFruit()) return;
            if (event.getSource().is(DamageTypeTags.IS_FIRE) || data.isInvulnerableSkillState()) {
                player.clearFire();
                event.setAmount(0.0F);
                event.setCanceled(true);
            }
        });
    }

    /**
     * Phat goi tin hien thi so dame noi 3D (chuan xac sau khi tinh giap/khang sat thuong)
     * cho moi don danh, ky nang, vung dung nham DoT, lanh dia & lua dot cua nguoi so huu Magu Magu no Mi.
     */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onLivingDamage(LivingDamageEvent event) {
        if (event.isCanceled()) return;
        float amount = event.getAmount();
        if (amount <= 0.05F) return;

        LivingEntity target = event.getEntity();
        if (!(target.level() instanceof ServerLevel sl)) return;
        if (!MaguConfig.SHOW_DAMAGE_NUMBERS.get()) return;

        ServerPlayer attacker = null;
        if (event.getSource().getEntity() instanceof ServerPlayer sp) {
            attacker = sp;
        } else if (event.getSource().is(DamageTypeTags.IS_FIRE)
                && target.getLastHurtByMob() instanceof ServerPlayer lastSp) {
            attacker = lastSp;
        }

        if (attacker == null || attacker == target) return;

        boolean hasMagu = attacker.getCapability(MaguDataProvider.MAGU_DATA)
                .map(IMaguData::hasFruit)
                .orElse(false);
        if (!hasMagu) return;

        int style;
        if (event.getSource().is(DamageTypeTags.IS_FIRE)) {
            style = MaguDamageNumberS2C.STYLE_BURN_DOT;
        } else if (amount >= 18.0F || event.getSource().is(DamageTypeTags.BYPASSES_ARMOR)) {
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
