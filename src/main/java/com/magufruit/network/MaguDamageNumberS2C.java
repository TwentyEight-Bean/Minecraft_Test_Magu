package com.magufruit.network;

import com.magufruit.client.MaguClientPacketHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Server -> Client: Hien thi so sat thuong noi 3D tai vi tri muc tieu bi danh trung
 * va cap nhat bo dem tong dame combo cho nguoi tan cong.
 * Khong import class client de an toan tuyet doi tren Dedicated Server.
 */
public class MaguDamageNumberS2C {
    public static final int STYLE_NORMAL = 0;        // Sat thuong thuong (cam vang)
    public static final int STYLE_HEAVY = 1;         // Don nang >= 8 dame (vang ruc)
    public static final int STYLE_CRITICAL_HAKI = 2; // Don cuc manh >= 18 dame / xuyen giap Haki (do mau + !)
    public static final int STYLE_BURN_DOT = 3;      // Sat thuong dot chay lua / nhung nham (cam do gon)

    public final double x;
    public final double y;
    public final double z;
    public final float amount;
    public final int style;
    public final int attackerId;

    public MaguDamageNumberS2C(double x, double y, double z, float amount, int style, int attackerId) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.amount = amount;
        this.style = style;
        this.attackerId = attackerId;
    }

    public static void encode(MaguDamageNumberS2C m, FriendlyByteBuf buf) {
        buf.writeDouble(m.x);
        buf.writeDouble(m.y);
        buf.writeDouble(m.z);
        buf.writeFloat(m.amount);
        buf.writeVarInt(m.style);
        buf.writeInt(m.attackerId);
    }

    public static MaguDamageNumberS2C decode(FriendlyByteBuf buf) {
        return new MaguDamageNumberS2C(
                buf.readDouble(),
                buf.readDouble(),
                buf.readDouble(),
                buf.readFloat(),
                buf.readVarInt(),
                buf.readInt()
        );
    }

    public static void handle(MaguDamageNumberS2C m, Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> MaguClientPacketHandler.handleDamageNumber(m));
        ctx.get().setPacketHandled(true);
    }
}
