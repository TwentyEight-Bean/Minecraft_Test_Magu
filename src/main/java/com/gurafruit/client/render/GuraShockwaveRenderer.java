package com.gurafruit.client.render;

import com.gurafruit.entity.GuraShockwaveEntity;
import com.magufruit.client.render.MaguProceduralMeshes;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

/**
 * Render luong xung kich hinh non & 5 vong song ap luc tron noi duoi (KHONG dung hinh ngoi sao!).
 */
public class GuraShockwaveRenderer extends EntityRenderer<GuraShockwaveEntity> {
    public GuraShockwaveRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

    @Override
    public void render(GuraShockwaveEntity e, float yaw, float pt, PoseStack ps, MultiBufferSource buffers, int light) {
        Vec3 vel = e.getDeltaMovement();
        float time = e.tickCount + pt;
        float baseR = e.getRadius();
        int mode = e.getMode();

        ps.pushPose();
        if (vel.lengthSqr() > 1e-5) {
            MaguProceduralMeshes.orientPoseAlong(ps, vel.normalize());
        }

        int ringCount = (mode == GuraShockwaveEntity.MODE_KAISHIN_HOLD) ? 5 : 3;
        for (int i = 0; i < ringCount; i++) {
            float r = baseR * (1.0F - i * 0.14F);
            float zOff = -i * 1.15F;
            float a = 0.92F - i * 0.14F;
            GuraProceduralMeshes.renderVerticalPressureRing(ps, buffers, r, zOff, a);
        }

        // Neu la [G] Tenchi Meido: kem tia set Haki den-do bam doc luoi song chan dong!
        if (mode == GuraShockwaveEntity.MODE_MEIDO_WAVE) {
            MaguProceduralMeshes.renderMeigoHandHaki(ps, buffers, Vec3.ZERO, time * 1.5F);
        }
        ps.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(GuraShockwaveEntity e) {
        return GuraProceduralMeshes.TEX_QUAKE_WAVE;
    }
}
