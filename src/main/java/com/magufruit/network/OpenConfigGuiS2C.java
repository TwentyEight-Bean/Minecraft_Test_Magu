package com.magufruit.network;

import com.magufruit.client.MaguClientPacketHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class OpenConfigGuiS2C {
    public final float damageMultiplier;
    public final float cooldownMultiplier;
    public final float heatGainMultiplier;
    public final boolean mapDestruction;
    public final float destructionScale;
    public final boolean realFire;
    public final boolean showDamageNumbers;
    public final boolean canEdit;

    public OpenConfigGuiS2C(float damageMultiplier, float cooldownMultiplier, float heatGainMultiplier,
                            boolean mapDestruction, float destructionScale, boolean realFire,
                            boolean showDamageNumbers, boolean canEdit) {
        this.damageMultiplier = damageMultiplier;
        this.cooldownMultiplier = cooldownMultiplier;
        this.heatGainMultiplier = heatGainMultiplier;
        this.mapDestruction = mapDestruction;
        this.destructionScale = destructionScale;
        this.realFire = realFire;
        this.showDamageNumbers = showDamageNumbers;
        this.canEdit = canEdit;
    }

    public static void encode(OpenConfigGuiS2C m, FriendlyByteBuf buf) {
        buf.writeFloat(m.damageMultiplier);
        buf.writeFloat(m.cooldownMultiplier);
        buf.writeFloat(m.heatGainMultiplier);
        buf.writeBoolean(m.mapDestruction);
        buf.writeFloat(m.destructionScale);
        buf.writeBoolean(m.realFire);
        buf.writeBoolean(m.showDamageNumbers);
        buf.writeBoolean(m.canEdit);
    }

    public static OpenConfigGuiS2C decode(FriendlyByteBuf buf) {
        return new OpenConfigGuiS2C(
                buf.readFloat(),
                buf.readFloat(),
                buf.readFloat(),
                buf.readBoolean(),
                buf.readFloat(),
                buf.readBoolean(),
                buf.readBoolean(),
                buf.readBoolean()
        );
    }

    public static void handle(OpenConfigGuiS2C m, Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> MaguClientPacketHandler.openConfigGui(m));
        ctx.get().setPacketHandled(true);
    }
}
