package com.gurafruit.client.render;

import com.magufruit.MaguFruitMod;
import com.magufruit.client.render.MaguProceduralMeshes;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

import java.util.Random;

/**
 * Thu vien Custom 3D Procedural Mesh chuan nguyen tac Rau Trang (TOTAL REWORK — KHONG NHUA, KHONG SONG NGOI SAO):
 *  1. SpatialFractureMesh (4-PASS VORONOI 3D THUC SU):
 *     - Pass 1 (Void Fissure Core — Opaque #030508): Mang nhen ran nut bat doi xung den tuyen hu vo.
 *     - Pass 2 (Prismatic Crack Edge — Additive Fullbright): Vien trang choi (#FFFFFF) + tan sac 2 mep (#D8F8FF / #9BB5FF).
 *     - Pass 3 (24 Tilted 3D Voronoi Facets — Translucent Specular): 24 mang da giac doc lap XOAY NGHIENG THAT (+-6..14 do) trong 3D!
 *     - Pass 4 (Shatter Burst & Sky Rain): Tach 24-90 mang da giac Voronoi bay quay tron trong 3D!
 *  2. QuakeBubbleMesh: Bong chan dong chan khong trong suot (#F5FDFF alpha 0.15) + vanh Fresnel trang choi (#FFFFFF).
 *  3. TsunamiWaveMesh: Song than 3D cong vom 3 lop (nuoc tham #041E30 -> xanh ngoc #26B9DE -> bot trang #F4FDFF).
 *  4. 2-Pass Conqueror's Haki + Smooth Circular Ground Waves (TUYET DOI KHONG hinh ngoi sao!).
 *  5. Earthsplitter Dive Shock Cone (trang-den cho [F] Dive).
 */
public final class GuraProceduralMeshes {
    public static final ResourceLocation TEX_QUAKE_CRACK =
            new ResourceLocation(MaguFruitMod.MOD_ID, "textures/vfx/quake_crack.png");
    public static final ResourceLocation TEX_QUAKE_WAVE =
            new ResourceLocation(MaguFruitMod.MOD_ID, "textures/vfx/quake_wave.png");
    public static final ResourceLocation TEX_TSUNAMI_WATER =
            new ResourceLocation(MaguFruitMod.MOD_ID, "textures/vfx/tsunami_water.png");
    public static final ResourceLocation TEX_TSUNAMI_FOAM =
            new ResourceLocation(MaguFruitMod.MOD_ID, "textures/vfx/tsunami_foam.png");
    public static final ResourceLocation TEX_TECTONIC_RIFT =
            new ResourceLocation(MaguFruitMod.MOD_ID, "textures/vfx/tectonic_rift.png");

    private GuraProceduralMeshes() {}

    public static VertexConsumer solidWhite(MultiBufferSource src) {
        return src.getBuffer(RenderType.entitySolid(MaguProceduralMeshes.WHITE_TEX));
    }

    public static VertexConsumer trans(MultiBufferSource src, ResourceLocation tex) {
        return src.getBuffer(RenderType.entityTranslucent(tex));
    }

    public static VertexConsumer glow(MultiBufferSource src, ResourceLocation tex) {
        return src.getBuffer(RenderType.eyes(tex));
    }

