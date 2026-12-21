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
 * Thu vien Custom 3D Procedural Mesh & Textured VFX cho Gura Gura no Mi (chong nhua, co chieu sau, KHONG song hinh ngoi sao):
 *  1. QuakeSphereMesh          : Qua cau chan dong khuc xa 3 lop (#E8FCFF loi -> #7BE8FF van song -> #FFFFFF vien Fresnel rung tan so cao).
 *  2. AirCrackPlaneMesh        : Tam vet nut khong gian nhu kinh vo co chieu sau thi sai (2 lop lech Z) rung sang 1.5-2.1s.
 *  3. SpatialFractureDomeMesh  : Vom ban cau kinh nut 3D da tang.
 *  4. TsunamiWaveMesh          : Song dai song than 3D cong vom cao 14b rong 18b (3 lop: nuoc dai duong + xanh ngoc + bot trang cuon).
 *  5. QuakeAuraRenderer        : Mang chan dong kinh nut boc toan than + manh ran sang cho [F] & Super Armor.
 *  6. SmoothCircularShockwave  : Vong song ap luc tron dong tam muot (TUYET DOI KHONG hinh ngoi sao!).
 *  7. 2-Pass Conqueror's Haki  : Ke thua 2-pass den dac (#030104) + do mau additive (#FF002B) + 3 vong song gio tron mat dat.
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

    public static VertexConsumer trans(MultiBufferSource src, ResourceLocation tex) {
        return src.getBuffer(RenderType.entityTranslucent(tex));
    }

    public static VertexConsumer glow(MultiBufferSource src, ResourceLocation tex) {
        return src.getBuffer(RenderType.eyes(tex));
    }

    // -------------------------------------------------------------------------
    // 1. QUAKE SPHERE MESH (3 lop khuc xa + rung tan so cao, bo tron co chieu sau)
    // -------------------------------------------------------------------------
    public static void renderQuakeSphere(PoseStack ps, MultiBufferSource buffers,
                                         float radius, float timeTicks, float alpha) {
        float vib = 1.0F + 0.045F * Mth.sin(timeTicks * 2.8F) + 0.025F * Mth.cos(timeTicks * 4.3F);
        float r = radius * vib;

        ps.pushPose();
        // Lop 1: Loi cau ban trong suot trang-xanh bang (#E8FCFF, alpha nhe)
        MaguProceduralMeshes.renderSphere(ps, trans(buffers, MaguProceduralMeshes.WHITE_TEX),
                r * 0.68F, 10, 14, 0.91F, 0.99F, 1.00F, alpha * 0.34F, LightTexture.FULL_BRIGHT);

        // Lop 2: Lop van song rung dong dong tam uon cong (#7BE8FF) xoay theo thoi gian
        ps.pushPose();
        ps.mulPose(Axis.YP.rotationDegrees(timeTicks * 14.0F));
        ps.mulPose(Axis.XP.rotationDegrees(timeTicks * 9.0F));
        MaguProceduralMeshes.renderSphere(ps, trans(buffers, TEX_QUAKE_WAVE),
                r * 0.92F, 12, 16, 0.56F, 0.92F, 1.00F, alpha * 0.62F, LightTexture.FULL_BRIGHT);
        ps.popPose();

        // Lop 3: Vien sang Fresnel additive choi o ria ngoai (#FFFFFF)
        ps.pushPose();
        ps.mulPose(Axis.YP.rotationDegrees(-timeTicks * 18.0F));
        MaguProceduralMeshes.renderSphere(ps, glow(buffers, TEX_QUAKE_WAVE),
                r * 1.04F, 12, 16, 0.95F, 0.99F, 1.00F, alpha * 0.52F, LightTexture.FULL_BRIGHT);
        ps.popPose();
        ps.popPose();
    }

    // -------------------------------------------------------------------------
    // 2. AIR CRACK PLANE MESH (Tam vet nut kinh vo 3D co chieu sau thi sai 2 lop lech Z)
    // -------------------------------------------------------------------------
    public static void renderAirCrackPlane(PoseStack ps, MultiBufferSource buffers,
                                           Vec3 dir, float size, float progress, float timeTicks) {
        float pop = progress < 0.10F ? Mth.lerp(progress / 0.10F, 0.25F, 1.08F)
                : (progress < 0.18F ? Mth.lerp((progress - 0.10F) / 0.08F, 1.08F, 1.0F) : 1.0F);
        float fade = progress > 0.85F ? Mth.clamp((1.0F - progress) / 0.15F, 0.0F, 1.0F) : 1.0F;
        float jitter = Mth.sin(timeTicks * 3.1F) * 0.03F;
        float half = size * 0.5F * pop;

        ps.pushPose();
        MaguProceduralMeshes.orientPoseAlong(ps, dir);
        ps.translate(jitter, -jitter * 0.6F, 0);

        // Lop sau (parallax offset -0.09Z): mang kinh khuc xa xanh bang bong
        renderDoubleSidedQuadZ(ps, trans(buffers, TEX_QUAKE_CRACK), half * 1.04F, -0.09F, 0.45F, 0.92F, 1.00F, fade * 0.72F);
        // Lop giua (0.0Z): luoi vet nut kinh phat sang trang-xanh lo sac lem
        renderDoubleSidedQuadZ(ps, glow(buffers, TEX_QUAKE_CRACK), half, 0.0F, 0.96F, 1.00F, 1.00F, fade * 0.95F);
        // Lop truoc (+0.08Z xoay nhe 25 do): chieu sau thi sai da tang!
        ps.mulPose(Axis.ZP.rotationDegrees(25.0F));
        renderDoubleSidedQuadZ(ps, glow(buffers, TEX_QUAKE_CRACK), half * 0.86F, 0.08F, 0.62F, 0.95F, 1.00F, fade * 0.62F);
        ps.popPose();
    }

    // -------------------------------------------------------------------------
    // 3. SPATIAL FRACTURE DOME MESH (Vom ban cau kinh nut 3D 2 lop)
    // -------------------------------------------------------------------------
    public static void renderFractureDome(PoseStack ps, MultiBufferSource buffers,
                                          float radius, float progress, float timeTicks) {
        float grow = progress < 0.14F ? progress / 0.14F : 1.0F;
        float fade = progress > 0.85F ? Mth.clamp((1.0F - progress) / 0.15F, 0.0F, 1.0F) : 1.0F;
        float r = radius * grow;

        ps.pushPose();
        // Lop 1: Vom kinh xanh bang khuc xa ban trong suot
        renderHemisphere(ps, trans(buffers, TEX_QUAKE_CRACK), r, 10, 20, 0.55F, 0.92F, 1.00F, fade * 0.52F, 2.0F);
        // Lop 2: Duong nut sang trang-xanh additive lech goc tao chieu sau
        ps.mulPose(Axis.YP.rotationDegrees(18.0F + Mth.sin(timeTicks * 2.5F) * 0.8F));
        renderHemisphere(ps, glow(buffers, TEX_QUAKE_CRACK), r * 1.015F, 10, 20, 0.94F, 0.99F, 1.00F, fade * 0.85F, 2.5F);
        ps.popPose();
    }

    // -------------------------------------------------------------------------
    // 4. TSUNAMI WAVE MESH (Song Than 3D Khong Lo cao 14b, rong 18b — 3 lop nuoc + xanh ngoc + bot trang!)
    //    Mac dinh lao ve phia +Z, rong doc theo truc X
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

        // Bien dang cong vom song than: chan song lung sau -> dinh song cuon gap manh ve phia truoc (+Z)!
        int vSteps = 10;
        int xSteps = 10;
        Matrix4f m = ps.last().pose();
        Matrix3f nMat = ps.last().normal();

        for (int ix = 0; ix < xSteps; ix++) {
            float fx0 = ix / (float) xSteps;
            float fx1 = (ix + 1) / (float) xSteps;
            float x0 = Mth.lerp(fx0, -halfW, halfW);
            float x1 = Mth.lerp(fx1, -halfW, halfW);
            // Phan giua song cao uy luc, 2 mep hoi vuot nhe tu nhien
            float edgeArch0 = 0.72F + 0.28F * Mth.sin(fx0 * (float) Math.PI);
            float edgeArch1 = 0.72F + 0.28F * Mth.sin(fx1 * (float) Math.PI);
            float u0 = fx0 * 3.0F;
            float u1 = fx1 * 3.0F;

            for (int iv = 0; iv < vSteps; iv++) {
                float t0 = iv / (float) vSteps;
                float t1 = (iv + 1) / (float) vSteps;

                // Cong hinh chu C cuon gap o dinh (t > 0.65 vuon manh ve +Z va cup xuong nhe)
                float y0a = tsunamiProfileY(t0) * h * edgeArch0;
                float y0b = tsunamiProfileY(t0) * h * edgeArch1;
                float y1a = tsunamiProfileY(t1) * h * edgeArch0;
                float y1b = tsunamiProfileY(t1) * h * edgeArch1;

                float z0 = tsunamiProfileZ(t0) * h * 0.58F;
                float z1 = tsunamiProfileZ(t1) * h * 0.58F;
                float backZ0 = z0 - (2.4F * (1.0F - t0 * 0.68F));
                float backZ1 = z1 - (2.4F * (1.0F - t1 * 0.68F));

                float v0 = t0 * 2.5F - scroll * 2.0F;
                float v1 = t1 * 2.5F - scroll * 2.0F;

                // Lop 1: Than nuoc dai duong sau tham (#05263B -> #0D5C7D) mat truoc & mat sau
                float colR = Mth.lerp(t0, 0.62F, 0.92F);
                float colG = Mth.lerp(t0, 0.78F, 0.98F);
                float colB = 1.0F;
                emitDoubleQuad(waterVc, m, nMat, x0, y0a, z0, x1, y0b, z0, x1, y1b, z1, x0, y1a, z1,
                        u0, v0, u1, v1, colR, colG, colB, 0.94F);
                emitDoubleQuad(waterVc, m, nMat, x0, y0a, backZ0, x1, y0b, backZ0, x1, y1b, backZ1, x0, y1a, backZ1,
                        u0, v0, u1, v1, 0.52F, 0.72F, 0.92F, 0.88F);

                // Lop 2: Khuc xa xanh ngoc giua than song (#24B4D8)
                emitDoubleQuad(glowWaterVc, m, nMat, x0, y0a, z0 + 0.14F, x1, y0b, z0 + 0.14F, x1, y1b, z1 + 0.14F, x0, y1a, z1 + 0.14F,
                        u0 + scroll * 0.4F, v0 * 1.2F, u1 + scroll * 0.4F, v1 * 1.2F, 0.22F, 0.78F, 0.95F, 0.34F);

                // Lop 3: Dai BOT SONG TRANG XOA go ghe o DINH SONG (t >= 0.60) va CHAN SONG (t <= 0.25)
                if (t1 >= 0.62F || t0 <= 0.22F) {
                    float fa = (t1 >= 0.62F) ? 0.96F : 0.84F;
                    float fOff = 0.28F;
                    emitDoubleQuad(foamVc, m, nMat, x0, y0a + 0.12F, z0 + fOff, x1, y0b + 0.12F, z0 + fOff,
                            x1, y1b + 0.12F, z1 + fOff, x0, y1a + 0.12F, z1 + fOff,
                            u0 * 1.4F, v0 * 1.6F, u1 * 1.4F, v1 * 1.6F, 0.96F, 0.99F, 1.0F, fa);
                    emitDoubleQuad(foamGlowVc, m, nMat, x0, y0a + 0.22F, z0 + fOff + 0.12F, x1, y0b + 0.22F, z0 + fOff + 0.12F,
                            x1, y1b + 0.22F, z1 + fOff + 0.12F, x0, y1a + 0.22F, z1 + fOff + 0.12F,
                            u0 * 1.4F - scroll, v0 * 1.6F, u1 * 1.4F - scroll, v1 * 1.6F, 0.95F, 1.0F, 1.0F, fa * 0.55F);
                }
            }
        }
        ps.popPose();
    }

    private static float tsunamiProfileY(float t) {
        // 0..0.75 dang len cao 1.0, 0.75..1.0 cuon gap xuong con 0.84
        if (t <= 0.78F) {
            return Mth.sin((t / 0.78F) * (float) (Math.PI * 0.5));
        }
        float f = (t - 0.78F) / 0.22F;
        return 1.0F - 0.18F * f * f;
    }

    private static float tsunamiProfileZ(float t) {
        // Chan lui ve sau, than cong lom, dinh song vuon manh ve phia truoc (+Z)
        return -0.25F + 0.65F * t + 0.58F * (t * t * t);
    }

    // -------------------------------------------------------------------------
    // 5. QUAKE AURA RENDERER ([F] Tremor Surge & Yonko Super Armor — KHONG xoai gio don sac!)
    // -------------------------------------------------------------------------
    public static void renderQuakeAura(PoseStack ps, MultiBufferSource buffers, Vec3 pos, float timeTicks, boolean fullSurge) {
        VertexConsumer waveVc = trans(buffers, TEX_QUAKE_WAVE);
        VertexConsumer crackGlow = glow(buffers, TEX_QUAKE_CRACK);
        float scroll = -(timeTicks * 0.08F) % 1.0F;

        ps.pushPose();
        ps.translate(pos.x, pos.y, pos.z);

        // Mang chan dong kinh nut ban trong suot om sat than & chan
        float rBody = fullSurge ? 0.82F : 0.72F;
        float alpha = fullSurge ? 0.56F : 0.34F;
        ps.pushPose();
        ps.mulPose(Axis.YP.rotationDegrees(timeTicks * 8.0F));
        MaguProceduralMeshes.renderScrollingCylinderY(ps, waveVc, 0.08F, 1.92F, rBody, rBody * 0.94F, 16,
                0.76F, 0.96F, 1.00F, alpha, scroll, 1.4F);
        ps.popPose();

        // 4 manh vet nut kinh nho chop tat xoay nhe quanh cang tay & chan
        if (fullSurge) {
            for (int i = 0; i < 4; i++) {
                float phase = ((timeTicks * 0.14F + i * 0.25F) % 1.0F);
                float fAlpha = Mth.sin(phase * (float) Math.PI) * 0.85F;
                if (fAlpha <= 0.05F) continue;
                float ang = i * 1.57F + timeTicks * 0.12F;
                float ry = 0.45F + (i % 3) * 0.45F;
                ps.pushPose();
                ps.translate(Mth.cos(ang) * 0.88F, ry, Mth.sin(ang) * 0.88F);
                ps.mulPose(Axis.YP.rotationDegrees((float) Math.toDegrees(-ang) + 90.0F));
                renderDoubleSidedQuadZ(ps, crackGlow, 0.42F, 0.0F, 0.88F, 0.98F, 1.00F, fAlpha);
                ps.popPose();
            }
        }
        ps.popPose();
    }

    // -------------------------------------------------------------------------
    // 6. SMOOTH CIRCULAR SHOCKWAVE RING (TUYET DOI KHONG hinh ngoi sao!)
    // -------------------------------------------------------------------------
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
            float u0 = (i / (float) segs) * 4.0F;
            float u1 = ((i + 1) / (float) segs) * 4.0F;
            vc.vertex(m, c0 * inner, 0.04F, s0 * inner).color(r, g, b, alpha * 0.06F).uv(u0, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(nMat, 0, 1, 0).endVertex();
            vc.vertex(m, c1 * inner, 0.04F, s1 * inner).color(r, g, b, alpha * 0.06F).uv(u1, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(nMat, 0, 1, 0).endVertex();
            vc.vertex(m, c1 * radius, 0.22F, s1 * radius).color(r, g, b, alpha).uv(u1, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(nMat, 0, 1, 0).endVertex();
            vc.vertex(m, c0 * radius, 0.22F, s0 * radius).color(r, g, b, alpha).uv(u0, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(nMat, 0, 1, 0).endVertex();
        }
        ps.popPose();
    }

    /**
     * Vong ap luc tron dung doc theo truc +Z (dung cho 5 vong song noi duoi cua [Z] Hold Kaishin).
     */
    public static void renderVerticalPressureRing(PoseStack ps, MultiBufferSource buffers,
                                                  float radius, float zOffset, float alpha) {
        VertexConsumer vc = glow(buffers, TEX_QUAKE_WAVE);
        Matrix4f m = ps.last().pose();
        Matrix3f nMat = ps.last().normal();
        int segs = 28;
        float inner = radius * 0.68F;
        for (int i = 0; i < segs; i++) {
            float a0 = (float) (2.0 * Math.PI * i / segs);
            float a1 = (float) (2.0 * Math.PI * (i + 1) / segs);
            float c0 = Mth.cos(a0), s0 = Mth.sin(a0);
            float c1 = Mth.cos(a1), s1 = Mth.sin(a1);
            vc.vertex(m, c0 * inner, s0 * inner, zOffset).color(0.75F, 0.96F, 1.0F, alpha * 0.1F).uv(0, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(nMat, 0, 0, 1).endVertex();
            vc.vertex(m, c1 * inner, s1 * inner, zOffset).color(0.75F, 0.96F, 1.0F, alpha * 0.1F).uv(1, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(nMat, 0, 0, 1).endVertex();
            vc.vertex(m, c1 * radius, s1 * radius, zOffset - 0.35F).color(0.96F, 1.0F, 1.0F, alpha).uv(1, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(nMat, 0, 0, 1).endVertex();
            vc.vertex(m, c0 * radius, s0 * radius, zOffset - 0.35F).color(0.96F, 1.0F, 1.0F, alpha).uv(0, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(nMat, 0, 0, 1).endVertex();
        }
    }

    // -------------------------------------------------------------------------
    // 7. 2-PASS CONQUEROR'S HAKI BURST + SMOOTH GROUND WAVES (KHONG hinh ngoi sao)
    // -------------------------------------------------------------------------
    public static void renderGuraConquerorHaki(PoseStack ps, MultiBufferSource buffers,
                                               Vec3 center, float radius, float progress, long seed) {
        // 2-Pass High Contrast Black-Red Lightning + #E6FFFF Core (ke thua tu MaguProceduralMeshes)
        MaguProceduralMeshes.renderConquerorHakiBurst(ps, buffers, center, radius, progress, seed);
        // 3 vong song ap luc gio trang-xanh lo TRON MUOT dong tam sat mat dat!
        for (int w = 0; w < 3; w++) {
            float wp = Mth.clamp(progress * 1.35F - w * 0.14F, 0.0F, 1.0F);
            if (wp <= 0.01F || wp >= 1.0F) continue;
            float wr = radius * (0.20F + wp * (0.85F + w * 0.12F));
            renderSmoothCircularShockwave(ps, buffers, center.add(0, -0.8 + w * 0.14, 0),
                    wr, (1.0F - wp) * 0.90F, 0.88F, 1.0F, 1.0F);
        }
    }

    // -------------------------------------------------------------------------
    // 8. GLASS SHARDS, QUAKE PILLAR, TECTONIC RIFT, SKY SLASH, SHIMA PULL VORTEX & PHANTOM MURAKUMOGIRI
    // -------------------------------------------------------------------------
    public static void renderGlassShards(PoseStack ps, MultiBufferSource buffers,
                                         Vec3 center, float radius, float progress, long seed) {
        VertexConsumer vc = glow(buffers, TEX_QUAKE_CRACK);
        Random rand = new Random(seed);
        float fade = Mth.clamp(1.0F - progress, 0.0F, 1.0F);
        int count = 32;
        for (int i = 0; i < count; i++) {
            double yaw = rand.nextDouble() * Math.PI * 2.0;
            double pitch = (rand.nextDouble() - 0.3) * Math.PI * 0.85;
            float spd = radius * (0.35F + rand.nextFloat() * 0.75F);
            double x = center.x + Math.cos(yaw) * Math.cos(pitch) * spd * progress;
            double y = center.y + Math.sin(pitch) * spd * progress - progress * progress * 2.2;
            double z = center.z + Math.sin(yaw) * Math.cos(pitch) * spd * progress;
            float sz = 0.24F + rand.nextFloat() * 0.36F;
            ps.pushPose();
            ps.translate(x, y, z);
            ps.mulPose(Axis.YP.rotationDegrees(progress * 360.0F + i * 37F));
            ps.mulPose(Axis.XP.rotationDegrees(progress * 280.0F + i * 23F));
            renderDoubleSidedQuadZ(ps, vc, sz, 0.0F, 0.82F, 0.97F, 1.0F, fade * 0.92F);
            ps.popPose();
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
                0.0F, h * 0.96F, radius, radius * 0.82F, 16, 0.55F, 0.92F, 1.0F, fade * 0.72F, vScroll, 1.8F);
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
                width * 0.42F, 0.14F, len, 0.85F, 0.98F, 1.0F, fade * 0.75F, LightTexture.FULL_BRIGHT, scroll, scroll);
        ps.popPose();
    }

    public static void renderSkySlash(PoseStack ps, MultiBufferSource buffers,
                                      Vec3 dir, float length, float width, float progress) {
        float open = progress < 0.18F ? progress / 0.18F : 1.0F;
        float fade = progress > 0.65F ? (1.0F - progress) / 0.35F : 1.0F;
        ps.pushPose();
        MaguProceduralMeshes.orientPoseAlong(ps, dir);
        // Vien do-den Haki + loi sang trang che doi may troi!
        MaguProceduralMeshes.renderBox(ps, glow(buffers, MaguProceduralMeshes.TEX_HAKI_GLOW),
                width * 1.8F * open, 0.45F, length * open, 1.0F, 0.02F, 0.14F, fade * 0.85F, LightTexture.FULL_BRIGHT);
        MaguProceduralMeshes.renderBox(ps, glow(buffers, MaguProceduralMeshes.WHITE_TEX),
                width * 0.65F * open, 0.52F, length * open, 0.94F, 1.0F, 1.0F, fade, LightTexture.FULL_BRIGHT);
        ps.popPose();
    }

    public static void renderShimaPullVortex(PoseStack ps, MultiBufferSource buffers,
                                             Vec3 center, float progress, float timeTicks) {
        float outerR = Mth.lerp(progress, 20.0F, 4.5F);
        float cageR = Mth.lerp(progress, 9.0F, 2.8F);
        float scroll = (timeTicks * 0.14F) % 1.0F;

        ps.pushPose();
        ps.translate(center.x, center.y, center.z);
        // Phieu chan dong thu hep + long kinh nut treo lo lung o trung tam
        ps.pushPose();
        ps.mulPose(Axis.YP.rotationDegrees(timeTicks * 18.0F));
        MaguProceduralMeshes.renderScrollingCylinderY(ps, glow(buffers, TEX_QUAKE_WAVE),
                0.2F, 12.0F, outerR * 0.42F, outerR, 24, 0.65F, 0.95F, 1.0F, 0.68F, scroll, 1.6F);
        ps.popPose();

        ps.pushPose();
        ps.translate(0, 2.2, 0);
        ps.mulPose(Axis.YP.rotationDegrees(-timeTicks * 22.0F));
        MaguProceduralMeshes.renderSphere(ps, glow(buffers, TEX_QUAKE_CRACK),
                cageR, 10, 14, 0.88F, 0.98F, 1.0F, 0.78F, LightTexture.FULL_BRIGHT);
        ps.popPose();
        ps.popPose();

        // 10 dai dut gay & set Haki den-do xoan oc hut tu bien vao tam!
        VertexConsumer redGlow = glow(buffers, MaguProceduralMeshes.TEX_HAKI_GLOW);
        VertexConsumer blackSolid = MaguProceduralMeshes.solid(buffers);
        VertexConsumer waveGlow = glow(buffers, TEX_QUAKE_WAVE);
        for (int s = 0; s < 10; s++) {
            double baseA = (Math.PI * 2.0 * s) / 10.0 + timeTicks * 0.20;
            Vec3 prev = null;
            for (int k = 0; k <= 6; k++) {
                float f = k / 6.0F;
                double r = Mth.lerp(f, 22.0 * (1.0 - progress * 0.45), 1.2);
                double ang = baseA + f * 2.3;
                double y = 0.6 + Math.sin(f * Math.PI) * (3.0 + progress * 2.5);
                Vec3 pt = center.add(Math.cos(ang) * r, y, Math.sin(ang) * r);
                if (prev != null) {
                    if (s % 2 == 0) {
                        MaguProceduralMeshes.renderTaperedLightningSegment(ps, waveGlow, prev, pt, 0.28F, 0.20F, 0.82F, 0.98F, 1.0F, 0.85F);
                    } else {
                        MaguProceduralMeshes.renderTaperedLightningSegment(ps, redGlow, prev, pt, 0.36F, 0.28F, 1.0F, 0.02F, 0.14F, 0.88F);
                        MaguProceduralMeshes.renderTaperedLightningSegment(ps, blackSolid, prev, pt, 0.12F, 0.10F, 0.02F, 0.0F, 0.03F, 1.0F);
                    }
                }
                prev = pt;
            }
        }
    }

    /**
     * Ao anh Dai Dao Murakumogiri phat sang khi dung [G] Tenchi Meido luc tay khong!
     */
    public static void renderPhantomMurakumogiri(PoseStack ps, MultiBufferSource buffers, float timeTicks) {
        VertexConsumer glowVc = glow(buffers, TEX_QUAKE_WAVE);
        // Can dao dai
        MaguProceduralMeshes.renderBox(ps, glowVc, 0.10F, 2.2F, 0.10F, 0.72F, 0.95F, 1.0F, 0.82F, LightTexture.FULL_BRIGHT);
        // Luoi dai dao cong ruc sang o dinh
        ps.pushPose();
        ps.translate(0, 1.35F, 0.12F);
        ps.mulPose(Axis.XP.rotationDegrees(-16.0F));
        MaguProceduralMeshes.renderBox(ps, glowVc, 0.08F, 1.05F, 0.34F, 0.95F, 1.0F, 1.0F, 0.95F, LightTexture.FULL_BRIGHT);
        ps.popPose();
        // Qua cau chan dong boc quanh luoi dao
        ps.pushPose();
        ps.translate(0, 1.45F, 0.10F);
        renderQuakeSphere(ps, buffers, 0.65F, timeTicks, 0.85F);
        ps.popPose();
    }

    // -------------------------------------------------------------------------
    // LOW-LEVEL GEOMETRY HELPERS
    // -------------------------------------------------------------------------
    private static void renderDoubleSidedQuadZ(PoseStack ps, VertexConsumer vc, float half, float z,
                                               float r, float g, float b, float a) {
        Matrix4f m = ps.last().pose();
        Matrix3f nMat = ps.last().normal();
        int l = LightTexture.FULL_BRIGHT;
        vc.vertex(m, -half, -half, z).color(r, g, b, a).uv(0, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(l).normal(nMat, 0, 0, 1).endVertex();
        vc.vertex(m, half, -half, z).color(r, g, b, a).uv(1, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(l).normal(nMat, 0, 0, 1).endVertex();
        vc.vertex(m, half, half, z).color(r, g, b, a).uv(1, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(l).normal(nMat, 0, 0, 1).endVertex();
        vc.vertex(m, -half, half, z).color(r, g, b, a).uv(0, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(l).normal(nMat, 0, 0, 1).endVertex();

        vc.vertex(m, half, -half, z).color(r, g, b, a).uv(1, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(l).normal(nMat, 0, 0, -1).endVertex();
        vc.vertex(m, -half, -half, z).color(r, g, b, a).uv(0, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(l).normal(nMat, 0, 0, -1).endVertex();
        vc.vertex(m, -half, half, z).color(r, g, b, a).uv(0, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(l).normal(nMat, 0, 0, -1).endVertex();
        vc.vertex(m, half, half, z).color(r, g, b, a).uv(1, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(l).normal(nMat, 0, 0, -1).endVertex();
    }

    private static void renderHemisphere(PoseStack ps, VertexConsumer vc, float rad, int rings, int sectors,
                                         float r, float g, float b, float a, float uvTile) {
        Matrix4f m = ps.last().pose();
        Matrix3f nMat = ps.last().normal();
        int l = LightTexture.FULL_BRIGHT;
        for (int i = 0; i < rings; i++) {
            float p0 = (float) (Math.PI * 0.5 * i / rings);
            float p1 = (float) (Math.PI * 0.5 * (i + 1) / rings);
            float v0 = (i / (float) rings) * uvTile;
            float v1 = ((i + 1) / (float) rings) * uvTile;
            for (int j = 0; j < sectors; j++) {
                float t0 = (float) (2.0 * Math.PI * j / sectors);
                float t1 = (float) (2.0 * Math.PI * (j + 1) / sectors);
                float u0 = (j / (float) sectors) * uvTile;
                float u1 = ((j + 1) / (float) sectors) * uvTile;
                emitHemiV(vc, m, nMat, rad, p0, t0, u0, v0, r, g, b, a, l);
                emitHemiV(vc, m, nMat, rad, p0, t1, u1, v0, r, g, b, a, l);
                emitHemiV(vc, m, nMat, rad, p1, t1, u1, v1, r, g, b, a, l);
                emitHemiV(vc, m, nMat, rad, p1, t0, u0, v1, r, g, b, a, l);
            }
        }
    }

    private static void emitHemiV(VertexConsumer vc, Matrix4f m, Matrix3f nMat, float rad,
                                  float phi, float theta, float u, float v,
                                  float r, float g, float b, float a, int l) {
        float nx = Mth.cos(phi) * Mth.cos(theta);
        float ny = Mth.sin(phi);
        float nz = Mth.cos(phi) * Mth.sin(theta);
        vc.vertex(m, nx * rad, ny * rad, nz * rad).color(r, g, b, a).uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(l).normal(nMat, nx, ny, nz).endVertex();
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
