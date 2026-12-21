package com.gurafruit.item;

import com.gurafruit.capability.GuraCapabilityEvents;
import com.gurafruit.capability.GuraDataProvider;
import com.magufruit.capability.MaguCapabilityEvents;
import com.magufruit.capability.MaguDataProvider;
import com.magufruit.skill.MaguSkillManager;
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
 * Vat pham Trai Chan Dong (Gura Gura no Mi - Awakened Yonko Whitebeard Edition).
 * An de mo khoa Gura Gura no Mi (tu dong thay the Magu Magu neu dang so huu); uong sua de go bo sach se.
 */
public class GuraFruitItem extends Item {
    public GuraFruitItem() {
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
            activateGuraOn(player);
        }
        return res;
    }

    public static void activateGuraOn(ServerPlayer player) {
        // Go Magu Magu neu dang an (chuan nguyen tac 1 Trai Ac Quy & tranh xung dot phim!)
        player.getCapability(MaguDataProvider.MAGU_DATA).ifPresent(mData -> {
            if (mData.hasFruit()) {
                MaguSkillManager.stopMagmaSurge(player, mData, false);
                mData.setHasFruit(false);
                mData.setCoreHeat(0.0F);
                mData.resetTransientStates();
                MaguCapabilityEvents.syncToAll(player);
            }
        });

        player.getCapability(GuraDataProvider.GURA_DATA).ifPresent(data -> {
            data.setHasFruit(true);
            data.resetAllCooldowns();
            data.resetTransientStates();
            GuraCapabilityEvents.syncToAll(player);
        });

        ServerLevel sl = player.serverLevel();
        sl.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.5F, 0.55F);
        sl.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 0.7F, 0.85F);
        sl.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.1, player.getZ(),
                30, 0.65, 0.85, 0.65, 0.08);
        sl.sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY() + 1.0, player.getZ(),
                26, 0.7, 0.5, 0.7, 0.06);

        player.displayClientMessage(
                Component.literal("Ban da thuc tinh Gura Gura no Mi (Tu Hoang Rau Trang)! Bam [K] mo Bang Dieu Khien.")
                        .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD),
                false);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slotId, boolean isSelected) {
        if (level.isClientSide && isSelected && entity.tickCount % 8 == 0) {
            double ox = (level.random.nextDouble() - 0.5) * 0.65;
            double oz = (level.random.nextDouble() - 0.5) * 0.65;
            level.addParticle(ParticleTypes.END_ROD, entity.getX() + ox, entity.getY() + 1.05, entity.getZ() + oz, 0, 0.015, 0);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("An de kich hoat Trai Chan Dong (Gura Gura no Mi)")
                .withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.literal("Phim: M1, Z, X, C, G (Haki), V, R (Ultimate), F | [K] Menu")
                .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.literal("Cam chung Dai Dao Murakumogiri de doi phong cach danh & chem!")
                .withStyle(ChatFormatting.GOLD));
    }
}
