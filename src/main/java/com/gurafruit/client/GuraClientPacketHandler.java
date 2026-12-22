package com.gurafruit.client;

import com.gurafruit.capability.GuraDataProvider;
import com.gurafruit.network.GuraEffectS2C;
import com.gurafruit.network.SyncGuraDataS2C;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;

public final class GuraClientPacketHandler {
    private GuraClientPacketHandler() {}

    public static void handleSync(SyncGuraDataS2C m) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        Entity e = mc.level.getEntity(m.entityId);
        if (e == null) return;
        e.getCapability(GuraDataProvider.GURA_DATA).ifPresent(d -> {
            d.setHasFruit(m.hasFruit);
            d.setActiveFractureCount(m.activeFractureCount);
            d.setFState(m.fState);
            d.setFStateTicks(m.fStateTicks);
            d.setFTarget(m.fTargetX, m.fTargetY, m.fTargetZ);
            d.setCdM1(m.cdM1); d.setCdZ(m.cdZ); d.setCdX(m.cdX);
            d.setCdC(m.cdC); d.setCdG(m.cdG); d.setCdV(m.cdV);
            d.setCdR(m.cdR); d.setCdF(m.cdF);
            d.setM1Combo(m.m1Combo);
            d.setM1AnimTicks(m.m1AnimTicks);
            d.setChargingZ(m.chargingZ);
            d.setZChargeTicks(m.zChargeTicks);
            d.setKaishinTicks(m.kaishinTicks);
            d.setZCrackTicks(m.zCrackTicks);
            d.setZCrackMaxTicks(m.zCrackMaxTicks);
            d.setRuptureAnimMode(m.ruptureAnimMode);
            d.setRuptureAnimTicks(m.ruptureAnimTicks);
            d.setClampPhase(m.clampPhase);
            d.setClampTicks(m.clampTicks);
            d.setMeidoPhase(m.meidoPhase);
            d.setMeidoTicks(m.meidoTicks);
            d.setTsunamiTicks(m.tsunamiTicks);
            d.setShimaPhase(m.shimaPhase);
            d.setShimaTicks(m.shimaTicks);
            d.setShimaOrigin(m.shimaX, m.shimaY, m.shimaZ, d.getShimaDirX(), d.getShimaDirZ());
        });
    }

    public static void handleEffect(GuraEffectS2C m) {
        GuraClientVfxState.handleEffect(m);
    }
}
