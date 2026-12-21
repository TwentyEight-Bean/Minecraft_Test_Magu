package com.magufruit.command;

import com.magufruit.capability.MaguCapabilityEvents;
import com.magufruit.capability.MaguDataProvider;
import com.magufruit.config.MaguConfig;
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

/**
 * Bo lenh test & dieu khien nhanh:
 *  - /magu menu | /magu gui : Mo Bang Dieu Khien chi so & do pha block trong game
 *  - /magu give             : Nhan Trai Dung Nham & mo khoa nang luc
 *  - /magu clear            : Go bo nang luc sach se
 *  - /magu heat <0-100>     : Dat Core Heat ngay de test Ultimate
 *  - /magu config ...       : Chinh nhanh tung thong so qua chat
 */
public final class MaguCommand {
    private MaguCommand() {}

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(
                Commands.literal("magu")
                        .then(Commands.literal("menu").executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            RequestOpenConfigC2S.sendOpenGuiTo(player);
                            return 1;
                        }))
                        .then(Commands.literal("gui").executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            RequestOpenConfigC2S.sendOpenGuiTo(player);
                            return 1;
                        }))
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
                                    Component.literal("[Magu Magu no Mi] Da tang Trai Dung Nham! Bam phim [K] hoac /magu menu de mo Bang Dieu Khien.")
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
                                .requires(src -> src.hasPermission(2))
                                .then(Commands.literal("realFire")
                                        .then(Commands.argument("enabled", BoolArgumentType.bool())
                                                .executes(ctx -> {
                                                    boolean val = BoolArgumentType.getBool(ctx, "enabled");
                                                    MaguConfig.REAL_FIRE.set(val);
                                                    MaguConfig.COMMON_SPEC.save();
                                                    ctx.getSource().sendSuccess(() ->
                                                            Component.literal("[Magu Config] realFire = " + val).withStyle(ChatFormatting.AQUA), false);
                                                    return 1;
                                                })))
                                .then(Commands.literal("mapDestruction")
                                        .then(Commands.argument("enabled", BoolArgumentType.bool())
                                                .executes(ctx -> {
                                                    boolean val = BoolArgumentType.getBool(ctx, "enabled");
                                                    MaguConfig.MAP_DESTRUCTION.set(val);
                                                    MaguConfig.COMMON_SPEC.save();
                                                    ctx.getSource().sendSuccess(() ->
                                                            Component.literal("[Magu Config] mapDestruction = " + val).withStyle(ChatFormatting.GOLD), false);
                                                    return 1;
                                                })))
                                .then(Commands.literal("damage")
                                        .then(Commands.argument("multiplier", DoubleArgumentType.doubleArg(0.25, 5.0))
                                                .executes(ctx -> {
                                                    double val = DoubleArgumentType.getDouble(ctx, "multiplier");
                                                    MaguConfig.DAMAGE_MULTIPLIER.set(val);
                                                    MaguConfig.COMMON_SPEC.save();
                                                    ctx.getSource().sendSuccess(() ->
                                                            Component.literal("[Magu Config] damageMultiplier = " + val + "x").withStyle(ChatFormatting.RED), false);
                                                    return 1;
                                                })))
                                .then(Commands.literal("cooldown")
                                        .then(Commands.argument("multiplier", DoubleArgumentType.doubleArg(0.1, 2.0))
                                                .executes(ctx -> {
                                                    double val = DoubleArgumentType.getDouble(ctx, "multiplier");
                                                    MaguConfig.COOLDOWN_MULTIPLIER.set(val);
                                                    MaguConfig.COMMON_SPEC.save();
                                                    ctx.getSource().sendSuccess(() ->
                                                            Component.literal("[Magu Config] cooldownMultiplier = " + val + "x").withStyle(ChatFormatting.YELLOW), false);
                                                    return 1;
                                                })))
                                .then(Commands.literal("destructionScale")
                                        .then(Commands.argument("scale", DoubleArgumentType.doubleArg(0.25, 2.0))
                                                .executes(ctx -> {
                                                    double val = DoubleArgumentType.getDouble(ctx, "scale");
                                                    MaguConfig.DESTRUCTION_SCALE.set(val);
                                                    MaguConfig.COMMON_SPEC.save();
                                                    ctx.getSource().sendSuccess(() ->
                                                            Component.literal("[Magu Config] destructionScale = " + val + "x").withStyle(ChatFormatting.GOLD), false);
                                                    return 1;
                                                })))
                                .then(Commands.literal("damageNumbers")
                                        .then(Commands.argument("enabled", BoolArgumentType.bool())
                                                .executes(ctx -> {
                                                    boolean val = BoolArgumentType.getBool(ctx, "enabled");
                                                    MaguConfig.SHOW_DAMAGE_NUMBERS.set(val);
                                                    MaguConfig.COMMON_SPEC.save();
                                                    ctx.getSource().sendSuccess(() ->
                                                            Component.literal("[Magu Config] showDamageNumbers = " + val).withStyle(ChatFormatting.YELLOW), false);
                                                    return 1;
                                                }))))
        );
    }
}