    // -------------------------------------------------------------------------
    // 1. TRUE 4-PASS 3D VORONOI SPATIAL FRACTURE MESH (Passes 1, 2, 3)
    //    Chong phang 100%: 24 mang da giac 3D nghieng goc +-6..14 do + khe hu vo den tuyen + tan sac!
    // -------------------------------------------------------------------------
    public static void renderVoronoiSpatialFracture(PoseStack ps, MultiBufferSource buffers,
                                                    Vec3 normalDir, float size, int seed,
                                                    float progress, float timeTicks) {
        float open = progress < 0.06F ? Mth.lerp(progress / 0.06F, 0.20F, 1.06F)
                : (progress < 0.12F ? Mth.lerp((progress - 0.06F) / 0.06F, 1.06F, 1.0F) : 1.0F);
        float fade = progress > 0.88F ? Mth.clamp((1.0F - progress) / 0.12F, 0.0F, 1.0F) : 1.0F;
        float half = size * 0.5F * open;
        float tremor = Mth.sin(timeTicks * 3.4F + seed) * 0.025F;

        // Sinh luoi dinh Voronoi bat doi xung (8 nhanh goc x 3 vong ban kinh = 24 mang da giac 3D!)
        int spokes = 8;
        int rings = 3;
        float[][] vx = new float[rings + 1][spokes];
        float[][] vy = new float[rings + 1][spokes];
        Random rand = new Random(seed * 31337L + 17L);

        float[] baseAngles = new float[spokes];
        for (int s = 0; s < spokes; s++) {
            baseAngles[s] = (float) (2.0 * Math.PI * s / spokes) + (rand.nextFloat() - 0.5F) * 0.34F;
        }
        float[] ringFracs = {0.0F, 0.32F, 0.66F, 1.0F};
        for (int r = 1; r <= rings; r++) {
            for (int s = 0; s < spokes; s++) {
                float rf = ringFracs[r] * (0.80F + rand.nextFloat() * 0.36F);
                float ang = baseAngles[s] + (rand.nextFloat() - 0.5F) * 0.22F;
                vx[r][s] = Mth.cos(ang) * half * rf;
                vy[r][s] = Mth.sin(ang) * half * rf;
            }
        }

        ps.pushPose();
        MaguProceduralMeshes.orientPoseAlong(ps, normalDir);
        ps.translate(tremor, -tremor * 0.7F, 0);

        VertexConsumer voidSolid = solidWhite(buffers);
        VertexConsumer prismGlow = glow(buffers, MaguProceduralMeshes.WHITE_TEX);
        VertexConsumer facetTrans = trans(buffers, TEX_QUAKE_CRACK);

        // === PASS 3 (ve truoc de khe nut noi ro): 24 MANG DA GIAC KINH NGHIENG THAT TRONG 3D (+-6..14 do) ===
        for (int r = 0; r < rings; r++) {
            for (int s = 0; s < spokes; s++) {
                int sNext = (s + 1) % spokes;
                float x0 = vx[r][s],     y0 = vy[r][s];
                float x1 = vx[r][sNext], y1 = vy[r][sNext];
                float x2 = vx[r + 1][sNext], y2 = vy[r + 1][sNext];
                float x3 = vx[r + 1][s],     y3 = vy[r + 1][s];

                float cx = (x0 + x1 + x2 + x3) * 0.25F;
                float cy = (y0 + y1 + y2 + y3) * 0.25F;
                // Goc nghieng 3D rieng cho tung mang Voronoi (+-6..14 do pitch/yaw) + rung nhe!
                float tiltPitch = ((rand.nextFloat() - 0.5F) * 2.0F) * 13.5F + Mth.sin(timeTicks * 0.9F + s * 1.7F + r) * 1.8F;
                float tiltYaw = ((rand.nextFloat() - 0.5F) * 2.0F) * 13.5F + Mth.cos(timeTicks * 0.8F + r * 2.3F) * 1.6F;
                float zOffset = (rand.nextFloat() - 0.5F) * 0.16F;
                float facetAlpha = (0.11F + rand.nextFloat() * 0.13F) * fade;
                // Do phan sang khac nhau giua tung mang nhu guong vo that su!
                float glint = 0.76F + 0.24F * Math.abs(Mth.sin(tiltPitch * 0.25F + timeTicks * 0.08F));

                ps.pushPose();
                ps.translate(cx, cy, zOffset);
                ps.mulPose(Axis.XP.rotationDegrees(tiltPitch));
                ps.mulPose(Axis.YP.rotationDegrees(tiltYaw));
                // Thu nho 94% de tao khe ho giua cac mang guong
                float shrink = 0.94F;
                emitTiltedFacetQuad(facetTrans, ps,
                        (x0 - cx) * shrink, (y0 - cy) * shrink,
                        (x1 - cx) * shrink, (y1 - cy) * shrink,
                        (x2 - cx) * shrink, (y2 - cy) * shrink,
                        (x3 - cx) * shrink, (y3 - cy) * shrink,
                        0.82F * glint, 0.95F * glint, 1.00F, facetAlpha);
                // Vien canh phan sang trang sac canh cua mang kinh
                float rimW = Math.max(0.018F, size * 0.004F);
                emitCrackRibbonZ(prismGlow, ps,
                        (x2 - cx) * shrink, (y2 - cy) * shrink,
                        (x3 - cx) * shrink, (y3 - cy) * shrink,
                        0.015F, rimW, 0.95F, 0.99F, 1.0F, fade * 0.42F);
                ps.popPose();
            }
        }

        // === PASS 2: VIEN RAN CHOI & TAN SAC KHUC XA (Chromatic Aberration #FFFFFF + #D8F8FF + #9BB5FF) ===
        // === PASS 1: KHE NUT HU VO DEN TUYEN OPAQUE (#030508) NAM CHINH GIUA ===
        float coreScale = Math.max(0.045F, size * 0.016F);
        float chromaShift = coreScale * 0.95F;

        // 8 nhanh nut chinh tu tam toa ra ngoai (day o goc, nho dan ra mui)
        for (int s = 0; s < spokes; s++) {
            for (int r = 0; r < rings; r++) {
                float ax = vx[r][s], ay = vy[r][s];
                float bx = vx[r + 1][s], by = vy[r + 1][s];
                float w0 = coreScale * (1.25F - r * 0.32F);
                float w1 = coreScale * (0.95F - r * 0.28F);

                // Pass 2a: Tan sac 2 mep (xanh bac #D8F8FF & tim lam #9BB5FF)
                emitTaperedCrackZ(prismGlow, ps, ax - chromaShift, ay + chromaShift * 0.5F, bx - chromaShift, by + chromaShift * 0.5F,
                        -0.025F, w0 * 1.85F, w1 * 1.75F, 0.85F, 0.97F, 1.00F, fade * 0.65F);
                emitTaperedCrackZ(prismGlow, ps, ax + chromaShift, ay - chromaShift * 0.5F, bx + chromaShift, by - chromaShift * 0.5F,
                        -0.025F, w0 * 1.85F, w1 * 1.75F, 0.61F, 0.71F, 1.00F, fade * 0.58F);
                // Pass 2b: Vien trang tinh choi loa (#FFFFFF) sat 2 mep khe den
                emitTaperedCrackZ(prismGlow, ps, ax, ay, bx, by, 0.02F, w0 * 1.65F, w1 * 1.55F, 1.0F, 1.0F, 1.0F, fade * 0.96F);
                // Pass 1: KHE HU VO DEN TUYEN (#030508 Opaque — sau tham nhu thuc tai bi rach thung!)
                if (fade > 0.15F) {
                    emitTaperedCrackZ(voidSolid, ps, ax, ay, bx, by, 0.035F, w0 * 0.86F, w1 * 0.78F, 0.012F, 0.020F, 0.032F, 1.0F);
                    emitTaperedCrackZ(voidSolid, ps, ax, ay, bx, by, -0.035F, w0 * 0.86F, w1 * 0.78F, 0.012F, 0.020F, 0.032F, 1.0F);
                }
            }
        }

        // Nhanh nut vong che tia giua cac nhanh chinh (tao luoi mang nhen Voronoi sac lem!)
        for (int r = 1; r <= rings; r++) {
            for (int s = 0; s < spokes; s++) {
                // Bo qua 1 vai canh o vong ngoai cung cho hinh dang bat doi xung tu nhien
                if (r == rings && ((s + seed) % 3 == 0)) continue;
                int sNext = (s + 1) % spokes;
                float ax = vx[r][s], ay = vy[r][s];
                float bx = vx[r][sNext], by = vy[r][sNext];
                float w = coreScale * (0.72F - r * 0.14F);

                emitTaperedCrackZ(prismGlow, ps, ax, ay, bx, by, 0.018F, w * 1.65F, w * 1.65F, 0.92F, 0.98F, 1.0F, fade * 0.88F);
                if (fade > 0.15F) {
                    emitTaperedCrackZ(voidSolid, ps, ax, ay, bx, by, 0.030F, w * 0.75F, w * 0.75F, 0.012F, 0.020F, 0.032F, 1.0F);
                    emitTaperedCrackZ(voidSolid, ps, ax, ay, bx, by, -0.030F, w * 0.75F, w * 0.75F, 0.012F, 0.020F, 0.032F, 1.0F);
                }
            }
        }

        // Tam diem va cham noi dam vo khong khi (lo den trung tam + chop trang choi)
        if (fade > 0.15F) {
            MaguProceduralMeshes.renderSphere(ps, voidSolid, coreScale * 2.2F, 6, 8, 0.01F, 0.018F, 0.03F, 1.0F, LightTexture.FULL_BRIGHT);
        }
        MaguProceduralMeshes.renderSphere(ps, prismGlow, coreScale * 3.4F, 6, 8, 0.96F, 1.0F, 1.0F, fade * 0.72F, LightTexture.FULL_BRIGHT);

        ps.popPose();
    }

