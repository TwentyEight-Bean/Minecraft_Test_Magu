package com.gurafruit.client.hud;

import com.gurafruit.capability.IGuraData;
import com.gurafruit.capability.GuraDataProvider;
import com.gurafruit.client.GuraClientVfxState;
import com.gurafruit.registry.GuraItems;
import com.gurafruit.skill.GuraSkillManager;
import com.magufruit.client.MaguClientVfxState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

/**
 * HUD goc phai rieng cho Gura Gura no Mi (chi hien khi nguoi choi so huu Gura Gura):
 *  - Thanh Seismic Pressure (0% -> 100%, trang-bac -> xanh bang -> chop do-den o 100%, vach moc 50% & 100%).
 *  - Bang 7 chieu: Z, X, C, G (Haki), V, R (Ultimate), F + trang thai Super Armor & Combo Total DMG.
 *  - Lop phu Bau Troi Vo Nut (ShatteredSkyOverlay) cho Ultimate [R] Shima Yurashi.
 */
public final class GuraHudOverlay {
    private GuraHudOverlay() {}

    public static final IGuiOverlay HUD_GURA = (gui, gg, pt, width, height) -> {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;

        mc.player.getCapability(GuraDataProvider.GURA_DATA).ifPresent(data -> {
            if (!data.hasFruit()) return;

            int panelW = 162;
            int rowH = 18;
            int startX = width - panelW - 10;
            int startY = height / 2 - 86;

            boolean bisento = mc.player.getMainHandItem().is(GuraItems.MURAKUMOGIRI.get());

            // Tieu de
            gg.fill(startX, startY - 34, startX + panelW, startY - 19, 0xCC091826);
            gg.fill(startX, startY - 34, startX + 3, startY - 19, 0xFF63E6FF);
            gg.drawString(mc.font, bisento ? "GURA + MURAKUMOGIRI" : "GURA GURA NO MI",
                    startX + 8, startY - 30, 0xFFE8FCFF, true);

            // Thanh Seismic Pressure (0% -> 100%)
            int barY = startY - 17;
            int barH = 13;
            gg.fill(startX, barY, startX + panelW, barY + barH, 0xCC061018);
            float p = data.getSeismicPressure();
            int fillW = (int) (panelW * (p / 100.0F));
            int pCol;
            if (p >= 100.0F) {
                pCol = ((mc.player.tickCount / 4) % 2 == 0) ? 0xFFFF002B : 0xFF22060B;
            } else if (p >= 50.0F) {
                pCol = 0xFF56D8FF;
            } else {
                pCol = 0xFFCBD8E6;
            }
            if (fillW > 0) {
                gg.fill(startX, barY, startX + fillW, barY + barH, pCol);
            }
            // Moc 50% & 100%
            gg.fill(startX + panelW / 2, barY, startX + panelW / 2 + 1, barY + barH, 0xEEFFFFFF);
            gg.fill(startX + panelW - 2, barY, startX + panelW, barY + barH, 0xFFFF2236);
            String pTxt = String.format("Seismic: %d%%", (int) p);
            gg.drawString(mc.font, pTxt, startX + 6, barY + 3, p >= 50.0F && p < 100.0F ? 0xFF061A2B : 0xFFFFFFFF, true);

            drawRow(gg, mc, startX, startY, panelW, rowH, "Z", "Kaishin",
                    data.getCdZ(), GuraSkillManager.CD_Z,
                    data.getChargingSkill() == IGuraData.CHARGE_Z ? data.getChargeTicks() / (float) GuraSkillManager.Z_MAX_CHARGE : 0F, true);

            drawRow(gg, mc, startX, startY + 20, panelW, rowH, "X", "Gekishin",
                    data.getCdX(), GuraSkillManager.CD_X,
                    data.getGekishinTicks() > 0 ? data.getGekishinTicks() / 33.0F : 0F, true);

            drawRow(gg, mc, startX, startY + 40, panelW, rowH, "C", "Kabutowari",
                    data.getCdC(), GuraSkillManager.CD_C,
                    data.getKabutoPhase() > 0 ? Math.min(1.0F, data.getKabutoTicks() / 35.0F) : 0F, true);

            drawRow(gg, mc, startX, startY + 60, panelW, rowH, "G", "Tenchi Meido (Haki)",
                    data.getCdG(), GuraSkillManager.CD_G,
                    data.getMeidoPhase() > 0 ? 1.0F : 0F, true);

            drawRow(gg, mc, startX, startY + 80, panelW, rowH, "V", "Dual Tsunami",
                    data.getCdV(), GuraSkillManager.CD_V,
                    data.getTsunamiTicks() > 0 ? data.getTsunamiTicks() / 80.0F : 0F, true);

            boolean casting = data.getShimaCastTicks() > 0;
            boolean pulling = data.getShimaPullTicks() > 0 || data.getShimaSilenceTicks() > 0;
            boolean domain = data.getShimaDomainTicks() > 0;
            boolean canUlt = p >= 100.0F || casting || pulling || domain;
            String rName = casting ? "TILTING WORLD..." : (pulling ? "COLLAPSE PULL!" : (domain ? "Collapse Arena!" : "Shima Yurashi"));
            float rProg = casting ? data.getShimaCastTicks() / (float) GuraSkillManager.SHIMA_CAST_TICKS
                    : (pulling ? data.getShimaPullTicks() / (float) GuraSkillManager.SHIMA_PULL_TICKS
                    : (domain ? 1.0F - data.getShimaDomainTicks() / (float) GuraSkillManager.SHIMA_DOMAIN_TICKS : 0F));
            drawRow(gg, mc, startX, startY + 100, panelW, rowH, "R", rName,
                    data.getCdR(), GuraSkillManager.CD_R, rProg, canUlt);

            drawRow(gg, mc, startX, startY + 120, panelW, rowH, "F",
                    data.isSurgeActive() ? "Air Hops: " + (5 - data.getAirHopsUsed()) + "/5" : "Tremor Surge",
                    data.getCdF(), GuraSkillManager.CD_F,
                    data.isSurgeActive() ? 1.0F - data.getSurgeTicks() / (float) GuraSkillManager.SURGE_MAX_TICKS : 0F, true);

            // Trang thai Noi tai Yonko Super Armor
            int saY = startY + 142;
            boolean armorOn = data.hasSuperArmor();
            gg.fill(startX, saY, startX + panelW, saY + 11, armorOn ? 0xCC1E6D99 : 0xAA0B1824);
            gg.drawString(mc.font, armorOn ? "Yonko Super Armor: ACTIVE" : "Yonko Tenacity: Passive",
                    startX + 6, saY + 2, armorOn ? 0xFFE8FCFF : 0xFF9EBBD0, true);

            // Bang Tong Dame Combo chung voi he thong Damage Numbers
            if (MaguClientVfxState.comboResetTicks > 0 && MaguClientVfxState.comboDamageTotal > 0.1F) {
                int dmgY = saY + 15;
                int dmgH = 22;
                gg.fill(startX, dmgY, startX + panelW, dmgY + dmgH, 0xCC091622);
                gg.fill(startX, dmgY, startX + 3, dmgY + dmgH, 0xFF63E6FF);
                float frac = MaguClientVfxState.comboResetTicks / (float) MaguClientVfxState.COMBO_MAX_TICKS;
                gg.fill(startX + 3, dmgY + dmgH - 2, startX + 3 + (int) ((panelW - 3) * frac), dmgY + dmgH, 0xFF42C8FF);

                String dmgVal = String.format("%.1f DMG", MaguClientVfxState.comboDamageTotal);
                String hitTxt = MaguClientVfxState.comboHitCount + (MaguClientVfxState.comboHitCount > 1 ? " hits" : " hit");
                gg.drawString(mc.font, dmgVal, startX + 8, dmgY + 4, 0xFFE8FCFF, true);
                int hw = mc.font.width(hitTxt);
                gg.drawString(mc.font, hitTxt, startX + panelW - hw - 6, dmgY + 4, 0xFF7BE8FF, true);
                gg.drawString(mc.font, "COMBO TOTAL", startX + 8, dmgY + 13, 0xFF7CA4BC, false);
            }
        });
    };

