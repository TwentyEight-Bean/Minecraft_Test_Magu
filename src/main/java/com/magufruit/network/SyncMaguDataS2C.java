package com.magufruit.network;

import com.magufruit.capability.IMaguData;
import com.magufruit.client.MaguClientPacketHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Goi tin dong bo Capability (khong import bat ky class net.minecraft.client.* nao de an toan tuyet doi tren Server).
 */
public class SyncMaguDataS2C {
    public final int entityId;
    public final boolean hasFruit;
    public final float coreHeat;
    public final int cdM1, cdZ, cdX, cdC, cdG, cdV, cdR, cdF, cdReflex;
    public final int m1Combo, chargingSkill, chargeTicks;
    public final int houndPhase, houndTicks, houndTargetId;
    public final int meigoPhase, meigoTicks, meigoTargetId;
    public final int stormTicks;
    public final int domainCastTicks;
    public final int domainPullTicks;
    public final int domainTicks;
    public final double domainX, domainY, domainZ;
    public final boolean surgeActive;
    public final int surgeTicks;
    public final int reflexFlashTicks;

    public SyncMaguDataS2C(int entityId, IMaguData d) {
        this.entityId = entityId;
        this.hasFruit = d.hasFruit();
        this.coreHeat = d.getCoreHeat();
        this.cdM1 = d.getCdM1(); this.cdZ = d.getCdZ(); this.cdX = d.getCdX();
        this.cdC = d.getCdC(); this.cdG = d.getCdG(); this.cdV = d.getCdV();
        this.cdR = d.getCdR(); this.cdF = d.getCdF(); this.cdReflex = d.getCdReflex();
        this.m1Combo = d.getM1Combo();
        this.chargingSkill = d.getChargingSkill();
        this.chargeTicks = d.getChargeTicks();
        this.houndPhase = d.getHoundPhase();
        this.houndTicks = d.getHoundTicks();
        this.houndTargetId = d.getHoundTargetId();
        this.meigoPhase = d.getMeigoPhase();
        this.meigoTicks = d.getMeigoTicks();
        this.meigoTargetId = d.getMeigoTargetId();
        this.stormTicks = d.getStormTicks();
        this.domainCastTicks = d.getDomainCastTicks();
        this.domainPullTicks = d.getDomainPullTicks();
        this.domainTicks = d.getDomainTicks();
        this.domainX = d.getDomainX();
        this.domainY = d.getDomainY();
        this.domainZ = d.getDomainZ();
        this.surgeActive = d.isSurgeActive();
        this.surgeTicks = d.getSurgeTicks();
        this.reflexFlashTicks = d.getReflexFlashTicks();
    }

    private SyncMaguDataS2C(FriendlyByteBuf buf) {
        this.entityId = buf.readVarInt();
        this.hasFruit = buf.readBoolean();
        this.coreHeat = buf.readFloat();
        this.cdM1 = buf.readVarInt(); this.cdZ = buf.readVarInt(); this.cdX = buf.readVarInt();
        this.cdC = buf.readVarInt(); this.cdG = buf.readVarInt(); this.cdV = buf.readVarInt();
        this.cdR = buf.readVarInt(); this.cdF = buf.readVarInt(); this.cdReflex = buf.readVarInt();
        this.m1Combo = buf.readVarInt();
        this.chargingSkill = buf.readVarInt();
        this.chargeTicks = buf.readVarInt();
        this.houndPhase = buf.readVarInt();
        this.houndTicks = buf.readVarInt();
        this.houndTargetId = buf.readInt();
        this.meigoPhase = buf.readVarInt();
        this.meigoTicks = buf.readVarInt();
        this.meigoTargetId = buf.readInt();
        this.stormTicks = buf.readVarInt();
        this.domainCastTicks = buf.readVarInt();
        this.domainPullTicks = buf.readVarInt();
        this.domainTicks = buf.readVarInt();
        this.domainX = buf.readDouble();
        this.domainY = buf.readDouble();
        this.domainZ = buf.readDouble();
        this.surgeActive = buf.readBoolean();
        this.surgeTicks = buf.readVarInt();
        this.reflexFlashTicks = buf.readVarInt();
    }

    public static void encode(SyncMaguDataS2C m, FriendlyByteBuf buf) {
        buf.writeVarInt(m.entityId);
        buf.writeBoolean(m.hasFruit);
        buf.writeFloat(m.coreHeat);
        buf.writeVarInt(m.cdM1); buf.writeVarInt(m.cdZ); buf.writeVarInt(m.cdX);
        buf.writeVarInt(m.cdC); buf.writeVarInt(m.cdG); buf.writeVarInt(m.cdV);
        buf.writeVarInt(m.cdR); buf.writeVarInt(m.cdF); buf.writeVarInt(m.cdReflex);
        buf.writeVarInt(m.m1Combo);
        buf.writeVarInt(m.chargingSkill);
        buf.writeVarInt(m.chargeTicks);
        buf.writeVarInt(m.houndPhase);
        buf.writeVarInt(m.houndTicks);
        buf.writeInt(m.houndTargetId);
        buf.writeVarInt(m.meigoPhase);
        buf.writeVarInt(m.meigoTicks);
        buf.writeInt(m.meigoTargetId);
        buf.writeVarInt(m.stormTicks);
        buf.writeVarInt(m.domainCastTicks);
        buf.writeVarInt(m.domainPullTicks);
        buf.writeVarInt(m.domainTicks);
        buf.writeDouble(m.domainX);
        buf.writeDouble(m.domainY);
        buf.writeDouble(m.domainZ);
        buf.writeBoolean(m.surgeActive);
        buf.writeVarInt(m.surgeTicks);
        buf.writeVarInt(m.reflexFlashTicks);
    }

    public static SyncMaguDataS2C decode(FriendlyByteBuf buf) {
        return new SyncMaguDataS2C(buf);
    }

    public static void handle(SyncMaguDataS2C m, Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> MaguClientPacketHandler.handleSync(m));
        ctx.get().setPacketHandled(true);
    }
}
