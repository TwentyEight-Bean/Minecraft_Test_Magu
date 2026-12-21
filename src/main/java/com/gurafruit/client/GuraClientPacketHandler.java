package com.gurafruit.client;

import com.gurafruit.capability.GuraDataProvider;
import com.gurafruit.network.GuraEffectS2C;
import com.gurafruit.network.SyncGuraDataS2C;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;

/**
 * Tang xu ly goi tin rieng cho Client (co lap hoan toan khoi Server/Common).
 */
public final class GuraClientPacketHandler {
    private GuraClientPacketHandler() {}

    public static void handleSync(SyncGuraDataS2C m) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        Entity e = mc.level.getEntity(m.entityId);
        if (e == null) return;
        e.getCapability(GuraDataProvider.GURA_DATA).ifPresent(d -> {
            d.setHasFruit(m.hasFruit);
            d.setSeismicPressure(m.seismicPressure);
            d.setCdM1(m.cdM1); d.setCdZ(m.cdZ); d.setCdX(m.cdX);
            d.setCdC(m.cdC); d.setCdG(m.cdG); d.setCdV(m.cdV);
            d.setCdR(m.cdR); d.setCdF(m.cdF);
            d.setM1Combo(m.m1Combo);
            d.setChargingSkill(m.chargingSkill);
            d.setChargeTicks(m.chargeTicks);
            d.setGekishinTicks(m.gekishinTicks);
            d.setKabutoPhase(m.kabutoPhase);
            d.setKabutoTicks(m.kabutoTicks);
            d.setKabutoTargetId(m.kabutoTargetId);
            d.setMeidoPhase(m.meidoPhase);
            d.setMeidoTicks(m.meidoTicks);
            d.setTsunamiTicks(m.tsunamiTicks);
            d.setShimaCastTicks(m.shimaCastTicks);
            d.setShimaDomainTicks(m.shimaDomainTicks);
            d.setShimaPullTicks(m.shimaPullTicks);
            d.setShimaSilenceTicks(m.shimaSilenceTicks);
            d.setShimaCenter(m.shimaX, m.shimaY, m.shimaZ);
            d.setSurgeActive(m.surgeActive);
            d.setSurgeTicks(m.surgeTicks);
            d.setAirHopsUsed(m.airHopsUsed);
        });
    }

    public static void handleEffect(GuraEffectS2C m) {
        GuraClientVfxState.handleEffect(m.effectType, m.x, m.y, m.z, m.intensity, m.durationTicks, m.yaw);
    }
}
