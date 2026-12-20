package com.magufruit.client.render;

import com.magufruit.MaguFruitMod;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.Random;

/**
 * Thu vien Custom 3D Procedural Mesh & Conqueror's Haki Renderer cho Magu Magu no Mi:
 *  1. MagmaFistMesh            : Nam dam dung nham da giac go ghe 3 lop (#FFF3B0 -> #FF5400 -> vo da bazan #1A1412) + giot ri.
 *  2. MagmaHoundHeadMesh       : Dau Cho Soi Dung Nham sac net (mom dai, tai nhon, mat vang trang #FFF8D6, rang nanh cam-do #FF2E00).
 *  3. ConquerorHakiBurstRenderer: Loi sang trang-xanh lo (#E6FFFF/#9DF9FF), 20 tia set uon roi loi den (#070308) vien do mau (#FF002B),
 *                                 2 vong cung set den-do va 4 vong song ap luc mat dat rach xe trang-xanh lo (#E0FFFF).
 *  4. Terrain-Conforming Magma Puddle & Molten Domain (raycast tung dinh bam sat doc dia hinh, tu nguoi xam).
 *  5. Spiraling Volcanic Pillar, Mini Volcano Cone & Magma Surge Jet Vortex.
 */
public final class MaguProceduralMeshes {
    public static final ResourceLocation WHITE_TEX =
            new ResourceLocation(MaguFruitMod.MOD_ID, "textures/misc/white.png");

    private MaguProceduralMeshes() {}

    public static VertexConsumer solid(MultiBufferSource source) {
        return source.getBuffer(RenderType.entitySolid(WHITE_TEX));
    }

    public static VertexConsumer translucent(MultiBufferSource source) {
        return source.getBuffer(RenderType.entityTranslucent(WHITE_TEX));
    }

    // -------------------------------------------------------------------------
    // 1. MAGMA FIST MESH (3 lop mau #FFF3B0 -> #FF5400 -> vo da bazan den #1A1412)
    //    Mac dinh huong doc truc +Z
    // -------------------------------------------------------------------------
    public static void renderMagmaFist(PoseStack ps, MultiBufferSource buffers, float scale, float timeTicks, float alpha) {
        VertexConsumer vc = translucent(buffers);
        int light = LightTexture.FULL_BRIGHT;

        ps.pushPose();
        ps.scale(scale, scale, scale);

        // Loi sieu nhiet vang trang (#FFF3B0)
        renderBox(ps, vc, 0.95F, 0.92F, 1.55F, 1.00F, 0.95F, 0.69F, alpha, light);

        // Lop dung nham cam ruc (#FF5400) bao ngoai phan than & khop ngon tay
        ps.pushPose();
        ps.translate(0, 0, 0.35F);
        renderBox(ps, vc, 1.32F, 1.24F, 1.45F, 1.00F, 0.33F, 0.00F, alpha * 0.92F, light);
        ps.popPose();

        // 4 dot ngon tay nam dam da giac
        for (int k = 0; k < 4; k++) {
            float kx = -0.42F + k * 0.28F;
            ps.pushPose();
            ps.translate(kx, 0.08F, 1.12F);
            renderBox(ps, vc, 0.24F, 0.62F, 0.38F, 1.00F, 0.42F, 0.04F, alpha, light);
            ps.popPose();
        }
        // Ngon cai ep ngang
        ps.pushPose();
        ps.translate(-0.62F, -0.26F, 0.78F);
        ps.mulPose(Axis.ZP.rotationDegrees(25.0F));
        renderBox(ps, vc, 0.42F, 0.32F, 0.62F, 0.96F, 0.28F, 0.02F, alpha, light);
        ps.popPose();

        // Cac mang vo da bazan den nut (#1A1412) bam go ghe ben ngoai tao khe sang nham thach
        float[][] crustPlates = {
                {0.0F, 0.64F, 0.25F, 0.72F, 0.16F, 0.85F},
                {0.66F, 0.10F, 0.15F, 0.18F, 0.72F, 0.82F},
                {-0.66F, 0.15F, 0.05F, 0.18F, 0.65F, 0.78F},
                {0.05F, -0.62F, 0.20F, 0.78F, 0.16F, 0.88F},
                {0.0F, 0.20F, -0.78F, 0.88F, 0.76F, 0.26F}
        };
        for (float[] p : crustPlates) {
            ps.pushPose();
            ps.translate(p[0], p[1], p[2]);
            renderBox(ps, vc, p[3], p[4], p[5], 0.10F, 0.08F, 0.07F, alpha, light);
            ps.popPose();
        }

        // Giot nham thach ri xuong theo thoi gian thuc
        for (int i = 0; i < 3; i++) {
            float dropCycle = ((timeTicks * 0.08F + i * 0.33F) % 1.0F);
            float dx = (i - 1) * 0.38F;
            float dy = -0.65F - dropCycle * 0.85F;
            float dz = 0.2F + i * 0.25F;
            ps.pushPose();
            ps.translate(dx, dy, dz);
            renderBox(ps, vc, 0.14F, 0.26F, 0.14F, 1.0F, 0.45F, 0.02F, alpha * (1.0F - dropCycle), light);
            ps.popPose();
        }

        ps.popPose();
    }

