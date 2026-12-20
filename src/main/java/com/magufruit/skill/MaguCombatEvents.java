package com.magufruit.skill;

import com.magufruit.capability.MaguCapabilityEvents;
import com.magufruit.capability.MaguDataProvider;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * Xu ly:
 *  1) Uong xo sua (Items.MILK_BUCKET) de go bo hoan toan nang luc Magu Magu no Mi.
 *  2) Noi tai Volcanic Immunity: mien 100% sat thuong lua, dung nham (Lava), Magma Block.
 *  3) I-frame mien sat thuong trong pha ngoam [C] Hold va khoanh khac tiep xuc [G] Meigo.
 *  4) Noi tai Logia Elemental Reflex: ne don can chien thuong + phan dot chay ke tan cong 2 giay.
 */
public final class MaguCombatEvents {
    public static final int REFLEX_COOLDOWN = 90; // 4.5 giay

    private MaguCombatEvents() {}

    @SubscribeEvent
    public static void onFinishUseItem(LivingEntityUseItemEvent.Finish event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (event.getItem().is(Items.MILK_BUCKET)) {
            player.getCapability(MaguDataProvider.MAGU_DATA).ifPresent(data -> {
                if (data.hasFruit()) {
                    MaguSkillManager.stopMagmaSurge(player, data, false);
                    data.setHasFruit(false);
                    data.setCoreHeat(0.0F);
                    data.resetTransientStates();
                    MaguCapabilityEvents.syncToAll(player);
                    player.displayClientMessage(
                            Component.literal("Ban da uong sua va go bo hoan toan nang luc Magu Magu no Mi.")
                                    .withStyle(ChatFormatting.YELLOW),
                            false);
                }
            });
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onLivingAttack(LivingAttackEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;

        player.getCapability(MaguDataProvider.MAGU_DATA).ifPresent(data -> {
            if (!data.hasFruit()) return;

            // 1. Volcanic Immunity (Fire / Lava / Hot Floor / Magma Block)
            if (event.getSource().is(DamageTypeTags.IS_FIRE)) {
                player.clearFire();
                event.setCanceled(true);
                return;
            }

            // 2. I-frame khi dang trong pha Grab [C] Hold hoac [G] Meigo contact
            if (data.isInvulnerableSkillState()) {
                event.setCanceled(true);
                return;
            }

            // 3. Logia Elemental Reflex: tu dong hoa long ne don can chien thuong + phan dot 2s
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

                // Phan dot nhe ke tan cong can chien 2 giay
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
}
