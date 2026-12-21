package com.magufruit.network;

import com.magufruit.config.MaguConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Client -> Server: Luu & ap dung cac chi so moi tu Bang Dieu Khien Magu.
 * Kiem tra quyen Admin/OP (hoac chu phong Singleplayer) va gioi han gia tri an toan chong crash/lag.
 */
public class UpdateMaguConfigC2S {
    private final float damageMultiplier;
    private final float cooldownMultiplier;
    private final float heatGainMultiplier;
    private final boolean mapDestruction;
    private final float destructionScale;
    private final boolean realFire;

    public UpdateMaguConfigC2S(float damageMultiplier, float cooldownMultiplier, float heatGainMultiplier,
                               boolean mapDestruction, float destructionScale, boolean realFire) {
        this.damageMultiplier = damageMultiplier;
        this.cooldownMultiplier = cooldownMultiplier;
        this.heatGainMultiplier = heatGainMultiplier;
        this.mapDestruction = mapDestruction;
        this.destructionScale = destructionScale;
        this.realFire = realFire;
    }

    public static void encode(UpdateMaguConfigC2S m, FriendlyByteBuf buf) {
        buf.writeFloat(m.damageMultiplier);
        buf.writeFloat(m.cooldownMultiplier);
        buf.writeFloat(m.heatGainMultiplier);
        buf.writeBoolean(m.mapDestruction);
        buf.writeFloat(m.destructionScale);
        buf.writeBoolean(m.realFire);
    }

    public static UpdateMaguConfigC2S decode(FriendlyByteBuf buf) {
        return new UpdateMaguConfigC2S(
                buf.readFloat(),
                buf.readFloat(),
                buf.readFloat(),
                buf.readBoolean(),
                buf.readFloat(),
                buf.readBoolean()
        );
    }

    public static void handle(UpdateMaguConfigC2S m, Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer player = ctx.get().getSender();
        if (player != null) {
            boolean canEdit = player.hasPermissions(2)
                    || (player.getServer() != null && player.getServer().isSingleplayerOwner(player.getGameProfile()));
            if (!canEdit) {
                player.displayClientMessage(
                        Component.literal("[Magu Control] Ban can quyen OP (Admin) de luu thay doi tren Server!")
                                .withStyle(ChatFormatting.RED),
                        false);
            } else {
                double dmg = Math.round(Mth.clamp(m.damageMultiplier, 0.25F, 5.0F) * 100.0) / 100.0;
                double cd = Math.round(Mth.clamp(m.cooldownMultiplier, 0.10F, 2.0F) * 100.0) / 100.0;
                double heat = Math.round(Mth.clamp(m.heatGainMultiplier, 0.50F, 4.0F) * 100.0) / 100.0;
                double dest = Math.round(Mth.clamp(m.destructionScale, 0.25F, 2.0F) * 100.0) / 100.0;

                MaguConfig.DAMAGE_MULTIPLIER.set(dmg);
                MaguConfig.COOLDOWN_MULTIPLIER.set(cd);
                MaguConfig.HEAT_GAIN_MULTIPLIER.set(heat);
                MaguConfig.MAP_DESTRUCTION.set(m.mapDestruction);
                MaguConfig.DESTRUCTION_SCALE.set(dest);
                MaguConfig.REAL_FIRE.set(m.realFire);
                MaguConfig.COMMON_SPEC.save();

                player.displayClientMessage(
                        Component.literal(String.format(
                                "[Magu Control] Da luu: Dame %.2fx | CD %.2fx | Heat %.2fx | Pha Map: %s (%.2fx) | Lua: %s",
                                dmg, cd, heat, m.mapDestruction ? "BAT" : "TAT", dest, m.realFire ? "BAT" : "TAT"))
                                .withStyle(ChatFormatting.GOLD),
                        false);
            }
        }
        ctx.get().setPacketHandled(true);
    }
}