    // -------------------------------------------------------------------------
    // 2. MAGMA HOUND HEAD MESH (Dau Cho Soi Dung Nham — [C] Inugami Guren)
    //    Mac dinh huong doc truc +Z
    // -------------------------------------------------------------------------
    public static void renderMagmaHoundHead(PoseStack ps, MultiBufferSource buffers, float scale, float timeTicks, float alpha) {
        VertexConsumer vc = translucent(buffers);
        int light = LightTexture.FULL_BRIGHT;
        float jawOpen = 14.0F + 8.0F * Mth.sin(timeTicks * 0.45F);

        ps.pushPose();
        ps.scale(scale, scale, scale);

        // Hop so soi goc canh sac net (cam-do ruc + vo da bazan tren dinh)
        renderBox(ps, vc, 1.35F, 1.15F, 1.45F, 0.96F, 0.26F, 0.02F, alpha, light);
        ps.pushPose();
        ps.translate(0, 0.56F, -0.05F);
        renderBox(ps, vc, 1.12F, 0.18F, 1.18F, 0.12F, 0.08F, 0.07F, alpha, light);
        ps.popPose();

        // Mom tren dai
        ps.pushPose();
        ps.translate(0, 0.12F, 1.12F);
        renderBox(ps, vc, 0.88F, 0.56F, 1.25F, 1.00F, 0.36F, 0.02F, alpha, light);
        // 4 rang nanh nham thach tren phat sang cam-do (#FF2E00) / vang trang
        for (int s = -1; s <= 1; s += 2) {
            ps.pushPose();
            ps.translate(s * 0.32F, -0.28F, 0.42F);
            ps.mulPose(Axis.XP.rotationDegrees(180.0F));
            renderPyramidSpike(ps, vc, 0.11F, 0.38F, 1.0F, 0.92F, 0.55F, alpha, light);
            ps.popPose();
            ps.pushPose();
            ps.translate(s * 0.34F, -0.26F, 0.05F);
            ps.mulPose(Axis.XP.rotationDegrees(180.0F));
            renderPyramidSpike(ps, vc, 0.09F, 0.30F, 1.0F, 0.18F, 0.0F, alpha, light);
            ps.popPose();
        }
        ps.popPose();

        // Ham duoi ha mo dong theo thoi gian
        ps.pushPose();
        ps.translate(0, -0.32F, 0.48F);
        ps.mulPose(Axis.XP.rotationDegrees(jawOpen));
        ps.translate(0, 0, 0.58F);
        renderBox(ps, vc, 0.78F, 0.30F, 1.15F, 0.88F, 0.18F, 0.02F, alpha, light);
        for (int s = -1; s <= 1; s += 2) {
            ps.pushPose();
            ps.translate(s * 0.28F, 0.16F, 0.38F);
            renderPyramidSpike(ps, vc, 0.10F, 0.34F, 1.0F, 0.92F, 0.58F, alpha, light);
            ps.popPose();
        }
        ps.popPose();

        // 2 Tai soi nhon hinh chop nghieng ve sau
        for (int s = -1; s <= 1; s += 2) {
            ps.pushPose();
            ps.translate(s * 0.48F, 0.55F, -0.25F);
            ps.mulPose(Axis.XP.rotationDegrees(-22.0F));
            ps.mulPose(Axis.ZP.rotationDegrees(-s * 16.0F));
            renderPyramidSpike(ps, vc, 0.24F, 0.85F, 0.16F, 0.09F, 0.08F, alpha, light);
            ps.popPose();
        }

        // Doi mat ruc vang trang sac lem (#FFF8D6)
        for (int s = -1; s <= 1; s += 2) {
            ps.pushPose();
            ps.translate(s * 0.42F, 0.24F, 0.68F);
            ps.mulPose(Axis.ZP.rotationDegrees(s * 14.0F));
            renderBox(ps, vc, 0.32F, 0.14F, 0.14F, 1.00F, 0.97F, 0.84F, alpha, light);
            ps.popPose();
        }

        // Dai nham thach chay keo duoi phia sau
        for (int t = 1; t <= 4; t++) {
            float sway = Mth.sin(timeTicks * 0.5F - t * 0.8F) * 0.18F * t;
            float w = Math.max(0.25F, 1.15F - t * 0.22F);
            ps.pushPose();
            ps.translate(sway, 0.05F * t, -0.75F - t * 0.68F);
            renderBox(ps, vc, w, w * 0.85F, 0.72F, 1.0F, 0.32F - t * 0.05F, 0.02F, alpha * (1.0F - t * 0.14F), light);
            ps.popPose();
        }

        ps.popPose();
    }

