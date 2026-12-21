package com.magufruit.network;

import com.magufruit.config.MaguConfig;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class RequestOpenConfigC2S {
    public RequestOpenConfigC2S() {}

    public static void encode(RequestOpenConfigC2S msg, FriendlyByteBuf buf) {}

    public static RequestOpenConfigC2S decode(FriendlyByteBuf buf) {
        return new RequestOpenConfigC2S();
    }

    public static void handle(RequestOpenConfigC2S msg, Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer player = ctx.get().getSender();
        if (player != null) {
            sendOpenGuiTo(player);
        }
        ctx.get().setPacketHandled(true);
    }

    public static void sendOpenGuiTo(ServerPlayer player) {
        boolean canEdit = player.hasPermissions(2)
                || (player.getServer() != null && player.getServer().isSingleplayerOwner(player.getGameProfile()));
        MaguNetwork.sendToPlayer(new OpenConfigGuiS2C(
                MaguConfig.DAMAGE_MULTIPLIER.get().floatValue(),
                MaguConfig.COOLDOWN_MULTIPLIER.get().floatValue(),
                MaguConfig.HEAT_GAIN_MULTIPLIER.get().floatValue(),
                MaguConfig.DESTRUCTION_LEVEL.get(),
                MaguConfig.DESTRUCTION_SCALE.get().floatValue(),
                MaguConfig.PROTECT_TILE_ENTITIES.get(),
                MaguConfig.CAMERA_SHAKE_PERCENT.get(),
                MaguConfig.REAL_FIRE.get(),
                MaguConfig.SHOW_DAMAGE_NUMBERS.get(),
                canEdit
        ), player);
    }
}
