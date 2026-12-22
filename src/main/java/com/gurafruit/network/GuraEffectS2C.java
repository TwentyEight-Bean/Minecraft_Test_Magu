package com.gurafruit.network;

import com.gurafruit.client.GuraClientPacketHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class GuraEffectS2C {
    public static final int FX_QUAKE_RING = 1;
    public static final int FX_VORONOI_SHATTER = 2;
    public static final int FX_CONQUEROR_HAKI = 3;
    public static final int FX_WORLD_TILT = 4;
    public static final int FX_SKY_VORONOI_WEB = 5;
    public static final int FX_BLADE_ARC = 6;
    public static final int FX_CAMERA_SHAKE = 7;
    public static final int FX_WATER_COLLISION = 8;
    public static final int FX_SKY_RAIN_SHARDS = 9;
    public static final int FX_PLAYER_IMPULSE = 10;
    public static final int FX_AIR_STEP_CRACK = 11;
    public static final int FX_RESONANCE_LINK = 12;  // Tia lien ket khong gian den-trang khi [X] kich no day chuyen Neo!
    public static final int FX_METEOR_TARGET = 13;
    public static final int FX_EXTREME_SHAKE = 14;
    public static final int FX_PIERCE_GLASS_WALL = 15; // Tang kinh khong gian bi dam xuyen vo ngay khi lao [F] Dive!   // Rung lac man hinh du doi PvP (1.8s cho [F] Stomp / Dive rim!)   // Vong khoa muc tieu mat dat xoay dong cho [R] Pha 2 Apex Charge!

    public final int effectType;
    public final double x, y, z;
    public final double tx, ty, tz; // Toa do dich phu (dung cho tia lien ket FX_RESONANCE_LINK)
    public final float intensity;
    public final int durationTicks;
    public final float yaw;

    public GuraEffectS2C(int effectType, double x, double y, double z, float intensity, int durationTicks) {
        this(effectType, x, y, z, x, y, z, intensity, durationTicks, 0.0F);
    }

    public GuraEffectS2C(int effectType, double x, double y, double z, float intensity, int durationTicks, float yaw) {
        this(effectType, x, y, z, x, y, z, intensity, durationTicks, yaw);
    }

    public GuraEffectS2C(int effectType, double x, double y, double z, double tx, double ty, double tz,
                         float intensity, int durationTicks, float yaw) {
        this.effectType = effectType;
        this.x = x; this.y = y; this.z = z;
        this.tx = tx; this.ty = ty; this.tz = tz;
        this.intensity = intensity;
        this.durationTicks = durationTicks;
        this.yaw = yaw;
    }

    public static void encode(GuraEffectS2C m, FriendlyByteBuf buf) {
        buf.writeVarInt(m.effectType);
        buf.writeDouble(m.x); buf.writeDouble(m.y); buf.writeDouble(m.z);
        buf.writeDouble(m.tx); buf.writeDouble(m.ty); buf.writeDouble(m.tz);
        buf.writeFloat(m.intensity);
        buf.writeVarInt(m.durationTicks);
        buf.writeFloat(m.yaw);
    }

    public static GuraEffectS2C decode(FriendlyByteBuf buf) {
        return new GuraEffectS2C(
                buf.readVarInt(),
                buf.readDouble(), buf.readDouble(), buf.readDouble(),
                buf.readDouble(), buf.readDouble(), buf.readDouble(),
                buf.readFloat(), buf.readVarInt(), buf.readFloat()
        );
    }

    public static void handle(GuraEffectS2C m, Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> GuraClientPacketHandler.handleEffect(m));
        ctx.get().setPacketHandled(true);
    }
}