    // -------------------------------------------------------------------------
    // 3. CONQUEROR'S HAKI BURST RENDERER (Chuan Anime One Piece)
    //    - Loi cau sang trang-xanh lo (#E6FFFF -> #9DF9FF)
    //    - 20 tia set uon cong roi: loi den (#070308) + vien hao quang do mau (#FF002B -> #C10018)
    //    - 2 vong cung set den-do uon vong bao quanh vu no
    //    - 4 vong song ap luc mat dat rach xe mau trang-xanh lo (#E0FFFF -> #FFFFFF)
    // -------------------------------------------------------------------------
    public static void renderConquerorHakiBurst(PoseStack ps, MultiBufferSource buffers,
                                                Vec3 center, float radius, float progress, long seed) {
        VertexConsumer vc = translucent(buffers);
        int light = LightTexture.FULL_BRIGHT;
        float alpha = Mth.clamp(1.0F - progress * 0.95F, 0.0F, 1.0F);
        Random rand = new Random(seed);

        // (a) Loi va cham trung tam trang-xanh lo choi loa (#E6FFFF -> #9DF9FF)
        float coreProg = Mth.clamp(progress * 2.4F, 0.0F, 1.0F);
        float coreR = radius * 0.28F * Mth.sin(coreProg * (float) (Math.PI * 0.65));
        if (coreR > 0.1F && progress < 0.72F) {
            float coreAlpha = Mth.clamp(1.0F - progress / 0.72F, 0.0F, 1.0F);
            ps.pushPose();
            ps.translate(center.x, center.y, center.z);
            renderSphere(ps, vc, coreR * 1.38F, 10, 14, 0.62F, 0.98F, 1.00F, coreAlpha * 0.55F, light);
            renderSphere(ps, vc, coreR, 10, 14, 0.92F, 1.00F, 1.00F, coreAlpha * 0.95F, light);
            ps.popPose();
        }

        // (b) 20 tia set Haki Ba Vuong day, uon cong dang roi/luoi liem 360 do
        int boltCount = 20;
        float expand = Mth.clamp(progress * 3.2F, 0.15F, 1.0F);
        for (int i = 0; i < boltCount; i++) {
            double yaw = (Math.PI * 2.0 * i) / boltCount + (rand.nextDouble() - 0.5) * 0.25;
            double pitch = (rand.nextDouble() - 0.35) * 1.15;
            double curveDir = (i % 2 == 0) ? 1.0 : -1.0;
            float reach = radius * (0.72F + rand.nextFloat() * 0.42F) * expand;
            Vec3 prev = center;
            int segs = 6;
            for (int s = 1; s <= segs; s++) {
                float f = (float) s / segs;
                // Do cong luoi liem dac trung cua Haki Ba Vuong anime
                double whipYaw = yaw + curveDir * f * f * 0.52;
                double jx = (rand.nextDouble() - 0.5) * 0.85;
                double jy = (rand.nextDouble() - 0.5) * 0.75;
                double jz = (rand.nextDouble() - 0.5) * 0.85;
                Vec3 next = center.add(
                        Math.cos(whipYaw) * Math.cos(pitch) * reach * f + jx,
                        Math.sin(pitch) * reach * f + jy,
                        Math.sin(whipYaw) * Math.cos(pitch) * reach * f + jz
                );
                float thickness = (0.28F + (radius * 0.012F)) * (1.0F - f * 0.55F);
                // Vien hao quang do mau phat sang cuc gat (#FF002B)
                renderBeamSegment(ps, vc, prev, next, thickness * 1.75F, 1.00F, 0.00F, 0.17F, alpha * 0.82F);
                // Loi den tuyen (#070308) ben trong
                renderBeamSegment(ps, vc, prev, next, thickness * 0.82F, 0.03F, 0.01F, 0.03F, alpha);
                prev = next;
            }
        }

        // (c) 2 Vong cung set den-do uon vong bao quanh pham vi vu no
        for (int ring = 0; ring < 2; ring++) {
            float orbitR = radius * (0.48F + ring * 0.26F) * expand;
            float tilt = ring == 0 ? 0.35F : -0.45F;
            int arcSteps = 18;
            Vec3 prev = null;
            for (int s = 0; s <= arcSteps; s++) {
                double a = (Math.PI * 2.0 * s) / arcSteps + progress * (ring == 0 ? 3.5 : -2.8);
                double wobble = Math.sin(a * 5.0 + ring) * 0.7;
                Vec3 pt = center.add(
                        Math.cos(a) * (orbitR + wobble),
                        Math.sin(a) * orbitR * tilt + wobble * 0.4,
                        Math.sin(a) * (orbitR + wobble)
                );
                if (prev != null) {
                    renderBeamSegment(ps, vc, prev, pt, 0.24F, 0.76F, 0.00F, 0.09F, alpha * 0.78F);
                    renderBeamSegment(ps, vc, prev, pt, 0.11F, 0.03F, 0.01F, 0.03F, alpha);
                }
                prev = pt;
            }
        }

        // (d) 4 Vong song ap luc mat dat dong tam vien rach xe trang-xanh lo (#E0FFFF -> #FFFFFF)
        for (int w = 0; w < 4; w++) {
            float wProg = Mth.clamp(progress * 1.35F - w * 0.12F, 0.0F, 1.0F);
            if (wProg <= 0.01F || wProg >= 1.0F) continue;
            float wAlpha = (1.0F - wProg) * 0.85F;
            float wRadius = radius * (0.18F + wProg * (0.85F + w * 0.12F));
            renderJaggedShockwaveRing(ps, vc, center.add(0, -0.5 + w * 0.12, 0), wRadius, wAlpha,
                    w % 2 == 0 ? 0.88F : 1.00F, 1.00F, 1.00F, seed + w * 13);
        }
    }

