package com.gurafruit.client.render;

import com.gurafruit.entity.SpatialFractureEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public class SpatialFractureRenderer extends EntityRenderer<SpatialFractureEntity> {
    public SpatialFractureRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

    @Override
    public void render(SpatialFractureEntity e, float yaw, float pt, PoseStack ps, MultiBufferSource buffers, int light) {
        float time = e.getAgeTicks() + pt;
        float prog = Mth.clamp(time / Math.max(1.0F, e.getMaxLife()), 0.0F, 1.0F);
        ps.pushPose();
        GuraProceduralMeshes.renderVoronoiSpatialFracture(ps, buffers, e.getDir(), e.getCurrentExpandedSize(pt), e.getFractureSeed(), prog, time);
        ps.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(SpatialFractureEntity e) {
        return GuraProceduralMeshes.TEX_QUAKE_CRACK;
    }
}
