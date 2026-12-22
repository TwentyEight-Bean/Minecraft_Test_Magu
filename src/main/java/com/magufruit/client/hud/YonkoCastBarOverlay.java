package com.magufruit.client.hud;

import com.gurafruit.capability.GuraDataProvider;
import com.gurafruit.capability.IGuraData;
import com.gurafruit.skill.GuraSkillManager;
import com.magufruit.capability.IMaguData;
import com.magufruit.capability.MaguDataProvider;
import com.magufruit.skill.MaguSkillManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

/**
 * HUB DEM THOI GIAN VAN CHIEU (Cast & Channel Timer HUD — 1/4 duoi giua man hinh, y = height * 0.75):
 *  - Chay muot theo partialTick tu 0.0s -> Tong thoi gian van/gong chieu.
 *  - Hien ro vach moc 1.75s cho [F] Sovereign's Leap (HOVER_AIM) va vach moc Tap/Hold cho [Z]/[C]!
 */
public final class YonkoCastBarOverlay {
    private static final int BAR_W = 152;
    private static final int BAR_H = 6;

    private YonkoCastBarOverlay() {}

    public static final IGuiOverlay HUD_CAST_BAR = (gui, gg, partialTick, width, height) -> {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;

        CastInfo info = resolveActiveCast(mc, partialTick);
        if (info == null) return;

        int x = (width - BAR_W) / 2;
        int y = (int) (height * 0.75F);

        float clampedCur = Mth.clamp(info.currentTicks, 0.0F, info.maxTicks);
        float progress = Mth.clamp(clampedCur / Math.max(1.0F, info.maxTicks), 0.0F, 1.0F);
        int fillW = Math.round(BAR_W * progress);

        gg.fill(x - 4, y - 13, x + BAR_W + 4, y + BAR_H + 4, 0xBC0B0E14);
        gg.fill(x - 4, y - 13, x + BAR_W + 4, y - 12, 0x33FFFFFF);
        gg.fill(x - 4, y - 13, x - 2, y + BAR_H + 4, info.accentColor);

        gg.fill(x, y, x + BAR_W, y + BAR_H, 0xCC1B202B);
        if (fillW > 0) {
            gg.fillGradient(x, y, x + fillW, y + BAR_H, info.fillStartColor, info.fillEndColor);
            gg.fill(x + fillW - 1, y, x + fillW, y + BAR_H, 0xEEFFFFFF);
        }

        if (info.thresholdRatio > 0.01F && info.thresholdRatio < 0.99F) {
            int tx = x + Math.round(BAR_W * info.thresholdRatio);
            gg.fill(tx, y - 1, tx + 1, y + BAR_H + 1, 0xEEFFFFFF);
        }

        String timerTxt = String.format("%.1fs / %.1fs", clampedCur / 20.0F, info.maxTicks / 20.0F);
        int tw = mc.font.width(timerTxt);
        gg.drawString(mc.font, info.label, x, y - 10, 0xFFF4F7FA, true);
        gg.drawString(mc.font, timerTxt, x + BAR_W - tw, y - 10, info.timerColor, true);
    };