    private static void drawRow(GuiGraphics gg, Minecraft mc, int x, int y, int w, int h,
                                String key, String name, int cd, int maxCd, float activeProg, boolean unlocked) {
        boolean ready = cd <= 0 && unlocked;
        gg.fill(x, y, x + w, y + h, 0xB8091522);

        if (activeProg > 0.01F) {
            gg.fill(x, y, x + (int) (w * Math.min(1.0F, activeProg)), y + h, 0xAA26A8DF);
        } else if (cd > 0) {
            float frac = Math.min(1.0F, cd / (float) Math.max(1, maxCd));
            gg.fill(x, y, x + (int) (w * frac), y + h, 0x991E3345);
        }

        int badgeCol = ready ? 0xFF7BE8FF : 0xFF2E4354;
        gg.fill(x + 2, y + 2, x + 16, y + h - 2, badgeCol);
        gg.drawCenteredString(mc.font, key, x + 9, y + 5, ready ? 0xFF071B2A : 0xFFBBBBBB);
        gg.drawString(mc.font, name, x + 21, y + 5, ready ? 0xFFFFFFFF : 0xFF8AA3B5, true);

        String st = !unlocked && cd <= 0 ? "100%" : (cd <= 0 ? "RDY" : String.format("%.1fs", cd / 20.0F));
        int sw = mc.font.width(st);
        int stCol = !unlocked && cd <= 0 ? 0xFFFF5566 : (cd <= 0 ? 0xFF9DF2FF : 0xFFFF9A88);
        gg.drawString(mc.font, st, x + w - sw - 4, y + 5, stCol, true);
    }

    /**
     * Bau Troi Vo Nut (ShatteredSkyOverlay) khi thi trien Ultimate [R] Shima Yurashi.
     */
    public static final IGuiOverlay HUD_SHATTERED_SKY = (gui, gg, pt, width, height) -> {
        if (GuraClientVfxState.shatteredSkyTicks <= 0 || GuraClientVfxState.shatteredSkyStrength <= 0.01F) return;
        float fade = Math.min(1.0F, GuraClientVfxState.shatteredSkyTicks / 24.0F);
        int a = (int) (GuraClientVfxState.shatteredSkyStrength * fade * 58.0F);
        // Nhuom nhe sac bau troi chao dao xanh-trang ran nut o ria tren man hinh
        gg.fillGradient(0, 0, width, height / 2, (a << 24) | 0x0B2438, 0x00000000);
        // Cac duong ran nut khong gian manh sac o phan tren man hinh
        int lineA = (int) (fade * 145.0F);
        if (lineA > 8) {
            int cCyan = (lineA << 24) | 0xA8F4FF;
            int cx = width / 2;
            for (int k = 0; k < 5; k++) {
                int x1 = cx - 180 + k * 90;
                gg.fill(x1, 0, x1 + 2, 26 + (k % 3) * 14, cCyan);
                gg.fill(x1 + 2, 24 + (k % 3) * 14, x1 + 22, 26 + (k % 3) * 14, cCyan);
            }
        }
    };
}
