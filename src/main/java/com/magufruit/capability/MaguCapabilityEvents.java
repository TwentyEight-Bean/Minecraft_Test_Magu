package com.magufruit.capability;

import com.magufruit.MaguFruitMod;
import com.magufruit.config.MaguConfig;
import com.magufruit.network.MaguNetwork;
import com.magufruit.network.SyncClientConfigS2C;
import com.magufruit.network.SyncMaguDataS2C;
import com.magufruit.skill.MaguSkillManager;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.capabilities.RegisterCapabilitiesEvent;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class MaguCapabilityEvents {
    private static final ResourceLocation CAP_ID = new ResourceLocation(MaguFruitMod.MOD_ID, "magu_data");

    private MaguCapabilityEvents() {}

    public static void onRegisterCapabilities(RegisterCapabilitiesEvent event) {
        event.register(IMaguData.class);
    }

    @SubscribeEvent
    public static void onAttachCapabilities(AttachCapabilitiesEvent<Entity> event) {
        if (event.getObject() instanceof Player) {
            if (!event.getObject().getCapability(MaguDataProvider.MAGU_DATA).isPresent()) {
                MaguDataProvider provider = new MaguDataProvider();
                event.addCapability(CAP_ID, provider);
                event.addListener(provider::invalidate);
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerClone(PlayerEvent.Clone event) {
        event.getOriginal().reviveCaps();
        event.getOriginal().getCapability(MaguDataProvider.MAGU_DATA).ifPresent(oldData ->
                event.getEntity().getCapability(MaguDataProvider.MAGU_DATA).ifPresent(newData -> {
                    newData.copyFrom(oldData);
                    newData.resetTransientStates();
                }));
        event.getOriginal().invalidateCaps();
    }

    @SubscribeEvent
    public static void onLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            MaguNetwork.sendToPlayer(new SyncClientConfigS2C(MaguConfig.CAMERA_SHAKE_PERCENT.get()), sp);
            syncToAll(sp);
        }
    }

    @SubscribeEvent
    public static void onLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            sp.getCapability(MaguDataProvider.MAGU_DATA).ifPresent(data -> {
                MaguSkillManager.stopMagmaSurge(sp, data, false);
                data.resetTransientStates();
            });
        }
    }

    @SubscribeEvent
    public static void onPlayerDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            sp.getCapability(MaguDataProvider.MAGU_DATA).ifPresent(data -> {
                MaguSkillManager.stopMagmaSurge(sp, data, false);
                data.resetTransientStates();
                syncToAll(sp);
            });
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) syncToAll(sp);
    }

    @SubscribeEvent
    public static void onChangedDim(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) syncToAll(sp);
    }

    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof ServerPlayer target && event.getEntity() instanceof ServerPlayer viewer) {
            target.getCapability(MaguDataProvider.MAGU_DATA).ifPresent(data ->
                    MaguNetwork.sendToPlayer(new SyncMaguDataS2C(target.getId(), data), viewer));
        }
    }

    public static void syncToAll(ServerPlayer player) {
        player.getCapability(MaguDataProvider.MAGU_DATA).ifPresent(data ->
                MaguNetwork.sendToTrackingAndSelf(new SyncMaguDataS2C(player.getId(), data), player));
    }
}
