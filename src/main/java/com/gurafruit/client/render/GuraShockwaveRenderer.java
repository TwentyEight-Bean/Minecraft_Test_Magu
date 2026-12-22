package com.gurafruit.client.render;

import com.gurafruit.entity.GuraShockwaveEntity;
import com.magufruit.client.render.MaguProceduralMeshes;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

public class GuraShockwaveRenderer extends EntityRenderer<GuraShockwaveEntity> {
    public GuraShockwaveRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

    @Override
    public void render(GuraShockwaveEntity e, float yaw, float pt, PoseStack ps, MultiBufferSource buffers, int light) {
        Vec3 vel = e.getDeltaMovement();
        ps.pushPose();
        if (vel.lengthSqr() > 1e-5) {
            MaguProceduralMeshes.orientPoseAlong(ps, vel.normalize());
        }
        GuraProceduralMeshes.renderFanShockwaveArc(ps, buffers, e.getCurrentFanWidth(pt), e.getProgress(pt), e.tickCount + pt);
        ps.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(GuraShockwaveEntity e) {
        return GuraProceduralMeshes.TEX_QUAKE_WAVE;
    }
}