    // -------------------------------------------------------------------------
    // PASS 4: 3D VORONOI PHYSICAL SHATTER BURST & SKY RAIN SHARDS
    // -------------------------------------------------------------------------
    public static void renderVoronoiShatterBurst(PoseStack ps, MultiBufferSource buffers,
                                                 Vec3 center, float size, float progress, long seed) {
        VertexConsumer glassVc = trans(buffers, TEX_QUAKE_CRACK);
        VertexConsumer rimGlow = glow(buffers, MaguProceduralMeshes.WHITE_TEX);
        VertexConsumer voidSolid = solidWhite(buffers);
        Random rand = new Random(seed);
        float fade = Mth.clamp(1.0F - progress, 0.0F, 1.0F);
        int shardCount = 28;

        for (int i = 0; i < shardCount; i++) {
            double yaw = rand.nextDouble() * Math.PI * 2.0;
            double pitch = (rand.nextDouble() - 0.35) * Math.PI * 0.9;
            float spd = size * (0.45F + rand.nextFloat() * 0.85F);
            double x = center.x + Math.cos(yaw) * Math.cos(pitch) * spd * progress;
            double y = center.y + Math.sin(pitch) * spd * progress - progress * progress * 2.6;
            double z = center.z + Math.sin(yaw) * Math.cos(pitch) * spd * progress;

            float sx = (0.28F + rand.nextFloat() * 0.42F) * Math.min(2.0F, size * 0.16F);
            float sy = sx * (0.65F + rand.nextFloat() * 0.75F);

            ps.pushPose();
            ps.translate(x, y, z);
            ps.mulPose(Axis.YP.rotationDegrees(progress * 420.0F + i * 47F));
            ps.mulPose(Axis.XP.rotationDegrees(progress * 310.0F + i * 29F));
            ps.mulPose(Axis.ZP.rotationDegrees(i * 33F));
            // Mang da giac kinh nghieng + mep sang trang sac
            emitTiltedFacetQuad(glassVc, ps, -sx, -sy * 0.8F, sx * 0.9F, -sy, sx, sy * 0.7F, -sx * 0.7F, sy,
                    0.85F, 0.97F, 1.0F, fade * 0.55F);
            emitCrackRibbonZ(rimGlow, ps, -sx, -sy * 0.8F, sx, sy * 0.7F, 0.02F, sx * 0.12F, 1.0F, 1.0F, 1.0F, fade * 0.92F);
            if (i % 3 == 0 && fade > 0.25F) {
                emitCrackRibbonZ(voidSolid, ps, -sx * 0.5F, -sy * 0.4F, sx * 0.5F, sy * 0.4F, 0.03F, sx * 0.06F, 0.02F, 0.02F, 0.04F, 1.0F);
            }
            ps.popPose();
        }
    }

