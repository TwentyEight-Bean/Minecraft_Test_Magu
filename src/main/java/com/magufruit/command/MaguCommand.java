package com.magufruit.command;

import com.magufruit.capability.MaguCapabilityEvents;
import com.magufruit.capability.MaguDataProvider;
import com.magufruit.config.MaguConfig;
import com.magufruit.network.QuickFruitActionC2S;
import com.magufruit.network.RequestOpenConfigC2S;
import com.magufruit.registry.MaguItems;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class MaguCommand {
    private MaguCommand() {}

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(
                Commands.literal("magu")
                        .then(Commands.literal("menu").executes(ctx -> {
                            RequestOpenConfigC2S.sendOpenGuiTo(ctx.getSource().getPlayerOrException());
                            return 1;
                        }))
                        .then(Commands.literal("gui").executes(ctx -> {
                            RequestOpenConfigC2S.sendOpenGuiTo(ctx.getSource().getPlayerOrException());
                            return 1;
                        }))
                        .then(Commands.literal("give").executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            QuickFruitActionC2S.clearGura(player);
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
                                    Component.literal("[Magu Magu no Mi] Da tang Trai Dung Nham! Bam [K] hoac /magu menu de mo Bang Dieu Khien.")
                                            .withStyle(ChatFormatting.GOLD), false);
                            return 1;
                        }))
                        .then(Commands.literal("clear").executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            QuickFruitActionC2S.clearMagu(player);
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
                                                    Component.literal("[Magu Magu no Mi] Core Heat = " + val + "%!")
                                                            .withStyle(ChatFormatting.RED), false);
                                            return 1;
                                        })))
                        .then(Commands.literal("config")
                                .requires(src -> src.hasPermission(2))
                                .then(Commands.literal("realFire")
                                        .then(Commands.argument("enabled", BoolArgumentType.bool())
                                                .executes(ctx -> {
                                                    boolean val = BoolArgumentType.getBool(ctx, "enabled");
                                                    MaguConfig.REAL_FIRE.set(val);
                                                    MaguConfig.COMMON_SPEC.save();
                                                    ctx.getSource().sendSuccess(() ->
                                                            Component.literal("[Yonko Config] realFire = " + val).withStyle(ChatFormatting.AQUA), false);
                                                    return 1;
                                                })))
                                .then(Commands.literal("mapDestruction")
                                        .then(Commands.argument("enabled", BoolArgumentType.bool())
                                                .executes(ctx -> {
                                                    boolean val = BoolArgumentType.getBool(ctx, "enabled");
                                                    MaguConfig.DESTRUCTION_LEVEL.set(val ? MaguConfig.DEST_NORMAL : MaguConfig.DEST_OFF);
                                                    MaguConfig.COMMON_SPEC.save();
                                                    ctx.getSource().sendSuccess(() ->
                                                            Component.literal("[Yonko Config] Map Destruction = " + (val ? "NORMAL" : "OFF")).withStyle(ChatFormatting.GOLD), false);
                                                    return 1;
                                                })))
                                .then(Commands.literal("damage")
                                        .then(Commands.argument("multiplier", DoubleArgumentType.doubleArg(0.25, 5.0))
                                                .executes(ctx -> {
                                                    double val = DoubleArgumentType.getDouble(ctx, "multiplier");
                                                    MaguConfig.DAMAGE_MULTIPLIER.set(val);
                                                    MaguConfig.COMMON_SPEC.save();
                                                    ctx.getSource().sendSuccess(() ->
                                                            Component.literal("[Yonko Config] damageMultiplier = " + val + "x").withStyle(ChatFormatting.RED), false);
                                                    return 1;
                                                })))
                                .then(Commands.literal("cooldown")
                                        .then(Commands.argument("multiplier", DoubleArgumentType.doubleArg(0.1, 3.0))
                                                .executes(ctx -> {
                                                    double val = DoubleArgumentType.getDouble(ctx, "multiplier");
                                                    MaguConfig.COOLDOWN_MULTIPLIER.set(val);
                                                    MaguConfig.COMMON_SPEC.save();
                                                    ctx.getSource().sendSuccess(() ->
                                                            Component.literal("[Yonko Config] cooldownMultiplier = " + val + "x").withStyle(ChatFormatting.YELLOW), false);
                                                    return 1;
                                                })))
                                .then(Commands.literal("destructionScale")
                                        .then(Commands.argument("scale", DoubleArgumentType.doubleArg(0.25, 2.0))
                                                .executes(ctx -> {
                                                    double val = DoubleArgumentType.getDouble(ctx, "scale");
                                                    MaguConfig.DESTRUCTION_SCALE.set(val);
                                                    MaguConfig.COMMON_SPEC.save();
                                                    ctx.getSource().sendSuccess(() ->
                                                            Component.literal("[Yonko Config] destructionScale = " + val + "x").withStyle(ChatFormatting.GOLD), false);
                                                    return 1;
                                                })))
                                .then(Commands.literal("damageNumbers")
                                        .then(Commands.argument("enabled", BoolArgumentType.bool())
                                                .executes(ctx -> {
                                                    boolean val = BoolArgumentType.getBool(ctx, "enabled");
                                                    MaguConfig.SHOW_DAMAGE_NUMBERS.set(val);
                                                    MaguConfig.COMMON_SPEC.save();
                                                    ctx.getSource().sendSuccess(() ->
                                                            Component.literal("[Yonko Config] showDamageNumbers = " + val).withStyle(ChatFormatting.YELLOW), false);
                                                    return 1;
                                                }))))
        );
    }
}
