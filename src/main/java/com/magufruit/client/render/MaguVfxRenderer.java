package com.magufruit.client.render;

import com.magufruit.entity.MaguVfxEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public class MaguVfxRenderer extends EntityRenderer<MaguVfxEntity> {
    public MaguVfxRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

    @Override
    public void render(MaguVfxEntity e, float yaw, float pt, PoseStack ps, MultiBufferSource buffers, int light) {
        float time = e.getAgeTicks() + pt;
        float prog = Mth.clamp(time / Math.max(1.0F, e.getMaxLife()), 0.0F, 1.0F);
        float a = e.getParamA();
        float b = e.getParamB();

        ps.pushPose();
        switch (e.getVfxType()) {
            case MaguVfxEntity.TYPE_MAGMA_CLAP -> {
                // 2 ban tay dung nham khong lo vo kep lai tu hai ben
                MaguProceduralMeshes.orientPoseAlong(ps, e.getDir());
                float gap = (prog < 0.35F) ? Mth.lerp(prog / 0.35F, 3.6F, 0.45F) : 0.45F;
                float alpha = prog > 0.7F ? (1.0F - prog) / 0.3F : 0.96F;
                for (int s = -1; s <= 1; s += 2) {
                    ps.pushPose();
                    ps.translate(s * gap, 0.5, 0);
                    MaguProceduralMeshes.renderMagmaFist(ps, buffers, 1.35F, time, alpha);
                    ps.popPose();
                }
            }
            case MaguVfxEntity.TYPE_VOLCANO_PILLAR ->
                    MaguProceduralMeshes.renderVolcanicPillar(ps, buffers, a, b, prog, time);
            case MaguVfxEntity.TYPE_FISSURE_LINE -> {
                // Duong nut dia chat phat sang cam-vang chay dai 18 block
                MaguProceduralMeshes.orientPoseAlong(ps, e.getDir());
                float len = a * Math.min(1.0F, prog * 3.5F);
                float alpha = prog > 0.72F ? (1.0F - prog) / 0.28F : 0.95F;
                VertexConsumer vc = MaguProceduralMeshes.translucent(buffers);
                ps.translate(0, 0.06F, len * 0.5F);
                MaguProceduralMeshes.renderBox(ps, vc, b, 0.14F, len, 1.0F, 0.42F, 0.04F, alpha, LightTexture.FULL_BRIGHT);
                MaguProceduralMeshes.renderBox(ps, vc, b * 0.45F, 0.18F, len, 1.0F, 0.95F, 0.65F, alpha, LightTexture.FULL_BRIGHT);
            }
            case MaguVfxEntity.TYPE_MINI_VOLCANO ->
                    MaguProceduralMeshes.renderMiniVolcano(ps, buffers, a, b, prog, time);
            case MaguVfxEntity.TYPE_MINI_DAI_FUNKA -> {
                MaguProceduralMeshes.orientPoseAlong(ps, e.getDir());
                float reach = a * Mth.sin(Math.min(1.0F, prog * 1.4F) * (float) (Math.PI * 0.5));
                float alpha = prog > 0.65F ? (1.0F - prog) / 0.35F : 1.0F;
                ps.translate(0, 0, reach);
                MaguProceduralMeshes.renderMagmaFist(ps, buffers, b, time, alpha);
            }
            default -> {}
        }
        ps.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(MaguVfxEntity e) {
        return MaguProceduralMeshes.WHITE_TEX;
    }
}
