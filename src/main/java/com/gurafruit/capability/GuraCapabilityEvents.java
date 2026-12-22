package com.gurafruit.capability;

import com.gurafruit.network.SyncGuraDataS2C;
import com.magufruit.MaguFruitMod;
import com.magufruit.network.MaguNetwork;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.capabilities.RegisterCapabilitiesEvent;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class GuraCapabilityEvents {
    private static final ResourceLocation CAP_ID = new ResourceLocation(MaguFruitMod.MOD_ID, "gura_data");

    private GuraCapabilityEvents() {}

    public static void onRegisterCapabilities(RegisterCapabilitiesEvent event) {
        event.register(IGuraData.class);
    }

    @SubscribeEvent
    public static void onAttachCapabilities(AttachCapabilitiesEvent<Entity> event) {
        if (event.getObject() instanceof Player) {
            if (!event.getObject().getCapability(GuraDataProvider.GURA_DATA).isPresent()) {
                GuraDataProvider provider = new GuraDataProvider();
                event.addCapability(CAP_ID, provider);
                event.addListener(provider::invalidate);
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerClone(PlayerEvent.Clone event) {
        event.getOriginal().reviveCaps();
        event.getOriginal().getCapability(GuraDataProvider.GURA_DATA).ifPresent(oldData ->
                event.getEntity().getCapability(GuraDataProvider.GURA_DATA).ifPresent(newData -> {
                    newData.copyFrom(oldData);
                    newData.resetTransientStates();
                }));
        event.getOriginal().invalidateCaps();
    }

    @SubscribeEvent
    public static void onLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            sp.setNoGravity(false);
            syncToAll(sp);
        }
    }

    @SubscribeEvent
    public static void onLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            sp.setNoGravity(false);
            sp.getCapability(GuraDataProvider.GURA_DATA).ifPresent(IGuraData::resetTransientStates);
        }
    }

    @SubscribeEvent
    public static void onPlayerDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            sp.setNoGravity(false);
            sp.getCapability(GuraDataProvider.GURA_DATA).ifPresent(data -> {
                data.resetTransientStates();
                syncToAll(sp);
            });
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            sp.setNoGravity(false);
            syncToAll(sp);
        }
    }

    @SubscribeEvent
    public static void onChangedDim(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            sp.setNoGravity(false);
            syncToAll(sp);
        }
    }

    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof ServerPlayer target && event.getEntity() instanceof ServerPlayer viewer) {
            target.getCapability(GuraDataProvider.GURA_DATA).ifPresent(data ->
                    MaguNetwork.sendToPlayer(new SyncGuraDataS2C(target.getId(), data), viewer));
        }
    }

    public static void syncToAll(ServerPlayer player) {
        player.getCapability(GuraDataProvider.GURA_DATA).ifPresent(data ->
                MaguNetwork.sendToTrackingAndSelf(new SyncGuraDataS2C(player.getId(), data), player));
    }
}
