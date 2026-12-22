package com.magufruit.client;

import com.magufruit.capability.MaguDataProvider;
import com.magufruit.client.gui.MaguConfigScreen;
import com.magufruit.network.MaguDamageNumberS2C;
import com.magufruit.network.MaguEffectS2C;
import com.magufruit.network.OpenConfigGuiS2C;
import com.magufruit.network.SyncClientConfigS2C;
import com.magufruit.network.SyncMaguDataS2C;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;

/**
 * Lop xu ly goi tin rieng cho Client, tach biet khoi cac packet class de bao dam
 * Dedicated Server khong bao gio load class net.minecraft.client.*.
 */
public final class MaguClientPacketHandler {
    private MaguClientPacketHandler() {}

    public static void handleSync(SyncMaguDataS2C m) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        Entity e = mc.level.getEntity(m.entityId);
        if (e == null) return;
        e.getCapability(MaguDataProvider.MAGU_DATA).ifPresent(d -> {
            d.setHasFruit(m.hasFruit);
            d.setCoreHeat(m.coreHeat);
            d.setCdM1(m.cdM1); d.setCdZ(m.cdZ); d.setCdX(m.cdX);
            d.setCdC(m.cdC); d.setCdG(m.cdG); d.setCdV(m.cdV);
            d.setCdR(m.cdR); d.setCdF(m.cdF); d.setCdReflex(m.cdReflex);
            d.setM1Combo(m.m1Combo);
            d.setChargingSkill(m.chargingSkill);
            d.setChargeTicks(m.chargeTicks);
            d.setHoundPhase(m.houndPhase);
            d.setHoundTicks(m.houndTicks);
            d.setHoundTargetId(m.houndTargetId);
            d.setMeigoPhase(m.meigoPhase);
            d.setMeigoTicks(m.meigoTicks);
            d.setMeigoTargetId(m.meigoTargetId);
            d.setStormTicks(m.stormTicks);
            d.setDomainCastTicks(m.domainCastTicks);
            d.setDomainPullTicks(m.domainPullTicks);
            d.setDomainTicks(m.domainTicks);
            d.setDomainCenter(m.domainX, m.domainY, m.domainZ);
            d.setSurgeActive(m.surgeActive);
            d.setSurgeTicks(m.surgeTicks);
            d.setReflexFlashTicks(m.reflexFlashTicks);
        });
    }

    public static void handleEffect(MaguEffectS2C m) {
        MaguClientVfxState.handleEffect(m.effectType, m.x, m.y, m.z, m.intensity, m.durationTicks, m.yaw);
    }

    public static void handleDamageNumber(MaguDamageNumberS2C m) {
        MaguClientVfxState.addDamagePopup(m);
    }

    public static void handleClientConfigSync(SyncClientConfigS2C m) {
        MaguClientVfxState.clientCameraShakeScale = Math.max(0.0F, Math.min(1.0F, m.cameraShakePercent / 100.0F));
    }

    public static void openConfigGui(OpenConfigGuiS2C m) {
        Minecraft.getInstance().setScreen(new MaguConfigScreen(m));
    }
}
