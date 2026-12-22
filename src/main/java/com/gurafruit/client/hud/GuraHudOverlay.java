package com.gurafruit.client.hud;

import com.gurafruit.capability.GuraDataProvider;
import com.gurafruit.capability.IGuraData;
import com.gurafruit.registry.GuraItems;
import com.gurafruit.skill.GuraSkillManager;
import com.magufruit.client.MaguClientVfxState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

public final class GuraHudOverlay {
    private GuraHudOverlay() {}

    public static final IGuiOverlay HUD_GURA = (gui, gg, pt, width, height) -> {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;

        mc.player.getCapability(GuraDataProvider.GURA_DATA).ifPresent(data -> {
            if (!data.hasFruit()) return;

            int panelW = 168;
            int rowH = 18;
            int startX = width - panelW - 10;
            int startY = height / 2 - 80;

            boolean bisento = mc.player.getMainHandItem().is(GuraItems.MURAKUMOGIRI.get());

            gg.fill(startX, startY - 34, startX + panelW, startY - 19, 0xCC091622);
            gg.fill(startX, startY - 34, startX + 3, startY - 19, 0xFFFFFFFF);
            gg.drawString(mc.font, bisento ? "GURA + MURAKUMOGIRI" : "GURA GURA NO MI",
                    startX + 8, startY - 30, 0xFFE8FCFF, true);

            int frY = startY - 17;
            gg.fill(startX, frY, startX + panelW, frY + 13, 0xCC060D14);
            int activeF = data.getActiveFractureCount();
            gg.drawString(mc.font, "Fractures: " + activeF + "/5", startX + 5, frY + 3,
                    activeF > 0 ? 0xFFFFFFFF : 0xFF8AA3B5, true);
            for (int i = 0; i < 5; i++) {
                int bx = startX + 98 + i * 13;
                boolean lit = i < activeF;
                gg.fill(bx, frY + 3, bx + 10, frY + 10, lit ? 0xFFE8FCFF : 0xFF1D2C3A);
                if (lit) gg.fill(bx + 3, frY + 4, bx + 7, frY + 9, 0xFF06080E);
            }

            float zProg = data.isChargingZ()
                    ? Math.min(1F, data.getZChargeTicks() / (float) GuraSkillManager.Z_MAX_CHARGE)
                    : (data.getZCrackTicks() > 0 ? Math.min(1F, data.getZCrackTicks() / (float) Math.max(1, data.getZCrackMaxTicks())) : 0F);
            drawRow(gg, mc, startX, startY, panelW, rowH, "Z",
                    data.getZCrackTicks() > 0 ? "Cracking..." : "Kaishin (Fan)",
                    data.getCdZ(), GuraSkillManager.CD_Z, zProg, false, null);

            float xHighlight = data.getRuptureAnimTicks() > 0 ? 1F
                    : (activeF > 0 && data.getCdX() <= 0 ? (0.35F + 0.15F * (float) Math.sin((mc.player.tickCount + pt) * 0.25)) : 0F);
            drawRow(gg, mc, startX, startY + 20, panelW, rowH, "X",
                    activeF > 0 ? "Detonate (" + activeF + ")" : "Resonance Rupture",
                    data.getCdX(), GuraSkillManager.CD_X, xHighlight, false, null);

            drawRow(gg, mc, startX, startY + 40, panelW, rowH, "C",
                    data.getClampPhase() == 1 ? "Clamp [5b]" : (data.getClampPhase() == 2 ? "Clamp [3b]!" : "Spatial Clamp"),
                    data.getCdC(), GuraSkillManager.CD_C,
                    data.getClampPhase() > 0 ? Math.min(1F, data.getClampTicks() / (float) GuraSkillManager.CLAMP_STAGE3_TICK) : 0F, false, null);

            drawRow(gg, mc, startX, startY + 60, panelW, rowH, "G",
                    data.getMeidoPhase() == 2 ? "Cracking Space!" : "Heaven Splitter",
                    data.getCdG(), GuraSkillManager.CD_G,
                    data.getMeidoPhase() > 0 ? Math.min(1F, data.getMeidoTicks() / (float) GuraSkillManager.MEIDO_SHATTER_TICK) : 0F, false, null);

            drawRow(gg, mc, startX, startY + 80, panelW, rowH, "V",
                    data.getTsunamiTicks() > 0 && data.getTsunamiTicks() < GuraSkillManager.TSUNAMI_RELEASE_TICK ? "Cracking 2 Sides" : "Twin Tsunamis",
                    data.getCdV(), GuraSkillManager.CD_V,
                    data.getTsunamiTicks() > 0 ? Math.min(1F, data.getTsunamiTicks() / (float) GuraSkillManager.TSUNAMI_COLLIDE_TICK) : 0F, false, null);

            int sp = data.getShimaPhase();
            String rLabel = switch (sp) {
                case 1 -> "SKYWARD LEAP!";
                case 2 -> "APEX CHARGE!";
                case 3 -> "METEOR SLAM!";
                case 4 -> "CATACLYSM!";
                default -> "Shima Yurashi";
            };
            drawRow(gg, mc, startX, startY + 100, panelW, rowH, "R", rLabel,
                    data.getCdR(), GuraSkillManager.CD_R,
                    sp > 0 ? Math.min(1F, data.getShimaTicks() / (float) GuraSkillManager.SHIMA_END_TICKS) : 0F, false, null);

            int fs = data.getFState();
            int ft = data.getFStateTicks();
            boolean readyLaunch = (fs == IGuraData.F_HOVER_AIM && ft >= GuraSkillManager.F_HOVER_MIN_LAUNCH);
            String fLabel = switch (fs) {
                case IGuraData.F_STOMP_WINDUP -> "Stomp & Leap!";
                case IGuraData.F_HOVER_AIM -> readyLaunch ? "SLAM READY!" : "Aiming (30b)...";
                case IGuraData.F_SLAM_DIVE -> "PIERCING DIVE!";
                default -> "Sovereign's Leap";
            };
            float fProg = switch (fs) {
                case IGuraData.F_STOMP_WINDUP -> ft / (float) GuraSkillManager.F_STOMP_TICKS;
                case IGuraData.F_HOVER_AIM -> ft / (float) GuraSkillManager.F_HOVER_MAX_TICKS;
                case IGuraData.F_SLAM_DIVE -> 1.0F;
                default -> 0.0F;
            };
            String fStatus = (fs == IGuraData.F_HOVER_AIM) ? (readyLaunch ? "GO!" : "AIM") : null;
            drawRow(gg, mc, startX, startY + 120, panelW, rowH, "F", fLabel,
                    data.getCdF(), GuraSkillManager.CD_F, fProg, readyLaunch, fStatus);

            int saY = startY + 142;
            boolean armorOn = data.hasSuperArmor();
            gg.fill(startX, saY, startX + panelW, saY + 11, armorOn ? 0xCC1E6D99 : 0xAA0B1824);
            gg.drawString(mc.font, armorOn ? "Unshakable Emperor: ACTIVE" : "Unshakable Emperor: Passive",
                    startX + 6, saY + 2, armorOn ? 0xFFFFFFFF : 0xFF9EBBD0, true);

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
                                String key, String name, int cd, int maxCd, float activeProg,
                                boolean pulseBorder, String overrideStatus) {
        boolean ready = cd <= 0;
        if (pulseBorder) {
            boolean bright = (mc.player != null && (mc.player.tickCount / 4) % 2 == 0);
            gg.fill(x - 1, y - 1, x + w + 1, y + h + 1, bright ? 0xFFFFFFFF : 0xCC63E6FF);
        }
        gg.fill(x, y, x + w, y + h, 0xB8091420);

        if (activeProg > 0.01F) {
            gg.fill(x, y, x + (int) (w * Math.min(1.0F, activeProg)), y + h, pulseBorder ? 0xAA4CD8FF : 0xAA2CA8E0);
        } else if (cd > 0) {
            float frac = Math.min(1.0F, cd / (float) Math.max(1, maxCd));
            gg.fill(x, y, x + (int) (w * frac), y + h, 0x991E3345);
        }

        gg.fill(x + 2, y + 2, x + 16, y + h - 2, (ready || pulseBorder) ? 0xFFE8FCFF : 0xFF2E4354);
        gg.drawCenteredString(mc.font, key, x + 9, y + 5, (ready || pulseBorder) ? 0xFF061522 : 0xFFBBBBBB);
        gg.drawString(mc.font, name, x + 21, y + 5, (ready || pulseBorder) ? 0xFFFFFFFF : 0xFF8AA3B5, true);

        String st = overrideStatus != null ? overrideStatus : (ready ? "RDY" : String.format("%.1fs", cd / 20.0F));
        int sw = mc.font.width(st);
        int stCol = overrideStatus != null ? 0xFFFFFFFF : (ready ? 0xFFA8F4FF : 0xFFFF9A88);
        gg.drawString(mc.font, st, x + w - sw - 4, y + 5, stCol, true);
    }

    public static final IGuiOverlay HUD_SHATTERED_SKY = (gui, gg, pt, width, height) -> {};
}