    /**
     * Mua hang tram mang da giac Voronoi 3D roi tu bau troi 36 block khi [R] Shima Yurashi vo tan!
     */
    public static void renderSkyRainShards(PoseStack ps, MultiBufferSource buffers,
                                           Vec3 skyCenter, float radius, float progress, long seed) {
        VertexConsumer glassVc = trans(buffers, TEX_QUAKE_CRACK);
        VertexConsumer rimGlow = glow(buffers, MaguProceduralMeshes.WHITE_TEX);
        Random rand = new Random(seed);
        float fade = Mth.clamp(1.0F - progress * 0.95F, 0.0F, 1.0F);

        for (int i = 0; i < 72; i++) {
            double ang = rand.nextDouble() * Math.PI * 2.0;
            double dist = Math.sqrt(rand.nextDouble()) * radius * 0.92;
            float fallSpeed = 14.0F + rand.nextFloat() * 14.0F;
            double x = skyCenter.x + Math.cos(ang) * dist;
            double y = skyCenter.y + (rand.nextDouble() - 0.3) * 6.0 - progress * progress * fallSpeed;
            double z = skyCenter.z + Math.sin(ang) * dist;
            float s = 0.55F + rand.nextFloat() * 0.85F;

            ps.pushPose();
            ps.translate(x, y, z);
            ps.mulPose(Axis.YP.rotationDegrees(progress * 320.0F + i * 31F));
            ps.mulPose(Axis.XP.rotationDegrees(progress * 260.0F + i * 53F));
            emitTiltedFacetQuad(glassVc, ps, -s, -s * 0.6F, s * 0.8F, -s, s, s * 0.8F, -s * 0.7F, s,
                    0.85F, 0.96F, 1.0F, fade * 0.48F);
            emitCrackRibbonZ(rimGlow, ps, -s, -s * 0.6F, s, s * 0.8F, 0.02F, s * 0.08F, 0.95F, 0.99F, 1.0F, fade * 0.9F);
            ps.popPose();
        }
    }

    /**
     * Luoi nut vom troi Voronoi khong lo 34 block cho [R] Shima Yurashi (nghieng theo the gioi!).
     */
    public static void renderSkyVoronoiWeb(PoseStack ps, MultiBufferSource buffers,
                                           Vec3 skyPos, float size, float progress, float timeTicks, float tiltDeg) {
        ps.pushPose();
        ps.translate(skyPos.x, skyPos.y, skyPos.z);
        ps.mulPose(Axis.ZP.rotationDegrees(tiltDeg * 0.85F));
        // Ve 2 lop vom troi ngang + nghieng tao cam giac ca bau troi bi xe toac!
        renderVoronoiSpatialFracture(ps, buffers, new Vec3(0, -1, 0), size, 9001, progress, timeTicks);
        ps.translate(0, -2.5, 0);
        renderVoronoiSpatialFracture(ps, buffers, new Vec3(0.25, -0.95, 0.15), size * 0.78F, 9002, progress, timeTicks * 1.1F);
        ps.popPose();
    }

    // -------------------------------------------------------------------------
    // 2. QUAKE BUBBLE MESH (Bong Chan Dong Chan Khong — KHONG phai cuc cau xanh dac!)
    //    Loi trong suot trang mo (#F5FDFF alpha 0.15) + vong gon ap suat + vanh Fresnel trang choi (#FFFFFF)
    // -------------------------------------------------------------------------
    public static void renderQuakeBubble(PoseStack ps, MultiBufferSource buffers,
                                         float radius, float timeTicks, float alpha) {
        float pulse = 1.0F + 0.04F * Mth.sin(timeTicks * 3.0F);
        float r = radius * pulse;

        ps.pushPose();
        // Loi trong suot cuc mong (#F5FDFF, alpha 0.15)
        MaguProceduralMeshes.renderSphere(ps, trans(buffers, MaguProceduralMeshes.WHITE_TEX),
                r * 0.86F, 10, 14, 0.96F, 0.99F, 1.00F, alpha * 0.15F, LightTexture.FULL_BRIGHT);

        // Vong gon ap suat dong tam xoay dong
        ps.pushPose();
        ps.mulPose(Axis.YP.rotationDegrees(timeTicks * 18.0F));
        ps.mulPose(Axis.XP.rotationDegrees(timeTicks * 11.0F));
        MaguProceduralMeshes.renderSphere(ps, trans(buffers, TEX_QUAKE_WAVE),
                r * 0.96F, 10, 14, 0.88F, 0.97F, 1.00F, alpha * 0.28F, LightTexture.FULL_BRIGHT);
        ps.popPose();

        // Vanh sang Fresnel trang choi o ria ngoai (#FFFFFF)
        ps.pushPose();
        ps.mulPose(Axis.YP.rotationDegrees(-timeTicks * 22.0F));
        MaguProceduralMeshes.renderSphere(ps, glow(buffers, TEX_QUAKE_WAVE),
                r * 1.04F, 10, 14, 1.00F, 1.00F, 1.00F, alpha * 0.42F, LightTexture.FULL_BRIGHT);
        ps.popPose();
        ps.popPose();
    }

