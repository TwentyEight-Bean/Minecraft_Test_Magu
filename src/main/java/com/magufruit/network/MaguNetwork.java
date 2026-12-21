package com.magufruit.network;

import com.magufruit.MaguFruitMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

/**
 * Kenh mang rieng magu_main (Forge SimpleChannel) dam bao khong xung dot voi cac mod khac.
 */
public final class MaguNetwork {
    private static final String PROTOCOL = "1";
    public static SimpleChannel CHANNEL;
    private static int id = 0;

    private MaguNetwork() {}

    public static void register() {
        CHANNEL = NetworkRegistry.newSimpleChannel(
                new ResourceLocation(MaguFruitMod.MOD_ID, "magu_main"),
                () -> PROTOCOL,
                PROTOCOL::equals,
                PROTOCOL::equals
        );

        CHANNEL.messageBuilder(MaguInputC2S.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .decoder(MaguInputC2S::decode)
                .encoder(MaguInputC2S::encode)
                .consumerMainThread(MaguInputC2S::handle)
                .add();

        CHANNEL.messageBuilder(SyncMaguDataS2C.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .decoder(SyncMaguDataS2C::decode)
                .encoder(SyncMaguDataS2C::encode)
                .consumerMainThread(SyncMaguDataS2C::handle)
                .add();

        CHANNEL.messageBuilder(MaguEffectS2C.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .decoder(MaguEffectS2C::decode)
                .encoder(MaguEffectS2C::encode)
                .consumerMainThread(MaguEffectS2C::handle)
                .add();

        CHANNEL.messageBuilder(RequestOpenConfigC2S.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .decoder(RequestOpenConfigC2S::decode)
                .encoder(RequestOpenConfigC2S::encode)
                .consumerMainThread(RequestOpenConfigC2S::handle)
                .add();

        CHANNEL.messageBuilder(OpenConfigGuiS2C.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .decoder(OpenConfigGuiS2C::decode)
                .encoder(OpenConfigGuiS2C::encode)
                .consumerMainThread(OpenConfigGuiS2C::handle)
                .add();

        CHANNEL.messageBuilder(UpdateMaguConfigC2S.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .decoder(UpdateMaguConfigC2S::decode)
                .encoder(UpdateMaguConfigC2S::encode)
                .consumerMainThread(UpdateMaguConfigC2S::handle)
                .add();

        CHANNEL.messageBuilder(MaguDamageNumberS2C.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .decoder(MaguDamageNumberS2C::decode)
                .encoder(MaguDamageNumberS2C::encode)
                .consumerMainThread(MaguDamageNumberS2C::handle)
                .add();
    }

    public static void sendToServer(Object msg) {
        CHANNEL.sendToServer(msg);
    }

    public static void sendToPlayer(Object msg, ServerPlayer player) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), msg);
    }

    public static void sendToTrackingAndSelf(Object msg, ServerPlayer player) {
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player), msg);
    }

    public static void sendNear(Object msg, ServerLevel level, Vec3 pos, double radius) {
        CHANNEL.send(PacketDistributor.NEAR.with(() ->
                new PacketDistributor.TargetPoint(pos.x, pos.y, pos.z, radius, level.dimension())), msg);
    }
}
