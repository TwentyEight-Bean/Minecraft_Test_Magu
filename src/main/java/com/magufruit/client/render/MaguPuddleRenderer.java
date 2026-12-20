package com.magufruit.client.render;

import com.magufruit.entity.MaguPuddleEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public class MaguPuddleRenderer extends EntityRenderer<MaguPuddleEntity> {
    public MaguPuddleRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

    @Override
    public void render(MaguPuddleEntity e, float yaw, float pt, PoseStack ps, MultiBufferSource buffers, int light) {
        float prog = Mth.clamp((e.getAgeTicks() + pt) / Math.max(1.0F, e.getMaxLife()), 0.0F, 1.0F);
        // Bat dau nguoi thanh da xam tu 65% vong doi
        float cool = Mth.clamp((prog - 0.65F) / 0.35F, 0.0F, 1.0F);
        MaguProceduralMeshes.renderTerrainMagmaDisc(ps, buffers, e.level(), e.position(),
                e.getRadius(), cool, e.tickCount + pt, 3, 16);
    }

    @Override
    public ResourceLocation getTextureLocation(MaguPuddleEntity e) {
        return MaguProceduralMeshes.WHITE_TEX;
    }
}