    private static void renderJaggedShockwaveRing(PoseStack ps, VertexConsumer vc, Vec3 pos,
                                                  float radius, float alpha, float r, float g, float b, long seed) {
        ps.pushPose();
        ps.translate(pos.x, pos.y, pos.z);
        Matrix4f m = ps.last().pose();
        Matrix3f nMat = ps.last().normal();
        int segs = 32;
        float inner = Math.max(0.15F, radius * 0.70F);
        for (int i = 0; i < segs; i++) {
            float a0 = (float) (2.0 * Math.PI * i / segs);
            float a1 = (float) (2.0 * Math.PI * (i + 1) / segs);
            float jag0 = 1.0F + 0.14F * Mth.sin(i * 3.7F + (seed & 31));
            float jag1 = 1.0F + 0.14F * Mth.sin((i + 1) * 3.7F + (seed & 31));
            float c0 = Mth.cos(a0), s0 = Mth.sin(a0);
            float c1 = Mth.cos(a1), s1 = Mth.sin(a1);
            vc.vertex(m, c0 * inner, 0.04F, s0 * inner).color(r, g, b, alpha * 0.1F).uv(0, 0)
                    .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(nMat, 0, 1, 0).endVertex();
            vc.vertex(m, c1 * inner, 0.04F, s1 * inner).color(r, g, b, alpha * 0.1F).uv(1, 0)
                    .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(nMat, 0, 1, 0).endVertex();
            vc.vertex(m, c1 * radius * jag1, 0.24F, s1 * radius * jag1).color(r, g, b, alpha).uv(1, 1)
                    .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(nMat, 0, 1, 0).endVertex();
            vc.vertex(m, c0 * radius * jag0, 0.24F, s0 * radius * jag0).color(r, g, b, alpha).uv(0, 1)
                    .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(nMat, 0, 1, 0).endVertex();
        }
        ps.popPose();
    }

