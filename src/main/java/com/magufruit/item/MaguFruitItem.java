package com.magufruit.item;

import com.magufruit.capability.MaguCapabilityEvents;
import com.gurafruit.capability.GuraCapabilityEvents;
import com.gurafruit.capability.GuraDataProvider;
import com.gurafruit.skill.GuraSkillManager;
import com.magufruit.capability.MaguDataProvider;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Vat pham Trai Dung Nham (Magu Magu no Mi - Awakened Fleet Admiral Edition).
 * An de mo khoa toan bo 8 ky nang + 3 Noi tai; uong xo sua de go bo sach se.
 */
public class MaguFruitItem extends Item {
    public MaguFruitItem() {
        super(new Item.Properties()
                .stacksTo(1)
                .rarity(Rarity.EPIC)
                .fireResistant()
                .food(new FoodProperties.Builder()
                        .nutrition(4)
                        .saturationMod(0.4F)
                        .alwaysEat()
                        .build()));
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        ItemStack res = super.finishUsingItem(stack, level, entity);
        if (!level.isClientSide && entity instanceof ServerPlayer player) {
            player.getCapability(GuraDataProvider.GURA_DATA).ifPresent(gData -> {
                if (gData.hasFruit()) {
                    GuraSkillManager.stopTremorSurge(player, gData, false);
                    gData.setHasFruit(false);
                    gData.setSeismicPressure(0.0F);
                    gData.resetTransientStates();
                    GuraCapabilityEvents.syncToAll(player);
                }
            });
            player.getCapability(MaguDataProvider.MAGU_DATA).ifPresent(data -> {
                data.setHasFruit(true);
                data.resetTransientStates();
                MaguCapabilityEvents.syncToAll(player);
            });
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.LAVA_EXTINGUISH, SoundSource.PLAYERS, 1.2F, 0.7F);
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.WITHER_SPAWN, SoundSource.PLAYERS, 0.45F, 0.65F);
            if (level instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.LAVA, player.getX(), player.getY() + 1.0, player.getZ(),
                        32, 0.6, 0.8, 0.6, 0.12);
                sl.sendParticles(ParticleTypes.FLAME, player.getX(), player.getY() + 1.0, player.getZ(),
                        45, 0.7, 0.9, 0.7, 0.08);
            }
            player.displayClientMessage(
                    Component.literal("Ban da thuc tinh Magu Magu no Mi (Awakened Fleet Admiral Edition)!")
                            .withStyle(ChatFormatting.RED, ChatFormatting.BOLD),
                    false);
        }
        return res;
    }

    /**
     * Khi nguoi choi cam Trai Magu tren tay, toa nhe tàn lua & tro nui lua tao cam giac Trai Ac Quy dang song.
     */
    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slotId, boolean isSelected) {
        if (level.isClientSide && isSelected && entity.tickCount % 7 == 0) {
            double ox = (level.random.nextDouble() - 0.5) * 0.6;
            double oz = (level.random.nextDouble() - 0.5) * 0.6;
            level.addParticle(ParticleTypes.FLAME, entity.getX() + ox, entity.getY() + 1.05, entity.getZ() + oz, 0, 0.02, 0);
            if (entity.tickCount % 14 == 0) {
                level.addParticle(ParticleTypes.ASH, entity.getX() + ox, entity.getY() + 1.2, entity.getZ() + oz, 0, 0.015, 0);
            }
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("An de kich hoat nang luc Trai Dung Nham Thuc Tinh")
                .withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.literal("Phim: M1, Z, X, C, G (Haki), V, R (Ultimate), F (Bay)")
                .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.literal("Uong xo sua de go bo nang luc Trai Ac Quy.")
                .withStyle(ChatFormatting.DARK_GRAY));
    }
}
