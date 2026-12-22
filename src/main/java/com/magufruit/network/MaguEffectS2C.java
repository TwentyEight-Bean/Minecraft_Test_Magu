package com.magufruit.network;

import com.magufruit.client.MaguClientPacketHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Goi tin kich hoat VFX 3D phia Client (boc qua DistExecutor + MaguClientPacketHandler):
 *  - FX_CAMERA_SHAKE       : Rung camera
 *  - FX_CONQUEROR_HAKI     : No Haki Ba Vuong chuan Anime (Loi trang-xanh lo + 20 tia set den-do + 4 song ap luc + Impact Frame)
 *  - FX_MAGMA_EXPLOSION    : Cau lua nham thach 3D no bung
 *  - FX_WARNING_RING       : Vong tron nut do canh bao cho [V] Ryusei Kazan
 *  - FX_VOLCANIC_SKY       : Nhuom bau troi nui lua (cuong do nhe cho [V], tan the cho [R])
 *  - FX_MELEE_ARC          : Vet chem ho quang cam-do cho combo [M1]
 */
public class MaguEffectS2C {
    public static final int FX_CAMERA_SHAKE = 1;
    public static final int FX_CONQUEROR_HAKI = 2;
    public static final int FX_MAGMA_EXPLOSION = 3;
    public static final int FX_WARNING_RING = 4;
    public static final int FX_VOLCANIC_SKY = 5;
    public static final int FX_MELEE_ARC = 6;
    public static final int FX_THERMAL_IGNITION = 7;
    public static final int FX_SURGE_VELOCITY = 8;   // Dong bo bay phan luc [F] Magma Surge len khong trung!

    public final int effectType;
    public final double x, y, z;
    public final float intensity;
    public final int durationTicks;
    public final float yaw;

    public MaguEffectS2C(int effectType, double x, double y, double z, float intensity, int durationTicks) {
        this(effectType, x, y, z, intensity, durationTicks, 0.0F);
    }

    public MaguEffectS2C(int effectType, double x, double y, double z, float intensity, int durationTicks, float yaw) {
        this.effectType = effectType;
        this.x = x; this.y = y; this.z = z;
        this.intensity = intensity;
        this.durationTicks = durationTicks;
        this.yaw = yaw;
    }

    public static void encode(MaguEffectS2C m, FriendlyByteBuf buf) {
        buf.writeVarInt(m.effectType);
        buf.writeDouble(m.x);
        buf.writeDouble(m.y);
        buf.writeDouble(m.z);
        buf.writeFloat(m.intensity);
        buf.writeVarInt(m.durationTicks);
        buf.writeFloat(m.yaw);
    }

    public static MaguEffectS2C decode(FriendlyByteBuf buf) {
        return new MaguEffectS2C(
                buf.readVarInt(),
                buf.readDouble(), buf.readDouble(), buf.readDouble(),
                buf.readFloat(),
                buf.readVarInt(),
                buf.readFloat()
        );
    }

    public static void handle(MaguEffectS2C m, Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> MaguClientPacketHandler.handleEffect(m));
        ctx.get().setPacketHandled(true);
    }
}
