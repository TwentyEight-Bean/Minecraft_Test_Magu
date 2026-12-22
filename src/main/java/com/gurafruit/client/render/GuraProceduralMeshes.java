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
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

import java.util.Random;

/**
 * BIG UPDATE v3.0 — Thu vien Custom 3D Procedural Mesh co DO NOI KHOI THUC SU (Volumetric 3D Relief):
 *  1. SpatialFractureMesh (4-PASS VORONOI 3D EXTRUDED PRISMS):
 *     - 24 mang pha le Voronoi 3D co BE DAY THUC SU (front + back + 4 mat vat canh sang) xoay nghieng +-6..14 do!
 *     - Pass 1: Khe hu vo den tuyen Opaque (#030508).
 *     - Pass 2: Vien ran trang choi + tan sac 2 mep (#D8F8FF / #9BB5FF).
 *     - Pass 4: Vo vun thanh hang chuc lang kinh 3D quay tron trong khong gian.
 *  2. Volumetric 3D TsunamiWaveMesh (Song Bien Dai Duong That):
 *     - Khoi 3D kin co chieu day: mat lom trong ong song toi tham (#031829), phan dinh xuyen sang xanh ngoc (#1CA0BE),
 *       mat lung doc, 2 nap ben hong (khong mong nhu to giay!), truc bot cuon 3D o mep song & tham bot trang duoi chan!
 *  3. QuakeBubbleMesh, Volumetric Shockwave Wall, Layered Quake Pillar & 2-Pass Conqueror's Haki (KHONG song ngoi sao!).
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
    // 1. 4-PASS 3D EXTRUDED VORONOI SPATIAL FRACTURE MESH (CO DO NOI KHOI THUC SU!)
    // -------------------------------------------------------------------------
    /**
     * 4-PASS 3D VORONOI SPATIAL FRACTURE (v4.1):
     *  - Giu nguyen tron ven ve dep cua tam kinh vo khong gian NGAY TU TICK 0 (khong an bot vong nao!),
     *    sau do kich thuoc lan rong & nut bu ra them + moc them 8 nhanh nut ria ngoai (outer fracture spurs)
     *    va rung cang dan cho den dung luc vo tung!
     */
    public static void renderVoronoiSpatialFracture(PoseStack ps, MultiBufferSource buffers,
                                                    Vec3 normalDir, float size, int seed,
                                                    float progress, float timeTicks) {
        // Xuat hien nhanh & dut khoat (0..2t), giu nguyen mang kinh day du trong khi size da tu dong lan rong tu startSize -> endSize!
        float pop = progress < 0.05F ? Mth.lerp(progress / 0.05F, 0.72F, 1.0F) : 1.0F;
        float fade = progress > 0.92F ? Mth.clamp((1.0F - progress) / 0.08F, 0.0F, 1.0F) : 1.0F;
        float half = size * 0.5F * pop;

        // Do rung cang dan khi kinh sap chiu het noi!
        float tension = 0.015F + (progress > 0.55F ? ((progress - 0.55F) / 0.45F) * 0.06F : 0.0F);
        float tremor = Mth.sin(timeTicks * (3.2F + progress * 4.5F) + seed) * tension;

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
                float rf = ringFracs[r] * (0.82F + rand.nextFloat() * 0.34F);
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

        // === PASS 3: DU 24 LANG KINH PHA LE VORONOI 3D CO BE DAY NGAY TU DAU ===
        float prismDepth = Mth.clamp(size * 0.025F, 0.12F, 0.36F);
        float preShatterGleam = progress > 0.75F ? 1.0F + ((progress - 0.75F) / 0.25F) * 0.70F : 1.0F;
        for (int r = 0; r < rings; r++) {
            for (int s = 0; s < spokes; s++) {
                int sNext = (s + 1) % spokes;
                float x0 = vx[r][s],     y0 = vy[r][s];
                float x1 = vx[r][sNext], y1 = vy[r][sNext];
                float x2 = vx[r + 1][sNext], y2 = vy[r + 1][sNext];
                float x3 = vx[r + 1][s],     y3 = vy[r + 1][s];
                float cx = (x0 + x1 + x2 + x3) * 0.25F;
                float cy = (y0 + y1 + y2 + y3) * 0.25F;

                float tiltPitch = ((rand.nextFloat() - 0.5F) * 2.0F) * 14.0F + Mth.sin(timeTicks * 0.9F + s * 1.7F + r) * (1.8F + progress * 2.5F);
                float tiltYaw = ((rand.nextFloat() - 0.5F) * 2.0F) * 14.0F + Mth.cos(timeTicks * 0.8F + r * 2.3F) * (1.6F + progress * 2.2F);
                float zOffset = (rand.nextFloat() - 0.5F) * 0.18F;
                float facetAlpha = (0.16F + rand.nextFloat() * 0.13F) * fade;
                float glint = 0.78F + 0.22F * Math.abs(Mth.sin(tiltPitch * 0.25F + timeTicks * 0.08F));
                float depth = prismDepth * (0.75F + rand.nextFloat() * 0.55F);

                ps.pushPose();
                ps.translate(cx, cy, zOffset);
                ps.mulPose(Axis.XP.rotationDegrees(tiltPitch));
                ps.mulPose(Axis.YP.rotationDegrees(tiltYaw));
                float shrink = 0.93F;
                emitExtrudedCrystalPrism(facetTrans, prismGlow, ps,
                        (x0 - cx) * shrink, (y0 - cy) * shrink,
                        (x1 - cx) * shrink, (y1 - cy) * shrink,
                        (x2 - cx) * shrink, (y2 - cy) * shrink,
                        (x3 - cx) * shrink, (y3 - cy) * shrink,
                        depth, 0.84F * glint, 0.96F * glint, 1.00F, facetAlpha, Math.min(1.0F, fade * 0.52F * preShatterGleam));
                ps.popPose();
            }
        }

        // === PASS 1 & 2: KHE NUT HU VO DEN TUYEN + VIEN RAN TAN SAC (DAY DAN & MOC THEM NHANH RAN NGOAI!) ===
        float coreScale = Math.max(0.050F, size * 0.016F) * (0.88F + progress * 0.34F);
        float chromaShift = coreScale * 0.95F;
        float crackZ = prismDepth * 0.62F;

        for (int s = 0; s < spokes; s++) {
            for (int r = 0; r < rings; r++) {
                float ax = vx[r][s], ay = vy[r][s];
                float bx = vx[r + 1][s], by = vy[r + 1][s];
                float w0 = coreScale * (1.28F - r * 0.30F);
                float w1 = coreScale * (0.98F - r * 0.28F);

                emitTaperedCrackZ(prismGlow, ps, ax - chromaShift, ay + chromaShift * 0.5F, bx - chromaShift, by + chromaShift * 0.5F,
                        -crackZ * 0.7F, w0 * 1.85F, w1 * 1.75F, 0.85F, 0.97F, 1.00F, fade * 0.70F);
                emitTaperedCrackZ(prismGlow, ps, ax + chromaShift, ay - chromaShift * 0.5F, bx + chromaShift, by - chromaShift * 0.5F,
                        -crackZ * 0.7F, w0 * 1.85F, w1 * 1.75F, 0.61F, 0.71F, 1.00F, fade * 0.62F);
                emitTaperedCrackZ(prismGlow, ps, ax, ay, bx, by, crackZ * 0.85F, w0 * 1.68F, w1 * 1.55F, 1.0F, 1.0F, 1.0F, fade * 0.96F);
                if (fade > 0.15F) {
                    emitTaperedCrackZ(voidSolid, ps, ax, ay, bx, by, crackZ, w0 * 0.88F, w1 * 0.78F, 0.012F, 0.020F, 0.032F, 1.0F);
                    emitTaperedCrackZ(voidSolid, ps, ax, ay, bx, by, -crackZ, w0 * 0.88F, w1 * 0.78F, 0.012F, 0.020F, 0.032F, 1.0F);
                }
            }

            // Nhanh nut ria ngoai (Outer Creeping Fracture Spurs) tu tu moc dai ra tu vong ngoai khi progress: 0.20 -> 0.90!
            float spurProg = Mth.clamp((progress - 0.18F - (s % 3) * 0.08F) / 0.55F, 0.0F, 1.0F);
            if (spurProg > 0.02F) {
                float ox = vx[rings][s], oy = vy[rings][s];
                float ang = baseAngles[s] + ((s % 2 == 0) ? 0.18F : -0.18F);
                float spurLen = half * 0.36F * spurProg;
                float ex = ox + Mth.cos(ang) * spurLen;
                float ey = oy + Mth.sin(ang) * spurLen;
                float sw = coreScale * 0.62F;
                emitTaperedCrackZ(prismGlow, ps, ox, oy, ex, ey, crackZ * 0.80F, sw * 1.6F, sw * 0.25F, 0.95F, 0.99F, 1.0F, fade * 0.92F);
                if (fade > 0.15F) {
                    emitTaperedCrackZ(voidSolid, ps, ox, oy, ex, ey, crackZ * 0.95F, sw * 0.72F, sw * 0.12F, 0.012F, 0.020F, 0.032F, 1.0F);
                }
            }
        }

        for (int r = 1; r <= rings; r++) {
            for (int s = 0; s < spokes; s++) {
                if (r == rings && ((s + seed) % 3 == 0)) continue;
                int sNext = (s + 1) % spokes;
                float ax = vx[r][s], ay = vy[r][s];
                float bx = vx[r][sNext], by = vy[r][sNext];
                float w = coreScale * (0.74F - r * 0.14F);

                emitTaperedCrackZ(prismGlow, ps, ax, ay, bx, by, crackZ * 0.80F, w * 1.65F, w * 1.45F, 0.92F, 0.98F, 1.0F, fade * 0.90F);
                if (fade > 0.15F) {
                    emitTaperedCrackZ(voidSolid, ps, ax, ay, bx, by, crackZ * 0.95F, w * 0.76F, w * 0.68F, 0.012F, 0.020F, 0.032F, 1.0F);
                    emitTaperedCrackZ(voidSolid, ps, ax, ay, bx, by, -crackZ * 0.95F, w * 0.76F, w * 0.68F, 0.012F, 0.020F, 0.032F, 1.0F);
                }
            }
        }

        if (fade > 0.15F) {
            MaguProceduralMeshes.renderSphere(ps, voidSolid, coreScale * 2.2F, 6, 8, 0.01F, 0.018F, 0.03F, 1.0F, LightTexture.FULL_BRIGHT);
        }
        MaguProceduralMeshes.renderSphere(ps, prismGlow, coreScale * 3.2F, 6, 8, 0.96F, 1.0F, 1.0F, fade * 0.72F, LightTexture.FULL_BRIGHT);
        ps.popPose();
    }

    // -------------------------------------------------------------------------
    // PASS 4: 3D EXTRUDED CRYSTAL SHATTER BURST & SKY RAIN SHARDS
    // -------------------------------------------------------------------------
    public static void renderVoronoiShatterBurst(PoseStack ps, MultiBufferSource buffers,
                                                 Vec3 center, float size, float progress, long seed) {
        VertexConsumer glassVc = trans(buffers, TEX_QUAKE_CRACK);
        VertexConsumer rimGlow = glow(buffers, MaguProceduralMeshes.WHITE_TEX);
        Random rand = new Random(seed);
        float fade = Mth.clamp(1.0F - progress, 0.0F, 1.0F);

        for (int i = 0; i < 30; i++) {
            double yaw = rand.nextDouble() * Math.PI * 2.0;
            double pitch = (rand.nextDouble() - 0.35) * Math.PI * 0.9;
            float spd = size * (0.45F + rand.nextFloat() * 0.85F);
            double x = center.x + Math.cos(yaw) * Math.cos(pitch) * spd * progress;
            double y = center.y + Math.sin(pitch) * spd * progress - progress * progress * 2.6;
            double z = center.z + Math.sin(yaw) * Math.cos(pitch) * spd * progress;

            float sx = (0.28F + rand.nextFloat() * 0.44F) * Math.min(2.0F, size * 0.16F);
            float sy = sx * (0.65F + rand.nextFloat() * 0.75F);

            ps.pushPose();
            ps.translate(x, y, z);
            ps.mulPose(Axis.YP.rotationDegrees(progress * 420.0F + i * 47F));
            ps.mulPose(Axis.XP.rotationDegrees(progress * 310.0F + i * 29F));
            ps.mulPose(Axis.ZP.rotationDegrees(i * 33F));
            emitExtrudedCrystalPrism(glassVc, rimGlow, ps,
                    -sx, -sy * 0.8F, sx * 0.9F, -sy, sx, sy * 0.7F, -sx * 0.7F, sy,
                    sx * 0.34F, 0.86F, 0.97F, 1.0F, fade * 0.56F, fade * 0.85F);
            ps.popPose();
        }
    }

    public static void renderSkyRainShards(PoseStack ps, MultiBufferSource buffers,
                                           Vec3 skyCenter, float radius, float progress, long seed) {
        VertexConsumer glassVc = trans(buffers, TEX_QUAKE_CRACK);
        VertexConsumer rimGlow = glow(buffers, MaguProceduralMeshes.WHITE_TEX);
        Random rand = new Random(seed);
        float fade = Mth.clamp(1.0F - progress * 0.95F, 0.0F, 1.0F);

        for (int i = 0; i < 84; i++) {
            double ang = rand.nextDouble() * Math.PI * 2.0;
            double dist = Math.sqrt(rand.nextDouble()) * radius * 0.92;
            float fallSpeed = 16.0F + rand.nextFloat() * 16.0F;
            double x = skyCenter.x + Math.cos(ang) * dist;
            double y = skyCenter.y + (rand.nextDouble() - 0.3) * 7.0 - progress * progress * fallSpeed;
            double z = skyCenter.z + Math.sin(ang) * dist;
            float s = 0.55F + rand.nextFloat() * 0.85F;

            ps.pushPose();
            ps.translate(x, y, z);
            ps.mulPose(Axis.YP.rotationDegrees(progress * 320.0F + i * 31F));
            ps.mulPose(Axis.XP.rotationDegrees(progress * 260.0F + i * 53F));
            emitExtrudedCrystalPrism(glassVc, rimGlow, ps,
                    -s, -s * 0.6F, s * 0.8F, -s, s, s * 0.8F, -s * 0.7F, s,
                    s * 0.28F, 0.86F, 0.97F, 1.0F, fade * 0.50F, fade * 0.86F);
            ps.popPose();
        }
    }

    public static void renderSkyVoronoiWeb(PoseStack ps, MultiBufferSource buffers,
                                           Vec3 skyPos, float size, float progress, float timeTicks, float tiltDeg) {
        ps.pushPose();
        ps.translate(skyPos.x, skyPos.y, skyPos.z);
        ps.mulPose(Axis.ZP.rotationDegrees(tiltDeg * 0.85F));
        renderVoronoiSpatialFracture(ps, buffers, new Vec3(0, -1, 0), size, 9001, progress, timeTicks);
        ps.translate(0, -2.8, 0);
        renderVoronoiSpatialFracture(ps, buffers, new Vec3(0.24, -0.95, 0.14), size * 0.78F, 9002, progress, timeTicks * 1.1F);
        ps.popPose();
    }

    // -------------------------------------------------------------------------
    // 2. VOLUMETRIC 3D TERRAIN-CONFORMING OCEAN TSUNAMI WAVE (v3.1)
    //    - Tung cot x doc be rong 20b tu do cao do mat dat that (sampleSolidGroundOffset) de chan song
    //      BAM KHIT 100% len doi cao, thung lung & doc nghieng — khong lo lung, khong xuyen nui!
    // -------------------------------------------------------------------------
    public static void renderTsunamiWave(PoseStack ps, MultiBufferSource buffers, Level level,
                                         Vec3 worldPos, Vec3 moveDir,
                                         float width, float height, float progress, float timeTicks) {
        float rise = progress < 0.12F ? progress / 0.12F : (progress > 0.92F ? (1.0F - progress) / 0.08F : 1.0F);
        float h = height * rise;
        float halfW = width * 0.5F;
        if (h <= 0.35F) return;

        Vec3 fwd = new Vec3(moveDir.x, 0, moveDir.z);
        if (fwd.lengthSqr() < 1e-5) fwd = new Vec3(0, 0, 1);
        fwd = fwd.normalize();
        // Sau Axis.YP.rotation(atan2(fwd.x, fwd.z)): local +Z = (fwd.x, 0, fwd.z) va local +X = (fwd.z, 0, -fwd.x)!
        Vec3 localRight = new Vec3(fwd.z, 0, -fwd.x);

        int vSteps = 12, xSteps = 12;
        // Tinh truoc cao do dia hinh (offset Y so voi worldPos.y) cho tung lat cat ngang x (0..xSteps)
        float[] sliceGroundY = new float[xSteps + 1];
        for (int ix = 0; ix <= xSteps; ix++) {
            float xLocal = Mth.lerp(ix / (float) xSteps, -halfW, halfW);
            double wx = worldPos.x + localRight.x * xLocal;
            double wz = worldPos.z + localRight.z * xLocal;
            sliceGroundY[ix] = sampleSolidGroundOffset(level, wx, worldPos.y, wz);
        }
        // Lam muot 1 pass de mat song uon mem mai qua bac thang 1 block
        float[] smoothY = sliceGroundY.clone();
        for (int ix = 1; ix < xSteps; ix++) {
            smoothY[ix] = sliceGroundY[ix - 1] * 0.25F + sliceGroundY[ix] * 0.50F + sliceGroundY[ix + 1] * 0.25F;
        }

        float scroll = (timeTicks * 0.068F) % 1.0F;
        ps.pushPose();
        ps.mulPose(Axis.YP.rotation((float) Math.atan2(fwd.x, fwd.z)));

        VertexConsumer waterVc = trans(buffers, TEX_TSUNAMI_WATER);
        VertexConsumer subsurfGlow = glow(buffers, TEX_TSUNAMI_WATER);
        VertexConsumer foamVc = trans(buffers, TEX_TSUNAMI_FOAM);
        VertexConsumer foamGlow = glow(buffers, TEX_TSUNAMI_FOAM);

        Matrix4f m = ps.last().pose();
        Matrix3f nMat = ps.last().normal();

        for (int ix = 0; ix < xSteps; ix++) {
            float fx0 = ix / (float) xSteps, fx1 = (ix + 1) / (float) xSteps;
            float x0 = Mth.lerp(fx0, -halfW, halfW), x1 = Mth.lerp(fx1, -halfW, halfW);
            float gy0 = smoothY[ix];
            float gy1 = smoothY[ix + 1];
            float arch0 = 0.70F + 0.30F * Mth.sin(fx0 * (float) Math.PI) + 0.045F * Mth.sin(fx0 * 14.0F + timeTicks * 0.25F);
            float arch1 = 0.70F + 0.30F * Mth.sin(fx1 * (float) Math.PI) + 0.045F * Mth.sin(fx1 * 14.0F + timeTicks * 0.25F);
            float u0 = fx0 * 3.5F, u1 = fx1 * 3.5F;

            for (int iv = 0; iv < vSteps; iv++) {
                float t0 = iv / (float) vSteps, t1 = (iv + 1) / (float) vSteps;

                // Chan song (t=0) bam sat gy0/gy1 cua dia hinh; dinh song (t=1) giu dang hong uy luc muot ma!
                float gBlend0 = 1.0F - t0 * 0.55F;
                float gBlend1 = 1.0F - t1 * 0.55F;
                float fy0a = gy0 * gBlend0 + tsunamiFrontY(t0) * h * arch0;
                float fy0b = gy1 * gBlend0 + tsunamiFrontY(t0) * h * arch1;
                float fy1a = gy0 * gBlend1 + tsunamiFrontY(t1) * h * arch0;
                float fy1b = gy1 * gBlend1 + tsunamiFrontY(t1) * h * arch1;
                float fz0 = tsunamiFrontZ(t0) * h * 0.62F, fz1 = tsunamiFrontZ(t1) * h * 0.62F;

                float thick0 = Mth.lerp(t0, 6.4F, 1.35F);
                float thick1 = Mth.lerp(t1, 6.4F, 1.35F);
                float by0a = gy0 * gBlend0 + tsunamiBackY(t0) * h * arch0;
                float by0b = gy1 * gBlend0 + tsunamiBackY(t0) * h * arch1;
                float by1a = gy0 * gBlend1 + tsunamiBackY(t1) * h * arch0;
                float by1b = gy1 * gBlend1 + tsunamiBackY(t1) * h * arch1;
                float bz0 = fz0 - thick0, bz1 = fz1 - thick1;

                float v0 = t0 * 2.8F - scroll * 2.2F, v1 = t1 * 2.8F - scroll * 2.2F;

                float barrelShadow = (t0 < 0.45F) ? Mth.lerp(t0 / 0.45F, 0.50F, 0.84F) : Mth.lerp((t0 - 0.45F) / 0.55F, 0.84F, 1.00F);
                float rCol = barrelShadow * 0.88F;
                float gCol = Mth.clamp(barrelShadow * 1.04F, 0, 1);
                float bCol = Mth.clamp(barrelShadow * 1.08F, 0, 1);

                emitDoubleQuad(waterVc, m, nMat, x0, fy0a, fz0, x1, fy0b, fz0, x1, fy1b, fz1, x0, fy1a, fz1,
                        u0, v0, u1, v1, rCol, gCol, bCol, 0.96F);
                emitDoubleQuad(waterVc, m, nMat, x0, by0a, bz0, x1, by0b, bz0, x1, by1b, bz1, x0, by1a, bz1,
                        u0, v0, u1, v1, rCol * 0.65F, gCol * 0.78F, bCol * 0.90F, 0.94F);

                if (ix == 0) {
                    emitDoubleQuad(waterVc, m, nMat, x0, by0a, bz0, x0, fy0a, fz0, x0, fy1a, fz1, x0, by1a, bz1,
                            0, v0, 1, v1, rCol * 0.70F, gCol * 0.84F, bCol * 0.94F, 0.94F);
                }
                if (ix == xSteps - 1) {
                    emitDoubleQuad(waterVc, m, nMat, x1, fy0b, fz0, x1, by0b, bz0, x1, by1b, bz1, x1, fy1b, fz1,
                            0, v0, 1, v1, rCol * 0.70F, gCol * 0.84F, bCol * 0.94F, 0.94F);
                }

                if (t0 >= 0.38F && t1 <= 0.92F) {
                    emitDoubleQuad(subsurfGlow, m, nMat, x0, fy0a, fz0 + 0.14F, x1, fy0b, fz0 + 0.14F, x1, fy1b, fz1 + 0.14F, x0, fy1a, fz1 + 0.14F,
                            u0 + scroll * 0.35F, v0 * 1.1F, u1 + scroll * 0.35F, v1 * 1.1F, 0.12F, 0.74F, 0.88F, 0.32F);
                }

                if (t1 >= 0.66F || t0 <= 0.24F) {
                    float fa = (t1 >= 0.66F) ? 0.97F : 0.88F;
                    emitDoubleQuad(foamVc, m, nMat, x0, fy0a + 0.15F, fz0 + 0.32F, x1, fy0b + 0.15F, fz0 + 0.32F,
                            x1, fy1b + 0.15F, fz1 + 0.32F, x0, fy1a + 0.15F, fz1 + 0.32F,
                            u0 * 1.3F, v0 * 1.5F, u1 * 1.3F, v1 * 1.5F, 0.95F, 0.99F, 1.0F, fa);
                    emitDoubleQuad(foamGlow, m, nMat, x0, fy0a + 0.24F, fz0 + 0.44F, x1, fy0b + 0.24F, fz0 + 0.44F,
                            x1, fy1b + 0.24F, fz1 + 0.44F, x0, fy1a + 0.24F, fz1 + 0.44F,
                            u0 * 1.3F - scroll, v0 * 1.5F, u1 * 1.3F - scroll, v1 * 1.5F, 0.92F, 0.99F, 1.0F, fa * 0.48F);
                }
            }

            // Tham bot trang chan song BAM SAT CAO DO DIA HINH gy0..gy1!
            emitDoubleQuad(foamVc, m, nMat, x0, gy0 + 0.16F, 2.2F, x1, gy1 + 0.16F, 2.2F,
                    x1, gy1 + 0.85F, -1.2F, x0, gy0 + 0.85F, -1.2F,
                    u0, -scroll * 3.0F, u1, 2.0F - scroll * 3.0F, 0.92F, 0.98F, 1.0F, 0.88F);
            emitDoubleQuad(foamVc, m, nMat, x0, gy0 + 0.12F, -4.2F, x1, gy1 + 0.12F, -4.2F,
                    x1, gy1 + 0.10F, -10.5F, x0, gy0 + 0.10F, -10.5F,
                    u0, scroll * 2.0F, u1, 2.0F + scroll * 2.0F, 0.80F, 0.94F, 0.98F, 0.56F);
        }

        // Truc bot song 3D cuon tron doc mep dinh
        float crestZ = tsunamiFrontZ(1.0F) * h * 0.62F + 0.25F;
        float crestY = tsunamiFrontY(1.0F) * h * 0.92F + smoothY[xSteps / 2] * 0.45F;
        ps.pushPose();
        ps.translate(0, crestY, crestZ);
        ps.mulPose(Axis.ZP.rotationDegrees(90.0F));
        ps.mulPose(Axis.YP.rotationDegrees(timeTicks * 22.0F));
        MaguProceduralMeshes.renderScrollingCylinderY(ps, foamVc, -halfW * 0.92F, halfW * 0.92F,
                1.35F, 1.35F, 14, 0.95F, 0.99F, 1.0F, 0.92F, scroll * 2.0F, 3.0F);
        ps.popPose();

        ps.popPose();
    }

    private static float sampleSolidGroundOffset(Level level, double wx, double baseWorldY, double wz) {
        if (level == null) return 0.0F;
        int bx = Mth.floor(wx);
        int bz = Mth.floor(wz);
        int by = Mth.floor(baseWorldY);
        BlockPos.MutableBlockPos mp = new BlockPos.MutableBlockPos();
        for (int dy = 5; dy >= -6; dy--) {
            mp.set(bx, by + dy, bz);
            BlockState st = level.getBlockState(mp);
            if (st.blocksMotion() && !st.is(BlockTags.LEAVES) && !st.is(BlockTags.LOGS)) {
                BlockState ab = level.getBlockState(mp.above());
                if (!ab.blocksMotion() || ab.is(BlockTags.LEAVES) || ab.is(BlockTags.LOGS)) {
                    return Mth.clamp((float) ((mp.getY() + 1.0) - baseWorldY), -5.0F, 5.0F);
                }
            }
        }
        return 0.0F;
    }

    private static float tsunamiFrontY(float t) {
        if (t <= 0.76F) return Mth.sin((t / 0.76F) * (float) (Math.PI * 0.5));
        float f = (t - 0.76F) / 0.24F;
        return 1.0F - 0.22F * f * f;
    }

    private static float tsunamiFrontZ(float t) {
        return -0.22F + 0.62F * t + 0.66F * (t * t * t);
    }

    private static float tsunamiBackY(float t) {
        return Mth.sin(t * (float) (Math.PI * 0.5)) * 0.94F;
    }

    /**
     * Vet dap kinh mong phang nam ngang ngay duoi de giay cho [F] Air Step
     * (KHONG ve khoi cau tron hay vong tron lon che mat!).
     */
    public static void renderAirStepCrack(PoseStack ps, MultiBufferSource buffers,
                                          Vec3 pos, float size, float progress, float yawDeg) {
        float fade = Mth.clamp(1.0F - progress, 0.0F, 1.0F);
        float half = size * 0.5F * (0.75F + progress * 0.45F);
        VertexConsumer glowVc = glow(buffers, TEX_QUAKE_CRACK);
        VertexConsumer voidVc = solidWhite(buffers);

        ps.pushPose();
        ps.translate(pos.x, pos.y, pos.z);
        ps.mulPose(Axis.YP.rotationDegrees(-yawDeg));
        ps.mulPose(Axis.XP.rotationDegrees(90.0F)); // Nam phang tuyet doi duoi long ban chan!

        // 5 tia nut mong sac lan ra tu goi chan (khong co khoi tron!)
        for (int i = 0; i < 5; i++) {
            float a = (float) (2.0 * Math.PI * i / 5.0) + 0.3F;
            float ex = Mth.cos(a) * half;
            float ey = Mth.sin(a) * half;
            emitTaperedCrackZ(glowVc, ps, 0, 0, ex, ey, 0.01F, 0.075F, 0.015F, 0.92F, 0.99F, 1.0F, fade * 0.92F);
            if (fade > 0.25F) {
                emitTaperedCrackZ(voidVc, ps, 0, 0, ex * 0.75F, ey * 0.75F, 0.02F, 0.032F, 0.008F, 0.02F, 0.03F, 0.05F, 1.0F);
            }
        }
        ps.popPose();
    }

    // -------------------------------------------------------------------------
    // 3. QUAKE BUBBLE, DIVE CONE, VOLUMETRIC SHOCKWAVE WALL, PILLAR, RIFT, SKY SLASH, HAKI 2-PASS
    // -------------------------------------------------------------------------
    /**
     * HIEU UNG GIA TOC SIEU AM CHO [F] SLAM_DIVE & [R] METEOR SLAM (Thay hoan toan hinh chu V nhua cu!):
     *  - Xoay dung theo vector van toc lao 3D thuc te (dir).
     *  - 4 Vong nen khong khi sieu am (Mach Collars) truot nhanh ve phia sau lung.
     *  - 10 Dai gio xe khong khi (Kinetic Speed Streaks) chay vuot qua hai ben vai tao cam giac toc do cuc gat!
     */
    public static void renderKineticDiveVfx(PoseStack ps, MultiBufferSource buffers,
                                            Vec3 pos, Vec3 velocity, float timeTicks) {
        Vec3 dir = velocity.lengthSqr() > 1e-4 ? velocity.normalize() : new Vec3(0, -1, 0);
        VertexConsumer waveGlow = glow(buffers, TEX_QUAKE_WAVE);
        VertexConsumer whiteGlow = glow(buffers, MaguProceduralMeshes.WHITE_TEX);

        ps.pushPose();
        ps.translate(pos.x, pos.y + 0.95, pos.z);
        MaguProceduralMeshes.orientPoseAlong(ps, dir); // +Z = huong lao, -Z = phia sau duoi!

        // 1) 4 Vong nen am thanh (Sonic Mach Collars) truot nguoc ve phia sau voi toc do cao!
        for (int k = 0; k < 4; k++) {
            float cyc = ((timeTicks * 0.24F + k * 0.25F) % 1.0F);
            float zBack = 0.65F - cyc * 4.8F; // Truot tu mui (+0.65) ra duoi (-4.15)
            float rad = 0.55F + cyc * 1.45F;
            float ringAlpha = Mth.sin(cyc * (float) Math.PI) * 0.72F;
            if (ringAlpha <= 0.04F) continue;
            renderVerticalShockCollarZ(ps, waveGlow, zBack, rad, rad * 0.22F, 0.84F, 0.97F, 1.00F, ringAlpha);
        }

        // 2) 10 Dai gio xe toc do cao (Speed Lines) vuot qua 2 ben nguoi!
        for (int i = 0; i < 10; i++) {
            float ang = (float) (2.0 * Math.PI * i / 10.0) + timeTicks * 0.08F;
            float cyc = ((timeTicks * 0.30F + i * 0.19F) % 1.0F);
            float radial = 0.65F + (i % 3) * 0.34F;
            float sx = Mth.cos(ang) * radial;
            float sy = Mth.sin(ang) * radial;
            float zHead = 0.95F - cyc * 3.8F;
            float len = 1.65F + (i % 2) * 0.95F;
            float streakAlpha = Mth.sin(cyc * (float) Math.PI) * 0.78F;
            if (streakAlpha <= 0.04F) continue;
            MaguProceduralMeshes.renderTaperedLightningSegment(ps, whiteGlow,
                    new Vec3(sx, sy, zHead), new Vec3(sx * 1.18F, sy * 1.18F, zHead - len),
                    0.055F, 0.010F, 0.88F, 0.98F, 1.00F, streakAlpha);
        }
        ps.popPose();
    }

    private static void renderVerticalShockCollarZ(PoseStack ps, VertexConsumer vc, float z, float radius,
                                                   float thickness, float r, float g, float b, float a) {
        Matrix4f m = ps.last().pose();
        Matrix3f nMat = ps.last().normal();
        int l = LightTexture.FULL_BRIGHT;
        int segs = 24;
        float inner = Math.max(0.1F, radius - thickness);
        for (int i = 0; i < segs; i++) {
            float a0 = (float) (2.0 * Math.PI * i / segs);
            float a1 = (float) (2.0 * Math.PI * (i + 1) / segs);
            float c0 = Mth.cos(a0), s0 = Mth.sin(a0);
            float c1 = Mth.cos(a1), s1 = Mth.sin(a1);
            vc.vertex(m, c0 * inner, s0 * inner, z + 0.18F).color(r, g, b, a * 0.12F).uv(0, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(l).normal(nMat, 0, 0, 1).endVertex();
            vc.vertex(m, c1 * inner, s1 * inner, z + 0.18F).color(r, g, b, a * 0.12F).uv(1, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(l).normal(nMat, 0, 0, 1).endVertex();
            vc.vertex(m, c1 * radius, s1 * radius, z - 0.25F).color(r, g, b, a).uv(1, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(l).normal(nMat, 0, 0, 1).endVertex();
            vc.vertex(m, c0 * radius, s0 * radius, z - 0.25F).color(r, g, b, a).uv(0, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(l).normal(nMat, 0, 0, 1).endVertex();
        }
    }

    /**
     * Tang Kinh Khong Gian bi DAM XUYEN VO NGAY khi lao xuong o [F] Sovereign's Leap!
     * (Khung kinh vo co lo thung o giua noi nhan vat vua xuyen qua + tia nut chop sang 0.5s!)
     */
    public static void renderPiercedGlassWall(PoseStack ps, MultiBufferSource buffers,
                                              Vec3 pos, Vec3 dirPoint, float size, float progress, long seed) {
        Vec3 normal = dirPoint.subtract(pos);
        if (normal.lengthSqr() < 1e-5) normal = new Vec3(0, -1, 0);
        else normal = normal.normalize();

        float fade = Mth.clamp(1.0F - progress, 0.0F, 1.0F);
        float expand = 0.85F + progress * 0.55F;
        float rInner = size * 0.22F * (1.0F + progress * 0.9F); // Lo thung mo rong ngay noi nhan vat xuyen qua!
        float rOuter = size * 0.55F * expand;

        VertexConsumer prismGlow = glow(buffers, MaguProceduralMeshes.WHITE_TEX);
        VertexConsumer voidSolid = solidWhite(buffers);
        VertexConsumer glassTrans = trans(buffers, TEX_QUAKE_CRACK);

        ps.pushPose();
        ps.translate(pos.x, pos.y, pos.z);
        MaguProceduralMeshes.orientPoseAlong(ps, normal);

        int segs = 8;
        Random rand = new Random(seed);
        for (int i = 0; i < segs; i++) {
            float a0 = (float) (2.0 * Math.PI * i / segs);
            float a1 = (float) (2.0 * Math.PI * (i + 1) / segs);
            float j0 = 0.85F + rand.nextFloat() * 0.30F;
            float j1 = 0.85F + rand.nextFloat() * 0.30F;
            float ix0 = Mth.cos(a0) * rInner, iy0 = Mth.sin(a0) * rInner;
            float ix1 = Mth.cos(a1) * rInner, iy1 = Mth.sin(a1) * rInner;
            float ox0 = Mth.cos(a0) * rOuter * j0, oy0 = Mth.sin(a0) * rOuter * j0;
            float ox1 = Mth.cos(a1) * rOuter * j1, oy1 = Mth.sin(a1) * rOuter * j1;

            // 8 mang kinh vien xung quanh lo thung bay bat ve phia truoc
            ps.pushPose();
            ps.translate(0, 0, progress * 0.8F);
            emitExtrudedCrystalPrism(glassTrans, prismGlow, ps,
                    ix0, iy0, ix1, iy1, ox1, oy1, ox0, oy0,
                    0.16F, 0.88F, 0.97F, 1.0F, fade * 0.36F, fade * 0.88F);
            // Tia ran hu vo den-trang cat tu lo thung ra ngoai
            emitTaperedCrackZ(prismGlow, ps, ix0, iy0, ox0, oy0, 0.08F, 0.14F, 0.05F, 1.0F, 1.0F, 1.0F, fade * 0.95F);
            if (fade > 0.25F) {
                emitTaperedCrackZ(voidSolid, ps, ix0, iy0, ox0, oy0, 0.10F, 0.06F, 0.02F, 0.015F, 0.02F, 0.04F, 1.0F);
            }
            ps.popPose();
        }
        ps.popPose();
    }

    /**
     * Song Chan Dong HINH CANH QUAT / TAM GIAC MO RONG cho [Z] Kaishin.
     */
    public static void renderFanShockwaveArc(PoseStack ps, MultiBufferSource buffers,
                                             float width, float progress, float timeTicks) {
        float halfW = width * 0.5F;
        float height = Mth.clamp(2.2F + width * 0.22F, 2.4F, 5.6F);
        float fade = progress > 0.80F ? Mth.clamp((1.0F - progress) / 0.20F, 0.0F, 1.0F) : 1.0F;
        float bowDepth = Math.min(4.2F, halfW * 0.34F);
        float scroll = -(timeTicks * 0.14F) % 1.0F;

        VertexConsumer waveGlow = glow(buffers, TEX_QUAKE_WAVE);
        VertexConsumer crystalVc = trans(buffers, TEX_QUAKE_CRACK);
        VertexConsumer voidSolid = solidWhite(buffers);

        Matrix4f m = ps.last().pose();
        Matrix3f nMat = ps.last().normal();
        int segs = 12;

        for (int layer = 0; layer < 2; layer++) {
            float zOff = -layer * 1.35F;
            float lFade = fade * (layer == 0 ? 0.92F : 0.52F);
            float lw = halfW * (1.0F - layer * 0.14F);
            float lh = height * 0.5F * (1.0F - layer * 0.15F);

            for (int i = 0; i < segs; i++) {
                float f0 = (i / (float) segs) * 2.0F - 1.0F;
                float f1 = ((i + 1) / (float) segs) * 2.0F - 1.0F;
                float x0 = f0 * lw, x1 = f1 * lw;
                float z0 = zOff - (f0 * f0) * bowDepth;
                float z1 = zOff - (f1 * f1) * bowDepth;
                float h0 = lh * (0.45F + 0.55F * (1.0F - f0 * f0));
                float h1 = lh * (0.45F + 0.55F * (1.0F - f1 * f1));
                float u0 = i / (float) segs * 3.0F, u1 = (i + 1) / (float) segs * 3.0F;

                emitDoubleQuad(crystalVc, m, nMat, x0, -h0, z0, x1, -h1, z1, x1, h1, z1, x0, h0, z0,
                        u0, scroll, u1, scroll + 1.0F, 0.85F, 0.96F, 1.0F, lFade * 0.42F);
                emitDoubleQuad(waveGlow, m, nMat, x0, -h0 * 0.72F, z0 + 0.12F, x1, -h1 * 0.72F, z1 + 0.12F,
                        x1, h1 * 0.72F, z1 + 0.12F, x0, h0 * 0.72F, z0 + 0.12F,
                        u0, scroll * 1.4F, u1, scroll * 1.4F + 1.0F, 0.92F, 0.99F, 1.0F, lFade * 0.85F);

                if (layer == 0 && fade > 0.20F) {
                    emitDoubleQuad(voidSolid, m, nMat, x0, -0.09F, z0 + 0.20F, x1, -0.09F, z1 + 0.20F,
                            x1, 0.09F, z1 + 0.20F, x0, 0.09F, z0 + 0.20F,
                            0, 0, 1, 1, 0.02F, 0.03F, 0.05F, 1.0F);
                }
            }
        }
    }

    /**
     * Vet chem Luoi Liem Dai Dao 3D cho Murakumogiri [M1].
     */
    public static void renderBisentoCrescentArc(PoseStack ps, MultiBufferSource buffers,
                                                Vec3 pos, float scale, float progress, float yaw) {
        float fade = Mth.clamp(1.0F - progress, 0.0F, 1.0F);
        float expand = 0.72F + progress * 0.42F;
        float rOuter = scale * 0.65F * expand;
        float rInner = rOuter * 0.56F;
        VertexConsumer waveGlow = glow(buffers, TEX_QUAKE_WAVE);
        VertexConsumer voidSolid = solidWhite(buffers);

        ps.pushPose();
        ps.translate(pos.x, pos.y, pos.z);
        ps.mulPose(Axis.YP.rotationDegrees(-yaw));
        ps.mulPose(Axis.ZP.rotationDegrees(18.0F * ((yaw >= 0) ? 1.0F : -1.0F)));

        Matrix4f m = ps.last().pose();
        Matrix3f nMat = ps.last().normal();
        int segs = 12;
        float arcSpan = (float) Math.toRadians(135.0);
        for (int i = 0; i < segs; i++) {
            float f0 = i / (float) segs;
            float f1 = (i + 1) / (float) segs;
            float a0 = -arcSpan * 0.5F + f0 * arcSpan;
            float a1 = -arcSpan * 0.5F + f1 * arcSpan;
            float taper0 = Mth.sin(f0 * (float) Math.PI);
            float taper1 = Mth.sin(f1 * (float) Math.PI);

            float ri0 = Mth.lerp(taper0, rOuter, rInner);
            float ri1 = Mth.lerp(taper1, rOuter, rInner);
            float x0i = Mth.sin(a0) * ri0, z0i = Mth.cos(a0) * ri0;
            float x1i = Mth.sin(a1) * ri1, z1i = Mth.cos(a1) * ri1;
            float x0o = Mth.sin(a0) * rOuter, z0o = Mth.cos(a0) * rOuter;
            float x1o = Mth.sin(a1) * rOuter, z1o = Mth.cos(a1) * rOuter;

            emitDoubleQuad(waveGlow, m, nMat, x0i, 0, z0i, x1i, 0, z1i, x1o, 0.08F, z1o, x0o, 0.08F, z0o,
                    f0, 0, f1, 1, 0.86F, 0.98F, 1.0F, fade * 0.94F);
            if (fade > 0.25F) {
                float rm0 = Mth.lerp(0.28F, rOuter, ri0);
                float rm1 = Mth.lerp(0.28F, rOuter, ri1);
                emitDoubleQuad(voidSolid, m, nMat, Mth.sin(a0) * rm0, 0.05F, Mth.cos(a0) * rm0,
                        Mth.sin(a1) * rm1, 0.05F, Mth.cos(a1) * rm1,
                        x1o * 0.94F, 0.06F, z1o * 0.94F, x0o * 0.94F, 0.06F, z0o * 0.94F,
                        0, 0, 1, 1, 0.02F, 0.03F, 0.05F, 1.0F);
            }
        }
        ps.popPose();
    }

    /**
     * TAM CHI HUONG DAP 30 BLOCK GON SACH, SẮC NÉT, DE NHIN CHO [F] SOVEREIGN'S LEAP:
     *  - Loai bo het lop texture roi mat! Chi ve:
     *     1) 1 vong tron ngoai sac net (R = 3.8b) + 1 vong tam bullseye nho (R = 0.85b).
     *     2) 4 vach chia huong sac canh (N/S/E/W) + 1 tia dinh vi doc mong cao 3.4b tu tam de nhin ro qua co/doi!
     *  - < 1.75s: Mau xanh duong bang sach se (#4CC9F0).
     *  - >= 1.75s: Chuyen TRANG RUC (#FFFFFF) + 1 vong xung bao hieu DA SAN SANG PHONG!
     */
    public static void renderLandingIndicator(PoseStack ps, MultiBufferSource buffers,
                                              Vec3 pos, boolean canEarlyLaunch, float timeTicks) {
        VertexConsumer lineGlow = glow(buffers, MaguProceduralMeshes.WHITE_TEX);
        float rCol = canEarlyLaunch ? 1.00F : 0.35F;
        float gCol = canEarlyLaunch ? 1.00F : 0.84F;
        float bCol = 1.00F;
        float alpha = canEarlyLaunch ? 0.95F : 0.78F;
        float outerR = canEarlyLaunch ? (3.85F + 0.14F * Mth.sin(timeTicks * 1.4F)) : 3.80F;

        ps.pushPose();
        ps.translate(pos.x, pos.y + 0.10, pos.z);

        // 1) Vong ngoai manh sac + Vong bullseye o tam
        renderCleanGroundRing(ps, lineGlow, outerR, 0.16F, rCol, gCol, bCol, alpha);
        renderCleanGroundRing(ps, lineGlow, 0.85F, 0.10F, rCol, gCol, bCol, alpha);

        // 2) 4 vach ngam N/S/E/W quay rat cham tao cam giac khoa muc tieu
        ps.pushPose();
        ps.mulPose(Axis.YP.rotationDegrees(timeTicks * (canEarlyLaunch ? 4.0F : 1.5F)));
        Matrix4f m = ps.last().pose();
        Matrix3f nMat = ps.last().normal();
        for (int i = 0; i < 4; i++) {
            float ang = (float) (Math.PI * 0.5 * i);
            float c = Mth.cos(ang), s = Mth.sin(ang);
            float px = -s * 0.08F, pz = c * 0.08F;
            float rIn = outerR - 0.85F, rOut = outerR + 0.25F;
            emitDoubleQuad(lineGlow, m, nMat,
                    c * rIn - px, 0.02F, s * rIn - pz,
                    c * rIn + px, 0.02F, s * rIn + pz,
                    c * rOut + px, 0.02F, s * rOut + pz,
                    c * rOut - px, 0.02F, s * rOut - pz,
                    0, 0, 1, 1, rCol, gCol, bCol, alpha);
        }
        ps.popPose();

        // 3) Tia dinh vi doc manh cao 3.4b ngay tam (giup nhin cuc ro diem dap tu tren cao!)
        MaguProceduralMeshes.renderScrollingCylinderY(ps, lineGlow, 0.0F, 3.4F, 0.07F, 0.02F, 8,
                rCol, gCol, bCol, canEarlyLaunch ? 0.72F : 0.42F, 0.0F, 1.0F);

        // 4) Khi >= 1.75s: 1 vong khoa muc tieu gian no nhe
        if (canEarlyLaunch) {
            float cyc = (timeTicks * 0.10F) % 1.0F;
            renderCleanGroundRing(ps, lineGlow, outerR * (0.95F + cyc * 0.45F), 0.11F, 1.0F, 1.0F, 1.0F, (1.0F - cyc) * 0.85F);
        }
        ps.popPose();
    }

    private static void renderCleanGroundRing(PoseStack ps, VertexConsumer vc, float radius, float thickness,
                                              float r, float g, float b, float a) {
        Matrix4f m = ps.last().pose();
        Matrix3f nMat = ps.last().normal();
        int l = LightTexture.FULL_BRIGHT;
        int segs = 36;
        float inner = Math.max(0.05F, radius - thickness);
        for (int i = 0; i < segs; i++) {
            float a0 = (float) (2.0 * Math.PI * i / segs);
            float a1 = (float) (2.0 * Math.PI * (i + 1) / segs);
            float c0 = Mth.cos(a0), s0 = Mth.sin(a0);
            float c1 = Mth.cos(a1), s1 = Mth.sin(a1);
            vc.vertex(m, c0 * inner, 0.02F, s0 * inner).color(r, g, b, a).uv(0, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(l).normal(nMat, 0, 1, 0).endVertex();
            vc.vertex(m, c1 * inner, 0.02F, s1 * inner).color(r, g, b, a).uv(1, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(l).normal(nMat, 0, 1, 0).endVertex();
            vc.vertex(m, c1 * radius, 0.02F, s1 * radius).color(r, g, b, a).uv(1, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(l).normal(nMat, 0, 1, 0).endVertex();
            vc.vertex(m, c0 * radius, 0.02F, s0 * radius).color(r, g, b, a).uv(0, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(l).normal(nMat, 0, 1, 0).endVertex();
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
        float inner = Math.max(0.15F, radius * 0.70F);
        for (int i = 0; i < segs; i++) {
            float a0 = (float) (2.0 * Math.PI * i / segs);
            float a1 = (float) (2.0 * Math.PI * (i + 1) / segs);
            float c0 = Mth.cos(a0), s0 = Mth.sin(a0);
            float c1 = Mth.cos(a1), s1 = Mth.sin(a1);
            float u0 = (i / (float) segs) * 4.0F, u1 = ((i + 1) / (float) segs) * 4.0F;
            vc.vertex(m, c0 * inner, 0.05F, s0 * inner).color(r, g, b, alpha * 0.06F).uv(u0, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(nMat, 0, 1, 0).endVertex();
            vc.vertex(m, c1 * inner, 0.05F, s1 * inner).color(r, g, b, alpha * 0.06F).uv(u1, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(nMat, 0, 1, 0).endVertex();
            vc.vertex(m, c1 * radius, 0.26F, s1 * radius).color(r, g, b, alpha).uv(u1, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(nMat, 0, 1, 0).endVertex();
            vc.vertex(m, c0 * radius, 0.26F, s0 * radius).color(r, g, b, alpha).uv(u0, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(nMat, 0, 1, 0).endVertex();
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
        float fade = progress > 0.70F ? (1.0F - progress) / 0.30F : 0.94F;
        float h = height * rise;
        float vScroll = -(timeTicks * 0.12F) % 1.0F;

        // Loi ap suat trang choi + vo kinh ran 3D + 3 vong cuff ap suat bao quanh cot!
        MaguProceduralMeshes.renderScrollingCylinderY(ps, glow(buffers, TEX_QUAKE_WAVE),
                0.0F, h, radius * 0.55F, radius * 0.36F, 14, 0.95F, 1.0F, 1.0F, fade * 0.94F, vScroll * 1.5F, 2.2F);
        MaguProceduralMeshes.renderScrollingCylinderY(ps, trans(buffers, TEX_QUAKE_CRACK),
                0.0F, h * 0.96F, radius, radius * 0.80F, 16, 0.72F, 0.95F, 1.0F, fade * 0.72F, vScroll, 1.8F);
        for (int c = 0; c < 3; c++) {
            float cy = h * (0.22F + c * 0.28F);
            float cr = radius * (1.28F - c * 0.12F);
            renderSmoothCircularShockwave(ps, buffers, new Vec3(0, cy, 0), cr, fade * 0.75F, 0.88F, 0.98F, 1.0F);
        }
    }

    public static void renderTectonicRift(PoseStack ps, MultiBufferSource buffers,
                                          Vec3 dir, float length, float width, float progress, float timeTicks) {
        float grow = Math.min(1.0F, progress * 5.0F);
        float fade = progress > 0.82F ? (1.0F - progress) / 0.18F : 0.96F;
        float len = length * grow;
        float scroll = (timeTicks * 0.02F) % 1.0F;
        ps.pushPose();
        MaguProceduralMeshes.orientPoseAlong(ps, dir);
        ps.translate(0, 0.07F, len * 0.5F);
        MaguProceduralMeshes.renderTexturedBox(ps, trans(buffers, TEX_TECTONIC_RIFT),
                width, 0.14F, len, 1.0F, 1.0F, 1.0F, fade, LightTexture.FULL_BRIGHT, 0, scroll);
        MaguProceduralMeshes.renderTexturedBox(ps, glow(buffers, TEX_QUAKE_WAVE),
                width * 0.42F, 0.18F, len, 0.88F, 0.98F, 1.0F, fade * 0.80F, LightTexture.FULL_BRIGHT, scroll, scroll);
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

    }

    // -------------------------------------------------------------------------
    // LOW-LEVEL 3D EXTRUDED CRYSTAL PRISM & RIBBON PRIMITIVES
    // -------------------------------------------------------------------------
    /**
     * Ve 1 mang da giac pha le 3D co BE DAY THUC SU (front face + back face + 4 mat vat canh phan sang!).
     */

    /**
     * Tia lien ket khong gian den-trang khi [X] Resonance Rupture kich no day chuyen cac Neo Vet Nut!
     */
    public static void renderResonanceLinkBeam(PoseStack ps, MultiBufferSource buffers,
                                               Vec3 start, Vec3 end, float progress, long seed) {
        VertexConsumer whiteGlow = glow(buffers, MaguProceduralMeshes.WHITE_TEX);
        VertexConsumer voidSolid = solidWhite(buffers);
        Random rand = new Random(seed);
        float fade = Mth.clamp(1.0F - progress, 0.0F, 1.0F);
        int steps = 7;
        Vec3 prev = start;
        for (int i = 1; i <= steps; i++) {
            float f = i / (float) steps;
            Vec3 next = start.lerp(end, f);
            if (i < steps) {
                double j = 0.65 * Math.sin(f * Math.PI);
                next = next.add((rand.nextDouble() - 0.5) * j, (rand.nextDouble() - 0.5) * j, (rand.nextDouble() - 0.5) * j);
            }
            MaguProceduralMeshes.renderTaperedLightningSegment(ps, whiteGlow, prev, next, 0.24F, 0.20F, 0.88F, 0.99F, 1.0F, fade * 0.92F);
            if (fade > 0.2F) {
                MaguProceduralMeshes.renderTaperedLightningSegment(ps, voidSolid, prev, next, 0.085F, 0.075F, 0.015F, 0.02F, 0.04F, 1.0F);
            }
            prev = next;
        }
    }

    /**
     * Vong khoa muc tieu mat dat xoay dong bao hieu pham vi ho thien thach cho [R] Shima Yurashi Pha 2!
     */
    public static void renderMeteorTargetRing(PoseStack ps, MultiBufferSource buffers,
                                              Vec3 pos, float radius, float progress, float timeTicks) {
        float pulse = 0.85F + 0.15F * Mth.sin(timeTicks * 0.8F);
        float alpha = (progress > 0.85F ? (1.0F - progress) / 0.15F : Math.min(1.0F, progress * 3.5F)) * 0.85F;
        renderSmoothCircularShockwave(ps, buffers, pos, radius * pulse, alpha * 0.85F, 0.86F, 0.98F, 1.0F);
        renderSmoothCircularShockwave(ps, buffers, pos.add(0, 0.08, 0), radius * (0.65F - progress * 0.45F), alpha, 1.0F, 0.22F, 0.32F);
    }

    private static void emitExtrudedCrystalPrism(VertexConsumer faceVc, VertexConsumer edgeGlowVc, PoseStack ps,
                                                 float x0, float y0, float x1, float y1,
                                                 float x2, float y2, float x3, float y3,
                                                 float thickness, float r, float g, float b,
                                                 float faceAlpha, float edgeAlpha) {
        Matrix4f m = ps.last().pose();
        Matrix3f nMat = ps.last().normal();
        int l = LightTexture.FULL_BRIGHT;
        float hz = thickness * 0.5F;

        // Mat truoc (+hz)
        faceVc.vertex(m, x0, y0, hz).color(r, g, b, faceAlpha).uv(0, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(l).normal(nMat, 0, 0, 1).endVertex();
        faceVc.vertex(m, x1, y1, hz).color(r, g, b, faceAlpha).uv(1, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(l).normal(nMat, 0, 0, 1).endVertex();
        faceVc.vertex(m, x2, y2, hz).color(r, g, b, faceAlpha).uv(1, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(l).normal(nMat, 0, 0, 1).endVertex();
        faceVc.vertex(m, x3, y3, hz).color(r, g, b, faceAlpha).uv(0, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(l).normal(nMat, 0, 0, 1).endVertex();

        // Mat sau (-hz, toi hon nhe tao do sau khuc xa!)
        float br = r * 0.76F, bg = g * 0.84F, bb = b * 0.94F;
        faceVc.vertex(m, x1, y1, -hz).color(br, bg, bb, faceAlpha).uv(1, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(l).normal(nMat, 0, 0, -1).endVertex();
        faceVc.vertex(m, x0, y0, -hz).color(br, bg, bb, faceAlpha).uv(0, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(l).normal(nMat, 0, 0, -1).endVertex();
        faceVc.vertex(m, x3, y3, -hz).color(br, bg, bb, faceAlpha).uv(0, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(l).normal(nMat, 0, 0, -1).endVertex();
        faceVc.vertex(m, x2, y2, -hz).color(br, bg, bb, faceAlpha).uv(1, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(l).normal(nMat, 0, 0, -1).endVertex();

        // 4 mat vat canh ben ngoai (bright glowing crystal bevel edges!)
        float[][] pts = {{x0, y0}, {x1, y1}, {x2, y2}, {x3, y3}};
        for (int i = 0; i < 4; i++) {
            float[] a = pts[i];
            float[] c = pts[(i + 1) % 4];
            float shade = (i % 2 == 0) ? 1.0F : 0.78F;
            edgeGlowVc.vertex(m, a[0], a[1], -hz).color(0.88F * shade, 0.97F * shade, 1.0F, edgeAlpha).uv(0, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(l).normal(nMat, 0, 1, 0).endVertex();
            edgeGlowVc.vertex(m, c[0], c[1], -hz).color(0.88F * shade, 0.97F * shade, 1.0F, edgeAlpha).uv(1, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(l).normal(nMat, 0, 1, 0).endVertex();
            edgeGlowVc.vertex(m, c[0], c[1],  hz).color(1.0F * shade, 1.0F * shade, 1.0F, edgeAlpha).uv(1, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(l).normal(nMat, 0, 1, 0).endVertex();
            edgeGlowVc.vertex(m, a[0], a[1],  hz).color(1.0F * shade, 1.0F * shade, 1.0F, edgeAlpha).uv(0, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(l).normal(nMat, 0, 1, 0).endVertex();
        }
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
