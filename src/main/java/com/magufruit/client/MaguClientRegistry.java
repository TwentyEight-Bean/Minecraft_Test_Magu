package com.magufruit.client;

import com.magufruit.MaguFruitMod;
import com.magufruit.client.hud.MaguHudOverlay;
import com.magufruit.client.render.MaguFakeDebrisRenderer;
import com.magufruit.client.render.MaguProjectileRenderer;
import com.magufruit.client.render.MaguPuddleRenderer;
import com.magufruit.client.render.MaguVfxRenderer;
import com.magufruit.registry.MaguEntities;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

/**
 * Dang ky KeyMapping (tien to magu_), EntityRenderer va HUD Overlay tren MOD Event Bus (Client-only).
 */
@Mod.EventBusSubscriber(modid = MaguFruitMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class MaguClientRegistry {
    public static final String CATEGORY = "key.categories.magufruit";

    public static final KeyMapping KEY_Z = new KeyMapping("key.magufruit.magu_z", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_Z, CATEGORY);
    public static final KeyMapping KEY_X = new KeyMapping("key.magufruit.magu_x", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_X, CATEGORY);
    public static final KeyMapping KEY_C = new KeyMapping("key.magufruit.magu_c", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_C, CATEGORY);
    public static final KeyMapping KEY_G = new KeyMapping("key.magufruit.magu_g", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_G, CATEGORY);
    public static final KeyMapping KEY_V = new KeyMapping("key.magufruit.magu_v", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_V, CATEGORY);
    public static final KeyMapping KEY_R = new KeyMapping("key.magufruit.magu_r", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_R, CATEGORY);
    public static final KeyMapping KEY_F = new KeyMapping("key.magufruit.magu_f", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_F, CATEGORY);
    public static final KeyMapping KEY_CONFIG = new KeyMapping("key.magufruit.magu_config", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_K, CATEGORY);

    private MaguClientRegistry() {}

    @SubscribeEvent
    public static void onRegisterKeys(RegisterKeyMappingsEvent event) {
        event.register(KEY_Z);
        event.register(KEY_X);
        event.register(KEY_C);
        event.register(KEY_G);
        event.register(KEY_V);
        event.register(KEY_R);
        event.register(KEY_F);
        event.register(KEY_CONFIG);
    }

    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(MaguEntities.FAKE_DEBRIS.get(), MaguFakeDebrisRenderer::new);
        event.registerEntityRenderer(MaguEntities.PROJECTILE.get(), MaguProjectileRenderer::new);
        event.registerEntityRenderer(MaguEntities.PUDDLE.get(), MaguPuddleRenderer::new);
        event.registerEntityRenderer(MaguEntities.VFX.get(), MaguVfxRenderer::new);
    }

    @SubscribeEvent
    public static void onRegisterOverlays(RegisterGuiOverlaysEvent event) {
        event.registerAboveAll("magu_volcanic_sky", MaguHudOverlay.HUD_VOLCANIC_SKY);
        event.registerAboveAll("magu_hud", MaguHudOverlay.HUD_MAGU);
        event.registerAboveAll("magu_impact_frame", MaguHudOverlay.HUD_IMPACT_FRAME);
    }
}
