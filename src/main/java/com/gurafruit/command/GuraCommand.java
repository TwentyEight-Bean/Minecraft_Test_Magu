package com.gurafruit.command;

import com.gurafruit.capability.GuraCapabilityEvents;
import com.gurafruit.capability.GuraDataProvider;
import com.gurafruit.item.GuraFruitItem;
import com.gurafruit.registry.GuraItems;
import com.magufruit.config.MaguConfig;
import com.magufruit.network.QuickFruitActionC2S;
import com.magufruit.network.RequestOpenConfigC2S;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.Locale;

/**
 * Bo lenh /gura & /fruit:
 *  - /gura give        : Nhan Trai Gura Gura + Dai Dao Murakumogiri & kich hoat nang luc ngay
 *  - /gura weapon      : Trieu hoi Dai Dao Murakumogiri vao tui
 *  - /gura clear       : Go bo nang luc sach se
 *  - /gura pressure 100: Dat 100% Ap Suat Dia Chan
 *  - /gura gui | /fruit menu : Mo Bang Dieu Khien thong nhat (Magu + Gura)
 *  - /gura config destruction <off|light|normal|brutal>
 */
public final class GuraCommand {
    private GuraCommand() {}

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(
                Commands.literal("fruit")
                        .then(Commands.literal("menu").executes(ctx -> {
                            RequestOpenConfigC2S.sendOpenGuiTo(ctx.getSource().getPlayerOrException());
                            return 1;
                        }))
                        .then(Commands.literal("gui").executes(ctx -> {
                            RequestOpenConfigC2S.sendOpenGuiTo(ctx.getSource().getPlayerOrException());
                            return 1;
                        }))
        );

        event.getDispatcher().register(
                Commands.literal("gura")
                        .then(Commands.literal("gui").executes(ctx -> {
                            RequestOpenConfigC2S.sendOpenGuiTo(ctx.getSource().getPlayerOrException());
                            return 1;
                        }))
                        .then(Commands.literal("menu").executes(ctx -> {
                            RequestOpenConfigC2S.sendOpenGuiTo(ctx.getSource().getPlayerOrException());
                            return 1;
                        }))
                        .then(Commands.literal("give").executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            player.getInventory().add(new ItemStack(GuraItems.GURA_GURA_NO_MI.get()));
                            player.getInventory().add(new ItemStack(GuraItems.MURAKUMOGIRI.get()));
                            GuraFruitItem.activateGuraOn(player);
                            return 1;
                        }))
                        .then(Commands.literal("weapon").executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            player.getInventory().add(new ItemStack(GuraItems.MURAKUMOGIRI.get()));
                            ctx.getSource().sendSuccess(() ->
                                    Component.literal("[Gura Gura no Mi] Da trieu hoi Dai Dao Murakumogiri!")
                                            .withStyle(ChatFormatting.GOLD), false);
                            return 1;
                        }))
                        .then(Commands.literal("clear").executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            QuickFruitActionC2S.clearGura(player);
                            ctx.getSource().sendSuccess(() ->
                                    Component.literal("[Gura Gura no Mi] Da go bo nang luc Trai Chan Dong.")
                                            .withStyle(ChatFormatting.YELLOW), false);
                            return 1;
                        }))
                        .then(Commands.literal("pressure")
                                .then(Commands.argument("amount", IntegerArgumentType.integer(0, 100))
                                        .executes(ctx -> {
                                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                                            int val = IntegerArgumentType.getInteger(ctx, "amount");
                                            player.getCapability(GuraDataProvider.GURA_DATA).ifPresent(d -> {
                                                d.setSeismicPressure(val);
                                                d.setCombatIdleTicks(0);
                                                GuraCapabilityEvents.syncToAll(player);
                                            });
                                            ctx.getSource().sendSuccess(() ->
                                                    Component.literal("[Gura Gura no Mi] Seismic Pressure = " + val + "%!")
                                                            .withStyle(ChatFormatting.AQUA), false);
                                            return 1;
                                        })))
                        .then(Commands.literal("config")
                                .requires(src -> src.hasPermission(2))
                                .then(Commands.literal("destruction")
                                        .then(Commands.argument("level", StringArgumentType.word())
                                                .executes(ctx -> {
                                                    String raw = StringArgumentType.getString(ctx, "level").toLowerCase(Locale.ROOT);
                                                    int lvl = switch (raw) {
                                                        case "off", "0", "false" -> MaguConfig.DEST_OFF;
                                                        case "light", "1" -> MaguConfig.DEST_LIGHT;
                                                        case "brutal", "3" -> MaguConfig.DEST_BRUTAL;
                                                        default -> MaguConfig.DEST_NORMAL;
                                                    };
                                                    MaguConfig.DESTRUCTION_LEVEL.set(lvl);
                                                    MaguConfig.COMMON_SPEC.save();
                                                    ctx.getSource().sendSuccess(() ->
                                                            Component.literal("[Yonko Config] Map Destruction = " + MaguConfig.destructionLevelName(lvl))
                                                                    .withStyle(ChatFormatting.GOLD), false);
                                                    return 1;
                                                }))))
        );
    }
}