    // -------------------------------------------------------------------------
    // 4. TERRAIN-CONFORMING MAGMA PUDDLE & MOLTEN DOMAIN (Khong lo lung tren doc)
    // -------------------------------------------------------------------------
    public static void renderTerrainMagmaDisc(PoseStack ps, MultiBufferSource buffers, Level level,
                                              Vec3 worldCenter, float radius, float coolRatio,
                                              float timeTicks, int radialSteps, int sectors) {
        VertexConsumer vc = translucent(buffers);
        Matrix4f m = ps.last().pose();
        Matrix3f nMat = ps.last().normal();
        float alpha = coolRatio > 0.80F ? Mth.clamp((1.0F - coolRatio) / 0.20F, 0.0F, 1.0F) : 0.92F;

        for (int rIdx = 0; rIdx < radialSteps; rIdx++) {
            float r0 = radius * (rIdx / (float) radialSteps);
            float r1 = radius * ((rIdx + 1) / (float) radialSteps);
            for (int s = 0; s < sectors; s++) {
                float a0 = (float) (2.0 * Math.PI * s / sectors);
                float a1 = (float) (2.0 * Math.PI * (s + 1) / sectors);

                float x00 = Mth.cos(a0) * r0, z00 = Mth.sin(a0) * r0;
                float x10 = Mth.cos(a1) * r0, z10 = Mth.sin(a1) * r0;
                float x11 = Mth.cos(a1) * r1, z11 = Mth.sin(a1) * r1;
                float x01 = Mth.cos(a0) * r1, z01 = Mth.sin(a0) * r1;

                // Raycast cao do mat dat tung dinh de vung dung nham / lanh dia bam sat doc dia hinh
                float y00 = sampleSurfaceOffset(level, worldCenter, x00, z00);
                float y10 = sampleSurfaceOffset(level, worldCenter, x10, z10);
                float y11 = sampleSurfaceOffset(level, worldCenter, x11, z11);
                float y01 = sampleSurfaceOffset(level, worldCenter, x01, z01);

                // Van dung nham soi chay dong xen mang da bazan den -> nguoi dan thanh da xam
                float wave = Mth.sin(timeTicks * 0.14F + s * 1.1F + rIdx * 1.7F);
                boolean isVein = wave > -0.15F;
                float cr, cg, cb;
                if (isVein) {
                    cr = Mth.lerp(coolRatio, 1.00F, 0.34F);
                    cg = Mth.lerp(coolRatio, 0.34F + 0.25F * Math.max(0, wave), 0.32F);
                    cb = Mth.lerp(coolRatio, 0.02F, 0.33F);
                } else {
                    cr = Mth.lerp(coolRatio, 0.12F, 0.28F);
                    cg = Mth.lerp(coolRatio, 0.09F, 0.27F);
                    cb = Mth.lerp(coolRatio, 0.08F, 0.29F);
                }

                vc.vertex(m, x00, y00, z00).color(cr, cg, cb, alpha).uv(0, 0)
                        .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(nMat, 0, 1, 0).endVertex();
                vc.vertex(m, x10, y10, z10).color(cr, cg, cb, alpha).uv(1, 0)
                        .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(nMat, 0, 1, 0).endVertex();
                vc.vertex(m, x11, y11, z11).color(cr, cg, cb, alpha).uv(1, 1)
                        .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(nMat, 0, 1, 0).endVertex();
                vc.vertex(m, x01, y01, z01).color(cr, cg, cb, alpha).uv(0, 1)
                        .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(nMat, 0, 1, 0).endVertex();
            }
        }
    }

