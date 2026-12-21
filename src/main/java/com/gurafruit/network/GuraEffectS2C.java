package com.gurafruit.network;

import com.gurafruit.client.GuraClientPacketHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Goi tin kich hoat VFX 3D tuc thi cho Gura Gura no Mi (tuyet doi khong import class client).
 */
public class GuraEffectS2C {
    public static final int FX_QUAKE_RING = 1;       // Vong song ap luc tron dong tam trang-xanh lo (KHONG hinh ngoi sao!)
    public static final int FX_GLASS_SHATTER = 2;    // Hang chuc manh kinh 3D vo tung xoay bay
    public static final int FX_CONQUEROR_HAKI = 3;   // No Haki Ba Vuong 2-pass tuong phan cuc gat + Impact Frame
    public static final int FX_WORLD_TILT = 4;       // Nghieng Camera (Roll +-14 do) + Bau troi ran nut cho [R] Shima Yurashi
    public static final int FX_SHATTERED_SKY = 5;    // Duy tri vet ran khong gian tren bau troi
    public static final int FX_BLADE_ARC = 6;        // Vet chem Dai Dao Murakumogiri trang-xanh lo
    public static final int FX_CAMERA_SHAKE = 7;     // Rung camera co tinh he so config %
    public static final int FX_WATER_COLLISION = 8;  // Cot nuoc & bot trang 20 block khi 2 song than dap nhau [V]

    public final int effectType;
    public final double x, y, z;
    public final float intensity;
    public final int durationTicks;
    public final float yaw;

    public GuraEffectS2C(int effectType, double x, double y, double z, float intensity, int durationTicks) {
        this(effectType, x, y, z, intensity, durationTicks, 0.0F);
    }

    public GuraEffectS2C(int effectType, double x, double y, double z, float intensity, int durationTicks, float yaw) {
        this.effectType = effectType;
        this.x = x; this.y = y; this.z = z;
        this.intensity = intensity;
        this.durationTicks = durationTicks;
        this.yaw = yaw;
    }

    public static void encode(GuraEffectS2C m, FriendlyByteBuf buf) {
        buf.writeVarInt(m.effectType);
        buf.writeDouble(m.x); buf.writeDouble(m.y); buf.writeDouble(m.z);
        buf.writeFloat(m.intensity);
        buf.writeVarInt(m.durationTicks);
        buf.writeFloat(m.yaw);
    }

    public static GuraEffectS2C decode(FriendlyByteBuf buf) {
        return new GuraEffectS2C(
                buf.readVarInt(),
                buf.readDouble(), buf.readDouble(), buf.readDouble(),
                buf.readFloat(), buf.readVarInt(), buf.readFloat()
        );
    }

    public static void handle(GuraEffectS2C m, Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> GuraClientPacketHandler.handleEffect(m));
        ctx.get().setPacketHandled(true);
    }
}
