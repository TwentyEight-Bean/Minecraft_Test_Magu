package com.gurafruit.network;

import com.gurafruit.skill.GuraSkillManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class GuraInputC2S {
    public static final int ACTION_M1 = 0;
    public static final int ACTION_Z_PRESS = 1;
    public static final int ACTION_Z_RELEASE = 2;
    public static final int ACTION_X_PRESS = 3;
    public static final int ACTION_C_PRESS = 4;
    public static final int ACTION_G_PRESS = 5;
    public static final int ACTION_V_PRESS = 6;
    public static final int ACTION_R_PRESS = 7;
    public static final int ACTION_F_PRESS = 8; // Sovereign's Leap: Nhip 1 -> Nhip 2 -> Phong som Nhip 3!

    private final int action;

    public GuraInputC2S(int action) {
        this.action = action;
    }

    public static void encode(GuraInputC2S m, FriendlyByteBuf buf) {
        buf.writeVarInt(m.action);
    }

    public static GuraInputC2S decode(FriendlyByteBuf buf) {
        return new GuraInputC2S(buf.readVarInt());
    }

    public static void handle(GuraInputC2S m, Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer sender = ctx.get().getSender();
        if (sender != null) {
            GuraSkillManager.handleInput(sender, m.action);
        }
        ctx.get().setPacketHandled(true);
    }
}
