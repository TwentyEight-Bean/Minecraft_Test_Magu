package com.gurafruit.network;

import com.gurafruit.capability.IGuraData;
import com.gurafruit.client.GuraClientPacketHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class SyncGuraDataS2C {
    public final int entityId;
    public final boolean hasFruit;
    public final int activeFractureCount;
    public final int fState, fStateTicks;
    public final double fTargetX, fTargetY, fTargetZ;
    public final int cdM1, cdZ, cdX, cdC, cdG, cdV, cdR, cdF;
    public final int m1Combo, m1AnimTicks;
    public final boolean chargingZ;
    public final int zChargeTicks, kaishinTicks, zCrackTicks, zCrackMaxTicks;
    public final int ruptureAnimMode, ruptureAnimTicks;
    public final int clampPhase, clampTicks;
    public final int meidoPhase, meidoTicks;
    public final int tsunamiTicks;
    public final int shimaPhase, shimaTicks;
    public final double shimaX, shimaY, shimaZ;

    public SyncGuraDataS2C(int entityId, IGuraData d) {
        this.entityId = entityId;
        this.hasFruit = d.hasFruit();
        this.activeFractureCount = d.getActiveFractureCount();
        this.fState = d.getFState();
        this.fStateTicks = d.getFStateTicks();
        this.fTargetX = d.getFTargetX();
        this.fTargetY = d.getFTargetY();
        this.fTargetZ = d.getFTargetZ();
        this.cdM1 = d.getCdM1(); this.cdZ = d.getCdZ(); this.cdX = d.getCdX();
        this.cdC = d.getCdC(); this.cdG = d.getCdG(); this.cdV = d.getCdV();
        this.cdR = d.getCdR(); this.cdF = d.getCdF();
        this.m1Combo = d.getM1Combo();
        this.m1AnimTicks = d.getM1AnimTicks();
        this.chargingZ = d.isChargingZ();
        this.zChargeTicks = d.getZChargeTicks();
        this.kaishinTicks = d.getKaishinTicks();
        this.zCrackTicks = d.getZCrackTicks();
        this.zCrackMaxTicks = d.getZCrackMaxTicks();
        this.ruptureAnimMode = d.getRuptureAnimMode();
        this.ruptureAnimTicks = d.getRuptureAnimTicks();
        this.clampPhase = d.getClampPhase();
        this.clampTicks = d.getClampTicks();
        this.meidoPhase = d.getMeidoPhase();
        this.meidoTicks = d.getMeidoTicks();
        this.tsunamiTicks = d.getTsunamiTicks();
        this.shimaPhase = d.getShimaPhase();
        this.shimaTicks = d.getShimaTicks();
        this.shimaX = d.getShimaX();
        this.shimaY = d.getShimaY();
        this.shimaZ = d.getShimaZ();
    }

    private SyncGuraDataS2C(FriendlyByteBuf buf) {
        this.entityId = buf.readVarInt();
        this.hasFruit = buf.readBoolean();
        this.activeFractureCount = buf.readVarInt();
        this.fState = buf.readVarInt();
        this.fStateTicks = buf.readVarInt();
        this.fTargetX = buf.readDouble();
        this.fTargetY = buf.readDouble();
        this.fTargetZ = buf.readDouble();
        this.cdM1 = buf.readVarInt(); this.cdZ = buf.readVarInt(); this.cdX = buf.readVarInt();
        this.cdC = buf.readVarInt(); this.cdG = buf.readVarInt(); this.cdV = buf.readVarInt();
        this.cdR = buf.readVarInt(); this.cdF = buf.readVarInt();
        this.m1Combo = buf.readVarInt();
        this.m1AnimTicks = buf.readVarInt();
        this.chargingZ = buf.readBoolean();
        this.zChargeTicks = buf.readVarInt();
        this.kaishinTicks = buf.readVarInt();
        this.zCrackTicks = buf.readVarInt();
        this.zCrackMaxTicks = buf.readVarInt();
        this.ruptureAnimMode = buf.readVarInt();
        this.ruptureAnimTicks = buf.readVarInt();
        this.clampPhase = buf.readVarInt();
        this.clampTicks = buf.readVarInt();
        this.meidoPhase = buf.readVarInt();
        this.meidoTicks = buf.readVarInt();
        this.tsunamiTicks = buf.readVarInt();
        this.shimaPhase = buf.readVarInt();
        this.shimaTicks = buf.readVarInt();
        this.shimaX = buf.readDouble();
        this.shimaY = buf.readDouble();
        this.shimaZ = buf.readDouble();
    }

    public static void encode(SyncGuraDataS2C m, FriendlyByteBuf buf) {
        buf.writeVarInt(m.entityId);
        buf.writeBoolean(m.hasFruit);
        buf.writeVarInt(m.activeFractureCount);
        buf.writeVarInt(m.fState);
        buf.writeVarInt(m.fStateTicks);
        buf.writeDouble(m.fTargetX);
        buf.writeDouble(m.fTargetY);
        buf.writeDouble(m.fTargetZ);
        buf.writeVarInt(m.cdM1); buf.writeVarInt(m.cdZ); buf.writeVarInt(m.cdX);
        buf.writeVarInt(m.cdC); buf.writeVarInt(m.cdG); buf.writeVarInt(m.cdV);
        buf.writeVarInt(m.cdR); buf.writeVarInt(m.cdF);
        buf.writeVarInt(m.m1Combo);
        buf.writeVarInt(m.m1AnimTicks);
        buf.writeBoolean(m.chargingZ);
        buf.writeVarInt(m.zChargeTicks);
        buf.writeVarInt(m.kaishinTicks);
        buf.writeVarInt(m.zCrackTicks);
        buf.writeVarInt(m.zCrackMaxTicks);
        buf.writeVarInt(m.ruptureAnimMode);
        buf.writeVarInt(m.ruptureAnimTicks);
        buf.writeVarInt(m.clampPhase);
        buf.writeVarInt(m.clampTicks);
        buf.writeVarInt(m.meidoPhase);
        buf.writeVarInt(m.meidoTicks);
        buf.writeVarInt(m.tsunamiTicks);
        buf.writeVarInt(m.shimaPhase);
        buf.writeVarInt(m.shimaTicks);
        buf.writeDouble(m.shimaX);
        buf.writeDouble(m.shimaY);
        buf.writeDouble(m.shimaZ);
    }

    public static SyncGuraDataS2C decode(FriendlyByteBuf buf) {
        return new SyncGuraDataS2C(buf);
    }

    public static void handle(SyncGuraDataS2C m, Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> GuraClientPacketHandler.handleSync(m));
        ctx.get().setPacketHandled(true);
    }
}
