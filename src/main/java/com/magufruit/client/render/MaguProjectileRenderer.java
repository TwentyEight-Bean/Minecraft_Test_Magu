package com.magufruit.client.render;

import com.magufruit.entity.MaguProjectileEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

/**
 * Render dan dung nham 3D: Nam dam Dai Funka, Dau Cho Soi Inugami Guren, Mua Nam Dam Ryusei Kazan & Cau Nui Lua.
 */
public class MaguProjectileRenderer extends EntityRenderer<MaguProjectileEntity> {
    public MaguProjectileRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

    @Override
    public void render(MaguProjectileEntity e, float yaw, float pt, PoseStack ps, MultiBufferSource buffers, int light) {
        Vec3 vel = e.getDeltaMovement();
        float time = e.tickCount + pt;
        float s = e.getScale();

        ps.pushPose();
        if (vel.lengthSqr() > 1e-5) {
            MaguProceduralMeshes.orientPoseAlong(ps, vel.normalize());
        }
        switch (e.getProjType()) {
            case MaguProjectileEntity.TYPE_INUGAMI_HOUND -> {
                    float biteScale = e.isBitingTarget() ? s * 1.18F : s;
                    float animTime = e.isBitingTarget() ? time * 1.85F : time;
                    MaguProceduralMeshes.renderMagmaHoundHead(ps, buffers, biteScale, animTime, 1.0F);
                }
            case MaguProjectileEntity.TYPE_DAI_FUNKA,
                 MaguProjectileEntity.TYPE_RYUSEI_METEOR,
                 MaguProjectileEntity.TYPE_RYUSEI_MEGA ->
                    MaguProceduralMeshes.renderMagmaFist(ps, buffers, s, time, 1.0F);
            default -> {
                MaguProceduralMeshes.renderSphere(ps, MaguProceduralMeshes.translucent(buffers),
                        0.72F * s, 10, 12, 1.0F, 0.35F, 0.02F, 0.92F, LightTexture.FULL_BRIGHT);
                MaguProceduralMeshes.renderSphere(ps, MaguProceduralMeshes.translucent(buffers),
                        0.45F * s, 8, 10, 1.0F, 0.92F, 0.55F, 1.0F, LightTexture.FULL_BRIGHT);
            }
        }
        ps.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(MaguProjectileEntity e) {
        return MaguProceduralMeshes.WHITE_TEX;
    }
}
