package com.magufruit.network;

import com.gurafruit.capability.GuraCapabilityEvents;
import com.gurafruit.capability.GuraDataProvider;
import com.gurafruit.item.GuraFruitItem;
import com.gurafruit.registry.GuraItems;
import com.gurafruit.skill.GuraSkillManager;
import com.magufruit.capability.MaguCapabilityEvents;
import com.magufruit.capability.MaguDataProvider;
import com.magufruit.registry.MaguItems;
import com.magufruit.skill.MaguSkillManager;
import net.minecraft.ChatFormatting;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Nut thao tac nhanh trong Bang Dieu Khien [K] (chi cho OP/Singleplayer):
 *  0 = Give Magu | 1 = Fill 100% Core Heat | 2 = Give Gura + Murakumogiri
 *  3 = Summon Murakumogiri | 4 = Fill 100% Pressure | 5 = Clear Fruit
 */
public class QuickFruitActionC2S {
    public static final int ACT_GIVE_MAGU = 0;
    public static final int ACT_FULL_HEAT = 1;
    public static final int ACT_GIVE_GURA = 2;
    public static final int ACT_GIVE_MURAKUMOGIRI = 3;
    public static final int ACT_FULL_PRESSURE = 4;
    public static final int ACT_CLEAR_ALL = 5;

    private final int action;

    public QuickFruitActionC2S(int action) {
        this.action = action;
    }

    public static void encode(QuickFruitActionC2S m, FriendlyByteBuf buf) {
        buf.writeVarInt(m.action);
    }

    public static QuickFruitActionC2S decode(FriendlyByteBuf buf) {
        return new QuickFruitActionC2S(buf.readVarInt());
    }

    public static void handle(QuickFruitActionC2S m, Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer player = ctx.get().getSender();
        if (player != null) {
            boolean canEdit = player.hasPermissions(2)
                    || (player.getServer() != null && player.getServer().isSingleplayerOwner(player.getGameProfile()));
            if (!canEdit) {
                player.displayClientMessage(Component.literal("[Yonko Control] Can quyen OP de dung nut test nhanh!").withStyle(ChatFormatting.RED), false);
            } else {
                switch (m.action) {
                    case ACT_GIVE_MAGU -> {
                        clearGura(player);
                        player.getInventory().add(new ItemStack(MaguItems.MAGU_MAGU_NO_MI.get()));
                        player.getCapability(MaguDataProvider.MAGU_DATA).ifPresent(d -> {
                            d.setHasFruit(true);
                            d.setCdM1(0); d.setCdZ(0); d.setCdX(0); d.setCdC(0);
                            d.setCdG(0); d.setCdV(0); d.setCdR(0); d.setCdF(0); d.setCdReflex(0);
                            d.resetTransientStates();
                            MaguCapabilityEvents.syncToAll(player);
                        });
                        player.displayClientMessage(Component.literal("[Magu Magu no Mi] Da kich hoat Trai Dung Nham!").withStyle(ChatFormatting.GOLD), false);
                    }
                    case ACT_FULL_HEAT -> {
                        player.getCapability(MaguDataProvider.MAGU_DATA).ifPresent(d -> {
                            d.setCoreHeat(100.0F);
                            d.setCombatIdleTicks(0);
                            MaguCapabilityEvents.syncToAll(player);
                        });
                        player.displayClientMessage(Component.literal("[Magu] Core Heat = 100%!").withStyle(ChatFormatting.RED), false);
                    }
                    case ACT_GIVE_GURA -> {
                        player.getInventory().add(new ItemStack(GuraItems.GURA_GURA_NO_MI.get()));
                        player.getInventory().add(new ItemStack(GuraItems.MURAKUMOGIRI.get()));
                        GuraFruitItem.activateGuraOn(player);
                    }
                    case ACT_GIVE_MURAKUMOGIRI -> {
                        player.getInventory().add(new ItemStack(GuraItems.MURAKUMOGIRI.get()));
                        player.displayClientMessage(Component.literal("[Gura] Da trieu hoi Dai Dao Murakumogiri!").withStyle(ChatFormatting.GOLD), false);
                    }
                    case ACT_FULL_PRESSURE -> {
                        player.getCapability(GuraDataProvider.GURA_DATA).ifPresent(d -> {
                            d.setSeismicPressure(100.0F);
                            d.setCombatIdleTicks(0);
                            GuraCapabilityEvents.syncToAll(player);
                        });
                        player.displayClientMessage(Component.literal("[Gura] Seismic Pressure = 100%!").withStyle(ChatFormatting.AQUA), false);
                    }
                    case ACT_CLEAR_ALL -> {
                        clearMagu(player);
                        clearGura(player);
                        player.displayClientMessage(Component.literal("[Yonko Fruits] Da go bo toan bo nang luc Trai Ac Quy.").withStyle(ChatFormatting.YELLOW), false);
                    }
                    default -> {}
                }
            }
        }
        ctx.get().setPacketHandled(true);
    }

    public static void clearMagu(ServerPlayer player) {
        player.getCapability(MaguDataProvider.MAGU_DATA).ifPresent(d -> {
            MaguSkillManager.stopMagmaSurge(player, d, false);
            d.setHasFruit(false);
            d.setCoreHeat(0.0F);
            d.resetTransientStates();
            MaguCapabilityEvents.syncToAll(player);
        });
    }

    public static void clearGura(ServerPlayer player) {
        player.getCapability(GuraDataProvider.GURA_DATA).ifPresent(d -> {
            GuraSkillManager.stopTremorSurge(player, d, false);
            d.setHasFruit(false);
            d.setSeismicPressure(0.0F);
            d.resetTransientStates();
            GuraCapabilityEvents.syncToAll(player);
        });
    }
}
