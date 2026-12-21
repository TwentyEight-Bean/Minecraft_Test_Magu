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
 * Ban nang cap do hoa V2 (Textured Hybrid 3D VFX + Dual-Layer Additive Emissive Glow):
 *  - Loai bo hoan toan mang mau nhua don sac; thay bang 5 texture 128x128 Voronoi magma/basalt/aura/haki
 *    co cuon UV theo thoi gian (UV scrolling) + lop phat sang additive RenderType.eyes(...).
 *  1. MagmaFistMesh            : Nam dam dung nham boc vo da bazan nut + loi nham thach cuon sang + giot ri.
 *  2. MagmaHoundHeadMesh       : Dau Cho Soi Dia Nguc khong lo uy luc (5 block, may chau du ton, mat ruc, ham ha 38 do, 12 rang nanh, bom nui lua).
 *  3. ConquerorHakiBurstRenderer: Set Haki Ba Vuong tuong phan cuc gat: loi muc den dac (#030005) cat qua hao quang do mau additive (#FF001E) + loi sao 8 canh trang-xanh lo.
 *  4. TerrainMagmaDisc         : Vung dung nham & Lanh dia Punk Hazard UV phang theo toa do the gioi + vien da bazan go ghe + bong bong nham thach soi.
 *  5. VolcanicPillar & MiniVolcano: Cot dung nham xoan cuon UV + ngon nui lua da tang co 4 dong nham thach chay tran suon nui.
 *  6. MagmaSurgeAuraForm       : Dang Logia Dung Nham & Aura nui lua boc toan than + manh da bazan bay quanh nguoi cho chieu [F].
 */
public final class MaguProceduralMeshes {
    public static final ResourceLocation WHITE_TEX =
            new ResourceLocation(MaguFruitMod.MOD_ID, "textures/misc/white.png");
    public static final ResourceLocation TEX_MAGMA_FLOW =
            new ResourceLocation(MaguFruitMod.MOD_ID, "textures/vfx/magma_flow.png");
    public static final ResourceLocation TEX_BASALT_CRACKED =
            new ResourceLocation(MaguFruitMod.MOD_ID, "textures/vfx/basalt_cracked.png");
    public static final ResourceLocation TEX_MAGMA_CORE =
            new ResourceLocation(MaguFruitMod.MOD_ID, "textures/vfx/magma_core.png");
    public static final ResourceLocation TEX_MAGMA_AURA =
            new ResourceLocation(MaguFruitMod.MOD_ID, "textures/vfx/magma_aura.png");
    public static final ResourceLocation TEX_HAKI_GLOW =
            new ResourceLocation(MaguFruitMod.MOD_ID, "textures/vfx/haki_glow.png");

    private MaguProceduralMeshes() {}

    public static VertexConsumer solid(MultiBufferSource src) {
        return src.getBuffer(RenderType.entitySolid(WHITE_TEX));
    }

    public static VertexConsumer solidTex(MultiBufferSource src, ResourceLocation tex) {
        return src.getBuffer(RenderType.entitySolid(tex));
    }

    public static VertexConsumer translucent(MultiBufferSource src) {
        return src.getBuffer(RenderType.entityTranslucent(WHITE_TEX));
    }

    public static VertexConsumer translucentTex(MultiBufferSource src, ResourceLocation tex) {
        return src.getBuffer(RenderType.entityTranslucent(tex));
    }

    /** Additive emissive glow (khong bi toi, chong sang ruc ro cho dung nham, aura & set Haki). */
    public static VertexConsumer emissiveGlow(MultiBufferSource src, ResourceLocation tex) {
        return src.getBuffer(RenderType.eyes(tex));
    }

    // -------------------------------------------------------------------------
    // 1. MAGMA FIST MESH (Textured Basalt Crust + Glowing Scrolling Magma Core)
    // -------------------------------------------------------------------------
    public static void renderMagmaFist(PoseStack ps, MultiBufferSource buffers, float scale, float timeTicks, float alpha) {
        VertexConsumer magmaVc = translucentTex(buffers, TEX_MAGMA_FLOW);
        VertexConsumer basaltVc = translucentTex(buffers, TEX_BASALT_CRACKED);
        VertexConsumer glowVc = emissiveGlow(buffers, TEX_MAGMA_CORE);
        int light = LightTexture.FULL_BRIGHT;
        float uvScroll = (timeTicks * 0.025F) % 1.0F;

        ps.pushPose();
        ps.scale(scale, scale, scale);

        // Loi sieu nhiet phat sang ruc ro
        renderTexturedBox(ps, glowVc, 1.08F, 1.02F, 1.56F, 1.0F, 0.85F, 0.55F, alpha * 0.85F, light, uvScroll, uvScroll);

        // Than nam dam dung nham chay dong (magma_flow.png)
        ps.pushPose();
        ps.translate(0, 0, 0.28F);
        renderTexturedBox(ps, magmaVc, 1.36F, 1.28F, 1.48F, 1.0F, 0.96F, 0.92F, alpha, light, uvScroll, -uvScroll * 0.6F);
        ps.popPose();

        // 4 dot ngon tay nam dam boc dung nham + khe sang
        for (int k = 0; k < 4; k++) {
            float kx = -0.44F + k * 0.29F;
            ps.pushPose();
            ps.translate(kx, 0.08F, 1.14F);
            renderTexturedBox(ps, magmaVc, 0.26F, 0.66F, 0.42F, 1.0F, 0.95F, 0.85F, alpha, light, uvScroll + k * 0.17F, uvScroll);
            ps.popPose();
        }
        // Ngon cai ep ngang boc da bazan nut
        ps.pushPose();
        ps.translate(-0.66F, -0.26F, 0.78F);
        ps.mulPose(Axis.ZP.rotationDegrees(25.0F));
        renderTexturedBox(ps, basaltVc, 0.44F, 0.34F, 0.66F, 1.0F, 0.95F, 0.92F, alpha, light, 0, 0);
        ps.popPose();

        // Cac mang vo da bazan nut khe dung nham (basalt_cracked.png) om go ghe mat ngoai
        float[][] crustPlates = {
                {0.0F, 0.68F, 0.22F, 0.86F, 0.18F, 0.94F},
                {0.70F, 0.10F, 0.12F, 0.20F, 0.78F, 0.88F},
                {-0.70F, 0.15F, 0.04F, 0.20F, 0.72F, 0.84F},
                {0.04F, -0.66F, 0.18F, 0.84F, 0.18F, 0.92F},
                {0.0F, 0.18F, -0.78F, 0.96F, 0.82F, 0.30F}
        };
        for (int idx = 0; idx < crustPlates.length; idx++) {
            float[] p = crustPlates[idx];
            ps.pushPose();
            ps.translate(p[0], p[1], p[2]);
            renderTexturedBox(ps, basaltVc, p[3], p[4], p[5], 1.0F, 0.92F, 0.88F, alpha, light, idx * 0.23F, idx * 0.15F);
            ps.popPose();
        }

        // Giot nham thach nong chay ri xuong
        for (int i = 0; i < 4; i++) {
            float dropCycle = ((timeTicks * 0.075F + i * 0.25F) % 1.0F);
            float dx = -0.45F + i * 0.30F;
            float dy = -0.68F - dropCycle * 0.95F;
            float dz = 0.05F + i * 0.28F;
            ps.pushPose();
            ps.translate(dx, dy, dz);
            renderTexturedBox(ps, glowVc, 0.15F, 0.30F, 0.15F, 1.0F, 0.75F, 0.25F, alpha * (1.0F - dropCycle), light, 0, dropCycle);
            ps.popPose();
        }

        ps.popPose();
    }

    // -------------------------------------------------------------------------
    // 2. COLOSSAL TERRIFYING MAGMA HOUND HEAD ([C] Inugami Guren)
    //    Thiet ke lai 100%: Soi Dia Nguc khong lo uy luc (may chau du ton, mat ruc keo vet lua,
    //    mom dai co mui & khe nut, ham ha 38 do lo hong lo nham thach + luoi lua, 12 rang nanh,
    //    tai soi nhon & bom gai da bazan + co nham thach chay ruc!)
    // -------------------------------------------------------------------------
    public static void renderMagmaHoundHead(PoseStack ps, MultiBufferSource buffers, float scale, float timeTicks, float alpha) {
        VertexConsumer basaltVc = translucentTex(buffers, TEX_BASALT_CRACKED);
        VertexConsumer magmaVc = translucentTex(buffers, TEX_MAGMA_FLOW);
        VertexConsumer glowVc = emissiveGlow(buffers, TEX_MAGMA_CORE);
        VertexConsumer auraVc = emissiveGlow(buffers, TEX_MAGMA_AURA);
        int light = LightTexture.FULL_BRIGHT;

        float scroll = (timeTicks * 0.032F) % 1.0F;
        // Ham ha rong du ton (22 -> 38 do) gam gu
        float jawOpen = 24.0F + 13.0F * Mth.sin(timeTicks * 0.38F);

        ps.pushPose();
        ps.scale(scale, scale, scale);

        // === (A) HOP SO SOI + GO MA GOC CANH (Da bazan nut khe dung nham) ===
        renderTexturedBox(ps, basaltVc, 1.24F, 0.96F, 1.28F, 1.0F, 0.92F, 0.88F, alpha, light, 0.0F, scroll * 0.2F);
        // Lop nham thach soi chay lo ra tu ben trong so
        renderTexturedBox(ps, magmaVc, 1.12F, 0.88F, 1.18F, 1.0F, 0.96F, 0.90F, alpha, light, scroll, scroll);

        // Go ma & xuong ham tren nhon ra 2 ben (tao dang mat soi hung du)
        for (int s = -1; s <= 1; s += 2) {
            ps.pushPose();
            ps.translate(s * 0.62F, -0.10F, 0.18F);
            ps.mulPose(Axis.YP.rotationDegrees(s * 20.0F));
            ps.mulPose(Axis.ZP.rotationDegrees(-s * 12.0F));
            renderTexturedBox(ps, basaltVc, 0.38F, 0.56F, 0.92F, 1.0F, 0.90F, 0.86F, alpha, light, 0.3F, 0.2F);
            ps.popPose();
        }

        // === (B) CAP MAY CHAU DU TON + MAT QUY VANG TRANG KEO VET LUA ===
        for (int s = -1; s <= 1; s += 2) {
            // Xuong may da bazan cheo xuong giua tran (bieu cam gian du, uy ap)
            ps.pushPose();
            ps.translate(s * 0.36F, 0.38F, 0.56F);
            ps.mulPose(Axis.ZP.rotationDegrees(-s * 24.0F));
            ps.mulPose(Axis.YP.rotationDegrees(s * 14.0F));
            renderTexturedBox(ps, basaltVc, 0.52F, 0.18F, 0.44F, 0.95F, 0.85F, 0.82F, alpha, light, 0.1F, 0.1F);
            ps.popPose();

            // Mat ruc vang-trang sieu nhiet (RenderType.eyes phat sang gat duoi lop may toi)
            ps.pushPose();
            ps.translate(s * 0.38F, 0.20F, 0.64F);
            ps.mulPose(Axis.ZP.rotationDegrees(-s * 22.0F));
            ps.mulPose(Axis.YP.rotationDegrees(s * 16.0F));
            renderTexturedBox(ps, glowVc, 0.36F, 0.13F, 0.16F, 1.0F, 0.98F, 0.82F, alpha, light, scroll, 0);
            // Vet lua mat keo dai ve phia thai duong chuan anime
            ps.translate(s * 0.26F, 0.06F, -0.34F);
            ps.mulPose(Axis.YP.rotationDegrees(-s * 28.0F));
            renderTexturedBox(ps, auraVc, 0.14F, 0.18F, 0.68F, 1.0F, 0.55F, 0.08F, alpha * 0.88F, light, 0, -scroll * 2.0F);
            ps.popPose();
        }

        // === (C) MOM SOI DAI, SONG MUI DA BAZAN & LO MUI PHUN LUA ===
        // Song mom tren thon dan ve truoc
        ps.pushPose();
        ps.translate(0, 0.08F, 1.06F);
        renderTexturedBox(ps, magmaVc, 0.80F, 0.46F, 1.18F, 1.0F, 0.96F, 0.90F, alpha, light, scroll, scroll * 0.8F);
        // Lop giap song mui da bazan den chay doc tren mom
        ps.translate(0, 0.24F, 0.04F);
        ps.mulPose(Axis.XP.rotationDegrees(7.0F));
        renderTexturedBox(ps, basaltVc, 0.66F, 0.18F, 1.24F, 1.0F, 0.92F, 0.88F, alpha, light, 0.2F, 0.5F);
        // Chot mui soi den nham
        ps.translate(0, -0.08F, 0.66F);
        renderTexturedBox(ps, basaltVc, 0.42F, 0.24F, 0.24F, 0.85F, 0.78F, 0.78F, alpha, light, 0, 0);
        // 2 lo mui ruc sang cam-vang
        for (int s = -1; s <= 1; s += 2) {
            ps.pushPose();
            ps.translate(s * 0.14F, 0.02F, 0.11F);
            renderTexturedBox(ps, glowVc, 0.09F, 0.08F, 0.06F, 1.0F, 0.88F, 0.45F, alpha, light, 0, 0);
            ps.popPose();
        }
        ps.popPose();

        // === (D) 6 RANG NANH HAM TREN SAC NHON PHAT SANG ===
        // 2 nanh chinh cuc to o dau mom
        for (int s = -1; s <= 1; s += 2) {
            ps.pushPose();
            ps.translate(s * 0.30F, -0.14F, 1.50F);
            ps.mulPose(Axis.XP.rotationDegrees(170.0F));
            renderPyramidSpike(ps, glowVc, 0.12F, 0.48F, 1.0F, 0.96F, 0.72F, alpha, light);
            ps.popPose();
            // 4 rang ham sac nhon doc hai ben mep tren
            for (int m = 0; m < 2; m++) {
                ps.pushPose();
                ps.translate(s * 0.34F, -0.14F, 1.10F - m * 0.34F);
                ps.mulPose(Axis.XP.rotationDegrees(176.0F));
                renderPyramidSpike(ps, glowVc, 0.09F, 0.34F - m * 0.04F, 1.0F, 0.68F, 0.22F, alpha, light);
                ps.popPose();
            }
        }

        // === (E) HONG LO NHAM THACH PHAT SANG RUC BEN TRONG MIENG ===
        ps.pushPose();
        ps.translate(0, -0.22F, 0.62F);
        renderTexturedBox(ps, glowVc, 0.70F, 0.50F, 0.88F, 1.0F, 0.92F, 0.58F, alpha, light, scroll * 1.4F, scroll);
        ps.popPose();

        // === (F) HAM DUOI HA RONG + 6 RANG NANH DUOI + LUOI DUNG NHAM ===
        ps.pushPose();
        ps.translate(0, -0.32F, 0.38F);
        ps.mulPose(Axis.XP.rotationDegrees(jawOpen));
        ps.translate(0, -0.06F, 0.62F);
        // Xuong ham duoi boc da bazan & khe dung nham
        renderTexturedBox(ps, basaltVc, 0.74F, 0.28F, 1.24F, 1.0F, 0.90F, 0.86F, alpha, light, 0.4F, 0.2F);
        renderTexturedBox(ps, magmaVc, 0.62F, 0.18F, 1.12F, 1.0F, 0.95F, 0.88F, alpha, light, scroll, 0);
        // Luoi nham thach uon cong phat sang
        ps.pushPose();
        ps.translate(0, 0.15F, 0.12F);
        ps.mulPose(Axis.XP.rotationDegrees(-8.0F));
        renderTexturedBox(ps, glowVc, 0.34F, 0.09F, 0.85F, 1.0F, 0.58F, 0.12F, alpha, light, 0, -scroll * 2.0F);
        ps.popPose();
        // 2 nanh duoi cuc dai + 4 rang ham duoi
        for (int s = -1; s <= 1; s += 2) {
            ps.pushPose();
            ps.translate(s * 0.26F, 0.12F, 0.46F);
            ps.mulPose(Axis.XP.rotationDegrees(10.0F));
            renderPyramidSpike(ps, glowVc, 0.10F, 0.42F, 1.0F, 0.96F, 0.72F, alpha, light);
            ps.popPose();
            for (int m = 0; m < 2; m++) {
                ps.pushPose();
                ps.translate(s * 0.29F, 0.12F, 0.10F - m * 0.30F);
                renderPyramidSpike(ps, glowVc, 0.08F, 0.28F, 1.0F, 0.62F, 0.18F, alpha, light);
                ps.popPose();
            }
        }
        ps.popPose();

        // === (G) CAP TAI SOI DAI VUOT NGUOC VE SAU ===
        for (int s = -1; s <= 1; s += 2) {
            ps.pushPose();
            ps.translate(s * 0.48F, 0.48F, -0.22F);
            ps.mulPose(Axis.XP.rotationDegrees(-34.0F));
            ps.mulPose(Axis.ZP.rotationDegrees(-s * 18.0F));
            renderTexturedPyramidSpike(ps, basaltVc, 0.26F, 1.08F, 1.0F, 0.90F, 0.86F, alpha, light);
            // Loi tai trong phat sang nham thach
            ps.translate(0, 0.12F, 0.08F);
            renderPyramidSpike(ps, glowVc, 0.12F, 0.68F, 1.0F, 0.55F, 0.08F, alpha * 0.9F, light);
            ps.popPose();
        }

        // === (H) BOM GAI DA BAZAN & VONG LUA PHUN RUC QUANH CO SOI ===
        int maneSpikes = 10;
        for (int i = 0; i < maneSpikes; i++) {
            float ang = (float) (2.0 * Math.PI * i / maneSpikes);
            ps.pushPose();
            ps.translate(Mth.cos(ang) * 0.72F, Mth.sin(ang) * 0.62F, -0.45F);
            ps.mulPose(Axis.ZP.rotation(ang - (float) (Math.PI * 0.5)));
            ps.mulPose(Axis.XP.rotationDegrees(-46.0F));
            float spikeLen = 0.72F + (i % 2) * 0.30F;
            renderTexturedPyramidSpike(ps, (i % 2 == 0) ? basaltVc : magmaVc, 0.22F, spikeLen, 1.0F, 0.92F, 0.85F, alpha, light);
            ps.popPose();
        }

        // Lop Aura lua boc quanh co & duoi nham thach chay cuon phia sau
        ps.pushPose();
        ps.translate(0, 0, -0.62F);
        ps.mulPose(Axis.XP.rotationDegrees(90.0F));
        renderScrollingCylinderY(ps, auraVc, 0.0F, 2.8F, 0.98F, 0.28F, 14,
                1.0F, 0.72F, 0.28F, alpha * 0.85F, -scroll * 2.5F, 2.0F);
        ps.popPose();

        // Loi co nham thach dac chay cuon phia sau
        for (int t = 1; t <= 4; t++) {
            float sway = Mth.sin(timeTicks * 0.42F - t * 0.75F) * 0.16F * t;
            float w = Math.max(0.32F, 1.08F - t * 0.19F);
            ps.pushPose();
            ps.translate(sway, 0.04F * t, -0.78F - t * 0.64F);
            renderTexturedBox(ps, magmaVc, w, w * 0.88F, 0.70F, 1.0F, 0.94F, 0.88F, alpha * (1.0F - t * 0.12F), light, scroll, -scroll * 1.4F);
            ps.popPose();
        }

        ps.popPose();
    }

    // -------------------------------------------------------------------------
    // 3. CONQUEROR'S HAKI BURST RENDERER (TUONG PHAN ANIME CUC GAT: DEN DAC + DO MAU RUC)
    //    - Loi cau sang trang-xanh lo (#EEFFFF) + 6 tia sao nhon anime
    //    - 22 tia set luoi liem/roi nhon: Loi MUC DEN DAC (entitySolid #030005) cat qua
    //      vien hao quang DO MAU ADDITIVE (RenderType.eyes(TEX_HAKI_GLOW) #FF001E)
    //    - 3 vong cung set den-do xoay quanh vom no
    //    - 4 vong song ap luc mat dat rach xe kep (trang-xanh lo + den-do)
    // -------------------------------------------------------------------------
    public static void renderConquerorHakiBurst(PoseStack ps, MultiBufferSource buffers,
                                                Vec3 center, float radius, float progress, long seed) {
        VertexConsumer blackSolid = solid(buffers);
        VertexConsumer redGlow = emissiveGlow(buffers, TEX_HAKI_GLOW);
        VertexConsumer whiteGlow = emissiveGlow(buffers, WHITE_TEX);
        VertexConsumer trans = translucent(buffers);
        int light = LightTexture.FULL_BRIGHT;
        float alpha = Mth.clamp(1.0F - progress * 0.92F, 0.0F, 1.0F);
        Random rand = new Random(seed);

        // (a) Vom toi tuong phan cuc ngan + Loi va cham trang-xanh lo choi loa + Tia sao nhon 6 canh
        if (progress < 0.72F) {
            float cFade = Mth.clamp(1.0F - progress / 0.72F, 0.0F, 1.0F);
            float coreR = radius * 0.26F * Mth.sin(Mth.clamp(progress * 2.5F, 0, 1) * (float) (Math.PI * 0.6));
            ps.pushPose();
            ps.translate(center.x, center.y, center.z);

            // Quang do sam bao ngoai loi
            renderSphere(ps, redGlow, coreR * 1.95F, 10, 14, 1.0F, 0.02F, 0.14F, cFade * 0.70F, light);
            // Loi xanh lo - trang choi loa (#9DF9FF -> #F2FFFF)
            renderSphere(ps, whiteGlow, coreR * 1.25F, 10, 14, 0.60F, 0.98F, 1.00F, cFade * 0.75F, light);
            renderSphere(ps, whiteGlow, coreR * 0.82F, 8, 12, 0.96F, 1.00F, 1.00F, cFade, light);

            // 6 canh sao anime nhon sac phat sang tu tam va cham
            float flareLen = radius * (0.55F + progress * 0.6F) * cFade;
            for (int f = 0; f < 6; f++) {
                ps.pushPose();
                ps.mulPose(Axis.YP.rotationDegrees(f * 60.0F + (seed & 45)));
                ps.mulPose(Axis.XP.rotationDegrees(f % 2 == 0 ? 78.0F : 35.0F));
                renderPyramidSpike(ps, whiteGlow, coreR * 0.28F, flareLen, 0.88F, 1.0F, 1.0F, cFade * 0.9F, light);
                ps.popPose();
            }
            ps.popPose();
        }

        // (b) 22 tia set Haki Ba Vuong nhon sac (Loi MUC DEN DAC + Vien DO MAU ADDITIVE ruc chay)
        int boltCount = 22;
        float expand = Mth.clamp(progress * 3.4F, 0.18F, 1.0F);
        for (int i = 0; i < boltCount; i++) {
            double yaw = (Math.PI * 2.0 * i) / boltCount + (rand.nextDouble() - 0.5) * 0.24;
            double pitch = (rand.nextDouble() - 0.32) * 1.25;
            double curveDir = (i % 2 == 0) ? 1.0 : -1.0;
            float reach = radius * (0.76F + rand.nextFloat() * 0.45F) * expand;

            Vec3 prev = center;
            int segs = 6;
            for (int s = 1; s <= segs; s++) {
                float f0 = (float) (s - 1) / segs;
                float f1 = (float) s / segs;
                double whipYaw = yaw + curveDir * f1 * f1 * 0.58;
                double jx = (rand.nextDouble() - 0.5) * 1.05;
                double jy = (rand.nextDouble() - 0.5) * 0.85;
                double jz = (rand.nextDouble() - 0.5) * 1.05;
                Vec3 next = center.add(
                        Math.cos(whipYaw) * Math.cos(pitch) * reach * f1 + jx,
                        Math.sin(pitch) * reach * f1 + jy,
                        Math.sin(whipYaw) * Math.cos(pitch) * reach * f1 + jz
                );
                // Do day thon nhon tu goc den mui sac lem
                float baseW = (0.34F + radius * 0.015F) * (1.0F - f0 * 0.78F);
                float tipW = (0.34F + radius * 0.015F) * (1.0F - f1 * 0.92F);

                // Lop 1: Vien hao quang do mau ADDITIVE cuc ruc (#FF001E)
                renderTaperedLightningSegment(ps, redGlow, prev, next, baseW * 2.4F, tipW * 2.2F, 1.0F, 0.0F, 0.12F, alpha);
                // Lop 2: Vien do tuoi sat loi (#FF1F42)
                renderTaperedLightningSegment(ps, redGlow, prev, next, baseW * 1.45F, tipW * 1.35F, 1.0F, 0.14F, 0.26F, alpha);
                // Lop 3: Loi MUC DEN DAC TUYET DOI (entitySolid #030005 -> khong bao gio bi mo/duc)
                if (alpha > 0.18F) {
                    renderTaperedLightningSegment(ps, blackSolid, prev, next, baseW * 0.72F, tipW * 0.65F, 0.02F, 0.005F, 0.03F, 1.0F);
                }
                prev = next;
            }
        }

        // (c) 3 Vong cung set Haki den-do cat ngang quanh pham vi vu no
        for (int ring = 0; ring < 3; ring++) {
            float orbitR = radius * (0.42F + ring * 0.22F) * expand;
            float tilt = (ring == 0) ? 0.42F : (ring == 1 ? -0.48F : 0.15F);
            int arcSteps = 20;
            Vec3 prev = null;
            for (int s = 0; s <= arcSteps; s++) {
                double a = (Math.PI * 2.0 * s) / arcSteps + progress * (ring % 2 == 0 ? 4.2 : -3.4) + ring * 1.1;
                double jag = Math.sin(a * 7.0 + ring * 3.0) * 0.85;
                Vec3 pt = center.add(
                        Math.cos(a) * (orbitR + jag),
                        Math.sin(a) * orbitR * tilt + jag * 0.55,
                        Math.sin(a) * (orbitR + jag)
                );
                if (prev != null) {
                    renderTaperedLightningSegment(ps, redGlow, prev, pt, 0.38F, 0.38F, 1.0F, 0.02F, 0.14F, alpha * 0.92F);
                    if (alpha > 0.2F) {
                        renderTaperedLightningSegment(ps, blackSolid, prev, pt, 0.14F, 0.14F, 0.02F, 0.005F, 0.03F, 1.0F);
                    }
                }
                prev = pt;
            }
        }

        // (d) 4 Vong song ap luc mat dat rach xe kep (vong trang-xanh lo + vong do-den phia sau)
        for (int w = 0; w < 4; w++) {
            float wProg = Mth.clamp(progress * 1.38F - w * 0.11F, 0.0F, 1.0F);
            if (wProg <= 0.01F || wProg >= 1.0F) continue;
            float wAlpha = (1.0F - wProg) * 0.92F;
            float wRadius = radius * (0.16F + wProg * (0.88F + w * 0.14F));
            Vec3 ringPos = center.add(0, -0.45 + w * 0.14, 0);
            // Song gio trang-xanh lo rach xe
            renderJaggedShockwaveRing(ps, whiteGlow, ringPos, wRadius, wAlpha * 0.85F, 0.86F, 1.0F, 1.0F, seed + w * 17);
            // Vong xung kich do mau - den bam sat phia trong
            renderJaggedShockwaveRing(ps, trans, ringPos.add(0, 0.06, 0), wRadius * 0.86F, wAlpha * 0.78F,
                    w % 2 == 0 ? 0.85F : 0.05F, 0.02F, w % 2 == 0 ? 0.12F : 0.06F, seed + w * 31);
        }
    }

    /**
     * Tia set Haki Ba Vuong nho chay lach tach quanh tay phai khi nen [G] Meigo.
     */
    public static void renderMeigoHandHaki(PoseStack ps, MultiBufferSource buffers, Vec3 handPos, float timeTicks) {
        VertexConsumer blackSolid = solid(buffers);
        VertexConsumer redGlow = emissiveGlow(buffers, TEX_HAKI_GLOW);
        VertexConsumer coreGlow = emissiveGlow(buffers, TEX_MAGMA_CORE);
        Random rand = new Random((long) (timeTicks * 0.5F) * 997L);

        ps.pushPose();
        ps.translate(handPos.x, handPos.y, handPos.z);
        renderSphere(ps, coreGlow, 0.44F, 8, 10, 1.0F, 0.95F, 0.70F, 0.95F, LightTexture.FULL_BRIGHT);
        renderSphere(ps, redGlow, 0.72F, 8, 10, 1.0F, 0.02F, 0.15F, 0.65F, LightTexture.FULL_BRIGHT);
        ps.popPose();

        for (int i = 0; i < 8; i++) {
            double yaw = rand.nextDouble() * Math.PI * 2.0;
            double pitch = (rand.nextDouble() - 0.5) * Math.PI;
            float reach = 1.4F + rand.nextFloat() * 1.4F;
            Vec3 prev = handPos;
            for (int s = 1; s <= 3; s++) {
                float f = s / 3.0F;
                Vec3 next = handPos.add(
                        Math.cos(yaw) * Math.cos(pitch) * reach * f + (rand.nextDouble() - 0.5) * 0.35,
                        Math.sin(pitch) * reach * f + (rand.nextDouble() - 0.5) * 0.35,
                        Math.sin(yaw) * Math.cos(pitch) * reach * f + (rand.nextDouble() - 0.5) * 0.35
                );
                renderTaperedLightningSegment(ps, redGlow, prev, next, 0.14F * (1.1F - f * 0.6F), 0.08F, 1.0F, 0.02F, 0.14F, 0.95F);
                renderTaperedLightningSegment(ps, blackSolid, prev, next, 0.055F * (1.1F - f * 0.6F), 0.03F, 0.02F, 0.0F, 0.03F, 1.0F);
                prev = next;
            }
        }
    }

    // -------------------------------------------------------------------------
    // 4. TERRAIN-CONFORMING TEXTURED MAGMA PUDDLE & PUNK HAZARD MOLTEN DOMAIN
    //    (Xoa bo 100% hinh quat cam/xam phang! Dung UV the gioi + 2 lop texture cuon + vien bazan + bong bong soi)
    // -------------------------------------------------------------------------
    public static void renderTerrainMagmaDisc(PoseStack ps, MultiBufferSource buffers, Level level,
                                              Vec3 worldCenter, float radius, float coolRatio,
                                              float timeTicks, int radialSteps, int sectors, boolean isDomain) {
        ResourceLocation baseTex = isDomain ? TEX_BASALT_CRACKED : TEX_MAGMA_FLOW;
        VertexConsumer baseVc = translucentTex(buffers, baseTex);
        VertexConsumer glowVc = emissiveGlow(buffers, TEX_MAGMA_CORE);
        VertexConsumer rimVc = translucentTex(buffers, TEX_BASALT_CRACKED);

        Matrix4f m = ps.last().pose();
        Matrix3f nMat = ps.last().normal();
        float alpha = coolRatio > 0.78F ? Mth.clamp((1.0F - coolRatio) / 0.22F, 0.0F, 1.0F) : 0.96F;
        float heatTint = 1.0F - coolRatio * 0.65F;
        float uvScale = isDomain ? 0.18F : 0.30F;
        float scrollU = (timeTicks * (isDomain ? 0.004F : 0.011F)) % 1.0F;
        float scrollV = (timeTicks * (isDomain ? 0.0025F : 0.008F)) % 1.0F;

        // Tinh truoc vien meo tu nhien (organic jagged edge) cho tung goc
        float[] edgeJitter = new float[sectors + 1];
        for (int s = 0; s <= sectors; s++) {
            float ang = (float) (2.0 * Math.PI * (s % sectors) / sectors);
            edgeJitter[s] = 1.0F + 0.11F * Mth.sin(ang * 5.0F + 0.7F) + 0.06F * Mth.cos(ang * 9.0F);
        }

        // LOP 1: Mat nen dung nham / da bazan nut UV phang theo the gioi
        for (int rIdx = 0; rIdx < radialSteps; rIdx++) {
            float f0 = rIdx / (float) radialSteps;
            float f1 = (rIdx + 1) / (float) radialSteps;
            // Giam alpha mem o ria ngoai cung de hoa quyen vao mat dat
            float a0 = alpha * (rIdx == radialSteps - 1 ? 0.95F : 1.0F);
            float a1 = alpha * (rIdx == radialSteps - 1 ? 0.55F : 0.98F);

            for (int s = 0; s < sectors; s++) {
                float aAng0 = (float) (2.0 * Math.PI * s / sectors);
                float aAng1 = (float) (2.0 * Math.PI * (s + 1) / sectors);
                float j0 = Mth.lerp(f0, 1.0F, edgeJitter[s]);
                float j1 = Mth.lerp(f0, 1.0F, edgeJitter[s + 1]);
                float j2 = Mth.lerp(f1, 1.0F, edgeJitter[s + 1]);
                float j3 = Mth.lerp(f1, 1.0F, edgeJitter[s]);

                float x00 = Mth.cos(aAng0) * radius * f0 * j0, z00 = Mth.sin(aAng0) * radius * f0 * j0;
                float x10 = Mth.cos(aAng1) * radius * f0 * j1, z10 = Mth.sin(aAng1) * radius * f0 * j1;
                float x11 = Mth.cos(aAng1) * radius * f1 * j2, z11 = Mth.sin(aAng1) * radius * f1 * j2;
                float x01 = Mth.cos(aAng0) * radius * f1 * j3, z01 = Mth.sin(aAng0) * radius * f1 * j3;

                float y00 = sampleSurfaceOffset(level, worldCenter, x00, z00);
                float y10 = sampleSurfaceOffset(level, worldCenter, x10, z10);
                float y11 = sampleSurfaceOffset(level, worldCenter, x11, z11);
                float y01 = sampleSurfaceOffset(level, worldCenter, x01, z01);

                // World-space planar UVs: khong bao gio bi keo gian thanh hinh quat!
                float u00 = (float) (worldCenter.x + x00) * uvScale + scrollU;
                float v00 = (float) (worldCenter.z + z00) * uvScale + scrollV;
                float u10 = (float) (worldCenter.x + x10) * uvScale + scrollU;
                float v10 = (float) (worldCenter.z + z10) * uvScale + scrollV;
                float u11 = (float) (worldCenter.x + x11) * uvScale + scrollU;
                float v11 = (float) (worldCenter.z + z11) * uvScale + scrollV;
                float u01 = (float) (worldCenter.x + x01) * uvScale + scrollU;
                float v01 = (float) (worldCenter.z + z01) * uvScale + scrollV;

                float rCol = Mth.lerp(coolRatio, 1.0F, 0.45F);
                float gCol = Mth.lerp(coolRatio, 0.94F, 0.42F);
                float bCol = Mth.lerp(coolRatio, 0.90F, 0.44F);

                baseVc.vertex(m, x00, y00, z00).color(rCol, gCol, bCol, a0).uv(u00, v00).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(nMat, 0, 1, 0).endVertex();
                baseVc.vertex(m, x10, y10, z10).color(rCol, gCol, bCol, a0).uv(u10, v10).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(nMat, 0, 1, 0).endVertex();
                baseVc.vertex(m, x11, y11, z11).color(rCol, gCol, bCol, a1).uv(u11, v11).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(nMat, 0, 1, 0).endVertex();
                baseVc.vertex(m, x01, y01, z01).color(rCol, gCol, bCol, a1).uv(u01, v01).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(nMat, 0, 1, 0).endVertex();

                // LOP 2: Mach dung nham phat sang ADDITIVE (RenderType.eyes) cuon nguoc tao chieu sau ruc ro
                if (heatTint > 0.25F) {
                    float ga0 = heatTint * alpha * (isDomain ? 0.34F : 0.48F) * (1.0F - f0 * 0.35F);
                    float ga1 = heatTint * alpha * (isDomain ? 0.34F : 0.48F) * (1.0F - f1 * 0.55F);
                    glowVc.vertex(m, x00, y00 + 0.03F, z00).color(1.0F, 0.72F, 0.35F, ga0).uv(u00 * 1.15F - scrollU * 2.0F, v00 * 1.15F + scrollV).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(nMat, 0, 1, 0).endVertex();
                    glowVc.vertex(m, x10, y10 + 0.03F, z10).color(1.0F, 0.72F, 0.35F, ga0).uv(u10 * 1.15F - scrollU * 2.0F, v10 * 1.15F + scrollV).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(nMat, 0, 1, 0).endVertex();
                    glowVc.vertex(m, x11, y11 + 0.03F, z11).color(1.0F, 0.72F, 0.35F, ga1).uv(u11 * 1.15F - scrollU * 2.0F, v11 * 1.15F + scrollV).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(nMat, 0, 1, 0).endVertex();
                    glowVc.vertex(m, x01, y01 + 0.03F, z01).color(1.0F, 0.72F, 0.35F, ga1).uv(u01 * 1.15F - scrollU * 2.0F, v01 * 1.15F + scrollV).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(nMat, 0, 1, 0).endVertex();
                }
            }
        }

        // LOP 3: Vien da bazan go ghe bao quanh chu vi vung dung nham / lanh dia + bong bong nham thach soi
        int rimRocks = isDomain ? 18 : 8;
        for (int i = 0; i < rimRocks; i++) {
            float ang = (float) (2.0 * Math.PI * i / rimRocks) + 0.25F;
            float rr = radius * 0.94F * (0.94F + 0.1F * Mth.sin(i * 3.1F));
            float rx = Mth.cos(ang) * rr;
            float rz = Mth.sin(ang) * rr;
            float ry = sampleSurfaceOffset(level, worldCenter, rx, rz);
            float sz = isDomain ? (1.1F + (i % 3) * 0.45F) : (0.38F + (i % 2) * 0.18F);
            ps.pushPose();
            ps.translate(rx, ry + sz * 0.22F, rz);
            ps.mulPose(Axis.YP.rotationDegrees(i * 47.0F));
            ps.mulPose(Axis.XP.rotationDegrees(14.0F * ((i % 2 == 0) ? 1 : -1)));
            renderTexturedBox(ps, rimVc, sz, sz * 0.55F, sz * 0.85F, 1.0F, 0.92F, 0.90F, alpha, LightTexture.FULL_BRIGHT, i * 0.2F, i * 0.3F);
            ps.popPose();
        }

        // Bong bong dung nham soi phong len roi vo tren mat ho
        if (heatTint > 0.35F) {
            int bubbles = isDomain ? 10 : 4;
            for (int b = 0; b < bubbles; b++) {
                float cycle = ((timeTicks * 0.055F + b * 0.27F) % 1.0F);
                float ang = b * 2.399F;
                float dist = radius * (0.20F + 0.58F * ((b * 0.37F) % 1.0F));
                float bx = Mth.cos(ang) * dist;
                float bz = Mth.sin(ang) * dist;
                float by = sampleSurfaceOffset(level, worldCenter, bx, bz);
                float bScale = (isDomain ? 0.65F : 0.28F) * Mth.sin(cycle * (float) Math.PI);
                if (bScale > 0.04F) {
                    ps.pushPose();
                    ps.translate(bx, by + bScale * 0.35F, bz);
                    renderSphere(ps, glowVc, bScale, 6, 8, 1.0F, 0.78F, 0.30F, alpha * heatTint * 0.85F, LightTexture.FULL_BRIGHT);
                    ps.popPose();
                }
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
                return (float) ((p.getY() + 1.04) - center.y);
            }
        }
        return 0.05F;
    }

    // -------------------------------------------------------------------------
    // 5. VOLCANIC PILLAR & SCULPTED MULTI-TIER MINI VOLCANO ([X] & [R] Punk Hazard)
    // -------------------------------------------------------------------------
    public static void renderVolcanicPillar(PoseStack ps, MultiBufferSource buffers,
                                            float radius, float height, float progress, float timeTicks) {
        VertexConsumer magmaVc = translucentTex(buffers, TEX_MAGMA_FLOW);
        VertexConsumer glowVc = emissiveGlow(buffers, TEX_MAGMA_CORE);
        VertexConsumer auraVc = emissiveGlow(buffers, TEX_MAGMA_AURA);
        VertexConsumer basaltVc = translucentTex(buffers, TEX_BASALT_CRACKED);

        float rise = progress < 0.18F ? progress / 0.18F : 1.0F;
        float fade = progress > 0.74F ? (1.0F - progress) / 0.26F : 0.96F;
        float h = height * rise;
        float vScroll = -(timeTicks * 0.11F) % 1.0F;

        // Loi sieu nhiet vang-cam phat sang manh ben trong
        renderScrollingCylinderY(ps, glowVc, 0.0F, h, radius * 0.62F, radius * 0.42F, 12,
                1.0F, 0.88F, 0.48F, fade * 0.95F, vScroll * 1.4F, 2.5F);

        // Lop than nham thach cuon soi go ghe (magma_flow.png)
        int slices = 7;
        for (int s = 0; s < slices; s++) {
            float f0 = s / (float) slices;
            float f1 = (s + 1) / (float) slices;
            float y0 = h * f0;
            float y1 = h * f1;
            float bulge0 = 1.0F + 0.14F * Mth.sin(timeTicks * 0.45F - s * 1.2F);
            float bulge1 = 1.0F + 0.14F * Mth.sin(timeTicks * 0.45F - (s + 1) * 1.2F);
            float r0 = radius * (1.05F - 0.30F * f0) * bulge0;
            float r1 = radius * (1.05F - 0.30F * f1) * bulge1;
            ps.pushPose();
            ps.mulPose(Axis.YP.rotationDegrees(timeTicks * 9.0F + s * 18.0F));
            renderScrollingCylinderY(ps, magmaVc, y0, y1, r0, r1, 14,
                    1.0F, 0.96F, 0.92F, fade * 0.92F, vScroll + f0, 0.6F);
            ps.popPose();
        }

        // Vong lua boc ngoai phun trao len troi (magma_aura.png)
        renderScrollingCylinderY(ps, auraVc, 0.0F, h * 1.06F, radius * 1.28F, radius * 0.92F, 16,
                1.0F, 0.65F, 0.18F, fade * 0.72F, vScroll * 1.8F, 2.0F);

        // Cac tang da bazan den xoay vong len theo cot phun trao + vong mieng phun o chan
        for (int i = 0; i < 6; i++) {
            float a = timeTicks * 0.18F + i * 1.047F;
            float rockY = ((timeTicks * 0.25F + i * 1.9F) % Math.max(1.5F, h));
            float rockR = radius * (1.08F + 0.15F * Mth.sin(i * 2.1F));
            ps.pushPose();
            ps.translate(Mth.cos(a) * rockR, rockY, Mth.sin(a) * rockR);
            ps.mulPose(Axis.YP.rotationDegrees(timeTicks * 12.0F + i * 50F));
            ps.mulPose(Axis.XP.rotationDegrees(timeTicks * 8.0F));
            renderTexturedBox(ps, basaltVc, radius * 0.34F, radius * 0.28F, radius * 0.32F,
                    1.0F, 0.92F, 0.88F, fade, LightTexture.FULL_BRIGHT, i * 0.2F, i * 0.3F);
            ps.popPose();
        }
    }

    /**
     * Ngon Nui Lua 3D Da Tang chi tiet cao cho [R] Punk Hazard:
     *  - 2 tang suon nui da bazan nut go ghe (basalt_cracked.png)
     *  - Vanh rang nanh da obsidian quanh mieng nui lua
     *  - 4 dong song dung nham phat sang chay tran xuong suon nui (magma_flow.png scrolling xuong!)
     *  - Ho nham thach soi trong mieng + cot khoi lua boc len troi!
     */
    public static void renderMiniVolcano(PoseStack ps, MultiBufferSource buffers,
                                         float baseR, float height, float progress, float timeTicks) {
        VertexConsumer basaltVc = translucentTex(buffers, TEX_BASALT_CRACKED);
        VertexConsumer lavaRiverVc = emissiveGlow(buffers, TEX_MAGMA_FLOW);
        VertexConsumer coreVc = emissiveGlow(buffers, TEX_MAGMA_CORE);
        VertexConsumer auraVc = emissiveGlow(buffers, TEX_MAGMA_AURA);

        float grow = progress < 0.08F ? progress / 0.08F : (progress > 0.90F ? (1.0F - progress) / 0.10F : 1.0F);
        float h = height * grow;
        if (h <= 0.25F) return;
        float downScroll = (timeTicks * 0.045F) % 1.0F;

        // Tang 1: Chan nui rong go ghe (0 -> 45% chieu cao)
        renderRuggedVolcanoTier(ps, basaltVc, 0.0F, h * 0.45F, baseR * 1.15F, baseR * 0.72F, 12, 1.0F, 0.92F, 0.88F, 1.0F, 11);
        // Tang 2: Than tren doc dung den mieng nui lua (45% -> 100%)
        renderRuggedVolcanoTier(ps, basaltVc, h * 0.45F, h, baseR * 0.72F, baseR * 0.38F, 12, 1.0F, 0.92F, 0.88F, 1.0F, 23);

        // 8 Rang da obsidian nhon dung quanh vanh mieng nui lua
        for (int i = 0; i < 8; i++) {
            float ang = (float) (2.0 * Math.PI * i / 8.0);
            float rimR = baseR * 0.39F;
            ps.pushPose();
            ps.translate(Mth.cos(ang) * rimR, h * 0.94F, Mth.sin(ang) * rimR);
            ps.mulPose(Axis.YP.rotationDegrees((float) Math.toDegrees(-ang)));
            ps.mulPose(Axis.ZP.rotationDegrees(-16.0F));
            renderTexturedPyramidSpike(ps, basaltVc, baseR * 0.14F, baseR * (0.28F + (i % 2) * 0.14F), 1.0F, 0.9F, 0.88F, 1.0F, LightTexture.FULL_BRIGHT);
            ps.popPose();
        }

        // 4 Dong song dung nham phat sang chay tran tu mieng xuong chan nui (cuon UV xuong duoi!)
        for (int r = 0; r < 4; r++) {
            float ang = (float) (2.0 * Math.PI * r / 4.0) + 0.35F;
            ps.pushPose();
            ps.mulPose(Axis.YP.rotation(ang));
            renderLavaRiverStrip(ps, lavaRiverVc, baseR * 0.38F, h * 0.97F, baseR * 1.14F, 0.05F, baseR * 0.22F, downScroll);
            ps.popPose();
        }

        // Ho dung nham soi ruc trong mieng caldera + luong lua phun len troi
        float pulse = 0.88F + 0.12F * Mth.sin(timeTicks * 0.32F);
        ps.pushPose();
        ps.translate(0, h * 0.96F, 0);
        renderSphere(ps, coreVc, baseR * 0.34F * pulse, 8, 10, 1.0F, 0.82F, 0.35F, 0.96F, LightTexture.FULL_BRIGHT);
        renderScrollingCylinderY(ps, auraVc, 0.0F, h * 0.45F, baseR * 0.34F, baseR * 0.56F, 12,
                1.0F, 0.65F, 0.20F, 0.78F, -(timeTicks * 0.08F) % 1.0F, 1.2F);
        ps.popPose();
    }

    private static void renderRuggedVolcanoTier(PoseStack ps, VertexConsumer vc, float y0, float y1,
                                                float r0, float r1, int segs,
                                                float cr, float cg, float cb, float ca, int seed) {
        Matrix4f m = ps.last().pose();
        Matrix3f nMat = ps.last().normal();
        for (int i = 0; i < segs; i++) {
            float a0 = (float) (2.0 * Math.PI * i / segs);
            float a1 = (float) (2.0 * Math.PI * (i + 1) / segs);
            float j0 = 1.0F + 0.10F * Mth.sin(i * 2.7F + seed);
            float j1 = 1.0F + 0.10F * Mth.sin(((i + 1) % segs) * 2.7F + seed);
            float c0 = Mth.cos(a0), s0 = Mth.sin(a0);
            float c1 = Mth.cos(a1), s1 = Mth.sin(a1);
            float u0 = i / (float) segs * 3.0F;
            float u1 = (i + 1) / (float) segs * 3.0F;

            vc.vertex(m, c0 * r0 * j0, y0, s0 * r0 * j0).color(cr, cg, cb, ca).uv(u0, 1.5F).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(nMat, c0, 0.35F, s0).endVertex();
            vc.vertex(m, c1 * r0 * j1, y0, s1 * r0 * j1).color(cr, cg, cb, ca).uv(u1, 1.5F).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(nMat, c1, 0.35F, s1).endVertex();
            vc.vertex(m, c1 * r1 * j1, y1, s1 * r1 * j1).color(cr, cg, cb, ca).uv(u1, 0.0F).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(nMat, c1, 0.35F, s1).endVertex();
            vc.vertex(m, c0 * r1 * j0, y1, s0 * r1 * j0).color(cr, cg, cb, ca).uv(u0, 0.0F).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(nMat, c0, 0.35F, s0).endVertex();
        }
    }

    private static void renderLavaRiverStrip(PoseStack ps, VertexConsumer vc, float rTop, float yTop,
                                             float rBot, float yBot, float width, float scroll) {
        Matrix4f m = ps.last().pose();
        Matrix3f nMat = ps.last().normal();
        int steps = 5;
        for (int i = 0; i < steps; i++) {
            float f0 = i / (float) steps;
            float f1 = (i + 1) / (float) steps;
            float r0 = Mth.lerp(f0, rTop, rBot) + 0.08F;
            float r1 = Mth.lerp(f1, rTop, rBot) + 0.08F;
            float yy0 = Mth.lerp(f0, yTop, yBot);
            float yy1 = Mth.lerp(f1, yTop, yBot);
            float sway0 = Mth.sin(f0 * 7.5F) * width * 0.45F;
            float sway1 = Mth.sin(f1 * 7.5F) * width * 0.45F;
            float w0 = width * (0.65F + f0 * 0.75F);
            float w1 = width * (0.65F + f1 * 0.75F);
            float v0 = f0 * 2.0F - scroll * 2.0F;
            float v1 = f1 * 2.0F - scroll * 2.0F;

            vc.vertex(m, r0, yy0, sway0 - w0).color(1.0F, 0.85F, 0.45F, 0.92F).uv(0, v0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(nMat, 1, 0.3F, 0).endVertex();
            vc.vertex(m, r0, yy0, sway0 + w0).color(1.0F, 0.85F, 0.45F, 0.92F).uv(1, v0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(nMat, 1, 0.3F, 0).endVertex();
            vc.vertex(m, r1, yy1, sway1 + w1).color(1.0F, 0.65F, 0.25F, 0.85F).uv(1, v1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(nMat, 1, 0.3F, 0).endVertex();
            vc.vertex(m, r1, yy1, sway1 - w1).color(1.0F, 0.65F, 0.25F, 0.85F).uv(0, v1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(nMat, 1, 0.3F, 0).endVertex();
        }
    }

    // -------------------------------------------------------------------------
    // 6. [F] MAGMA SURGE — TRUE LOGIA MOLTEN MAGMA FORM & FULL-BODY VOLCANIC AURA
    //    (Loai bo xoai gio don sac! Thay bang than duoi dung nham soi cuon + Aura lua dung nham boc toan than
    //     + 6 manh da bazan nut bay quanh nguoi + giot dung nham ri xuong!)
    // -------------------------------------------------------------------------
    public static void renderMagmaJetVortex(PoseStack ps, MultiBufferSource buffers, float timeTicks) {
        VertexConsumer magmaVc = translucentTex(buffers, TEX_MAGMA_FLOW);
        VertexConsumer basaltVc = translucentTex(buffers, TEX_BASALT_CRACKED);
        VertexConsumer coreVc = emissiveGlow(buffers, TEX_MAGMA_CORE);
        VertexConsumer auraVc = emissiveGlow(buffers, TEX_MAGMA_AURA);
        float scrollUp = -(timeTicks * 0.085F) % 1.0F;
        float scrollDown = (timeTicks * 0.095F) % 1.0F;

        ps.pushPose();

        // === (1) THAN DUOI BIEN HOA LOGIA DUNG NHAM SOI (duoi that lung: y = 0.85 -> -1.45) ===
        ps.pushPose();
        ps.translate(0, 0.82, 0);
        // Loi nham thach sieu nhiet phat sang ruc
        renderScrollingCylinderY(ps, coreVc, -2.05F, 0.0F, 0.08F, 0.36F, 12,
                1.0F, 0.90F, 0.45F, 0.95F, scrollDown * 1.4F, 1.8F);
        // Lop dung nham soi cuon phinh to organic (magma_flow.png)
        for (int i = 0; i < 4; i++) {
            float yTop = -i * 0.50F;
            float yBot = -(i + 1) * 0.50F;
            float wave0 = 1.0F + 0.14F * Mth.sin(timeTicks * 0.4F + i * 1.3F);
            float wave1 = 1.0F + 0.14F * Mth.sin(timeTicks * 0.4F + (i + 1) * 1.3F);
            float rTop = (0.48F - i * 0.08F) * wave0;
            float rBot = Math.max(0.08F, (0.48F - (i + 1) * 0.08F) * wave1);
            renderScrollingCylinderY(ps, magmaVc, yBot, yTop, rBot, rTop, 14,
                    1.0F, 0.95F, 0.90F, 0.96F - i * 0.08F, scrollDown + i * 0.25F, 0.7F);
        }
        // Giot dung nham nang triu roi tach tu than duoi
        for (int d = 0; d < 4; d++) {
            float cyc = ((timeTicks * 0.09F + d * 0.25F) % 1.0F);
            float ang = d * 1.57F + timeTicks * 0.05F;
            float rad = 0.34F * (1.0F - cyc * 0.6F);
            ps.pushPose();
            ps.translate(Mth.cos(ang) * rad, -0.35F - cyc * 1.85F, Mth.sin(ang) * rad);
            renderSphere(ps, coreVc, 0.12F * (1.0F - cyc * 0.45F), 6, 8, 1.0F, 0.68F, 0.16F, 1.0F - cyc, LightTexture.FULL_BRIGHT);
            ps.popPose();
        }
        ps.popPose();

        // === (2) AURA DUNG NHAM BUNG CHAY BOC QUANH TOAN THAN NGUOI CHOI (y = 0.2 -> 2.25) ===
        // Lop Aura trong: luoi lua dung nham chay manh len tren (magma_aura.png)
        ps.pushPose();
        ps.mulPose(Axis.YP.rotationDegrees(timeTicks * 4.5F));
        renderScrollingCylinderY(ps, auraVc, 0.15F, 2.20F, 0.78F, 0.92F, 16,
                1.0F, 0.78F, 0.30F, 0.78F, scrollUp, 1.6F);
        ps.popPose();

        // Lop Aura ngoai: hao quang nhiet do-cam cuon nguoc chieu tao do day & anh sang Logia
        ps.pushPose();
        ps.mulPose(Axis.YP.rotationDegrees(-timeTicks * 3.0F));
        renderScrollingCylinderY(ps, auraVc, 0.05F, 2.38F, 1.02F, 1.16F, 16,
                1.0F, 0.36F, 0.06F, 0.48F, scrollUp * 1.35F + 0.5F, 1.4F);
        ps.popPose();

        // === (3) 6 MANH DA BAZAN NUT KHE NHAM THACH LO LUNG BAY QUANH THAN ===
        for (int s = 0; s < 6; s++) {
            float orbitAng = timeTicks * 0.085F + (float) (2.0 * Math.PI * s / 6.0);
            float orbitR = 0.92F + 0.14F * Mth.sin(timeTicks * 0.15F + s * 1.7F);
            float rockY = 0.70F + (s % 3) * 0.45F + 0.16F * Mth.sin(timeTicks * 0.22F + s);
            ps.pushPose();
            ps.translate(Mth.cos(orbitAng) * orbitR, rockY, Mth.sin(orbitAng) * orbitR);
            ps.mulPose(Axis.YP.rotationDegrees(timeTicks * 7.0F + s * 60F));
            ps.mulPose(Axis.XP.rotationDegrees(timeTicks * 5.0F + s * 40F));
            renderTexturedBox(ps, basaltVc, 0.24F, 0.18F, 0.22F, 1.0F, 0.94F, 0.90F, 0.95F, LightTexture.FULL_BRIGHT, s * 0.2F, s * 0.3F);
            ps.popPose();
        }

        ps.popPose();
    }

    // -------------------------------------------------------------------------
    // SHARED TEXTURED & HIGH-CONTRAST PRIMITIVES
    // -------------------------------------------------------------------------
    public static void renderScrollingCylinderY(PoseStack ps, VertexConsumer vc, float y0, float y1,
                                                float r0, float r1, int segs,
                                                float r, float g, float b, float a,
                                                float vScroll, float vRepeat) {
        Matrix4f m = ps.last().pose();
        Matrix3f nMat = ps.last().normal();
        for (int i = 0; i < segs; i++) {
            float a0 = (float) (2.0 * Math.PI * i / segs);
            float a1 = (float) (2.0 * Math.PI * (i + 1) / segs);
            float c0 = Mth.cos(a0), s0 = Mth.sin(a0);
            float c1 = Mth.cos(a1), s1 = Mth.sin(a1);
            float u0 = (i / (float) segs) * 2.0F;
            float u1 = ((i + 1) / (float) segs) * 2.0F;
            float vBot = vRepeat + vScroll;
            float vTop = vScroll;
            vc.vertex(m, c0 * r0, y0, s0 * r0).color(r, g, b, a).uv(u0, vBot).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(nMat, c0, 0, s0).endVertex();
            vc.vertex(m, c1 * r0, y0, s1 * r0).color(r, g, b, a).uv(u1, vBot).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(nMat, c1, 0, s1).endVertex();
            vc.vertex(m, c1 * r1, y1, s1 * r1).color(r, g, b, a).uv(u1, vTop).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(nMat, c1, 0, s1).endVertex();
            vc.vertex(m, c0 * r1, y1, s0 * r1).color(r, g, b, a).uv(u0, vTop).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(nMat, c0, 0, s0).endVertex();
        }
    }

    public static void renderCylinderY(PoseStack ps, VertexConsumer vc, float y0, float y1, float r0, float r1,
                                       int segs, float r, float g, float b, float a) {
        renderScrollingCylinderY(ps, vc, y0, y1, r0, r1, segs, r, g, b, a, 0.0F, 1.0F);
    }

    /**
     * Doan set Haki thon nhon 2 mat cheo (cross-quad ribbon) -> sac canh nhu luoi kiem tu moi goc nhin!
     */
    public static void renderTaperedLightningSegment(PoseStack ps, VertexConsumer vc, Vec3 a, Vec3 b,
                                                     float wStart, float wEnd,
                                                     float cr, float cg, float cb, float ca) {
        Vec3 d = b.subtract(a);
        float len = (float) d.length();
        if (len < 0.02F) return;
        ps.pushPose();
        ps.translate(a.x, a.y, a.z);
        orientPoseAlong(ps, d.normalize());
        Matrix4f m = ps.last().pose();
        Matrix3f nMat = ps.last().normal();
        int l = LightTexture.FULL_BRIGHT;

        // Plane X (ngang)
        vc.vertex(m, -wStart, 0, 0).color(cr, cg, cb, ca).uv(0, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(l).normal(nMat, 0, 1, 0).endVertex();
        vc.vertex(m, wStart, 0, 0).color(cr, cg, cb, ca).uv(1, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(l).normal(nMat, 0, 1, 0).endVertex();
        vc.vertex(m, wEnd, 0, len).color(cr, cg, cb, ca).uv(1, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(l).normal(nMat, 0, 1, 0).endVertex();
        vc.vertex(m, -wEnd, 0, len).color(cr, cg, cb, ca).uv(0, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(l).normal(nMat, 0, 1, 0).endVertex();

        // Backface Plane X
        vc.vertex(m, wStart, 0, 0).color(cr, cg, cb, ca).uv(1, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(l).normal(nMat, 0, -1, 0).endVertex();
        vc.vertex(m, -wStart, 0, 0).color(cr, cg, cb, ca).uv(0, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(l).normal(nMat, 0, -1, 0).endVertex();
        vc.vertex(m, -wEnd, 0, len).color(cr, cg, cb, ca).uv(0, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(l).normal(nMat, 0, -1, 0).endVertex();
        vc.vertex(m, wEnd, 0, len).color(cr, cg, cb, ca).uv(1, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(l).normal(nMat, 0, -1, 0).endVertex();

        // Plane Y (doc)
        vc.vertex(m, 0, -wStart, 0).color(cr, cg, cb, ca).uv(0, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(l).normal(nMat, 1, 0, 0).endVertex();
        vc.vertex(m, 0, wStart, 0).color(cr, cg, cb, ca).uv(1, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(l).normal(nMat, 1, 0, 0).endVertex();
        vc.vertex(m, 0, wEnd, len).color(cr, cg, cb, ca).uv(1, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(l).normal(nMat, 1, 0, 0).endVertex();
        vc.vertex(m, 0, -wEnd, len).color(cr, cg, cb, ca).uv(0, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(l).normal(nMat, 1, 0, 0).endVertex();

        // Backface Plane Y
        vc.vertex(m, 0, wStart, 0).color(cr, cg, cb, ca).uv(1, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(l).normal(nMat, -1, 0, 0).endVertex();
        vc.vertex(m, 0, -wStart, 0).color(cr, cg, cb, ca).uv(0, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(l).normal(nMat, -1, 0, 0).endVertex();
        vc.vertex(m, 0, -wEnd, len).color(cr, cg, cb, ca).uv(0, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(l).normal(nMat, -1, 0, 0).endVertex();
        vc.vertex(m, 0, wEnd, len).color(cr, cg, cb, ca).uv(1, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(l).normal(nMat, -1, 0, 0).endVertex();

        ps.popPose();
    }

    private static void renderJaggedShockwaveRing(PoseStack ps, VertexConsumer vc, Vec3 pos,
                                                  float radius, float alpha, float r, float g, float b, long seed) {
        ps.pushPose();
        ps.translate(pos.x, pos.y, pos.z);
        Matrix4f m = ps.last().pose();
        Matrix3f nMat = ps.last().normal();
        int segs = 36;
        float inner = Math.max(0.15F, radius * 0.68F);
        for (int i = 0; i < segs; i++) {
            float a0 = (float) (2.0 * Math.PI * i / segs);
            float a1 = (float) (2.0 * Math.PI * (i + 1) / segs);
            float jag0 = 1.0F + 0.18F * Mth.sin(i * 4.3F + (seed & 31));
            float jag1 = 1.0F + 0.18F * Mth.sin((i + 1) * 4.3F + (seed & 31));
            float c0 = Mth.cos(a0), s0 = Mth.sin(a0);
            float c1 = Mth.cos(a1), s1 = Mth.sin(a1);
            vc.vertex(m, c0 * inner, 0.05F, s0 * inner).color(r, g, b, alpha * 0.08F).uv(0, 0)
                    .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(nMat, 0, 1, 0).endVertex();
            vc.vertex(m, c1 * inner, 0.05F, s1 * inner).color(r, g, b, alpha * 0.08F).uv(1, 0)
                    .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(nMat, 0, 1, 0).endVertex();
            vc.vertex(m, c1 * radius * jag1, 0.30F, s1 * radius * jag1).color(r, g, b, alpha).uv(1, 1)
                    .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(nMat, 0, 1, 0).endVertex();
            vc.vertex(m, c0 * radius * jag0, 0.30F, s0 * radius * jag0).color(r, g, b, alpha).uv(0, 1)
                    .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(nMat, 0, 1, 0).endVertex();
        }
        ps.popPose();
    }

    public static void renderSphere(PoseStack ps, VertexConsumer vc, float radius, int rings, int sectors,
                                    float r, float g, float b, float a, int light) {
        Matrix4f m = ps.last().pose();
        Matrix3f nMat = ps.last().normal();
        for (int i = 0; i < rings; i++) {
            float p0 = (float) (Math.PI * i / rings - Math.PI / 2.0);
            float p1 = (float) (Math.PI * (i + 1) / rings - Math.PI / 2.0);
            float v0 = i / (float) rings;
            float v1 = (i + 1) / (float) rings;
            for (int j = 0; j < sectors; j++) {
                float t0 = (float) (2.0 * Math.PI * j / sectors);
                float t1 = (float) (2.0 * Math.PI * (j + 1) / sectors);
                float u0 = j / (float) sectors;
                float u1 = (j + 1) / (float) sectors;
                emitSphereVert(vc, m, nMat, radius, p0, t0, u0, v0, r, g, b, a, light);
                emitSphereVert(vc, m, nMat, radius, p0, t1, u1, v0, r, g, b, a, light);
                emitSphereVert(vc, m, nMat, radius, p1, t1, u1, v1, r, g, b, a, light);
                emitSphereVert(vc, m, nMat, radius, p1, t0, u0, v1, r, g, b, a, light);
            }
        }
    }

    private static void emitSphereVert(VertexConsumer vc, Matrix4f m, Matrix3f nMat, float rad,
                                       float phi, float theta, float u, float v,
                                       float r, float g, float b, float a, int light) {
        float nx = Mth.cos(phi) * Mth.cos(theta);
        float ny = Mth.sin(phi);
        float nz = Mth.cos(phi) * Mth.sin(theta);
        vc.vertex(m, nx * rad, ny * rad, nz * rad)
                .color(r, g, b, a).uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light)
                .normal(nMat, nx, ny, nz).endVertex();
    }

    public static void renderPyramidSpike(PoseStack ps, VertexConsumer vc, float halfBase, float height,
                                          float r, float g, float b, float a, int light) {
        renderTexturedPyramidSpike(ps, vc, halfBase, height, r, g, b, a, light);
    }

    public static void renderTexturedPyramidSpike(PoseStack ps, VertexConsumer vc, float halfBase, float height,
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
            float shade = 0.85F + 0.15F * (i % 2);
            vc.vertex(m, c0[0], c0[1], c0[2]).color(r * shade, g * shade, b * shade, a).uv(0, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(nMat, 0, 1, 0).endVertex();
            vc.vertex(m, c1[0], c1[1], c1[2]).color(r * shade, g * shade, b * shade, a).uv(1, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(nMat, 0, 1, 0).endVertex();
            vc.vertex(m, 0, height, 0).color(r, g, b, a).uv(0.5F, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(nMat, 0, 1, 0).endVertex();
            vc.vertex(m, 0, height, 0).color(r, g, b, a).uv(0.5F, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(nMat, 0, 1, 0).endVertex();
        }
    }

    public static void renderBox(PoseStack ps, VertexConsumer vc, float sx, float sy, float sz,
                                 float r, float g, float b, float a, int light) {
        renderTexturedBox(ps, vc, sx, sy, sz, r, g, b, a, light, 0.0F, 0.0F);
    }

    public static void renderTexturedBox(PoseStack ps, VertexConsumer vc, float sx, float sy, float sz,
                                         float r, float g, float b, float a, int light,
                                         float uOff, float vOff) {
        Matrix4f m = ps.last().pose();
        Matrix3f nMat = ps.last().normal();
        float hx = sx * 0.5F, hy = sy * 0.5F, hz = sz * 0.5F;
        quadUV(vc, m, nMat, -hx, -hy, hz, hx, -hy, hz, hx, hy, hz, -hx, hy, hz, 0, 0, 1, r, g, b, a, light, uOff, vOff);
        quadUV(vc, m, nMat, hx, -hy, -hz, -hx, -hy, -hz, -hx, hy, -hz, hx, hy, -hz, 0, 0, -1, r * 0.86F, g * 0.86F, b * 0.86F, a, light, uOff, vOff);
        quadUV(vc, m, nMat, -hx, hy, hz, hx, hy, hz, hx, hy, -hz, -hx, hy, -hz, 0, 1, 0, Math.min(1, r * 1.1F), Math.min(1, g * 1.1F), Math.min(1, b * 1.1F), a, light, uOff, vOff);
        quadUV(vc, m, nMat, -hx, -hy, -hz, hx, -hy, -hz, hx, -hy, hz, -hx, -hy, hz, 0, -1, 0, r * 0.74F, g * 0.74F, b * 0.74F, a, light, uOff, vOff);
        quadUV(vc, m, nMat, hx, -hy, hz, hx, -hy, -hz, hx, hy, -hz, hx, hy, hz, 1, 0, 0, r * 0.92F, g * 0.92F, b * 0.92F, a, light, uOff, vOff);
        quadUV(vc, m, nMat, -hx, -hy, -hz, -hx, -hy, hz, -hx, hy, hz, -hx, hy, -hz, -1, 0, 0, r * 0.92F, g * 0.92F, b * 0.92F, a, light, uOff, vOff);
    }

    private static void quadUV(VertexConsumer vc, Matrix4f m, Matrix3f nMat,
                               float x0, float y0, float z0, float x1, float y1, float z1,
                               float x2, float y2, float z2, float x3, float y3, float z3,
                               float nx, float ny, float nz,
                               float r, float g, float b, float a, int light,
                               float uOff, float vOff) {
        vc.vertex(m, x0, y0, z0).color(r, g, b, a).uv(uOff, vOff).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(nMat, nx, ny, nz).endVertex();
        vc.vertex(m, x1, y1, z1).color(r, g, b, a).uv(1.0F + uOff, vOff).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(nMat, nx, ny, nz).endVertex();
        vc.vertex(m, x2, y2, z2).color(r, g, b, a).uv(1.0F + uOff, 1.0F + vOff).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(nMat, nx, ny, nz).endVertex();
        vc.vertex(m, x3, y3, z3).color(r, g, b, a).uv(uOff, 1.0F + vOff).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(nMat, nx, ny, nz).endVertex();
    }

    public static void orientPoseAlong(PoseStack ps, Vec3 dir) {
        Vector3f target = new Vector3f((float) dir.x, (float) dir.y, (float) dir.z);
        if (target.lengthSquared() < 1e-6F) return;
        target.normalize();
        ps.mulPose(new Quaternionf().rotationTo(new Vector3f(0, 0, 1), target));
    }
}
