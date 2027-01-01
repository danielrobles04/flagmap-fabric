package dev.flagmap.fabric;

import dev.flagmap.mod.FlagMapMod;
import dev.flagmap.mod.Net;
import dev.flagmap.mod.RadarSync;
import dev.flagmap.mod.ServerLogic;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

public class FlagMapFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        FlagMapMod.registerContent();

        PayloadTypeRegistry.playC2S().register(Net.ToServer.ID, Net.ToServer.CODEC);
        PayloadTypeRegistry.playS2C().register(Net.ToClient.ID, Net.ToClient.CODEC);
        ServerLogic.sender = (player, payload) -> {
            if (ServerPlayNetworking.canSend(player, Net.ToClient.ID)) ServerPlayNetworking.send(player, payload);
        };
        ServerPlayNetworking.registerGlobalReceiver(Net.ToServer.ID,
            (payload, context) -> ServerLogic.handle(context.player(), payload.data()));

        ServerTickEvents.END_SERVER_TICK.register(RadarSync::tick);

        ServerPlayConnectionEvents.JOIN.register((handler, packetSender, server) -> ServerLogic.sync(handler.player));
        ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register(
            (player, origin, destination) -> ServerLogic.sync(player));
        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> ServerLogic.sync(newPlayer));
    }
}
