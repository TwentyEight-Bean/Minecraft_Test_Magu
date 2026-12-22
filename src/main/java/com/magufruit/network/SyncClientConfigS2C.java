package com.magufruit.network;

import com.magufruit.client.MaguClientPacketHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Dong bo he so Camera Shake % tu Server xuong tat ca Client (dam bao Multiplayer dong bo tuc thi).
 */
public class SyncClientConfigS2C {
    public final int cameraShakePercent;

    public SyncClientConfigS2C(int cameraShakePercent) {
        this.cameraShakePercent = cameraShakePercent;
    }

    public static void encode(SyncClientConfigS2C m, FriendlyByteBuf buf) {
        buf.writeVarInt(m.cameraShakePercent);
    }

    public static SyncClientConfigS2C decode(FriendlyByteBuf buf) {
        return new SyncClientConfigS2C(buf.readVarInt());
    }

    public static void handle(SyncClientConfigS2C m, Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> MaguClientPacketHandler.handleClientConfigSync(m));
        ctx.get().setPacketHandled(true);
    }
}
