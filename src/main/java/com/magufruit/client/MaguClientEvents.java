package com.magufruit.client;

import com.magufruit.MaguFruitMod;
import com.magufruit.capability.IMaguData;
import com.magufruit.capability.MaguDataProvider;
import com.magufruit.client.render.MaguProceduralMeshes;
import com.magufruit.network.MaguDamageNumberS2C;
import com.magufruit.network.MaguEffectS2C;
import com.magufruit.network.MaguInputC2S;
import com.magufruit.network.MaguNetwork;
import com.magufruit.network.RequestOpenConfigC2S;
import com.magufruit.skill.MaguSkillManager;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Xu ly Forge Client Events (tach biet hoan toan tren Dist.CLIENT):
 *  - Chi nhan input phim & render VFX khi nguoi choi so huu Magu Magu no Mi (tuong thich da mod).
 *  - Xoa suong mu do khi lan trong Lava (Volcanic Immunity).
 *  - Camera Shake, Dynamic FOV, RenderLevelStageEvent (Molten Domain, Magma Surge Jet, Z/C/G morphs, Conqueror's Haki).
 */
@Mod.EventBusSubscriber(modid = MaguFruitMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class MaguClientEvents {
    private static boolean prevZDown = false;
    private static boolean prevCDown = false;

    private MaguClientEvents() {}

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        MaguClientVfxState.tick();

        if (mc.player == null || mc.screen != null) return;

        // Phim [K]: Mo Bang Dieu Khien Magu bat cu luc nao
        while (MaguClientRegistry.KEY_CONFIG.consumeClick()) {
            MaguNetwork.sendToServer(new RequestOpenConfigC2S());
        }

        mc.player.getCapability(MaguDataProvider.MAGU_DATA).ifPresent(data -> {
            if (!data.hasFruit()) {
                prevZDown = false;
                prevCDown = false;
                return;
            }

            // [Z] Tap / Hold
            boolean zDown = MaguClientRegistry.KEY_Z.isDown();
            if (zDown && !prevZDown) MaguNetwork.sendToServer(new MaguInputC2S(MaguInputC2S.ACTION_Z_PRESS));
            else if (!zDown && prevZDown) MaguNetwork.sendToServer(new MaguInputC2S(MaguInputC2S.ACTION_Z_RELEASE));
            prevZDown = zDown;

            // [C] Tap / Hold
            boolean cDown = MaguClientRegistry.KEY_C.isDown();
            if (cDown && !prevCDown) MaguNetwork.sendToServer(new MaguInputC2S(MaguInputC2S.ACTION_C_PRESS));
            else if (!cDown && prevCDown) MaguNetwork.sendToServer(new MaguInputC2S(MaguInputC2S.ACTION_C_RELEASE));
            prevCDown = cDown;

            // [X], [G], [V], [R], [F]
            while (MaguClientRegistry.KEY_X.consumeClick()) {
                MaguNetwork.sendToServer(new MaguInputC2S(MaguInputC2S.ACTION_X_PRESS));
            }
            while (MaguClientRegistry.KEY_G.consumeClick()) {
                MaguNetwork.sendToServer(new MaguInputC2S(MaguInputC2S.ACTION_G_PRESS));
            }
            while (MaguClientRegistry.KEY_V.consumeClick()) {
                MaguNetwork.sendToServer(new MaguInputC2S(MaguInputC2S.ACTION_V_PRESS));
            }
            while (MaguClientRegistry.KEY_R.consumeClick()) {
                MaguNetwork.sendToServer(new MaguInputC2S(MaguInputC2S.ACTION_R_PRESS));
            }
            while (MaguClientRegistry.KEY_F.consumeClick()) {
                MaguNetwork.sendToServer(new MaguInputC2S(MaguInputC2S.ACTION_F_TOGGLE));
            }
        });
    }

    /**
     * [M1] Chuot trai khi so huu trai va tay khong (khong anh huong khi cam cup/riu/vu khi khac).
     */
    @SubscribeEvent
    public static void onAttackClick(InputEvent.InteractionKeyMappingTriggered event) {
        if (!event.isAttack()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.screen != null) return;

        // Phim [K]: Mo Bang Dieu Khien Magu bat cu luc nao
        while (MaguClientRegistry.KEY_CONFIG.consumeClick()) {
            MaguNetwork.sendToServer(new RequestOpenConfigC2S());
        }

        mc.player.getCapability(MaguDataProvider.MAGU_DATA).ifPresent(data -> {
            if (!data.hasFruit()) return;
            if (mc.player.getMainHandItem().isEmpty()) {
                MaguNetwork.sendToServer(new MaguInputC2S(MaguInputC2S.ACTION_M1));
                event.setCanceled(true);
                event.setSwingHand(true);
            }
        });
    }


    /**
     * Khoa di chuyen WASD/nhay trong suot pha Gong & Dam Dat (1.6s) cua Ultimate [R] Punk Hazard.
     */
    @SubscribeEvent
    public static void onMovementInput(MovementInputUpdateEvent event) {
        Player player = event.getEntity();
        boolean castingUlt = player.getCapability(MaguDataProvider.MAGU_DATA)
                .map(d -> d.hasFruit() && d.getDomainCastTicks() > 0)
                .orElse(false);
        if (castingUlt) {
            event.getInput().forwardImpulse = 0.0F;
            event.getInput().leftImpulse = 0.0F;
            event.getInput().jumping = false;
            event.getInput().shiftKeyDown = false;
        }
    }

    /**
     * Noi tai Volcanic Immunity: Xoa hieu ung suong mu do che tam nhin khi lan trong Lava.
     */
    @SubscribeEvent
    public static void onRenderFog(ViewportEvent.RenderFog event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || event.getCamera().getFluidInCamera() != FogType.LAVA) return;
        boolean hasMagu = mc.player.getCapability(MaguDataProvider.MAGU_DATA)
                .map(IMaguData::hasFruit).orElse(false);
        if (hasMagu) {
            event.setNearPlaneDistance(-4.0F);
            event.setFarPlaneDistance(64.0F);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        if (MaguClientVfxState.shakeTicks > 0 && MaguClientVfxState.shakeIntensity > 0.01F) {
            float decay = MaguClientVfxState.shakeTicks / (float) MaguClientVfxState.shakeMaxTicks;
            float amp = MaguClientVfxState.shakeIntensity * decay;
            double time = (System.nanoTime() * 1e-9) * 58.0;
            event.setYaw(event.getYaw() + (float) (Math.sin(time) * amp * 2.3));
            event.setPitch(event.getPitch() + (float) (Math.cos(time * 1.3) * amp * 1.8));
            event.setRoll(event.getRoll() + (float) (Math.sin(time * 1.7) * amp * 2.5));
        }
    }

    @SubscribeEvent
    public static void onComputeFov(ViewportEvent.ComputeFov event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        mc.player.getCapability(MaguDataProvider.MAGU_DATA).ifPresent(data -> {
            if (!data.hasFruit()) return;
            int castT = data.getDomainCastTicks();
            if (castT > 0) {
                if (castT <= 20) event.setFOV(event.getFOV() - (castT / 20.0) * 10.0);
                else event.setFOV(event.getFOV() + ((castT - 20) / 12.0) * 16.0);
            } else if (data.isSurgeActive()) event.setFOV(event.getFOV() + 10.0);
            else if (data.getHoundPhase() >= 1 || data.getMeigoPhase() == 2) event.setFOV(event.getFOV() + 14.0);
        });
    }

    @SubscribeEvent
    public static void onRenderLevelStage(RenderLevelStageEvent event) {
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            renderDamagePopups(event);
            return;
        }
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;

        PoseStack ps = event.getPoseStack();
        Vec3 cam = event.getCamera().getPosition();
        float pt = event.getPartialTick();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();

        ps.pushPose();
        ps.translate(-cam.x, -cam.y, -cam.z);

        // 1. VFX gan voi tung Player
        for (Player p : mc.level.players()) {
            p.getCapability(MaguDataProvider.MAGU_DATA).ifPresent(data -> {
                if (!data.hasFruit()) return;
                Vec3 pPos = p.getPosition(pt);
                float time = p.tickCount + pt;
                Vec3 look = p.getViewVector(pt);
                Vec3 right = look.cross(new Vec3(0, 1, 0));
                if (right.lengthSqr() < 1e-4) right = new Vec3(1, 0, 0);
                right = right.normalize();

                // [F] Magma Surge: Cot xoai phan luc dung nham soi 3D duoi that lung
                if (data.isSurgeActive()) {
                    ps.pushPose();
                    ps.translate(pPos.x, pPos.y, pPos.z);
                    MaguProceduralMeshes.renderMagmaJetVortex(ps, buffers, time);
                    ps.popPose();
                }

                // [Z] Hold Dai Funka: Tay phai phong cuc dai thanh Nam Dam Dung Nham Khong Lo
                if (data.getChargingSkill() == IMaguData.CHARGE_Z && data.getChargeTicks() >= 4) {
                    float grow = Mth.clamp((data.getChargeTicks() + pt) / MaguSkillManager.Z_MAX_CHARGE, 0.25F, 1.0F);
                    Vec3 fistPos = pPos.add(0, p.getEyeHeight() - 0.25, 0).add(right.scale(0.55)).add(look.scale(0.95));
                    ps.pushPose();
                    ps.translate(fistPos.x, fistPos.y, fistPos.z);
                    MaguProceduralMeshes.orientPoseAlong(ps, look);
                    MaguProceduralMeshes.renderMagmaFist(ps, buffers, 0.56F + grow * 0.68F, time, 0.96F);
                    ps.popPose();
                }

                // [C] Hold Inugami Guren: Dau Cho Soi Dia Nguc KHONG LO (3.2x -> 3.85x) boc nua than truoc
                int hPhase = data.getHoundPhase();
                if (hPhase >= 1 && hPhase <= 3) {
                    float houndScale = (hPhase == 3)
                            ? 3.25F + 0.65F * Mth.clamp((data.getHoundTicks() - 52 + pt) / 13.0F, 0.0F, 1.0F)
                            : 3.15F;
                    Vec3 headPos = pPos.add(0, 1.55, 0).add(look.scale(2.15));
                    ps.pushPose();
                    ps.translate(headPos.x, headPos.y, headPos.z);
                    MaguProceduralMeshes.orientPoseAlong(ps, look);
                    MaguProceduralMeshes.renderMagmaHoundHead(ps, buffers, houndScale, time, 0.97F);
                    ps.popPose();
                    // Pha 3 khi Core Heat 100%: set Haki Ba Vuong den-do nhay lach tach quanh ham soi truoc khi no!
                    if (hPhase == 3 && data.getCoreHeat() >= 100.0F) {
                        MaguProceduralMeshes.renderMeigoHandHaki(ps, buffers, headPos.add(look.scale(1.8)), time);
                    }
                }

                // [G] Meigo Pha 1 & 2: Vuot dung nham sieu nhiet + set Haki Ba Vuong den-do tuong phan cao quanh tay phai
                if (data.getMeigoPhase() == 1 || data.getMeigoPhase() == 2) {
                    Vec3 clawPos = pPos.add(0, p.getEyeHeight() - 0.2, 0).add(right.scale(0.52)).add(look.scale(0.95));
                    MaguProceduralMeshes.renderMeigoHandHaki(ps, buffers, clawPos, time);
                }

                // [Passive] Logia Elemental Reflex Flash: Chop lop dung nham soi quanh than
                if (data.getReflexFlashTicks() > 0) {
                    float a = Mth.clamp((data.getReflexFlashTicks() - pt) / 12.0F, 0.0F, 1.0F);
                    ps.pushPose();
                    ps.translate(pPos.x, pPos.y + 1.0, pPos.z);
                    ps.scale(0.85F + (1.0F - a) * 0.45F, 1.15F, 0.85F + (1.0F - a) * 0.45F);
                    MaguProceduralMeshes.renderSphere(ps, MaguProceduralMeshes.translucent(buffers),
                            1.0F, 10, 14, 1.0F, 0.35F, 0.02F, a * 0.75F, LightTexture.FULL_BRIGHT);
                    ps.popPose();
                }

                // [R] Punk Hazard Pha Gong Tu Luc & Dam Dat: 2 Nam Dam Dung Nham + Cot Aura + Vong Thuc Tinh + Set Haki
                if (data.getDomainCastTicks() > 0) {
                    float castProg = Mth.clamp((data.getDomainCastTicks() + pt) / (float) MaguSkillManager.DOMAIN_CAST_DURATION, 0.0F, 1.0F);
                    Vec3 gCenter = new Vec3(data.getDomainX(), data.getDomainY(), data.getDomainZ());
                    MaguProceduralMeshes.renderUltimateChargeAura(ps, buffers, pPos, gCenter, look, castProg, time);
                }

                // [R] Punk Hazard Molten Domain: Lop da bazan nut mach dung nham bam dia hinh ban kinh 24 block
                if (data.getDomainTicks() > 0) {
                    Vec3 dCenter = new Vec3(data.getDomainX(), data.getDomainY(), data.getDomainZ());
                    float prog = Mth.clamp(data.getDomainTicks() / (float) MaguSkillManager.DOMAIN_DURATION, 0.0F, 1.0F);
                    float cool = (data.getDomainPullTicks() > 0) ? 0.0F : (prog > 0.88F ? (prog - 0.88F) / 0.12F : 0.0F);
                    ps.pushPose();
                    ps.translate(dCenter.x, dCenter.y, dCenter.z);
                    MaguProceduralMeshes.renderTerrainMagmaDisc(ps, buffers, mc.level, dCenter, 23.5F, cool, time, 8, 36, true);
                    ps.popPose();
                }

                // [R] Punk Hazard Pha Hut Xoay Ke Dich Vao Tam Truoc Khi Phat No Xoay Lua!
                if (data.getDomainPullTicks() > 0) {
                    Vec3 dCenter = new Vec3(data.getDomainX(), data.getDomainY(), data.getDomainZ());
                    float pullProg = Mth.clamp((data.getDomainPullTicks() + pt) / (float) MaguSkillManager.DOMAIN_PULL_DURATION, 0.0F, 1.0F);
                    MaguProceduralMeshes.renderDomainPullVortex(ps, buffers, dCenter, pullProg, time);
                }
            });
        }

        // 2. Render cac WorldBurst tuc thi
        for (MaguClientVfxState.WorldBurst b : MaguClientVfxState.ACTIVE_BURSTS) {
            float prog = Mth.clamp((b.age + pt) / b.maxAge, 0.0F, 1.0F);
            float fade = 1.0F - prog;

            switch (b.type) {
                case MaguEffectS2C.FX_CONQUEROR_HAKI ->
                        MaguProceduralMeshes.renderConquerorHakiBurst(ps, buffers, b.pos, b.scale, prog, b.seed);
                case MaguEffectS2C.FX_MAGMA_EXPLOSION ->
                        MaguProceduralMeshes.renderMagmaExplosionBurst(ps, buffers, b.pos, b.scale, prog, b.age + pt);
                case MaguEffectS2C.FX_WARNING_RING -> {
                    ps.pushPose();
                    ps.translate(b.pos.x, b.pos.y + 0.06, b.pos.z);
                    MaguProceduralMeshes.renderCylinderY(ps, MaguProceduralMeshes.translucent(buffers),
                            0.0F, 0.16F, b.scale * (0.6F + prog * 0.4F), b.scale * (0.6F + prog * 0.4F),
                            22, 1.0F, 0.14F, 0.02F, fade * 0.85F);
                    ps.popPose();
                }
                case MaguEffectS2C.FX_MELEE_ARC -> {
                    ps.pushPose();
                    ps.translate(b.pos.x, b.pos.y, b.pos.z);
                    ps.mulPose(Axis.YP.rotationDegrees(-b.yaw));
                    MaguProceduralMeshes.renderBox(ps, MaguProceduralMeshes.translucent(buffers),
                            b.scale, 0.16F, 0.75F, 1.0F, 0.36F, 0.04F, fade * 0.85F, LightTexture.FULL_BRIGHT);
                    ps.popPose();
                }
                default -> {}
            }
        }

        ps.popPose();
        buffers.endBatch();
    }

    /**
     * Render cac so sat thuong noi 3D (Damage Pop-up) luon huong ve camera va noi bat tren nen VFX lua:
     *  - Pop-in phong to nay nhe o 4 tick dau, bay vong cung len tren va mo dan cuoi vong doi.
     *  - Phan mau ro rang theo cap sat thuong: Thuong (cam vang), Nang (vang ruc), Chi mang/Haki (do mau + !), Dot chay (cam do).
     */
    private static void renderDamagePopups(RenderLevelStageEvent event) {
        if (MaguClientVfxState.DAMAGE_POPUPS.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;

        PoseStack ps = event.getPoseStack();
        Vec3 cam = event.getCamera().getPosition();
        float pt = event.getPartialTick();
        Font font = mc.font;
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();

        for (MaguClientVfxState.DamagePopup p : MaguClientVfxState.DAMAGE_POPUPS) {
            float age = p.age + pt;
            float prog = Mth.clamp(age / p.maxAge, 0.0F, 1.0F);
            float alphaF = prog > 0.65F ? Mth.clamp((1.0F - prog) / 0.35F, 0.0F, 1.0F) : 1.0F;
            int alphaInt = (int) (alphaF * 255.0F);
            if (alphaInt <= 6) continue; // Tranh bug Minecraft Font ve alpha 0..3 thanh 255

            double rx = Mth.lerp(pt, p.prevX, p.x) - cam.x;
            double ry = Mth.lerp(pt, p.prevY, p.y) - cam.y;
            double rz = Mth.lerp(pt, p.prevZ, p.z) - cam.z;
            double dist = Math.sqrt(rx * rx + ry * ry + rz * rz);
            if (dist > 52.0) continue;

            // Hieu ung nay pop-in nhanh (phong 1.45x roi on dinh 1.0x)
            float bounce = age < 4.0F
                    ? Mth.lerp(age / 4.0F, 0.45F, 1.42F)
                    : (age < 8.0F ? Mth.lerp((age - 4.0F) / 4.0F, 1.42F, 1.0F) : 1.0F);

            float baseScale = switch (p.style) {
                case MaguDamageNumberS2C.STYLE_CRITICAL_HAKI -> 0.048F;
                case MaguDamageNumberS2C.STYLE_HEAVY -> 0.038F;
                case MaguDamageNumberS2C.STYLE_BURN_DOT -> 0.026F;
                default -> 0.032F;
            };
            // Tu dong phong nhe theo khoang cach de nhin ro o tam xa (nhu [Z] Dai Funka, [V] Ryusei Kazan)
            float distBoost = (float) Mth.clamp(0.85 + dist * 0.045, 0.85, 2.25);
            float finalScale = baseScale * bounce * distBoost;

            int rgb = switch (p.style) {
                case MaguDamageNumberS2C.STYLE_CRITICAL_HAKI -> 0xFF2236; // Do mau Haki Ba Vuong ruc
                case MaguDamageNumberS2C.STYLE_HEAVY -> 0xFFD94A;         // Vang nhung nham ruc
                case MaguDamageNumberS2C.STYLE_BURN_DOT -> 0xFF6B2B;      // Cam do dot chay
                default -> 0xFFAE42;                                      // Cam vang sang
            };
            int textColor = (alphaInt << 24) | rgb;
            int bgAlpha = (int) (alphaF * 110.0F);
            int bgColor = (bgAlpha << 24) | 0x160504;

            ps.pushPose();
            ps.translate(rx, ry, rz);
            ps.mulPose(mc.getEntityRenderDispatcher().cameraOrientation());
            ps.scale(-finalScale, -finalScale, finalScale);

            float halfW = font.width(p.text) / 2.0F;
            font.drawInBatch(p.text, -halfW, -4.0F, textColor, true, ps.last().pose(),
                    buffers, Font.DisplayMode.SEE_THROUGH, bgColor, LightTexture.FULL_BRIGHT);
            ps.popPose();
        }
        buffers.endBatch();
    }
}
