package com.magufruit.client.hud;

import com.magufruit.capability.IMaguData;
import com.magufruit.capability.MaguDataProvider;
import com.magufruit.client.MaguClientVfxState;
import com.magufruit.skill.MaguCombatEvents;
import com.magufruit.skill.MaguSkillManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

/**
 * HUD goc phai man hinh (chi hien thi khi nguoi choi so huu Magu Magu no Mi):
 *  - Thanh Core Heat (0% -> 100%) gradient do sam (#8B0000) -> cam (#FF5400) -> vang trang (#FFF3B0) co vach moc 50% & 100%.
 *  - Bang 7 ky nang: Z, X, C, G (Haki), V, R (Ultimate), F + Elemental Reflex.
 *  - Anime Impact Frame & Volcanic Sky Atmospheric Overlay.
 */
public final class MaguHudOverlay {
    private MaguHudOverlay() {}

    public static final IGuiOverlay HUD_MAGU = (gui, gg, pt, width, height) -> {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;

        mc.player.getCapability(MaguDataProvider.MAGU_DATA).ifPresent(data -> {
            if (!data.hasFruit()) return;

            int panelW = 158;
            int rowH = 18;
            int startX = width - panelW - 10;
            int startY = height / 2 - 86;

            // Tieu de
            gg.fill(startX, startY - 34, startX + panelW, startY - 19, 0xCC1A0908);
            gg.fill(startX, startY - 34, startX + 3, startY - 19, 0xFFFF5400);
            gg.drawString(mc.font, "MAGU MAGU NO MI", startX + 8, startY - 30, 0xFFFFE5A0, true);

            // Thanh Core Heat (0% -> 100%)
            int barY = startY - 17;
            int barH = 13;
            gg.fill(startX, barY, startX + panelW, barY + barH, 0xCC120808);
            float heat = data.getCoreHeat();
            int fillW = (int) (panelW * (heat / 100.0F));
            int heatColor = heat >= 100.0F ? 0xFFFFF3B0 : (heat >= 50.0F ? 0xFFFF5400 : 0xFF8B0000);
            if (fillW > 0) {
                gg.fill(startX, barY, startX + fillW, barY + barH, heatColor);
            }
            // Vach moc 50% va 100%
            gg.fill(startX + panelW / 2, barY, startX + panelW / 2 + 1, barY + barH, 0xEEFFFFFF);
            gg.fill(startX + panelW - 2, barY, startX + panelW, barY + barH, 0xFFFFD54F);
            String heatText = String.format("Core Heat: %d%%", (int) heat);
            gg.drawString(mc.font, heatText, startX + 6, barY + 3, heat >= 95.0F ? 0xFF2B0A00 : 0xFFFFFFFF, true);

            // 7 Ky nang chu dong
            drawRow(gg, mc, startX, startY, panelW, rowH, "Z", "Dai Funka",
                    data.getCdZ(), MaguSkillManager.CD_Z,
                    data.getChargingSkill() == IMaguData.CHARGE_Z ? data.getChargeTicks() / (float) MaguSkillManager.Z_MAX_CHARGE : 0F, true);

            drawRow(gg, mc, startX, startY + 20, panelW, rowH, "X", "Volcanic Eruption",
                    data.getCdX(), MaguSkillManager.CD_X, 0F, true);

            drawRow(gg, mc, startX, startY + 40, panelW, rowH, "C", "Inugami Guren",
                    data.getCdC(), MaguSkillManager.CD_C,
                    data.getChargingSkill() == IMaguData.CHARGE_C ? data.getChargeTicks() / 18.0F : (data.getHoundPhase() > 0 ? 1F : 0F), true);

            drawRow(gg, mc, startX, startY + 60, panelW, rowH, "G", "Meigo (Haki)",
                    data.getCdG(), MaguSkillManager.CD_G,
                    data.getMeigoPhase() > 0 ? 1F : 0F, true);

            drawRow(gg, mc, startX, startY + 80, panelW, rowH, "V", "Ryusei Kazan",
                    data.getCdV(), MaguSkillManager.CD_V,
                    data.getStormTicks() > 0 ? data.getStormTicks() / 120.0F : 0F, true);

            boolean castingUlt = data.getDomainCastTicks() > 0;
            boolean pullingUlt = data.getDomainPullTicks() > 0;
            boolean canUlt = data.getCoreHeat() >= 100.0F || data.getDomainTicks() > 0 || castingUlt || pullingUlt;
            String rLabel = castingUlt ? "AWAKENING..."
                    : (pullingUlt ? "VORTEX PULL!" : (data.getDomainTicks() > 0 ? "Pull & Detonate!" : "Punk Hazard"));
            float rProg = castingUlt
                    ? data.getDomainCastTicks() / (float) MaguSkillManager.DOMAIN_CAST_DURATION
                    : (pullingUlt
                        ? data.getDomainPullTicks() / (float) MaguSkillManager.DOMAIN_PULL_DURATION
                        : (data.getDomainTicks() > 0 ? 1.0F - (data.getDomainTicks() / (float) MaguSkillManager.DOMAIN_DURATION) : 0F));
            drawRow(gg, mc, startX, startY + 100, panelW, rowH, "R",
                    rLabel, data.getCdR(), MaguSkillManager.CD_R, rProg, canUlt);

            drawRow(gg, mc, startX, startY + 120, panelW, rowH, "F", "Magma Surge",
                    data.getCdF(), MaguSkillManager.CD_F,
                    data.isSurgeActive() ? 1.0F - (data.getSurgeTicks() / (float) MaguSkillManager.SURGE_MAX_TICKS) : 0F, true);

            // Thanh Logia Elemental Reflex
            int refY = startY + 142;
            gg.fill(startX, refY, startX + panelW, refY + 11, 0xAA160A08);
            boolean rReady = data.getCdReflex() <= 0;
            int rW = rReady ? panelW : (int) (panelW * (1.0F - data.getCdReflex() / (float) MaguCombatEvents.REFLEX_COOLDOWN));
            gg.fill(startX, refY, startX + rW, refY + 11, rReady ? 0xCCFF4500 : 0x88552218);
            gg.drawString(mc.font, rReady ? "Logia Reflex: READY" : "Logia Reflex: Recharging", startX + 6, refY + 2, 0xFFFFFFFF, true);

            // Bang Tong Dame Combo (tu dong hien khi dang gay sat thuong va bien mat sau 3.5s)
            if (MaguClientVfxState.comboResetTicks > 0 && MaguClientVfxState.comboDamageTotal > 0.1F) {
                int dmgY = refY + 15;
                int dmgH = 22;
                gg.fill(startX, dmgY, startX + panelW, dmgY + dmgH, 0xCC1C0806);
                gg.fill(startX, dmgY, startX + 3, dmgY + dmgH, 0xFFFF2A3C);

                float frac = MaguClientVfxState.comboResetTicks / (float) MaguClientVfxState.COMBO_MAX_TICKS;
                gg.fill(startX + 3, dmgY + dmgH - 2, startX + 3 + (int) ((panelW - 3) * frac), dmgY + dmgH, 0xFFFF7A18);

                String dmgVal = String.format("%.1f DMG", MaguClientVfxState.comboDamageTotal);
                String hitTxt = MaguClientVfxState.comboHitCount + (MaguClientVfxState.comboHitCount > 1 ? " hits" : " hit");
                gg.drawString(mc.font, dmgVal, startX + 8, dmgY + 4, 0xFFFFE066, true);
                int hw = mc.font.width(hitTxt);
                gg.drawString(mc.font, hitTxt, startX + panelW - hw - 6, dmgY + 4, 0xFFFF9A76, true);
                gg.drawString(mc.font, "COMBO TOTAL", startX + 8, dmgY + 13, 0xFFB8887A, false);
            }
        });
    };