    private static float sampleSurfaceOffset(Level level, Vec3 center, float dx, float dz) {
        if (level == null) return 0.05F;
        int bx = Mth.floor(center.x + dx);
        int bz = Mth.floor(center.z + dz);
        int baseY = Mth.floor(center.y);
        for (int dy = 3; dy >= -3; dy--) {
            BlockPos p = new BlockPos(bx, baseY + dy, bz);
            if (!level.getBlockState(p).isAir() && level.getBlockState(p.above()).isAir()) {
                return (float) ((p.getY() + 1.05) - center.y);
            }
        }
        return 0.05F;
    }

    // -------------------------------------------------------------------------
    // 5. VOLCANIC PILLAR, MINI VOLCANO & MAGMA SURGE JET VORTEX
    // -------------------------------------------------------------------------
    public static void renderVolcanicPillar(PoseStack ps, MultiBufferSource buffers,
                                            float radius, float height, float progress, float timeTicks) {
        VertexConsumer vc = translucent(buffers);
        float rise = progress < 0.2F ? progress / 0.2F : 1.0F;
        float fade = progress > 0.75F ? (1.0F - progress) / 0.25F : 0.92F;
        float h = height * rise;
        int slices = 8;

        for (int s = 0; s < slices; s++) {
            float y0 = h * (s / (float) slices);
            float y1 = h * ((s + 1) / (float) slices);
            float r0 = radius * (1.0F - 0.35F * (s / (float) slices));
            float r1 = radius * (1.0F - 0.35F * ((s + 1) / (float) slices));

            ps.pushPose();
            ps.mulPose(Axis.YP.rotationDegrees(timeTicks * 14.0F + s * 22.0F));
            renderCylinderY(ps, vc, y0, y1, r0, r1, 14, 1.0F, 0.34F + 0.06F * s, 0.02F, fade * 0.88F);
            renderCylinderY(ps, vc, y0, y1, r0 * 0.58F, r1 * 0.58F, 10, 1.0F, 0.92F, 0.55F, fade);
            ps.popPose();
        }
    }

    public static void renderMiniVolcano(PoseStack ps, MultiBufferSource buffers,
                                         float baseR, float height, float progress, float timeTicks) {
        VertexConsumer vc = translucent(buffers);
        float grow = progress < 0.08F ? progress / 0.08F : (progress > 0.92F ? (1.0F - progress) / 0.08F : 1.0F);
        float h = height * grow;
        if (h <= 0.2F) return;

        // Than nui lua da bazan den goc canh
        renderCylinderY(ps, vc, 0.0F, h, baseR, baseR * 0.34F, 8, 0.13F, 0.10F, 0.10F, 0.98F);
        // Khe nut dung nham do cam doc suon nui
        renderCylinderY(ps, vc, 0.2F, h * 0.96F, baseR * 1.02F, baseR * 0.36F, 4, 1.0F, 0.32F, 0.02F, 0.55F);
        // Mieng nui lua phat sang vang cam ruc ro
        float pulse = 0.85F + 0.15F * Mth.sin(timeTicks * 0.35F);
        ps.pushPose();
        ps.translate(0, h, 0);
        renderSphere(ps, vc, baseR * 0.36F * pulse, 8, 10, 1.0F, 0.65F, 0.12F, 0.95F, LightTexture.FULL_BRIGHT);
        ps.popPose();
    }

    public static void renderMagmaJetVortex(PoseStack ps, MultiBufferSource buffers, float timeTicks) {
        VertexConsumer vc = translucent(buffers);
        // Cot xoai phan luc dung nham soi dai ~2.5 block ben duoi that lung
        ps.pushPose();
        ps.translate(0, 0.72, 0);
        for (int i = 0; i < 5; i++) {
            float yTop = -i * 0.48F;
            float yBot = -(i + 1) * 0.48F;
            float rTop = 0.46F - i * 0.065F;
            float rBot = Math.max(0.08F, 0.46F - (i + 1) * 0.065F);
            ps.pushPose();
            ps.mulPose(Axis.YP.rotationDegrees(timeTicks * (32.0F + i * 8.0F)));
            renderCylinderY(ps, vc, yBot, yTop, rBot, rTop, 10, 1.0F, 0.38F + i * 0.1F, 0.04F, 0.88F - i * 0.12F);
            ps.popPose();
        }
        // Vong song nhiet cam-do quanh chan phan luc
        float ringProg = (timeTicks * 0.12F) % 1.0F;
        renderJaggedShockwaveRing(ps, vc, new Vec3(0, -0.5 - ringProg * 1.6, 0),
                0.55F + ringProg * 0.75F, (1.0F - ringProg) * 0.75F, 1.0F, 0.42F, 0.06F, 7);
        ps.popPose();
    }

