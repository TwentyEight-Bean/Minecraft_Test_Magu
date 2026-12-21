package com.gurafruit.client.hud;

import com.gurafruit.capability.GuraDataProvider;
import com.gurafruit.registry.GuraItems;
import com.gurafruit.skill.GuraSkillManager;
import com.magufruit.client.MaguClientVfxState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

/**
 * HUD goc phai Gura Gura no Mi (TOTAL REWORK):
 *  - Tren cung: Bo Dem Neo Vet Nut (Active Fractures: 0/5 — 5 o pha le sang dan) + 3 diem tich tru Tectonic Vault ([F]).
 *  - Bang 7 ky nang doc ban: Z, X, C, G (Haki), V, R (Shima Yurashi), F (Tectonic Vault) + Unshakable Emperor + Combo Total DMG.
 */
public final class GuraHudOverlay {
    private GuraHudOverlay() {}

    public static final IGuiOverlay HUD_GURA = (gui, gg, pt, width, height) -> {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;

        mc.player.getCapability(GuraDataProvider.GURA_DATA).ifPresent(data -> {
            if (!data.hasFruit()) return;

            int panelW = 166;
            int rowH = 18;
            int startX = width - panelW - 10;
            int startY = height / 2 - 84;

            boolean bisento = mc.player.getMainHandItem().is(GuraItems.MURAKUMOGIRI.get());

            // Header
            gg.fill(startX, startY - 46, startX + panelW, startY - 31, 0xCC091622);
            gg.fill(startX, startY - 46, startX + 3, startY - 31, 0xFFFFFFFF);
            gg.drawString(mc.font, bisento ? "GURA + MURAKUMOGIRI" : "GURA GURA NO MI",
                    startX + 8, startY - 42, 0xFFE8FCFF, true);

            // Row A: Active Fractures (0/5) — 5 o pha le nut sang dan!
            int frY = startY - 29;
            gg.fill(startX, frY, startX + panelW, frY + 13, 0xCC060D14);
            int activeF = data.getActiveFractureCount();
            gg.drawString(mc.font, "Fractures: " + activeF + "/5", startX + 5, frY + 3,
                    activeF > 0 ? 0xFFFFFFFF : 0xFF8AA3B5, true);
            for (int i = 0; i < 5; i++) {
                int bx = startX + 96 + i * 13;
                boolean lit = i < activeF;
                gg.fill(bx, frY + 3, bx + 10, frY + 10, lit ? 0xFFE8FCFF : 0xFF1D2C3A);
                if (lit) {
                    gg.fill(bx + 3, frY + 4, bx + 7, frY + 9, 0xFF06080E); // Khe den hu vo trong o pha le!
                }
            }

            // Row B: 3 Diem Tich Tru Tectonic Vault ([F])
            int vY = startY - 14;
            gg.fill(startX, vY, startX + panelW, vY + 12, 0xCC060D14);
            int charges = data.getVaultCharges();
            gg.drawString(mc.font, "Vault [F]:", startX + 5, vY + 2, 0xFFAEEBFF, true);
            for (int i = 0; i < 3; i++) {
                int px = startX + 68 + i * 31;
                gg.fill(px, vY + 3, px + 27, vY + 9, 0xFF1A2836);
                if (i < charges) {
                    gg.fill(px, vY + 3, px + 27, vY + 9, 0xFF8AF0FF);
                } else if (i == charges) {
                    float frac = Math.min(1.0F, data.getVaultRechargeTicks() / (float) GuraSkillManager.VAULT_RECHARGE_TICKS);
                    gg.fill(px, vY + 3, px + (int) (27 * frac), vY + 9, 0x995599BB);
                }
            }

            // 7 Ky nang Rework
            drawRow(gg, mc, startX, startY, panelW, rowH, "Z", "Kaishin",
                    data.getCdZ(), GuraSkillManager.CD_Z, data.getKaishinTicks() > 0 ? 1F : 0F);

            drawRow(gg, mc, startX, startY + 20, panelW, rowH, "X",
                    activeF > 0 ? "Detonate (" + activeF + ")" : "Resonance Rupture",
                    data.getCdX(), GuraSkillManager.CD_X, data.getRuptureAnimTicks() > 0 ? 1F : 0F);

            drawRow(gg, mc, startX, startY + 40, panelW, rowH, "C", "Spatial Clamp",
                    data.getCdC(), GuraSkillManager.CD_C,
                    data.getClampPhase() > 0 ? Math.min(1F, data.getClampTicks() / 23.0F) : 0F);

            drawRow(gg, mc, startX, startY + 60, panelW, rowH, "G", "Heaven Splitter",
                    data.getCdG(), GuraSkillManager.CD_G, data.getMeidoPhase() > 0 ? 1F : 0F);

            drawRow(gg, mc, startX, startY + 80, panelW, rowH, "V", "Twin Tsunamis",
                    data.getCdV(), GuraSkillManager.CD_V,
                    data.getTsunamiTicks() > 0 ? data.getTsunamiTicks() / 84.0F : 0F);

            int sp = data.getShimaPhase();
            String rLabel = switch (sp) {
                case 1 -> "SKYWARD LEAP!";
                case 2 -> "GRABBING SKY!";
                case 3 -> "TILTING WORLD!";
                case 4 -> "SHATTERING!";
                default -> "Shima Yurashi";
            };
            drawRow(gg, mc, startX, startY + 100, panelW, rowH, "R", rLabel,
                    data.getCdR(), GuraSkillManager.CD_R,
                    sp > 0 ? Math.min(1F, data.getShimaTicks() / (float) GuraSkillManager.SHIMA_END_TICKS) : 0F);

            String fLabel = data.isDiving() ? "EARTHSPLITTER!"
                    : (data.getVaultDashTicks() > 0 ? "VAULTING!" : "Tectonic Vault (" + charges + "/3)");
            drawRow(gg, mc, startX, startY + 120, panelW, rowH, "F",
                    fLabel,
                    charges > 0 ? 0 : (GuraSkillManager.VAULT_RECHARGE_TICKS - data.getVaultRechargeTicks()),
                    GuraSkillManager.VAULT_RECHARGE_TICKS,
                    (data.isDiving() || data.getVaultDashTicks() > 0) ? 1F : 0F);

            // Noi tai Unshakable Emperor
            int saY = startY + 142;
            boolean armorOn = data.hasSuperArmor();
            gg.fill(startX, saY, startX + panelW, saY + 11, armorOn ? 0xCC1E6D99 : 0xAA0B1824);
            gg.drawString(mc.font, armorOn ? "Unshakable Emperor: ACTIVE" : "Unshakable Emperor: Passive",
                    startX + 6, saY + 2, armorOn ? 0xFFFFFFFF : 0xFF9EBBD0, true);

            // Bang Tong Dame Combo
            if (MaguClientVfxState.comboResetTicks > 0 && MaguClientVfxState.comboDamageTotal > 0.1F) {
                int dmgY = saY + 15;
                int dmgH = 22;
                gg.fill(startX, dmgY, startX + panelW, dmgY + dmgH, 0xCC091622);
                gg.fill(startX, dmgY, startX + 3, dmgY + dmgH, 0xFFFFFFFF);
                float frac = MaguClientVfxState.comboResetTicks / (float) MaguClientVfxState.COMBO_MAX_TICKS;
                gg.fill(startX + 3, dmgY + dmgH - 2, startX + 3 + (int) ((panelW - 3) * frac), dmgY + dmgH, 0xFF7BE8FF);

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
                                String key, String name, int cd, int maxCd, float activeProg) {
        boolean ready = cd <= 0;
        gg.fill(x, y, x + w, y + h, 0xB8091420);

        if (activeProg > 0.01F) {
            gg.fill(x, y, x + (int) (w * Math.min(1.0F, activeProg)), y + h, 0xAA2CA8E0);
        } else if (cd > 0) {
            float frac = Math.min(1.0F, cd / (float) Math.max(1, maxCd));
            gg.fill(x, y, x + (int) (w * frac), y + h, 0x991E3345);
        }

        gg.fill(x + 2, y + 2, x + 16, y + h - 2, ready ? 0xFFE8FCFF : 0xFF2E4354);
        gg.drawCenteredString(mc.font, key, x + 9, y + 5, ready ? 0xFF061522 : 0xFFBBBBBB);
        gg.drawString(mc.font, name, x + 21, y + 5, ready ? 0xFFFFFFFF : 0xFF8AA3B5, true);

        String st = ready ? "RDY" : String.format("%.1fs", cd / 20.0F);
        int sw = mc.font.width(st);
        gg.drawString(mc.font, st, x + w - sw - 4, y + 5, ready ? 0xFFA8F4FF : 0xFFFF9A88, true);
    }

    public static final IGuiOverlay HUD_SHATTERED_SKY = (gui, gg, pt, width, height) -> {
        // Sky Voronoi Web duoc render truc tiep 3D trong RenderLevelStageEvent de nghieng theo the gioi!
    };
}
