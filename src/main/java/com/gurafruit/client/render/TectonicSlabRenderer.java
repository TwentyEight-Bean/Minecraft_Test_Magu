package com.gurafruit.client.render;

import com.gurafruit.entity.TectonicSlabEntity;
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
import net.minecraft.world.level.block.state.BlockState;

/**
 * Render Phien Da Dia Tang Khong Lo 3D nghieng goc bang dung BlockRenderDispatcher + BlockState dia hinh!
 */
public class TectonicSlabRenderer extends EntityRenderer<TectonicSlabEntity> {
    public TectonicSlabRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

    @Override
    public void render(TectonicSlabEntity e, float yaw, float pt, PoseStack ps, MultiBufferSource buffers, int light) {
        float time = e.getAgeTicks() + pt;
        float maxLife = Math.max(1.0F, e.getMaxLife());
        float prog = Mth.clamp(time / maxLife, 0.0F, 1.0F);

        // Troi vot len nhanh o 12% dau, giu vung, roi chim xuong dat o 25% cuoi
        float rise = prog < 0.14F ? (prog / 0.14F) : (prog > 0.75F ? (1.0F - prog) / 0.25F : 1.0F);
        float h = e.getSlabHeight() * rise;
        if (h <= 0.15F) return;

        BlockState state = e.getBlockState();
        ps.pushPose();
        ps.mulPose(Axis.YP.rotationDegrees(e.getTiltYaw()));
        ps.mulPose(Axis.XP.rotationDegrees(e.getTiltPitch()));
        ps.scale(1.85F, h, 1.15F);
        ps.translate(-0.5, 0.0, -0.5);
        Minecraft.getInstance().getBlockRenderer().renderSingleBlock(state, ps, buffers, light, OverlayTexture.NO_OVERLAY);
        ps.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(TectonicSlabEntity e) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