    // -------------------------------------------------------------------------
    // 3. EARTHSPLITTER DIVE SHOCK CONE ([F] Dive lao cam dau xuong dat!)
    // -------------------------------------------------------------------------
    public static void renderDiveCone(PoseStack ps, MultiBufferSource buffers, Vec3 pos, float timeTicks) {
        float scroll = (timeTicks * 0.18F) % 1.0F;
        ps.pushPose();
        ps.translate(pos.x, pos.y + 0.2, pos.z);
        // Loi den hu vo ben trong mui non
        MaguProceduralMeshes.renderScrollingCylinderY(ps, solidWhite(buffers),
                -0.4F, 2.2F, 0.12F, 0.72F, 12, 0.02F, 0.02F, 0.04F, 1.0F, scroll, 1.0F);
        // Vo song ap luc trang choi bao quanh
        ps.mulPose(Axis.YP.rotationDegrees(timeTicks * 24.0F));
        MaguProceduralMeshes.renderScrollingCylinderY(ps, glow(buffers, TEX_QUAKE_WAVE),
                -0.5F, 2.5F, 0.22F, 1.35F, 16, 0.94F, 0.99F, 1.0F, 0.82F, scroll * 1.4F, 1.6F);
        ps.popPose();
    }

    // -------------------------------------------------------------------------
    // 4. TSUNAMI WAVE MESH (15b x 21b, 3 lop chieu sau — nuoc tham + xanh ngoc + bot trang!)
    // -------------------------------------------------------------------------
    public static void renderTsunamiWave(PoseStack ps, MultiBufferSource buffers, Vec3 moveDir,
                                         float width, float height, float progress, float timeTicks) {
        float rise = progress < 0.12F ? progress / 0.12F : (progress > 0.92F ? (1.0F - progress) / 0.08F : 1.0F);
        float h = height * rise;
        float halfW = width * 0.5F;
        if (h <= 0.3F) return;

        float scroll = (timeTicks * 0.065F) % 1.0F;
        ps.pushPose();
        MaguProceduralMeshes.orientPoseAlong(ps, moveDir);

        VertexConsumer waterVc = trans(buffers, TEX_TSUNAMI_WATER);
        VertexConsumer glowWaterVc = glow(buffers, TEX_TSUNAMI_WATER);
        VertexConsumer foamVc = trans(buffers, TEX_TSUNAMI_FOAM);
        VertexConsumer foamGlowVc = glow(buffers, TEX_TSUNAMI_FOAM);

        int vSteps = 10, xSteps = 10;
        Matrix4f m = ps.last().pose();
        Matrix3f nMat = ps.last().normal();

        for (int ix = 0; ix < xSteps; ix++) {
            float fx0 = ix / (float) xSteps, fx1 = (ix + 1) / (float) xSteps;
            float x0 = Mth.lerp(fx0, -halfW, halfW), x1 = Mth.lerp(fx1, -halfW, halfW);
            float arch0 = 0.72F + 0.28F * Mth.sin(fx0 * (float) Math.PI);
            float arch1 = 0.72F + 0.28F * Mth.sin(fx1 * (float) Math.PI);
            float u0 = fx0 * 3.0F, u1 = fx1 * 3.0F;

            for (int iv = 0; iv < vSteps; iv++) {
                float t0 = iv / (float) vSteps, t1 = (iv + 1) / (float) vSteps;
                float y0a = tsunamiProfileY(t0) * h * arch0, y0b = tsunamiProfileY(t0) * h * arch1;
                float y1a = tsunamiProfileY(t1) * h * arch0, y1b = tsunamiProfileY(t1) * h * arch1;
                float z0 = tsunamiProfileZ(t0) * h * 0.58F, z1 = tsunamiProfileZ(t1) * h * 0.58F;
                float bz0 = z0 - (2.6F * (1.0F - t0 * 0.68F)), bz1 = z1 - (2.6F * (1.0F - t1 * 0.68F));
                float v0 = t0 * 2.5F - scroll * 2.0F, v1 = t1 * 2.5F - scroll * 2.0F;

                emitDoubleQuad(waterVc, m, nMat, x0, y0a, z0, x1, y0b, z0, x1, y1b, z1, x0, y1a, z1,
                        u0, v0, u1, v1, Mth.lerp(t0, 0.55F, 0.90F), Mth.lerp(t0, 0.74F, 0.97F), 1.0F, 0.95F);
                emitDoubleQuad(waterVc, m, nMat, x0, y0a, bz0, x1, y0b, bz0, x1, y1b, bz1, x0, y1a, bz1,
                        u0, v0, u1, v1, 0.48F, 0.68F, 0.90F, 0.88F);
                emitDoubleQuad(glowWaterVc, m, nMat, x0, y0a, z0 + 0.14F, x1, y0b, z0 + 0.14F, x1, y1b, z1 + 0.14F, x0, y1a, z1 + 0.14F,
                        u0 + scroll * 0.4F, v0 * 1.2F, u1 + scroll * 0.4F, v1 * 1.2F, 0.18F, 0.76F, 0.95F, 0.34F);

                if (t1 >= 0.62F || t0 <= 0.22F) {
                    float fa = (t1 >= 0.62F) ? 0.96F : 0.85F;
                    emitDoubleQuad(foamVc, m, nMat, x0, y0a + 0.12F, z0 + 0.28F, x1, y0b + 0.12F, z0 + 0.28F,
                            x1, y1b + 0.12F, z1 + 0.28F, x0, y1a + 0.12F, z1 + 0.28F,
                            u0 * 1.4F, v0 * 1.6F, u1 * 1.4F, v1 * 1.6F, 0.96F, 0.99F, 1.0F, fa);
                    emitDoubleQuad(foamGlowVc, m, nMat, x0, y0a + 0.22F, z0 + 0.40F, x1, y0b + 0.22F, z0 + 0.40F,
                            x1, y1b + 0.22F, z1 + 0.40F, x0, y1a + 0.22F, z1 + 0.40F,
                            u0 * 1.4F - scroll, v0 * 1.6F, u1 * 1.4F - scroll, v1 * 1.6F, 0.96F, 1.0F, 1.0F, fa * 0.58F);
                }
            }
        }
        ps.popPose();
    }

