package com.gurafruit.network;

import com.gurafruit.client.GuraClientPacketHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class GuraEffectS2C {
    public static final int FX_QUAKE_RING = 1;       // Vong song ap luc tron dong tam (KHONG hinh ngoi sao!)
    public static final int FX_VORONOI_SHATTER = 2;  // Pass 4: 28 lang kinh Voronoi 3D vo tung quay tron!
    public static final int FX_CONQUEROR_HAKI = 3;   // No Haki Ba Vuong 2-pass den dac + do mau + 4 vong song tron + Impact Frame
    public static final int FX_WORLD_TILT = 4;       // Nghieng Camera +20 -> -20 do cho [R] Shima Yurashi
    public static final int FX_SKY_VORONOI_WEB = 5;  // Mang nhen khong gian 36 block phu vom troi
    public static final int FX_BLADE_ARC = 6;        // Vet chem Dai Dao Murakumogiri trang-den
    public static final int FX_CAMERA_SHAKE = 7;     // Rung camera / micro-hitstop
    public static final int FX_WATER_COLLISION = 8;  // Cot nuoc 22 block khi 2 Dai Song Than dap vao nhau [V]
    public static final int FX_SKY_RAIN_SHARDS = 9;  // Mua 90+ lang kinh Voronoi 3D roi tu bau troi khi [R] vo tan!
    public static final int FX_PLAYER_IMPULSE = 10;  // Dong bo luc day truc tiep cho Client LocalPlayer ([F] Vault & Dive & [R] Sky Leap!)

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
