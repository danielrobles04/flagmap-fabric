package dev.flagmap.fabric;

import dev.flagmap.client.ClientState;
import dev.flagmap.client.Config;
import dev.flagmap.client.FlagPlanter;
import dev.flagmap.client.Inspector;
import dev.flagmap.client.ManageScreen;
import dev.flagmap.client.Minimap;
import dev.flagmap.client.WorldFlags;
import dev.flagmap.mod.FlagBlock;
import dev.flagmap.mod.Net;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

public class FlagMapFabricClient implements ClientModInitializer {
    private static KeyBinding key(String name, int code) {
        return KeyBindingHelper.registerKeyBinding(
            new KeyBinding("key.flagmap." + name, InputUtil.Type.KEYSYM, code, "category.flagmap"));
    }

    @Override
    public void onInitializeClient() {
        Config.load(FabricLoader.getInstance().getConfigDir().resolve("flagmap.json"));
        Minimap minimap = new Minimap();
        KeyBinding zoom = key("zoom", GLFW.GLFW_KEY_Z);
        KeyBinding add = key("add", GLFW.GLFW_KEY_B);

        ClientState.sender = payload -> {
            if (ClientPlayNetworking.canSend(Net.ToServer.ID)) ClientPlayNetworking.send(payload);
        };
        ClientPlayNetworking.registerGlobalReceiver(Net.ToClient.ID,
            (payload, context) -> ClientState.accept(payload.data()));
        FlagBlock.openScreen = pos ->
            net.minecraft.client.MinecraftClient.getInstance().setScreen(new ManageScreen(pos));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            minimap.tick(mc);
            Inspector.tick(mc);
            while (zoom.wasPressed()) Config.get().cycleZoom();
            FlagPlanter.tick(mc, add.isPressed());
        });
        HudRenderCallback.EVENT.register((context, counter) -> {
            minimap.draw(context, counter.getTickDelta(false));
            FlagPlanter.draw(context);
        });
        WorldRenderEvents.AFTER_ENTITIES.register(context -> {
            if (context.consumers() != null) {
                WorldFlags.render(context.matrixStack(), context.consumers(), context.camera());
            }
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, mc) -> {
            ClientState.reset();
            minimap.reset();
            WorldFlags.reset();
            Inspector.reset();
        });
    }
}
