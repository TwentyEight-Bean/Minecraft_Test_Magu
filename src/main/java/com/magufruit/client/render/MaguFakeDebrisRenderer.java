package com.magufruit.client.render;

import com.magufruit.entity.MaguFakeDebrisEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public class MaguFakeDebrisRenderer extends EntityRenderer<MaguFakeDebrisEntity> {
    public MaguFakeDebrisRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

    @Override
    public void render(MaguFakeDebrisEntity e, float yaw, float pt, PoseStack ps, MultiBufferSource buffers, int light) {
        float s = e.getScale();
        ps.pushPose();
        ps.scale(s, s, s);
        ps.mulPose(Axis.YP.rotationDegrees(Mth.lerp(pt, e.prevRotY, e.rotY)));
        ps.mulPose(Axis.XP.rotationDegrees(Mth.lerp(pt, e.prevRotX, e.rotX)));
        ps.mulPose(Axis.ZP.rotationDegrees(Mth.lerp(pt, e.prevRotZ, e.rotZ)));
        ps.translate(-0.5, -0.5, -0.5);
        Minecraft.getInstance().getBlockRenderer().renderSingleBlock(e.getBlockState(), ps, buffers, light, OverlayTexture.NO_OVERLAY);
        ps.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(MaguFakeDebrisEntity e) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
