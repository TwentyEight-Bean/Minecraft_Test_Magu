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
            d.setVaultCharges(m.vaultCharges);
            d.setVaultRechargeTicks(m.vaultRechargeTicks);
            d.setVaultDashTicks(m.vaultDashTicks);
            d.setDiving(m.diving);
            d.setCdM1(m.cdM1); d.setCdZ(m.cdZ); d.setCdX(m.cdX);
            d.setCdC(m.cdC); d.setCdG(m.cdG); d.setCdV(m.cdV); d.setCdR(m.cdR);
            d.setM1Combo(m.m1Combo);
            d.setM1AnimTicks(m.m1AnimTicks);
            d.setKaishinTicks(m.kaishinTicks);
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
        GuraClientVfxState.handleEffect(m.effectType, m.x, m.y, m.z, m.intensity, m.durationTicks, m.yaw);
    }
}
