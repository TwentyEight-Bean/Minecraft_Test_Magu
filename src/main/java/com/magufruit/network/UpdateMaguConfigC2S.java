package com.magufruit.network;

import com.magufruit.config.MaguConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class UpdateMaguConfigC2S {
    private final float damageMultiplier;
    private final float cooldownMultiplier;
    private final float heatGainMultiplier;
    private final int destructionLevel;
    private final float destructionScale;
    private final boolean protectTileEntities;
    private final int cameraShakePercent;
    private final boolean realFire;
    private final boolean showDamageNumbers;

    public UpdateMaguConfigC2S(float damageMultiplier, float cooldownMultiplier, float heatGainMultiplier,
                               int destructionLevel, float destructionScale, boolean protectTileEntities,
                               int cameraShakePercent, boolean realFire, boolean showDamageNumbers) {
        this.damageMultiplier = damageMultiplier;
        this.cooldownMultiplier = cooldownMultiplier;
        this.heatGainMultiplier = heatGainMultiplier;
        this.destructionLevel = destructionLevel;
        this.destructionScale = destructionScale;
        this.protectTileEntities = protectTileEntities;
        this.cameraShakePercent = cameraShakePercent;
        this.realFire = realFire;
        this.showDamageNumbers = showDamageNumbers;
    }

    public static void encode(UpdateMaguConfigC2S m, FriendlyByteBuf buf) {
        buf.writeFloat(m.damageMultiplier);
        buf.writeFloat(m.cooldownMultiplier);
        buf.writeFloat(m.heatGainMultiplier);
        buf.writeVarInt(m.destructionLevel);
        buf.writeFloat(m.destructionScale);
        buf.writeBoolean(m.protectTileEntities);
        buf.writeVarInt(m.cameraShakePercent);
        buf.writeBoolean(m.realFire);
        buf.writeBoolean(m.showDamageNumbers);
    }

    public static UpdateMaguConfigC2S decode(FriendlyByteBuf buf) {
        return new UpdateMaguConfigC2S(
                buf.readFloat(),
                buf.readFloat(),
                buf.readFloat(),
                buf.readVarInt(),
                buf.readFloat(),
                buf.readBoolean(),
                buf.readVarInt(),
                buf.readBoolean(),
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
                        Component.literal("[Yonko Control] Ban can quyen OP (Admin) de luu thay doi tren Server!")
                                .withStyle(ChatFormatting.RED),
                        false);
            } else {
                double dmg = Math.round(Mth.clamp(m.damageMultiplier, 0.25F, 5.0F) * 100.0) / 100.0;
                double cd = Math.round(Mth.clamp(m.cooldownMultiplier, 0.10F, 3.0F) * 100.0) / 100.0;
                double heat = Math.round(Mth.clamp(m.heatGainMultiplier, 0.50F, 4.0F) * 100.0) / 100.0;
                int dLvl = Mth.clamp(m.destructionLevel, MaguConfig.DEST_OFF, MaguConfig.DEST_BRUTAL);
                double dest = Math.round(Mth.clamp(m.destructionScale, 0.25F, 2.0F) * 100.0) / 100.0;
                int shakePct = Mth.clamp(m.cameraShakePercent, 0, 100);

                MaguConfig.DAMAGE_MULTIPLIER.set(dmg);
                MaguConfig.COOLDOWN_MULTIPLIER.set(cd);
                MaguConfig.HEAT_GAIN_MULTIPLIER.set(heat);
                MaguConfig.DESTRUCTION_LEVEL.set(dLvl);
                MaguConfig.DESTRUCTION_SCALE.set(dest);
                MaguConfig.PROTECT_TILE_ENTITIES.set(m.protectTileEntities);
                MaguConfig.CAMERA_SHAKE_PERCENT.set(shakePct);
                MaguConfig.REAL_FIRE.set(m.realFire);
                MaguConfig.SHOW_DAMAGE_NUMBERS.set(m.showDamageNumbers);
                MaguConfig.COMMON_SPEC.save();
                MaguNetwork.sendToAll(new SyncClientConfigS2C(shakePct));

                // Dong bo muc Camera Shake % xuong tat ca Client dang online!
                player.displayClientMessage(
                        Component.literal(String.format(
                                "[Yonko Control] Da luu: Dame %.2fx | CD %.2fx | Pha Map: %s (%.2fx) | Shake %d%% | Dame Pop-up: %s",
                                dmg, cd, MaguConfig.destructionLevelName(dLvl), dest, shakePct,
                                m.showDamageNumbers ? "BAT" : "TAT"))
                                .withStyle(ChatFormatting.GOLD),
                        false);
            }
        }
        ctx.get().setPacketHandled(true);
    }
}