    private static float tsunamiProfileY(float t) {
        if (t <= 0.78F) return Mth.sin((t / 0.78F) * (float) (Math.PI * 0.5));
        float f = (t - 0.78F) / 0.22F;
        return 1.0F - 0.18F * f * f;
    }

    private static float tsunamiProfileZ(float t) {
        return -0.25F + 0.65F * t + 0.58F * (t * t * t);
    }

    // -------------------------------------------------------------------------
    // 5. FLAT SHOCKWAVE WALL ([Z] Kaishin), SMOOTH CIRCULAR SHOCKWAVE, HAKI 2-PASS, PILLAR, RIFT, SKY SLASH
    // -------------------------------------------------------------------------
    public static void renderFlatShockwaveWall(PoseStack ps, MultiBufferSource buffers, float width, float timeTicks) {
        float halfW = width * 0.5F;
        float halfH = Math.min(4.2F, width * 0.46F);
        float scroll = -(timeTicks * 0.14F) % 1.0F;
        VertexConsumer waveGlow = glow(buffers, TEX_QUAKE_WAVE);
        VertexConsumer voidSolid = solidWhite(buffers);

        // 3 buc man song phang uon nhe noi duoi nhau (KHONG hinh ngoi sao!)
        for (int k = 0; k < 3; k++) {
            float zOff = -k * 1.45F;
            float a = 0.86F - k * 0.22F;
            float w = halfW * (1.0F - k * 0.12F);
            float h = halfH * (1.0F - k * 0.12F);
            emitTiltedFacetQuad(waveGlow, ps, -w, -h, w, -h, w * 0.92F, h, -w * 0.92F, h, 0.88F, 0.98F, 1.0F, a);
            if (k == 0) {
                // Vien cat ap luc mong phia truoc
                emitCrackRibbonZ(voidSolid, ps, -w * 0.8F, 0, w * 0.8F, 0, 0.05F, 0.08F, 0.02F, 0.03F, 0.05F, 1.0F);
                emitCrackRibbonZ(waveGlow, ps, -w, 0, w, 0, 0.08F, 0.24F, 0.96F, 1.0F, 1.0F, 0.95F);
            }
            ps.translate(0, 0, zOff * 0.25F);
        }
    }

