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
    public final float seismicPressure;
    public final int cdM1, cdZ, cdX, cdC, cdG, cdV, cdR, cdF;
    public final int m1Combo, chargingSkill, chargeTicks;
    public final int gekishinTicks;
    public final int kabutoPhase, kabutoTicks, kabutoTargetId;
    public final int meidoPhase, meidoTicks;
    public final int tsunamiTicks;
    public final int shimaCastTicks, shimaDomainTicks, shimaPullTicks, shimaSilenceTicks;
    public final double shimaX, shimaY, shimaZ;
    public final boolean surgeActive;
    public final int surgeTicks, airHopsUsed;

    public SyncGuraDataS2C(int entityId, IGuraData d) {
        this.entityId = entityId;
        this.hasFruit = d.hasFruit();
        this.seismicPressure = d.getSeismicPressure();
        this.cdM1 = d.getCdM1(); this.cdZ = d.getCdZ(); this.cdX = d.getCdX();
        this.cdC = d.getCdC(); this.cdG = d.getCdG(); this.cdV = d.getCdV();
        this.cdR = d.getCdR(); this.cdF = d.getCdF();
        this.m1Combo = d.getM1Combo();
        this.chargingSkill = d.getChargingSkill();
        this.chargeTicks = d.getChargeTicks();
        this.gekishinTicks = d.getGekishinTicks();
        this.kabutoPhase = d.getKabutoPhase();
        this.kabutoTicks = d.getKabutoTicks();
        this.kabutoTargetId = d.getKabutoTargetId();
        this.meidoPhase = d.getMeidoPhase();
        this.meidoTicks = d.getMeidoTicks();
        this.tsunamiTicks = d.getTsunamiTicks();
        this.shimaCastTicks = d.getShimaCastTicks();
        this.shimaDomainTicks = d.getShimaDomainTicks();
        this.shimaPullTicks = d.getShimaPullTicks();
        this.shimaSilenceTicks = d.getShimaSilenceTicks();
        this.shimaX = d.getShimaX();
        this.shimaY = d.getShimaY();
        this.shimaZ = d.getShimaZ();
        this.surgeActive = d.isSurgeActive();
        this.surgeTicks = d.getSurgeTicks();
        this.airHopsUsed = d.getAirHopsUsed();
    }

    private SyncGuraDataS2C(FriendlyByteBuf buf) {
        this.entityId = buf.readVarInt();
        this.hasFruit = buf.readBoolean();
        this.seismicPressure = buf.readFloat();
        this.cdM1 = buf.readVarInt(); this.cdZ = buf.readVarInt(); this.cdX = buf.readVarInt();
        this.cdC = buf.readVarInt(); this.cdG = buf.readVarInt(); this.cdV = buf.readVarInt();
        this.cdR = buf.readVarInt(); this.cdF = buf.readVarInt();
        this.m1Combo = buf.readVarInt();
        this.chargingSkill = buf.readVarInt();
        this.chargeTicks = buf.readVarInt();
        this.gekishinTicks = buf.readVarInt();
        this.kabutoPhase = buf.readVarInt();
        this.kabutoTicks = buf.readVarInt();
        this.kabutoTargetId = buf.readInt();
        this.meidoPhase = buf.readVarInt();
        this.meidoTicks = buf.readVarInt();
        this.tsunamiTicks = buf.readVarInt();
        this.shimaCastTicks = buf.readVarInt();
        this.shimaDomainTicks = buf.readVarInt();
        this.shimaPullTicks = buf.readVarInt();
        this.shimaSilenceTicks = buf.readVarInt();
        this.shimaX = buf.readDouble();
        this.shimaY = buf.readDouble();
        this.shimaZ = buf.readDouble();
        this.surgeActive = buf.readBoolean();
        this.surgeTicks = buf.readVarInt();
        this.airHopsUsed = buf.readVarInt();
    }

    public static void encode(SyncGuraDataS2C m, FriendlyByteBuf buf) {
        buf.writeVarInt(m.entityId);
        buf.writeBoolean(m.hasFruit);
        buf.writeFloat(m.seismicPressure);
        buf.writeVarInt(m.cdM1); buf.writeVarInt(m.cdZ); buf.writeVarInt(m.cdX);
        buf.writeVarInt(m.cdC); buf.writeVarInt(m.cdG); buf.writeVarInt(m.cdV);
        buf.writeVarInt(m.cdR); buf.writeVarInt(m.cdF);
        buf.writeVarInt(m.m1Combo);
        buf.writeVarInt(m.chargingSkill);
        buf.writeVarInt(m.chargeTicks);
        buf.writeVarInt(m.gekishinTicks);
        buf.writeVarInt(m.kabutoPhase);
        buf.writeVarInt(m.kabutoTicks);
        buf.writeInt(m.kabutoTargetId);
        buf.writeVarInt(m.meidoPhase);
        buf.writeVarInt(m.meidoTicks);
        buf.writeVarInt(m.tsunamiTicks);
        buf.writeVarInt(m.shimaCastTicks);
        buf.writeVarInt(m.shimaDomainTicks);
        buf.writeVarInt(m.shimaPullTicks);
        buf.writeVarInt(m.shimaSilenceTicks);
        buf.writeDouble(m.shimaX);
        buf.writeDouble(m.shimaY);
        buf.writeDouble(m.shimaZ);
        buf.writeBoolean(m.surgeActive);
        buf.writeVarInt(m.surgeTicks);
        buf.writeVarInt(m.airHopsUsed);
    }

    public static SyncGuraDataS2C decode(FriendlyByteBuf buf) {
        return new SyncGuraDataS2C(buf);
    }

    public static void handle(SyncGuraDataS2C m, Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> GuraClientPacketHandler.handleSync(m));
        ctx.get().setPacketHandled(true);
    }
}
