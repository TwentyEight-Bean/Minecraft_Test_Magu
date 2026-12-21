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
    public static void renderVoronoiSpatialFracture(PoseStack ps, MultiBufferSource buffers,
                                                    Vec3 normalDir, float size, int seed,
                                                    float progress, float timeTicks) {
        float open = progress < 0.06F ? Mth.lerp(progress / 0.06F, 0.22F, 1.06F)
                : (progress < 0.12F ? Mth.lerp((progress - 0.06F) / 0.06F, 1.06F, 1.0F) : 1.0F);
        float fade = progress > 0.88F ? Mth.clamp((1.0F - progress) / 0.12F, 0.0F, 1.0F) : 1.0F;
        float half = size * 0.5F * open;
        float tremor = Mth.sin(timeTicks * 3.4F + seed) * 0.025F;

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

        // === PASS 3: 24 LANG KINH PHA LE VORONOI 3D CO BE DAY (Extruded Thickness 0.14..0.24b + Vat canh sang!) ===
        float prismDepth = Mth.clamp(size * 0.026F, 0.12F, 0.36F);
        for (int r = 0; r < rings; r++) {
            for (int s = 0; s < spokes; s++) {
                int sNext = (s + 1) % spokes;
                float x0 = vx[r][s],     y0 = vy[r][s];
                float x1 = vx[r][sNext], y1 = vy[r][sNext];
                float x2 = vx[r + 1][sNext], y2 = vy[r + 1][sNext];
                float x3 = vx[r + 1][s],     y3 = vy[r + 1][s];

                float cx = (x0 + x1 + x2 + x3) * 0.25F;
                float cy = (y0 + y1 + y2 + y3) * 0.25F;
                float tiltPitch = ((rand.nextFloat() - 0.5F) * 2.0F) * 14.0F + Mth.sin(timeTicks * 0.9F + s * 1.7F + r) * 1.8F;
                float tiltYaw = ((rand.nextFloat() - 0.5F) * 2.0F) * 14.0F + Mth.cos(timeTicks * 0.8F + r * 2.3F) * 1.6F;
                float zOffset = (rand.nextFloat() - 0.5F) * 0.18F;
                float facetAlpha = (0.16F + rand.nextFloat() * 0.14F) * fade;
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
                        depth, 0.84F * glint, 0.96F * glint, 1.00F, facetAlpha, fade * 0.52F);
                ps.popPose();
            }
        }

        // === PASS 1 & 2: KHE NUT HU VO DEN TUYEN (#030508 Opaque) + VIEN RAN TAN SAC (#FFFFFF / #D8F8FF / #9BB5FF) ===
        float coreScale = Math.max(0.050F, size * 0.017F);
        float chromaShift = coreScale * 0.95F;
        float crackZ = prismDepth * 0.62F;

        for (int s = 0; s < spokes; s++) {
            for (int r = 0; r < rings; r++) {
                float ax = vx[r][s], ay = vy[r][s];
                float bx = vx[r + 1][s], by = vy[r + 1][s];
                float w0 = coreScale * (1.28F - r * 0.32F);
                float w1 = coreScale * (0.98F - r * 0.28F);

                emitTaperedCrackZ(prismGlow, ps, ax - chromaShift, ay + chromaShift * 0.5F, bx - chromaShift, by + chromaShift * 0.5F,
                        -crackZ * 0.7F, w0 * 1.85F, w1 * 1.75F, 0.85F, 0.97F, 1.00F, fade * 0.68F);
                emitTaperedCrackZ(prismGlow, ps, ax + chromaShift, ay - chromaShift * 0.5F, bx + chromaShift, by - chromaShift * 0.5F,
                        -crackZ * 0.7F, w0 * 1.85F, w1 * 1.75F, 0.61F, 0.71F, 1.00F, fade * 0.60F);
                emitTaperedCrackZ(prismGlow, ps, ax, ay, bx, by, crackZ * 0.85F, w0 * 1.65F, w1 * 1.55F, 1.0F, 1.0F, 1.0F, fade * 0.96F);
                if (fade > 0.15F) {
                    emitTaperedCrackZ(voidSolid, ps, ax, ay, bx, by, crackZ, w0 * 0.88F, w1 * 0.78F, 0.012F, 0.020F, 0.032F, 1.0F);
                    emitTaperedCrackZ(voidSolid, ps, ax, ay, bx, by, -crackZ, w0 * 0.88F, w1 * 0.78F, 0.012F, 0.020F, 0.032F, 1.0F);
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

                emitTaperedCrackZ(prismGlow, ps, ax, ay, bx, by, crackZ * 0.80F, w * 1.65F, w * 1.65F, 0.92F, 0.98F, 1.0F, fade * 0.90F);
                if (fade > 0.15F) {
                    emitTaperedCrackZ(voidSolid, ps, ax, ay, bx, by, crackZ * 0.95F, w * 0.76F, w * 0.76F, 0.012F, 0.020F, 0.032F, 1.0F);
                    emitTaperedCrackZ(voidSolid, ps, ax, ay, bx, by, -crackZ * 0.95F, w * 0.76F, w * 0.76F, 0.012F, 0.020F, 0.032F, 1.0F);
                }
            }
        }

        if (fade > 0.15F) {
            MaguProceduralMeshes.renderSphere(ps, voidSolid, coreScale * 2.3F, 6, 8, 0.01F, 0.018F, 0.03F, 1.0F, LightTexture.FULL_BRIGHT);
        }
        MaguProceduralMeshes.renderSphere(ps, prismGlow, coreScale * 3.5F, 6, 8, 0.96F, 1.0F, 1.0F, fade * 0.74F, LightTexture.FULL_BRIGHT);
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
    // 2. VOLUMETRIC 3D OCEAN TSUNAMI WAVE (DO NOI KHOI THUC SU & MAU SONG BIEN THAT!)
    //    - Khoi 3D kin co be day (mat lom ong song toi tham + dinh xuyen sang xanh ngoc + lung song + 2 nap ben hong)
    //    - Truc bot song 3D cuon tron doc mep dinh + tham bot trang xoa duoi chan + vet song duoi!
    // -------------------------------------------------------------------------
    public static void renderTsunamiWave(PoseStack ps, MultiBufferSource buffers, Vec3 moveDir,
                                         float width, float height, float progress, float timeTicks) {
        float rise = progress < 0.12F ? progress / 0.12F : (progress > 0.92F ? (1.0F - progress) / 0.08F : 1.0F);
        float h = height * rise;
        float halfW = width * 0.5F;
        if (h <= 0.35F) return;

        float scroll = (timeTicks * 0.068F) % 1.0F;
        ps.pushPose();
        MaguProceduralMeshes.orientPoseAlong(ps, moveDir);

        VertexConsumer waterVc = trans(buffers, TEX_TSUNAMI_WATER);
        VertexConsumer subsurfGlow = glow(buffers, TEX_TSUNAMI_WATER);
        VertexConsumer foamVc = trans(buffers, TEX_TSUNAMI_FOAM);
        VertexConsumer foamGlow = glow(buffers, TEX_TSUNAMI_FOAM);

        int vSteps = 12, xSteps = 12;
        Matrix4f m = ps.last().pose();
        Matrix3f nMat = ps.last().normal();

        for (int ix = 0; ix < xSteps; ix++) {
            float fx0 = ix / (float) xSteps, fx1 = (ix + 1) / (float) xSteps;
            float x0 = Mth.lerp(fx0, -halfW, halfW), x1 = Mth.lerp(fx1, -halfW, halfW);
            // Dang song bien tu nhien: giua cao hung vi, 2 canh uon song ghenh go ghe!
            float arch0 = 0.68F + 0.32F * Mth.sin(fx0 * (float) Math.PI) + 0.05F * Mth.sin(fx0 * 14.0F + timeTicks * 0.25F);
            float arch1 = 0.68F + 0.32F * Mth.sin(fx1 * (float) Math.PI) + 0.05F * Mth.sin(fx1 * 14.0F + timeTicks * 0.25F);
            float u0 = fx0 * 3.5F, u1 = fx1 * 3.5F;

            for (int iv = 0; iv < vSteps; iv++) {
                float t0 = iv / (float) vSteps, t1 = (iv + 1) / (float) vSteps;

                // Mat truoc ong song cong lom + mep dinh cuon gap manh ve +Z
                float fy0a = tsunamiFrontY(t0) * h * arch0, fy0b = tsunamiFrontY(t0) * h * arch1;
                float fy1a = tsunamiFrontY(t1) * h * arch0, fy1b = tsunamiFrontY(t1) * h * arch1;
                float fz0 = tsunamiFrontZ(t0) * h * 0.62F, fz1 = tsunamiFrontZ(t1) * h * 0.62F;

                // Mat lung phia sau (day 6.2 block o chan, thuon mem len dinh 1.4 block -> KHOI 3D DAY DAC!)
                float thick0 = Mth.lerp(t0, 6.4F, 1.35F);
                float thick1 = Mth.lerp(t1, 6.4F, 1.35F);
                float by0a = tsunamiBackY(t0) * h * arch0, by0b = tsunamiBackY(t0) * h * arch1;
                float by1a = tsunamiBackY(t1) * h * arch0, by1b = tsunamiBackY(t1) * h * arch1;
                float bz0 = fz0 - thick0, bz1 = fz1 - thick1;

                float v0 = t0 * 2.8F - scroll * 2.2F, v1 = t1 * 2.8F - scroll * 2.2F;

                // Do bong dai duong theo do cao (chan ong song toi tham #052038, phan giua-tren xuyen nang xanh ngoc ruc ro!)
                float barrelShadow = (t0 < 0.45F) ? Mth.lerp(t0 / 0.45F, 0.50F, 0.84F) : Mth.lerp((t0 - 0.45F) / 0.55F, 0.84F, 1.00F);
                float rCol = barrelShadow * 0.88F;
                float gCol = Mth.clamp(barrelShadow * 1.04F, 0, 1);
                float bCol = Mth.clamp(barrelShadow * 1.08F, 0, 1);

                // (1) Mat truoc ong song bien
                emitDoubleQuad(waterVc, m, nMat, x0, fy0a, fz0, x1, fy0b, fz0, x1, fy1b, fz1, x0, fy1a, fz1,
                        u0, v0, u1, v1, rCol, gCol, bCol, 0.96F);
                // (2) Mat lung song phia sau (toi tham hon tao chieu sau khoi nuoc khong lo)
                emitDoubleQuad(waterVc, m, nMat, x0, by0a, bz0, x1, by0b, bz0, x1, by1b, bz1, x0, by1a, bz1,
                        u0, v0, u1, v1, rCol * 0.65F, gCol * 0.78F, bCol * 0.90F, 0.94F);

                // (3) Nap ben hong Trai (ix==0) & Phai (ix==xSteps-1) dong kin thanh khoi 3D that su!
                if (ix == 0) {
                    emitDoubleQuad(waterVc, m, nMat, x0, by0a, bz0, x0, fy0a, fz0, x0, fy1a, fz1, x0, by1a, bz1,
                            0, v0, 1, v1, rCol * 0.70F, gCol * 0.84F, bCol * 0.94F, 0.94F);
                }
                if (ix == xSteps - 1) {
                    emitDoubleQuad(waterVc, m, nMat, x1, fy0b, fz0, x1, by0b, bz0, x1, by1b, bz1, x1, fy1b, fz1,
                            0, v0, 1, v1, rCol * 0.70F, gCol * 0.84F, bCol * 0.94F, 0.94F);
                }

                // (4) Lop xuyen sang xanh ngoc dai duong (Subsurface Turquoise Backlight) o vung song mong (t: 0.42..0.88)
                if (t0 >= 0.38F && t1 <= 0.92F) {
                    emitDoubleQuad(subsurfGlow, m, nMat, x0, fy0a, fz0 + 0.14F, x1, fy0b, fz0 + 0.14F, x1, fy1b, fz1 + 0.14F, x0, fy1a, fz1 + 0.14F,
                            u0 + scroll * 0.35F, v0 * 1.1F, u1 + scroll * 0.35F, v1 * 1.1F, 0.12F, 0.74F, 0.88F, 0.32F);
                }

                // (5) Lop BOT SONG TRANG XOA cuon day o dinh song (t >= 0.66) & mep chan song (t <= 0.24)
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
        }

        // (6) TRUC BOT SONG 3D CUON TRON DOC MEP DINH (Breaking Crest Foam Roll — tao do noi khoi cuc real!)
        float crestZ = tsunamiFrontZ(1.0F) * h * 0.62F + 0.25F;
        float crestY = tsunamiFrontY(1.0F) * h * 0.92F;
        ps.pushPose();
        ps.translate(0, crestY, crestZ);
        ps.mulPose(Axis.ZP.rotationDegrees(90.0F));
        ps.mulPose(Axis.YP.rotationDegrees(timeTicks * 22.0F));
        MaguProceduralMeshes.renderScrollingCylinderY(ps, foamVc, -halfW * 0.92F, halfW * 0.92F,
                1.35F, 1.35F, 14, 0.95F, 0.99F, 1.0F, 0.92F, scroll * 2.0F, 3.0F);
        ps.popPose();

        // (7) THAM BOT SONG DAY CHAY O CHAN SONG PHIA TRUOC (+Z) & DUOI NUOC PHIA SAU (-Z)
        emitDoubleQuad(foamVc, m, nMat, -halfW, 0.16F, 2.2F, halfW, 0.16F, 2.2F, halfW, 0.85F, -1.2F, -halfW, 0.85F, -1.2F,
                0, -scroll * 3.0F, 4.0F, 2.0F - scroll * 3.0F, 0.92F, 0.98F, 1.0F, 0.88F);
        emitDoubleQuad(foamVc, m, nMat, -halfW * 0.95F, 0.12F, -4.2F, halfW * 0.95F, 0.12F, -4.2F,
                halfW * 0.88F, 0.10F, -11.0F, -halfW * 0.88F, 0.10F, -11.0F,
                0, scroll * 2.0F, 3.5F, 2.0F + scroll * 2.0F, 0.80F, 0.94F, 0.98F, 0.56F);

        ps.popPose();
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

    // -------------------------------------------------------------------------
    // 3. QUAKE BUBBLE, DIVE CONE, VOLUMETRIC SHOCKWAVE WALL, PILLAR, RIFT, SKY SLASH, HAKI 2-PASS
    // -------------------------------------------------------------------------
    public static void renderQuakeBubble(PoseStack ps, MultiBufferSource buffers,
                                         float radius, float timeTicks, float alpha) {
        float pulse = 1.0F + 0.04F * Mth.sin(timeTicks * 3.0F);
        float r = radius * pulse;

        ps.pushPose();
        MaguProceduralMeshes.renderSphere(ps, trans(buffers, MaguProceduralMeshes.WHITE_TEX),
                r * 0.86F, 10, 14, 0.96F, 0.99F, 1.00F, alpha * 0.15F, LightTexture.FULL_BRIGHT);
        ps.pushPose();
        ps.mulPose(Axis.YP.rotationDegrees(timeTicks * 18.0F));
        ps.mulPose(Axis.XP.rotationDegrees(timeTicks * 11.0F));
        MaguProceduralMeshes.renderSphere(ps, trans(buffers, TEX_QUAKE_WAVE),
                r * 0.96F, 10, 14, 0.88F, 0.97F, 1.00F, alpha * 0.30F, LightTexture.FULL_BRIGHT);
        ps.popPose();
        ps.pushPose();
        ps.mulPose(Axis.YP.rotationDegrees(-timeTicks * 22.0F));
        MaguProceduralMeshes.renderSphere(ps, glow(buffers, TEX_QUAKE_WAVE),
                r * 1.04F, 10, 14, 1.00F, 1.00F, 1.00F, alpha * 0.44F, LightTexture.FULL_BRIGHT);
        ps.popPose();
        ps.popPose();
    }

    public static void renderDiveCone(PoseStack ps, MultiBufferSource buffers, Vec3 pos, float timeTicks) {
        float scroll = (timeTicks * 0.18F) % 1.0F;
        ps.pushPose();
        ps.translate(pos.x, pos.y + 0.2, pos.z);
        MaguProceduralMeshes.renderScrollingCylinderY(ps, solidWhite(buffers),
                -0.4F, 2.2F, 0.12F, 0.72F, 12, 0.02F, 0.02F, 0.04F, 1.0F, scroll, 1.0F);
        ps.mulPose(Axis.YP.rotationDegrees(timeTicks * 24.0F));
        MaguProceduralMeshes.renderScrollingCylinderY(ps, glow(buffers, TEX_QUAKE_WAVE),
                -0.5F, 2.5F, 0.22F, 1.38F, 16, 0.94F, 0.99F, 1.0F, 0.84F, scroll * 1.4F, 1.6F);
        ps.popPose();
    }

    /**
     * Buc tuong song chan dong 3D uon cong co be day khoi cho [Z] Kaishin (KHONG hinh ngoi sao!).
     */
    public static void renderFlatShockwaveWall(PoseStack ps, MultiBufferSource buffers, float width, float timeTicks) {
        float halfW = width * 0.5F;
        float halfH = Math.min(4.4F, width * 0.48F);
        VertexConsumer waveGlow = glow(buffers, TEX_QUAKE_WAVE);
        VertexConsumer crystalVc = trans(buffers, TEX_QUAKE_CRACK);
        VertexConsumer voidSolid = solidWhite(buffers);

        for (int k = 0; k < 3; k++) {
            float zOff = -k * 1.4F;
            float a = 0.88F - k * 0.22F;
            float w = halfW * (1.0F - k * 0.10F);
            float h = halfH * (1.0F - k * 0.10F);
            ps.pushPose();
            ps.translate(0, 0, zOff);
            // Khoi 3D be day 0.45b tao cam giac buc tuong ap suat cuc nang!
            emitExtrudedCrystalPrism(crystalVc, waveGlow, ps,
                    -w, -h * 0.82F, w, -h * 0.82F, w * 0.90F, h, -w * 0.90F, h,
                    0.42F, 0.86F, 0.97F, 1.0F, a * 0.42F, a * 0.82F);
            if (k == 0) {
                emitCrackRibbonZ(voidSolid, ps, -w * 0.82F, 0, w * 0.82F, 0, 0.25F, 0.09F, 0.015F, 0.025F, 0.045F, 1.0F);
                emitCrackRibbonZ(waveGlow, ps, -w, 0, w, 0, 0.28F, 0.28F, 0.96F, 1.0F, 1.0F, 0.96F);
            }
            ps.popPose();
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
        ps.pushPose();
        ps.translate(0, 1.5F, 0.10F);
        renderQuakeBubble(ps, buffers, 0.72F, timeTicks, 0.95F);
        ps.popPose();
    }

    // -------------------------------------------------------------------------
    // LOW-LEVEL 3D EXTRUDED CRYSTAL PRISM & RIBBON PRIMITIVES
    // -------------------------------------------------------------------------
    /**
     * Ve 1 mang da giac pha le 3D co BE DAY THUC SU (front face + back face + 4 mat vat canh phan sang!).
     */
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
