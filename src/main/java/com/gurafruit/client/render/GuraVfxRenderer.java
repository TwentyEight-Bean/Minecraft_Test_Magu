package com.gurafruit.client.render;

import com.gurafruit.entity.GuraVfxEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public class GuraVfxRenderer extends EntityRenderer<GuraVfxEntity> {
    public GuraVfxRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

    @Override
    public void render(GuraVfxEntity e, float yaw, float pt, PoseStack ps, MultiBufferSource buffers, int light) {
        float time = e.getAgeTicks() + pt;
        float prog = Mth.clamp(time / Math.max(1.0F, e.getMaxLife()), 0.0F, 1.0F);
        float a = e.getParamA();
        float b = e.getParamB();

        ps.pushPose();
        switch (e.getVfxType()) {
            case GuraVfxEntity.TYPE_AIR_CRACK ->
                    GuraProceduralMeshes.renderAirCrackPlane(ps, buffers, e.getDir(), a, prog, time);
            case GuraVfxEntity.TYPE_FRACTURE_DOME ->
                    GuraProceduralMeshes.renderFractureDome(ps, buffers, a, prog, time);
            case GuraVfxEntity.TYPE_TSUNAMI_WAVE ->
                    GuraProceduralMeshes.renderTsunamiWave(ps, buffers, e.getDir(), a, b, prog, time);
            case GuraVfxEntity.TYPE_QUAKE_PILLAR ->
                    GuraProceduralMeshes.renderQuakePillar(ps, buffers, a, b, prog, time);
            case GuraVfxEntity.TYPE_TECTONIC_RIFT ->
                    GuraProceduralMeshes.renderTectonicRift(ps, buffers, e.getDir(), a, b, prog, time);
            case GuraVfxEntity.TYPE_SKY_SLASH ->
                    GuraProceduralMeshes.renderSkySlash(ps, buffers, e.getDir(), a, b, prog);
            case GuraVfxEntity.TYPE_AIR_HOP_CRACK ->
                    GuraProceduralMeshes.renderAirCrackPlane(ps, buffers, new Vec3(0, 1, 0), a, prog, time);
            default -> {}
        }
        ps.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(GuraVfxEntity e) {
        return GuraProceduralMeshes.TEX_QUAKE_CRACK;
    }
}