    private static CastInfo resolveActiveCast(Minecraft mc, float pt) {
        // 1) Magu Magu no Mi
        var maguOpt = mc.player.getCapability(MaguDataProvider.MAGU_DATA).resolve();
        if (maguOpt.isPresent() && maguOpt.get().hasFruit()) {
            IMaguData m = maguOpt.get();
            if (m.getChargingSkill() == IMaguData.CHARGE_Z) {
                float cur = Math.min(MaguSkillManager.Z_MAX_CHARGE, m.getChargeTicks() + pt);
                return new CastInfo(cur >= 8.0F ? "[Z] Dai Funka (MAX)" : "[Z] Dai Funka...",
                        cur, MaguSkillManager.Z_MAX_CHARGE, 8.0F / MaguSkillManager.Z_MAX_CHARGE,
                        0xFFFF5400, 0xFFFF7A18, 0xFFFFD866, 0xFFFFE599);
            }
            if (m.getChargingSkill() == IMaguData.CHARGE_C) {
                float cur = Math.min(18.0F, m.getChargeTicks() + pt);
                return new CastInfo(cur >= MaguSkillManager.C_HOLD_THRESHOLD ? "[C] Hound Lunge" : "[C] Inugami Guren...",
                        cur, 18.0F, MaguSkillManager.C_HOLD_THRESHOLD / 18.0F,
                        0xFFFF3D00, 0xFFE63900, 0xFFFFB732, 0xFFFFD699);
            }
            if (m.getDomainCastTicks() > 0) {
                return new CastInfo("[R] Punk Hazard — Gong",
                        m.getDomainCastTicks() + pt, MaguSkillManager.DOMAIN_CAST_DURATION,
                        20.0F / MaguSkillManager.DOMAIN_CAST_DURATION,
                        0xFFFF1E2E, 0xFFD91E18, 0xFFFFAA22, 0xFFFFE082);
            }
            if (m.getDomainPullTicks() > 0) {
                return new CastInfo("[R] Vortex Pull -> No!",
                        m.getDomainPullTicks() + pt, MaguSkillManager.DOMAIN_PULL_DURATION, 0.0F,
                        0xFFFF002B, 0xFFCC0022, 0xFFFF8811, 0xFFFFCC80);
            }
            if (m.getMeigoPhase() > 0) {
                return new CastInfo("[G] Meigo — Haki",
                        m.getMeigoTicks() + pt, 21.0F, 7.0F / 21.0F,
                        0xFFFF002B, 0xFFB8001F, 0xFFFF4D4D, 0xFFFFB3BA);
            }
            if (m.getHoundPhase() > 0) {
                return new CastInfo(m.getHoundPhase() == 3 ? "[C] Hound Detonate!" : "[C] Inugami Drag",
                        m.getHoundTicks() + pt, 65.0F, 52.0F / 65.0F,
                        0xFFFF4D00, 0xFFE63900, 0xFFFFC145, 0xFFFFE5A0);
            }
            if (m.getStormTicks() > 0) {
                return new CastInfo("[V] Ryusei Kazan",
                        m.getStormTicks() + pt, 120.0F, 20.0F / 120.0F,
                        0xFFFF5E1A, 0xFFD93800, 0xFFFF9E2C, 0xFFFFD8A8);
            }
        }

        // 2) Gura Gura no Mi
        var guraOpt = mc.player.getCapability(GuraDataProvider.GURA_DATA).resolve();
        if (guraOpt.isPresent() && guraOpt.get().hasFruit()) {
            IGuraData g = guraOpt.get();

            // [F] Sovereign's Leap: STOMP_WINDUP (0.8s) & HOVER_AIM (2.8s voi vach moc 1.75s!)
            if (g.getFState() == IGuraData.F_STOMP_WINDUP) {
                return new CastInfo("[F] Sovereign Stomp...",
                        g.getFStateTicks() + pt, GuraSkillManager.F_STOMP_TICKS, 0.0F,
                        0xFF63E6FF, 0xFF2FA8E0, 0xFFE8FCFF, 0xFFAEEBFF);
            }
            if (g.getFState() == IGuraData.F_HOVER_AIM) {
                float cur = g.getFStateTicks() + pt;
                boolean canFire = cur >= GuraSkillManager.F_HOVER_MIN_LAUNCH;
                return new CastInfo(
                        canFire ? "[F/M1] PHONG NGAY!" : "[F] Ngam 30b (cho 1.75s)",
                        cur, GuraSkillManager.F_HOVER_MAX_TICKS,
                        GuraSkillManager.F_HOVER_MIN_LAUNCH / (float) GuraSkillManager.F_HOVER_MAX_TICKS,
                        canFire ? 0xFFFFFFFF : 0xFF63E6FF,
                        canFire ? 0xFF8EF4FF : 0xFF288CC8,
                        0xFFFFFFFF,
                        canFire ? 0xFFFFFFFF : 0xFFAEEBFF
                );
            }
            if (g.isChargingZ()) {
                float cur = Math.min(GuraSkillManager.Z_MAX_CHARGE, g.getZChargeTicks() + pt);
                return new CastInfo(
                        cur >= GuraSkillManager.Z_HOLD_THRESHOLD ? "[Z] Kaishin (MAX FAN)" : "[Z] Kaishin...",
                        cur, GuraSkillManager.Z_MAX_CHARGE,
                        GuraSkillManager.Z_HOLD_THRESHOLD / (float) GuraSkillManager.Z_MAX_CHARGE,
                        0xFF63E6FF, 0xFF38B6FF, 0xFFE8FCFF, 0xFFAEEBFF);
            }
            if (g.getZCrackTicks() > 0) {
                return new CastInfo("[Z] Kinh Nut -> Sap Vo!",
                        g.getZCrackTicks() + pt, Math.max(1, g.getZCrackMaxTicks()), 0.0F,
                        0xFFFFFFFF, 0xFF52D1FF, 0xFFFFFFFF, 0xFFE8FCFF);
            }
            if (g.getShimaPhase() >= 1 && g.getShimaPhase() <= 3) {
                String lbl = switch (g.getShimaPhase()) {
                    case 1 -> "[R] Skyward Leap";
                    case 2 -> "[R] Apex Space Charge";
                    default -> "[R] Meteor Slam!";
                };
                return new CastInfo(lbl,
                        g.getShimaTicks() + pt, GuraSkillManager.SHIMA_SLAM_TICKS,
                        GuraSkillManager.SHIMA_CHARGE_TICKS / (float) GuraSkillManager.SHIMA_SLAM_TICKS,
                        0xFFFF002B, 0xFF42C8FF, 0xFFFF3355, 0xFFE8FCFF);
            }
            if (g.getMeidoPhase() > 0) {
                return new CastInfo(g.getMeidoPhase() == 1 ? "[G] Vung Dai Dao..." : "[G] Kinh Nut -> Haki!",
                        g.getMeidoTicks() + pt, GuraSkillManager.MEIDO_SHATTER_TICK,
                        GuraSkillManager.MEIDO_STRIKE_GLASS_TICK / (float) GuraSkillManager.MEIDO_SHATTER_TICK,
                        0xFFFF002B, 0xFFB8001F, 0xFFFF4D66, 0xFFFFCCD5);
            }
            if (g.getClampPhase() > 0) {
                return new CastInfo(g.getClampPhase() == 1 ? "[C] Ep 5b -> Giat 3b" : "[C] Ep 3b -> Vo No!",
                        g.getClampTicks() + pt, GuraSkillManager.CLAMP_STAGE3_TICK,
                        GuraSkillManager.CLAMP_STAGE2_TICK / (float) GuraSkillManager.CLAMP_STAGE3_TICK,
                        0xFF7BE8FF, 0xFF2EA8DF, 0xFFE8FCFF, 0xFFC2F5FF);
            }
            if (g.getTsunamiTicks() > 0 && g.getTsunamiTicks() <= GuraSkillManager.TSUNAMI_RELEASE_TICK) {
                int tt = g.getTsunamiTicks();
                return new CastInfo(tt < GuraSkillManager.TSUNAMI_PUNCH_TICK ? "[V] Gong Dam 2 Ben..." : "[V] Kinh Vo -> Song Than!",
                        tt + pt, GuraSkillManager.TSUNAMI_RELEASE_TICK,
                        GuraSkillManager.TSUNAMI_PUNCH_TICK / (float) GuraSkillManager.TSUNAMI_RELEASE_TICK,
                        0xFF26B9DE, 0xFF0A5C85, 0xFF8EF0FF, 0xFFB8F2FF);
            }
        }
        return null;
    }

    private record CastInfo(String label, float currentTicks, float maxTicks, float thresholdRatio,
                            int accentColor, int fillStartColor, int fillEndColor, int timerColor) {}
}
