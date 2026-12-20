package com.magufruit.network;

import com.magufruit.skill.MaguSkillManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class MaguInputC2S {
    public static final int ACTION_M1 = 0;
    public static final int ACTION_Z_PRESS = 1;
    public static final int ACTION_Z_RELEASE = 2;
    public static final int ACTION_X_PRESS = 3;
    public static final int ACTION_C_PRESS = 4;
    public static final int ACTION_C_RELEASE = 5;
    public static final int ACTION_G_PRESS = 6;
    public static final int ACTION_V_PRESS = 7;
    public static final int ACTION_R_PRESS = 8;
    public static final int ACTION_F_TOGGLE = 9;

    private final int action;

    public MaguInputC2S(int action) {
        this.action = action;
    }

    public static void encode(MaguInputC2S m, FriendlyByteBuf buf) {
        buf.writeVarInt(m.action);
    }

    public static MaguInputC2S decode(FriendlyByteBuf buf) {
        return new MaguInputC2S(buf.readVarInt());
    }

    public static void handle(MaguInputC2S m, Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer sender = ctx.get().getSender();
        if (sender != null) {
            MaguSkillManager.handleInput(sender, m.action);
        }
        ctx.get().setPacketHandled(true);
    }
}
