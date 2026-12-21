package com.magufruit.client;

import com.gurafruit.capability.GuraDataProvider;
import com.gurafruit.capability.IGuraData;
import com.gurafruit.client.GuraClientVfxState;
import com.gurafruit.client.render.GuraProceduralMeshes;
import com.gurafruit.network.GuraEffectS2C;
import com.gurafruit.network.GuraInputC2S;
import com.gurafruit.registry.GuraItems;
import com.gurafruit.skill.GuraSkillManager;
import com.magufruit.MaguFruitMod;
import com.magufruit.capability.IMaguData;
import com.magufruit.capability.MaguDataProvider;
import com.magufruit.client.render.MaguProceduralMeshes;
import com.magufruit.config.MaguConfig;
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
 * Bo xu ly Client Events thong nhat cho ca Magu Magu no Mi & Gura Gura no Mi (Dist.CLIENT only).
 */
@Mod.EventBusSubscriber(modid = MaguFruitMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class MaguClientEvents {
    private static boolean prevMaguZ = false;
    private static boolean prevMaguC = false;
    private static boolean prevGuraZ = false;
    private static boolean prevJumpDown = false;

    private MaguClientEvents() {}

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        MaguClientVfxState.tick();
        GuraClientVfxState.tick();

        if (mc.player == null || mc.screen != null) return;

        // Phim [K]: Mo Bang Dieu Khien Thong Nhat bat cu luc nao
        while (MaguClientRegistry.KEY_CONFIG.consumeClick()) {
            MaguNetwork.sendToServer(new RequestOpenConfigC2S());
        }

        boolean hasMagu = mc.player.getCapability(MaguDataProvider.MAGU_DATA).map(IMaguData::hasFruit).orElse(false);
        boolean hasGura = mc.player.getCapability(GuraDataProvider.GURA_DATA).map(IGuraData::hasFruit).orElse(false);

        if (hasMagu) {
            prevGuraZ = false;
            boolean zDown = MaguClientRegistry.KEY_Z.isDown();
            if (zDown && !prevMaguZ) MaguNetwork.sendToServer(new MaguInputC2S(MaguInputC2S.ACTION_Z_PRESS));
            else if (!zDown && prevMaguZ) MaguNetwork.sendToServer(new MaguInputC2S(MaguInputC2S.ACTION_Z_RELEASE));
            prevMaguZ = zDown;

            boolean cDown = MaguClientRegistry.KEY_C.isDown();
            if (cDown && !prevMaguC) MaguNetwork.sendToServer(new MaguInputC2S(MaguInputC2S.ACTION_C_PRESS));
            else if (!cDown && prevMaguC) MaguNetwork.sendToServer(new MaguInputC2S(MaguInputC2S.ACTION_C_RELEASE));
            prevMaguC = cDown;

            while (MaguClientRegistry.KEY_X.consumeClick()) MaguNetwork.sendToServer(new MaguInputC2S(MaguInputC2S.ACTION_X_PRESS));
            while (MaguClientRegistry.KEY_G.consumeClick()) MaguNetwork.sendToServer(new MaguInputC2S(MaguInputC2S.ACTION_G_PRESS));
            while (MaguClientRegistry.KEY_V.consumeClick()) MaguNetwork.sendToServer(new MaguInputC2S(MaguInputC2S.ACTION_V_PRESS));
            while (MaguClientRegistry.KEY_R.consumeClick()) MaguNetwork.sendToServer(new MaguInputC2S(MaguInputC2S.ACTION_R_PRESS));
            while (MaguClientRegistry.KEY_F.consumeClick()) MaguNetwork.sendToServer(new MaguInputC2S(MaguInputC2S.ACTION_F_TOGGLE));
        } else if (hasGura) {
            prevMaguZ = false;
            prevMaguC = false;
            boolean zDown = MaguClientRegistry.KEY_Z.isDown();
            if (zDown && !prevGuraZ) MaguNetwork.sendToServer(new GuraInputC2S(GuraInputC2S.ACTION_Z_PRESS));
            else if (!zDown && prevGuraZ) MaguNetwork.sendToServer(new GuraInputC2S(GuraInputC2S.ACTION_Z_RELEASE));
            prevGuraZ = zDown;

            while (MaguClientRegistry.KEY_X.consumeClick()) MaguNetwork.sendToServer(new GuraInputC2S(GuraInputC2S.ACTION_X_PRESS));
            while (MaguClientRegistry.KEY_C.consumeClick()) MaguNetwork.sendToServer(new GuraInputC2S(GuraInputC2S.ACTION_C_PRESS));
            while (MaguClientRegistry.KEY_G.consumeClick()) MaguNetwork.sendToServer(new GuraInputC2S(GuraInputC2S.ACTION_G_PRESS));
            while (MaguClientRegistry.KEY_V.consumeClick()) MaguNetwork.sendToServer(new GuraInputC2S(GuraInputC2S.ACTION_V_PRESS));
            while (MaguClientRegistry.KEY_R.consumeClick()) MaguNetwork.sendToServer(new GuraInputC2S(GuraInputC2S.ACTION_R_PRESS));
            while (MaguClientRegistry.KEY_F.consumeClick()) MaguNetwork.sendToServer(new GuraInputC2S(GuraInputC2S.ACTION_F_TOGGLE));

            // [F] Air Shatter Hop: Bam Space tren khong khi dang bat Tremor Surge!
            boolean jumpNow = mc.options.keyJump.isDown();
            if (jumpNow && !prevJumpDown && !mc.player.onGround()) {
                boolean surging = mc.player.getCapability(GuraDataProvider.GURA_DATA).map(IGuraData::isSurgeActive).orElse(false);
                if (surging) {
                    MaguNetwork.sendToServer(new GuraInputC2S(GuraInputC2S.ACTION_F_AIR_HOP));
                }
            }
            prevJumpDown = jumpNow;
        } else {
            prevMaguZ = false;
            prevMaguC = false;
            prevGuraZ = false;
            prevJumpDown = false;
        }
    }

    /**
     * [M1] Chuot trai:
     *  - Magu: khi tay khong.
     *  - Gura: khi tay khong HOAC khi dang cam Dai Dao Murakumogiri!
     */
    @SubscribeEvent
    public static void onAttackClick(InputEvent.InteractionKeyMappingTriggered event) {
        if (!event.isAttack()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.screen != null) return;

        boolean hasMagu = mc.player.getCapability(MaguDataProvider.MAGU_DATA).map(IMaguData::hasFruit).orElse(false);
        if (hasMagu && mc.player.getMainHandItem().isEmpty()) {
            MaguNetwork.sendToServer(new MaguInputC2S(MaguInputC2S.ACTION_M1));
            event.setCanceled(true);
            event.setSwingHand(true);
            return;
        }

        boolean hasGura = mc.player.getCapability(GuraDataProvider.GURA_DATA).map(IGuraData::hasFruit).orElse(false);
        if (hasGura && (mc.player.getMainHandItem().isEmpty() || mc.player.getMainHandItem().is(GuraItems.MURAKUMOGIRI.get()))) {
            MaguNetwork.sendToServer(new GuraInputC2S(GuraInputC2S.ACTION_M1));
            event.setCanceled(true);
            event.setSwingHand(true);
        }
    }

    @SubscribeEvent
    public static void onMovementInput(MovementInputUpdateEvent event) {
        Player player = event.getEntity();
        boolean maguLock = player.getCapability(MaguDataProvider.MAGU_DATA)
                .map(d -> d.hasFruit() && d.getDomainCastTicks() > 0).orElse(false);
        boolean guraLock = player.getCapability(GuraDataProvider.GURA_DATA)
                .map(d -> d.hasFruit() && d.getShimaCastTicks() > 0).orElse(false);
        if (maguLock || guraLock) {
            event.getInput().forwardImpulse = 0.0F;
            event.getInput().leftImpulse = 0.0F;
            event.getInput().jumping = false;
            event.getInput().shiftKeyDown = false;
        }
    }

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
        float cfgScale = MaguConfig.getCameraShakeScale();
        if (cfgScale <= 0.01F) return;

        // 1) Camera Shake chung cho Magu & Gura
        if (MaguClientVfxState.shakeTicks > 0 && MaguClientVfxState.shakeIntensity > 0.01F) {
            float decay = MaguClientVfxState.shakeTicks / (float) MaguClientVfxState.shakeMaxTicks;
            float amp = MaguClientVfxState.shakeIntensity * decay * cfgScale;
            double time = (System.nanoTime() * 1e-9) * 58.0;
            event.setYaw(event.getYaw() + (float) (Math.sin(time) * amp * 2.3));
            event.setPitch(event.getPitch() + (float) (Math.cos(time * 1.3) * amp * 1.8));
            event.setRoll(event.getRoll() + (float) (Math.sin(time * 1.7) * amp * 2.5));
        }

        // 2) World Tilt Camera Roll (+-14 do) cho Ultimate [R] Shima Yurashi!
        if (GuraClientVfxState.worldTiltTicks > 0) {
            float p = 1.0F - (GuraClientVfxState.worldTiltTicks / (float) Math.max(1, GuraClientVfxState.worldTiltTotal));
            float rollWave = Mth.sin(p * (float) Math.PI) * GuraClientVfxState.worldTiltMaxDeg * cfgScale;
            event.setRoll(event.getRoll() + rollWave);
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
        mc.player.getCapability(GuraDataProvider.GURA_DATA).ifPresent(g -> {
            if (!g.hasFruit()) return;
            int sc = g.getShimaCastTicks();
            if (sc > 0) {
                if (sc <= 20) event.setFOV(event.getFOV() - (sc / 20.0) * 10.0);
                else event.setFOV(event.getFOV() + ((sc - 20) / 14.0) * 16.0);
            } else if (g.isSurgeActive()) event.setFOV(event.getFOV() + 11.0);
            else if (g.getKabutoPhase() == 1) event.setFOV(event.getFOV() + 14.0);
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

        // 1. RENDER PLAYER-BOUND VFX FOR BOTH MAGU & GURA
        for (Player p : mc.level.players()) {
            Vec3 pPos = p.getPosition(pt);
            float time = p.tickCount + pt;
            Vec3 look = p.getViewVector(pt);
            Vec3 right = look.cross(new Vec3(0, 1, 0));
            if (right.lengthSqr() < 1e-4) right = new Vec3(1, 0, 0);
            right = right.normalize();

            // --- MAGU PLAYER VFX ---
            Vec3 finalRight = right;
            p.getCapability(MaguDataProvider.MAGU_DATA).ifPresent(data -> {
                if (!data.hasFruit()) return;

                if (data.isSurgeActive()) {
                    ps.pushPose();
                    ps.translate(pPos.x, pPos.y, pPos.z);
                    MaguProceduralMeshes.renderMagmaJetVortex(ps, buffers, time);
                    ps.popPose();
                }
                if (data.getChargingSkill() == IMaguData.CHARGE_Z && data.getChargeTicks() >= 4) {
                    float grow = Mth.clamp((data.getChargeTicks() + pt) / MaguSkillManager.Z_MAX_CHARGE, 0.25F, 1.0F);
                    Vec3 fistPos = pPos.add(0, p.getEyeHeight() - 0.25, 0).add(finalRight.scale(0.55)).add(look.scale(0.95));
                    ps.pushPose();
                    ps.translate(fistPos.x, fistPos.y, fistPos.z);
                    MaguProceduralMeshes.orientPoseAlong(ps, look);
                    MaguProceduralMeshes.renderMagmaFist(ps, buffers, 0.56F + grow * 0.68F, time, 0.96F);
                    ps.popPose();
                }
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
                    if (hPhase == 3 && data.getCoreHeat() >= 100.0F) {
                        MaguProceduralMeshes.renderMeigoHandHaki(ps, buffers, headPos.add(look.scale(1.8)), time);
                    }
                }
                if (data.getMeigoPhase() == 1 || data.getMeigoPhase() == 2) {
                    Vec3 clawPos = pPos.add(0, p.getEyeHeight() - 0.2, 0).add(finalRight.scale(0.52)).add(look.scale(0.95));
                    MaguProceduralMeshes.renderMeigoHandHaki(ps, buffers, clawPos, time);
                }
                if (data.getReflexFlashTicks() > 0) {
                    float a = Mth.clamp((data.getReflexFlashTicks() - pt) / 12.0F, 0.0F, 1.0F);
                    ps.pushPose();
                    ps.translate(pPos.x, pPos.y + 1.0, pPos.z);
                    ps.scale(0.85F + (1.0F - a) * 0.45F, 1.15F, 0.85F + (1.0F - a) * 0.45F);
                    MaguProceduralMeshes.renderSphere(ps, MaguProceduralMeshes.translucent(buffers),
                            1.0F, 10, 14, 1.0F, 0.35F, 0.02F, a * 0.75F, LightTexture.FULL_BRIGHT);
                    ps.popPose();
                }
                if (data.getDomainCastTicks() > 0) {
                    float castProg = Mth.clamp((data.getDomainCastTicks() + pt) / (float) MaguSkillManager.DOMAIN_CAST_DURATION, 0.0F, 1.0F);
                    Vec3 gCenter = new Vec3(data.getDomainX(), data.getDomainY(), data.getDomainZ());
                    MaguProceduralMeshes.renderUltimateChargeAura(ps, buffers, pPos, gCenter, look, castProg, time);
                }
                if (data.getDomainTicks() > 0) {
                    Vec3 dCenter = new Vec3(data.getDomainX(), data.getDomainY(), data.getDomainZ());
                    float prog = Mth.clamp(data.getDomainTicks() / (float) MaguSkillManager.DOMAIN_DURATION, 0.0F, 1.0F);
                    float cool = (data.getDomainPullTicks() > 0) ? 0.0F : (prog > 0.88F ? (prog - 0.88F) / 0.12F : 0.0F);
                    ps.pushPose();
                    ps.translate(dCenter.x, dCenter.y, dCenter.z);
                    MaguProceduralMeshes.renderTerrainMagmaDisc(ps, buffers, mc.level, dCenter, 23.5F, cool, time, 8, 36, true);
                    ps.popPose();
                }
                if (data.getDomainPullTicks() > 0) {
                    Vec3 dCenter = new Vec3(data.getDomainX(), data.getDomainY(), data.getDomainZ());
                    float pullProg = Mth.clamp((data.getDomainPullTicks() + pt) / (float) MaguSkillManager.DOMAIN_PULL_DURATION, 0.0F, 1.0F);
                    MaguProceduralMeshes.renderDomainPullVortex(ps, buffers, dCenter, pullProg, time);
                }
            });

            // --- GURA PLAYER VFX ---
            p.getCapability(GuraDataProvider.GURA_DATA).ifPresent(g -> {
                if (!g.hasFruit()) return;

                // [F] Tremor Surge & Yonko Super Armor: QuakeAuraRenderer (mang chan dong kinh nut!)
                if (g.isSurgeActive() || g.hasSuperArmor()) {
                    GuraProceduralMeshes.renderQuakeAura(ps, buffers, pPos, time, g.isSurgeActive());
                }

                // Khi cam Murakumogiri: boc mang chan dong trang-xanh phat sang doc luoi dao!
                if (p.getMainHandItem().is(GuraItems.MURAKUMOGIRI.get())) {
                    Vec3 bladeTip = pPos.add(0, p.getEyeHeight() + 0.15, 0).add(finalRight.scale(0.55)).add(look.scale(1.15));
                    ps.pushPose();
                    ps.translate(bladeTip.x, bladeTip.y, bladeTip.z);
                    GuraProceduralMeshes.renderQuakeSphere(ps, buffers, 0.42F, time, 0.72F);
                    ps.popPose();
                }

                // [Z] Hold Kaishin: Qua Cau Chan Dong 3 lop nen chat quanh nam dam tay phai
                if (g.getChargingSkill() == IGuraData.CHARGE_Z) {
                    float ratio = Mth.clamp((g.getChargeTicks() + pt) / (float) GuraSkillManager.Z_MAX_CHARGE, 0.2F, 1.0F);
                    Vec3 handPos = pPos.add(0, p.getEyeHeight() - 0.22, 0).add(finalRight.scale(0.62)).add(look.scale(0.45));
                    ps.pushPose();
                    ps.translate(handPos.x, handPos.y, handPos.z);
                    GuraProceduralMeshes.renderQuakeSphere(ps, buffers, 0.48F + ratio * 0.58F, time, 0.94F);
                    ps.popPose();
                }

                // [C] Kabutowari: Qua Cau Chan Dong Khong Lo 2.2b -> 3.5b tren tay phai & quanh muc tieu!
                if (g.getKabutoPhase() == 1 || g.getKabutoPhase() == 2) {
                    float rad;
                    if (g.getKabutoPhase() == 1) {
                        rad = 1.15F; // duong kinh ~2.3 block
                    } else {
                        float swell = Mth.clamp((g.getKabutoTicks() - 21 + pt) / 14.0F, 0.0F, 1.0F);
                        rad = 1.25F + swell * 0.60F; // phong len duong kinh ~3.7 block!
                    }
                    Vec3 orbPos = pPos.add(0, g.getKabutoTicks() > 21 ? 0.65 : 1.15, 0).add(look.scale(1.85));
                    ps.pushPose();
                    ps.translate(orbPos.x, orbPos.y, orbPos.z);
                    GuraProceduralMeshes.renderQuakeSphere(ps, buffers, rad, time * 1.4F, 0.96F);
                    ps.popPose();
                }

                // [G] Tenchi Meido Pha 1: Ao anh Murakumogiri (neu tay khong) + Quake Sphere + Set Haki den-do!
                if (g.getMeidoPhase() == 1) {
                    Vec3 weaponPos = pPos.add(0, p.getEyeHeight() + 0.35, 0).add(finalRight.scale(0.55));
                    if (!p.getMainHandItem().is(GuraItems.MURAKUMOGIRI.get())) {
                        ps.pushPose();
                        ps.translate(weaponPos.x, weaponPos.y, weaponPos.z);
                        ps.mulPose(Axis.YP.rotationDegrees(-p.getYRot()));
                        GuraProceduralMeshes.renderPhantomMurakumogiri(ps, buffers, time);
                        ps.popPose();
                    }
                    MaguProceduralMeshes.renderMeigoHandHaki(ps, buffers, weaponPos.add(0, 0.85, 0), time * 1.3F);
                }

                // [R] Shima Yurashi Pha 1: 2 Qua Cau Chan Dong 2 ben tay nam keo khong gian + Set Haki den-do!
                if (g.getShimaCastTicks() > 0) {
                    float cp = Mth.clamp((g.getShimaCastTicks() + pt) / (float) GuraSkillManager.SHIMA_CAST_TICKS, 0.0F, 1.0F);
                    for (int s = -1; s <= 1; s += 2) {
                        Vec3 gripPos = pPos.add(finalRight.scale(s * (1.15 + cp * 0.35))).add(0, 1.35 + (cp > 0.55F ? s * 0.45 : 0), 0);
                        ps.pushPose();
                        ps.translate(gripPos.x, gripPos.y, gripPos.z);
                        GuraProceduralMeshes.renderQuakeSphere(ps, buffers, 0.68F + cp * 0.35F, time * 1.5F, 0.95F);
                        ps.popPose();
                    }
                    MaguProceduralMeshes.renderMeigoHandHaki(ps, buffers, pPos.add(0, 1.3, 0), time * 1.5F);
                }

                // [R] Shima Yurashi Pha 3: Tectonic Collapse Pull Vortex!
                if (g.getShimaPullTicks() > 0 || g.getShimaSilenceTicks() > 0) {
                    Vec3 sCenter = new Vec3(g.getShimaX(), g.getShimaY(), g.getShimaZ());
                    float pp = g.getShimaSilenceTicks() > 0 ? 1.0F
                            : Mth.clamp((g.getShimaPullTicks() + pt) / (float) GuraSkillManager.SHIMA_PULL_TICKS, 0.0F, 1.0F);
                    GuraProceduralMeshes.renderShimaPullVortex(ps, buffers, sCenter, pp, time);
                }
            });
        }

        // 2. RENDER MAGU WORLD BURSTS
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

        // 3. RENDER GURA WORLD BURSTS (ZERO STAR SHAPES!)
        for (GuraClientVfxState.GuraBurst b : GuraClientVfxState.ACTIVE_BURSTS) {
            float prog = Mth.clamp((b.age + pt) / b.maxAge, 0.0F, 1.0F);
            float fade = 1.0F - prog;
            switch (b.type) {
                case GuraEffectS2C.FX_QUAKE_RING -> {
                    float r = b.scale * (0.22F + prog * 0.88F);
                    GuraProceduralMeshes.renderSmoothCircularShockwave(ps, buffers, b.pos, r, fade * 0.92F, 0.86F, 0.98F, 1.0F);
                }
                case GuraEffectS2C.FX_GLASS_SHATTER ->
                        GuraProceduralMeshes.renderGlassShards(ps, buffers, b.pos, b.scale, prog, b.seed);
                case GuraEffectS2C.FX_CONQUEROR_HAKI ->
                        GuraProceduralMeshes.renderGuraConquerorHaki(ps, buffers, b.pos, b.scale, prog, b.seed);
                case GuraEffectS2C.FX_BLADE_ARC -> {
                    ps.pushPose();
                    ps.translate(b.pos.x, b.pos.y, b.pos.z);
                    ps.mulPose(Axis.YP.rotationDegrees(-b.yaw));
                    MaguProceduralMeshes.renderBox(ps, GuraProceduralMeshes.glow(buffers, GuraProceduralMeshes.TEX_QUAKE_WAVE),
                            b.scale, 0.16F, 0.95F, 0.78F, 0.96F, 1.0F, fade * 0.92F, LightTexture.FULL_BRIGHT);
                    ps.popPose();
                }
                case GuraEffectS2C.FX_WATER_COLLISION -> {
                    // Cot nuoc & bot song 20 block khi 2 Dai Song Than dap vao nhau [V]!
                    float h = 21.0F * Mth.sin(Math.min(1.0F, prog * 1.15F) * (float) (Math.PI * 0.65));
                    float rad = b.scale * (0.35F + prog * 0.55F);
                    ps.pushPose();
                    ps.translate(b.pos.x, b.pos.y, b.pos.z);
                    MaguProceduralMeshes.renderScrollingCylinderY(ps, GuraProceduralMeshes.trans(buffers, GuraProceduralMeshes.TEX_TSUNAMI_WATER),
                            0.0F, h, rad * 0.65F, rad * 0.95F, 18, 0.85F, 0.96F, 1.0F, fade * 0.86F, -(b.age + pt) * 0.12F, 2.0F);
                    MaguProceduralMeshes.renderScrollingCylinderY(ps, GuraProceduralMeshes.glow(buffers, GuraProceduralMeshes.TEX_TSUNAMI_FOAM),
                            0.0F, h * 1.08F, rad * 0.82F, rad * 1.25F, 18, 0.96F, 1.0F, 1.0F, fade * 0.82F, -(b.age + pt) * 0.16F, 2.2F);
                    ps.popPose();
                }
                default -> {}
            }
        }

        ps.popPose();
        buffers.endBatch();
    }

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
            if (alphaInt <= 6) continue;

            double rx = Mth.lerp(pt, p.prevX, p.x) - cam.x;
            double ry = Mth.lerp(pt, p.prevY, p.y) - cam.y;
            double rz = Mth.lerp(pt, p.prevZ, p.z) - cam.z;
            double dist = Math.sqrt(rx * rx + ry * ry + rz * rz);
            if (dist > 56.0) continue;

            float bounce = age < 4.0F
                    ? Mth.lerp(age / 4.0F, 0.45F, 1.42F)
                    : (age < 8.0F ? Mth.lerp((age - 4.0F) / 4.0F, 1.42F, 1.0F) : 1.0F);

            float baseScale = switch (p.style) {
                case MaguDamageNumberS2C.STYLE_CRITICAL_HAKI -> 0.048F;
                case MaguDamageNumberS2C.STYLE_HEAVY -> 0.038F;
                case MaguDamageNumberS2C.STYLE_BURN_DOT -> 0.026F;
                default -> 0.032F;
            };
            float distBoost = (float) Mth.clamp(0.85 + dist * 0.045, 0.85, 2.25);
            float finalScale = baseScale * bounce * distBoost;

            int rgb = switch (p.style) {
                case MaguDamageNumberS2C.STYLE_CRITICAL_HAKI -> 0xFF2236;
                case MaguDamageNumberS2C.STYLE_HEAVY -> 0xFFD94A;
                case MaguDamageNumberS2C.STYLE_BURN_DOT -> 0xFF6B2B;
                default -> 0xFFAE42;
            };
            int textColor = (alphaInt << 24) | rgb;
            int bgColor = ((int) (alphaF * 110.0F) << 24) | 0x10080C;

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