    // -------------------------------------------------------------------------
    // PRIMITIVE HELPERS
    // -------------------------------------------------------------------------
    public static void renderCylinderY(PoseStack ps, VertexConsumer vc, float y0, float y1, float r0, float r1,
                                       int segs, float r, float g, float b, float a) {
        Matrix4f m = ps.last().pose();
        Matrix3f nMat = ps.last().normal();
        for (int i = 0; i < segs; i++) {
            float a0 = (float) (2.0 * Math.PI * i / segs);
            float a1 = (float) (2.0 * Math.PI * (i + 1) / segs);
            float c0 = Mth.cos(a0), s0 = Mth.sin(a0);
            float c1 = Mth.cos(a1), s1 = Mth.sin(a1);
            vc.vertex(m, c0 * r0, y0, s0 * r0).color(r, g, b, a).uv(0, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(nMat, c0, 0, s0).endVertex();
            vc.vertex(m, c1 * r0, y0, s1 * r0).color(r, g, b, a).uv(1, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(nMat, c1, 0, s1).endVertex();
            vc.vertex(m, c1 * r1, y1, s1 * r1).color(r, g, b, a).uv(1, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(nMat, c1, 0, s1).endVertex();
            vc.vertex(m, c0 * r1, y1, s0 * r1).color(r, g, b, a).uv(0, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(nMat, c0, 0, s0).endVertex();
        }
    }

    public static void renderSphere(PoseStack ps, VertexConsumer vc, float radius, int rings, int sectors,
                                    float r, float g, float b, float a, int light) {
        Matrix4f m = ps.last().pose();
        Matrix3f nMat = ps.last().normal();
        for (int i = 0; i < rings; i++) {
            float p0 = (float) (Math.PI * i / rings - Math.PI / 2.0);
            float p1 = (float) (Math.PI * (i + 1) / rings - Math.PI / 2.0);
            for (int j = 0; j < sectors; j++) {
                float t0 = (float) (2.0 * Math.PI * j / sectors);
                float t1 = (float) (2.0 * Math.PI * (j + 1) / sectors);
                emitSphereVert(vc, m, nMat, radius, p0, t0, r, g, b, a, light);
                emitSphereVert(vc, m, nMat, radius, p0, t1, r, g, b, a, light);
                emitSphereVert(vc, m, nMat, radius, p1, t1, r, g, b, a, light);
                emitSphereVert(vc, m, nMat, radius, p1, t0, r, g, b, a, light);
            }
        }
    }

    private static void emitSphereVert(VertexConsumer vc, Matrix4f m, Matrix3f nMat, float rad,
                                       float phi, float theta, float r, float g, float b, float a, int light) {
        float nx = Mth.cos(phi) * Mth.cos(theta);
        float ny = Mth.sin(phi);
        float nz = Mth.cos(phi) * Mth.sin(theta);
        vc.vertex(m, nx * rad, ny * rad, nz * rad)
                .color(r, g, b, a).uv(0.5F, 0.5F)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light)
                .normal(nMat, nx, ny, nz).endVertex();
    }

    public static void renderPyramidSpike(PoseStack ps, VertexConsumer vc, float halfBase, float height,
                                          float r, float g, float b, float a, int light) {
        Matrix4f m = ps.last().pose();
        Matrix3f nMat = ps.last().normal();
        float[][] corners = {
                {-halfBase, 0, -halfBase}, {halfBase, 0, -halfBase},
                {halfBase, 0, halfBase}, {-halfBase, 0, halfBase}
        };
        for (int i = 0; i < 4; i++) {
            float[] c0 = corners[i];
            float[] c1 = corners[(i + 1) % 4];
            vc.vertex(m, c0[0], c0[1], c0[2]).color(r, g, b, a).uv(0, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(nMat, 0, 1, 0).endVertex();
            vc.vertex(m, c1[0], c1[1], c1[2]).color(r, g, b, a).uv(1, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(nMat, 0, 1, 0).endVertex();
            vc.vertex(m, 0, height, 0).color(r, g, b, a).uv(0.5F, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(nMat, 0, 1, 0).endVertex();
            vc.vertex(m, 0, height, 0).color(r, g, b, a).uv(0.5F, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(nMat, 0, 1, 0).endVertex();
        }
    }

    public static void renderBox(PoseStack ps, VertexConsumer vc, float sx, float sy, float sz,
                                 float r, float g, float b, float a, int light) {
        Matrix4f m = ps.last().pose();
        Matrix3f nMat = ps.last().normal();
        float hx = sx * 0.5F, hy = sy * 0.5F, hz = sz * 0.5F;
        quad(vc, m, nMat, -hx, -hy, hz, hx, -hy, hz, hx, hy, hz, -hx, hy, hz, 0, 0, 1, r, g, b, a, light);
        quad(vc, m, nMat, hx, -hy, -hz, -hx, -hy, -hz, -hx, hy, -hz, hx, hy, -hz, 0, 0, -1, r * 0.85F, g * 0.85F, b * 0.85F, a, light);
        quad(vc, m, nMat, -hx, hy, hz, hx, hy, hz, hx, hy, -hz, -hx, hy, -hz, 0, 1, 0, Math.min(1, r * 1.12F), Math.min(1, g * 1.12F), Math.min(1, b * 1.12F), a, light);
        quad(vc, m, nMat, -hx, -hy, -hz, hx, -hy, -hz, hx, -hy, hz, -hx, -hy, hz, 0, -1, 0, r * 0.72F, g * 0.72F, b * 0.72F, a, light);
        quad(vc, m, nMat, hx, -hy, hz, hx, -hy, -hz, hx, hy, -hz, hx, hy, hz, 1, 0, 0, r * 0.92F, g * 0.92F, b * 0.92F, a, light);
        quad(vc, m, nMat, -hx, -hy, -hz, -hx, -hy, hz, -hx, hy, hz, -hx, hy, -hz, -1, 0, 0, r * 0.92F, g * 0.92F, b * 0.92F, a, light);
    }

    public static void renderBeamSegment(PoseStack ps, VertexConsumer vc, Vec3 a, Vec3 b, float halfW,
                                         float cr, float cg, float cb, float ca) {
        Vec3 d = b.subtract(a);
        float len = (float) d.length();
        if (len < 0.02F) return;
        ps.pushPose();
        ps.translate(a.x, a.y, a.z);
        orientPoseAlong(ps, d.normalize());
        ps.translate(0, 0, len * 0.5F);
        renderBox(ps, vc, halfW * 2.0F, halfW * 2.0F, len, cr, cg, cb, ca, LightTexture.FULL_BRIGHT);
        ps.popPose();
    }

    private static void quad(VertexConsumer vc, Matrix4f m, Matrix3f nMat,
                             float x0, float y0, float z0, float x1, float y1, float z1,
                             float x2, float y2, float z2, float x3, float y3, float z3,
                             float nx, float ny, float nz,
                             float r, float g, float b, float a, int light) {
        vc.vertex(m, x0, y0, z0).color(r, g, b, a).uv(0, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(nMat, nx, ny, nz).endVertex();
        vc.vertex(m, x1, y1, z1).color(r, g, b, a).uv(1, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(nMat, nx, ny, nz).endVertex();
        vc.vertex(m, x2, y2, z2).color(r, g, b, a).uv(1, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(nMat, nx, ny, nz).endVertex();
        vc.vertex(m, x3, y3, z3).color(r, g, b, a).uv(0, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(nMat, nx, ny, nz).endVertex();
    }

    public static void orientPoseAlong(PoseStack ps, Vec3 dir) {
        Vector3f target = new Vector3f((float) dir.x, (float) dir.y, (float) dir.z);
        if (target.lengthSquared() < 1e-6F) return;
        target.normalize();
        ps.mulPose(new Quaternionf().rotationTo(new Vector3f(0, 0, 1), target));
    }
}
