package com.magufruit.command;

import com.magufruit.capability.MaguCapabilityEvents;
import com.magufruit.capability.MaguDataProvider;
import com.magufruit.config.MaguConfig;
import com.magufruit.registry.MaguItems;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * Bo lenh test nhanh:
 *  - /magu give
 *  - /magu clear
 *  - /magu heat <0-100>
 *  - /magu config realFire <true/false>
 */
public final class MaguCommand {
    private MaguCommand() {}

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(
                Commands.literal("magu")
                        .then(Commands.literal("give").executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            player.getInventory().add(new ItemStack(MaguItems.MAGU_MAGU_NO_MI.get()));
                            player.getCapability(MaguDataProvider.MAGU_DATA).ifPresent(data -> {
                                data.setHasFruit(true);
                                data.setCdM1(0); data.setCdZ(0); data.setCdX(0);
                                data.setCdC(0); data.setCdG(0); data.setCdV(0);
                                data.setCdR(0); data.setCdF(0); data.setCdReflex(0);
                                data.resetTransientStates();
                                MaguCapabilityEvents.syncToAll(player);
                            });
                            ctx.getSource().sendSuccess(() ->
                                    Component.literal("[Magu Magu no Mi] Da tang Trai Dung Nham va mo khoa nang luc!")
                                            .withStyle(ChatFormatting.GOLD), false);
                            return 1;
                        }))
                        .then(Commands.literal("clear").executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            player.getCapability(MaguDataProvider.MAGU_DATA).ifPresent(data -> {
                                data.setHasFruit(false);
                                data.setCoreHeat(0.0F);
                                data.resetTransientStates();
                                MaguCapabilityEvents.syncToAll(player);
                            });
                            ctx.getSource().sendSuccess(() ->
                                    Component.literal("[Magu Magu no Mi] Da go bo sach se nang luc Trai Dung Nham.")
                                            .withStyle(ChatFormatting.YELLOW), false);
                            return 1;
                        }))
                        .then(Commands.literal("heat")
                                .then(Commands.argument("amount", IntegerArgumentType.integer(0, 100))
                                        .executes(ctx -> {
                                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                                            int val = IntegerArgumentType.getInteger(ctx, "amount");
                                            player.getCapability(MaguDataProvider.MAGU_DATA).ifPresent(data -> {
                                                data.setCoreHeat(val);
                                                data.setCombatIdleTicks(0);
                                                MaguCapabilityEvents.syncToAll(player);
                                            });
                                            ctx.getSource().sendSuccess(() ->
                                                    Component.literal("[Magu Magu no Mi] Core Heat da dat thanh " + val + "%!")
                                                            .withStyle(ChatFormatting.RED), false);
                                            return 1;
                                        })))
                        .then(Commands.literal("config")
                                .then(Commands.literal("realFire")
                                        .then(Commands.argument("enabled", BoolArgumentType.bool())
                                                .executes(ctx -> {
                                                    boolean val = BoolArgumentType.getBool(ctx, "enabled");
                                                    MaguConfig.REAL_FIRE.set(val);
                                                    MaguConfig.COMMON_SPEC.save();
                                                    ctx.getSource().sendSuccess(() ->
                                                            Component.literal("[Magu Config] realFire = " + val)
                                                                    .withStyle(ChatFormatting.AQUA), false);
                                                    return 1;
                                                })))
                                .then(Commands.literal("mapDestruction")
                                        .then(Commands.argument("enabled", BoolArgumentType.bool())
                                                .executes(ctx -> {
                                                    boolean val = BoolArgumentType.getBool(ctx, "enabled");
                                                    MaguConfig.MAP_DESTRUCTION.set(val);
                                                    MaguConfig.COMMON_SPEC.save();
                                                    ctx.getSource().sendSuccess(() ->
                                                            Component.literal("[Magu Config] mapDestruction = " + val)
                                                                    .withStyle(ChatFormatting.GOLD), false);
                                                    return 1;
                                                }))))
        );
    }
}