    private static void drawRow(GuiGraphics gg, Minecraft mc, int x, int y, int w, int h,
                                String key, String name, int cd, int maxCd, float activeProg, boolean unlocked) {
        boolean ready = cd <= 0 && unlocked;
        gg.fill(x, y, x + w, y + h, 0xB8180C0B);

        if (activeProg > 0.01F) {
            gg.fill(x, y, x + (int) (w * Math.min(1.0F, activeProg)), y + h, 0xBBFF3B00);
        } else if (cd > 0) {
            float frac = Math.min(1.0F, cd / (float) Math.max(1, maxCd));
            gg.fill(x, y, x + (int) (w * frac), y + h, 0x9942201C);
        }

        int badgeCol = ready ? 0xFFFF6D00 : 0xFF4A3533;
        gg.fill(x + 2, y + 2, x + 16, y + h - 2, badgeCol);
        gg.drawCenteredString(mc.font, key, x + 9, y + 5, ready ? 0xFF1A0700 : 0xFFBBBBBB);
        gg.drawString(mc.font, name, x + 21, y + 5, ready ? 0xFFFFFFFF : 0xFFAA9995, true);

        String st = !unlocked && cd <= 0 ? "100%" : (cd <= 0 ? "RDY" : String.format("%.1fs", cd / 20.0F));
        int sw = mc.font.width(st);
        int stCol = !unlocked && cd <= 0 ? 0xFFFFD54F : (cd <= 0 ? 0xFFFFB74D : 0xFFFF7A66);
        gg.drawString(mc.font, st, x + w - sw - 4, y + 5, stCol, true);
    }

    /**
     * Nhuom bau troi nui lua tan the (do tham - cam tro) khi [V] Ryusei Kazan hoac [R] Punk Hazard hoat dong.
     */
    public static final IGuiOverlay HUD_VOLCANIC_SKY = (gui, gg, pt, width, height) -> {
        if (MaguClientVfxState.volcanicSkyTicks <= 0 || MaguClientVfxState.volcanicSkyStrength <= 0.01F) return;
        float fade = Math.min(1.0F, MaguClientVfxState.volcanicSkyTicks / 25.0F);
        int alpha = (int) (MaguClientVfxState.volcanicSkyStrength * fade * 72.0F);
        int topColor = (alpha << 24) | 0x3D0704;
        int botColor = ((alpha / 2) << 24) | 0xA82205;
        gg.fillGradient(0, 0, width, height, topColor, botColor);
    };

    /**
     * Anime Impact Frame: chop tuong phan cuc ngan (2-3 tick) lam toi nen troi de noi bat set den-do Haki Ba Vuong.
     */
    public static final IGuiOverlay HUD_IMPACT_FRAME = (gui, gg, pt, width, height) -> {
        int t = MaguClientVfxState.impactFrameTicks;
        if (t <= 0) return;
        int color = switch (t) {
            case 3 -> 0xE0E6FFFF; // Chop trang-xanh lo choi loa
            case 2 -> 0xD4070208; // Nen toi tham tuong phan Haki Ba Vuong
            default -> 0x80FF002B; // Anh do mau ket thuc
        };
        gg.fill(0, 0, width, height, color);
    };
}