    public static void renderSmoothCircularShockwave(PoseStack ps, MultiBufferSource buffers,
                                                     Vec3 pos, float radius, float alpha,
                                                     float r, float g, float b) {
        ps.pushPose();
        ps.translate(pos.x, pos.y, pos.z);
        VertexConsumer vc = glow(buffers, TEX_QUAKE_WAVE);
        Matrix4f m = ps.last().pose();
        Matrix3f nMat = ps.last().normal();
        int segs = 36;
        float inner = Math.max(0.15F, radius * 0.72F);
        for (int i = 0; i < segs; i++) {
            float a0 = (float) (2.0 * Math.PI * i / segs);
            float a1 = (float) (2.0 * Math.PI * (i + 1) / segs);
            float c0 = Mth.cos(a0), s0 = Mth.sin(a0);
            float c1 = Mth.cos(a1), s1 = Mth.sin(a1);
            float u0 = (i / (float) segs) * 4.0F, u1 = ((i + 1) / (float) segs) * 4.0F;
            vc.vertex(m, c0 * inner, 0.04F, s0 * inner).color(r, g, b, alpha * 0.06F).uv(u0, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(nMat, 0, 1, 0).endVertex();
            vc.vertex(m, c1 * inner, 0.04F, s1 * inner).color(r, g, b, alpha * 0.06F).uv(u1, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(nMat, 0, 1, 0).endVertex();
            vc.vertex(m, c1 * radius, 0.22F, s1 * radius).color(r, g, b, alpha).uv(u1, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(nMat, 0, 1, 0).endVertex();
            vc.vertex(m, c0 * radius, 0.22F, s0 * radius).color(r, g, b, alpha).uv(u0, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(nMat, 0, 1, 0).endVertex();
        }
        ps.popPose();
    }

    public static void renderGuraConquerorHaki(PoseStack ps, MultiBufferSource buffers,
                                               Vec3 center, float radius, float progress, long seed) {
        MaguProceduralMeshes.renderConquerorHakiBurst(ps, buffers, center, radius, progress, seed);
        for (int w = 0; w < 4; w++) {
            float wp = Mth.clamp(progress * 1.35F - w * 0.12F, 0.0F, 1.0F);
            if (wp <= 0.01F || wp >= 1.0F) continue;
            float wr = radius * (0.18F + wp * (0.86F + w * 0.10F));
            renderSmoothCircularShockwave(ps, buffers, center.add(0, -0.8 + w * 0.12, 0),
                    wr, (1.0F - wp) * 0.90F, 0.88F, 1.0F, 1.0F);
        }
    }

    public static void renderQuakePillar(PoseStack ps, MultiBufferSource buffers,
                                         float radius, float height, float progress, float timeTicks) {
        float rise = progress < 0.16F ? progress / 0.16F : 1.0F;
        float fade = progress > 0.70F ? (1.0F - progress) / 0.30F : 0.92F;
        float h = height * rise;
        float vScroll = -(timeTicks * 0.12F) % 1.0F;

        MaguProceduralMeshes.renderScrollingCylinderY(ps, glow(buffers, TEX_QUAKE_WAVE),
                0.0F, h, radius * 0.55F, radius * 0.36F, 14, 0.95F, 1.0F, 1.0F, fade * 0.92F, vScroll * 1.5F, 2.2F);
        MaguProceduralMeshes.renderScrollingCylinderY(ps, trans(buffers, TEX_QUAKE_CRACK),
                0.0F, h * 0.96F, radius, radius * 0.82F, 16, 0.65F, 0.94F, 1.0F, fade * 0.68F, vScroll, 1.8F);
    }

    public static void renderTectonicRift(PoseStack ps, MultiBufferSource buffers,
                                          Vec3 dir, float length, float width, float progress, float timeTicks) {
        float grow = Math.min(1.0F, progress * 5.0F);
        float fade = progress > 0.82F ? (1.0F - progress) / 0.18F : 0.95F;
        float len = length * grow;
        float scroll = (timeTicks * 0.02F) % 1.0F;
        ps.pushPose();
        MaguProceduralMeshes.orientPoseAlong(ps, dir);
        ps.translate(0, 0.07F, len * 0.5F);
        MaguProceduralMeshes.renderTexturedBox(ps, trans(buffers, TEX_TECTONIC_RIFT),
                width, 0.10F, len, 1.0F, 1.0F, 1.0F, fade, LightTexture.FULL_BRIGHT, 0, scroll);
        MaguProceduralMeshes.renderTexturedBox(ps, glow(buffers, TEX_QUAKE_WAVE),
                width * 0.42F, 0.14F, len, 0.88F, 0.98F, 1.0F, fade * 0.78F, LightTexture.FULL_BRIGHT, scroll, scroll);
        ps.popPose();
    }

    public static void renderSkySlash(PoseStack ps, MultiBufferSource buffers,
                                      Vec3 dir, float length, float width, float progress) {
        float open = progress < 0.18F ? progress / 0.18F : 1.0F;
        float fade = progress > 0.65F ? (1.0F - progress) / 0.35F : 1.0F;
        ps.pushPose();
        MaguProceduralMeshes.orientPoseAlong(ps, dir);
        MaguProceduralMeshes.renderBox(ps, glow(buffers, MaguProceduralMeshes.TEX_HAKI_GLOW),
                width * 1.9F * open, 0.48F, length * open, 1.0F, 0.02F, 0.14F, fade * 0.85F, LightTexture.FULL_BRIGHT);
        MaguProceduralMeshes.renderBox(ps, glow(buffers, MaguProceduralMeshes.WHITE_TEX),
                width * 0.65F * open, 0.54F, length * open, 0.96F, 1.0F, 1.0F, fade, LightTexture.FULL_BRIGHT);
        ps.popPose();
    }

    public static void renderPhantomMurakumogiri(PoseStack ps, MultiBufferSource buffers, float timeTicks) {
        VertexConsumer glowVc = glow(buffers, TEX_QUAKE_WAVE);
        MaguProceduralMeshes.renderBox(ps, glowVc, 0.10F, 2.3F, 0.10F, 0.82F, 0.96F, 1.0F, 0.82F, LightTexture.FULL_BRIGHT);
        ps.pushPose();
        ps.translate(0, 1.4F, 0.12F);
        ps.mulPose(Axis.XP.rotationDegrees(-16.0F));
        MaguProceduralMeshes.renderBox(ps, glowVc, 0.08F, 1.1F, 0.36F, 0.96F, 1.0F, 1.0F, 0.95F, LightTexture.FULL_BRIGHT);
        ps.popPose();
        ps.pushPose();
        ps.translate(0, 1.5F, 0.10F);
        renderQuakeBubble(ps, buffers, 0.72F, timeTicks, 0.95F);
        ps.popPose();
    }

    // -------------------------------------------------------------------------
    // LOW-LEVEL VORONOI & RIBBON PRIMITIVES
    // -------------------------------------------------------------------------
    private static void emitTiltedFacetQuad(VertexConsumer vc, PoseStack ps,
                                            float x0, float y0, float x1, float y1,
                                            float x2, float y2, float x3, float y3,
                                            float r, float g, float b, float a) {
        Matrix4f m = ps.last().pose();
        Matrix3f nMat = ps.last().normal();
        int l = LightTexture.FULL_BRIGHT;
        // Front face
        vc.vertex(m, x0, y0, 0).color(r, g, b, a).uv(0, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(l).normal(nMat, 0, 0, 1).endVertex();
        vc.vertex(m, x1, y1, 0).color(r, g, b, a).uv(1, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(l).normal(nMat, 0, 0, 1).endVertex();
        vc.vertex(m, x2, y2, 0).color(r, g, b, a).uv(1, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(l).normal(nMat, 0, 0, 1).endVertex();
        vc.vertex(m, x3, y3, 0).color(r, g, b, a).uv(0, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(l).normal(nMat, 0, 0, 1).endVertex();
        // Back face
        vc.vertex(m, x1, y1, 0).color(r, g, b, a).uv(1, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(l).normal(nMat, 0, 0, -1).endVertex();
        vc.vertex(m, x0, y0, 0).color(r, g, b, a).uv(0, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(l).normal(nMat, 0, 0, -1).endVertex();
        vc.vertex(m, x3, y3, 0).color(r, g, b, a).uv(0, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(l).normal(nMat, 0, 0, -1).endVertex();
        vc.vertex(m, x2, y2, 0).color(r, g, b, a).uv(1, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(l).normal(nMat, 0, 0, -1).endVertex();
    }

    private static void emitCrackRibbonZ(VertexConsumer vc, PoseStack ps,
                                         float ax, float ay, float bx, float by,
                                         float z, float halfW, float r, float g, float b, float a) {
        emitTaperedCrackZ(vc, ps, ax, ay, bx, by, z, halfW, halfW, r, g, b, a);
    }

    private static void emitTaperedCrackZ(VertexConsumer vc, PoseStack ps,
                                          float ax, float ay, float bx, float by,
                                          float z, float w0, float w1,
                                          float r, float g, float b, float a) {
        float dx = bx - ax, dy = by - ay;
        float len = Mth.sqrt(dx * dx + dy * dy);
        if (len < 1e-4F) return;
        float px = -dy / len, py = dx / len;
        Matrix4f m = ps.last().pose();
        Matrix3f nMat = ps.last().normal();
        int l = LightTexture.FULL_BRIGHT;

        float x0 = ax - px * w0, y0 = ay - py * w0;
        float x1 = ax + px * w0, y1 = ay + py * w0;
        float x2 = bx + px * w1, y2 = by + py * w1;
        float x3 = bx - px * w1, y3 = by - py * w1;

        vc.vertex(m, x0, y0, z).color(r, g, b, a).uv(0, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(l).normal(nMat, 0, 0, 1).endVertex();
        vc.vertex(m, x1, y1, z).color(r, g, b, a).uv(1, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(l).normal(nMat, 0, 0, 1).endVertex();
        vc.vertex(m, x2, y2, z).color(r, g, b, a).uv(1, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(l).normal(nMat, 0, 0, 1).endVertex();
        vc.vertex(m, x3, y3, z).color(r, g, b, a).uv(0, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(l).normal(nMat, 0, 0, 1).endVertex();

        vc.vertex(m, x1, y1, z).color(r, g, b, a).uv(1, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(l).normal(nMat, 0, 0, -1).endVertex();
        vc.vertex(m, x0, y0, z).color(r, g, b, a).uv(0, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(l).normal(nMat, 0, 0, -1).endVertex();
        vc.vertex(m, x3, y3, z).color(r, g, b, a).uv(0, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(l).normal(nMat, 0, 0, -1).endVertex();
        vc.vertex(m, x2, y2, z).color(r, g, b, a).uv(1, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(l).normal(nMat, 0, 0, -1).endVertex();
    }

    private static void emitDoubleQuad(VertexConsumer vc, Matrix4f m, Matrix3f nMat,
                                       float x0, float y0, float z0, float x1, float y1, float z1,
                                       float x2, float y2, float z2, float x3, float y3, float z3,
                                       float u0, float v0, float u1, float v1,
                                       float r, float g, float b, float a) {
        int l = LightTexture.FULL_BRIGHT;
        vc.vertex(m, x0, y0, z0).color(r, g, b, a).uv(u0, v0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(l).normal(nMat, 0, 1, 0).endVertex();
        vc.vertex(m, x1, y1, z1).color(r, g, b, a).uv(u1, v0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(l).normal(nMat, 0, 1, 0).endVertex();
        vc.vertex(m, x2, y2, z2).color(r, g, b, a).uv(u1, v1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(l).normal(nMat, 0, 1, 0).endVertex();
        vc.vertex(m, x3, y3, z3).color(r, g, b, a).uv(u0, v1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(l).normal(nMat, 0, 1, 0).endVertex();

        vc.vertex(m, x1, y1, z1).color(r, g, b, a).uv(u1, v0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(l).normal(nMat, 0, -1, 0).endVertex();
        vc.vertex(m, x0, y0, z0).color(r, g, b, a).uv(u0, v0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(l).normal(nMat, 0, -1, 0).endVertex();
        vc.vertex(m, x3, y3, z3).color(r, g, b, a).uv(u0, v1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(l).normal(nMat, 0, -1, 0).endVertex();
        vc.vertex(m, x2, y2, z2).color(r, g, b, a).uv(u1, v1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(l).normal(nMat, 0, -1, 0).endVertex();
    }
}
