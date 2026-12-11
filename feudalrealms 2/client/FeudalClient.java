package com.feudalrealms.client;

import com.feudalrealms.Net;
import com.feudalrealms.territory.SettlementPlanner;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

public class FeudalClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        KeyBinding toggle = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.feudalrealms.minimap", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_M, "category.feudalrealms"));
        KeyBinding zoom = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.feudalrealms.minimap_zoom", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_N, "category.feudalrealms"));
        KeyBinding borders = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.feudalrealms.minimap_borders", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_B, "category.feudalrealms"));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (toggle.wasPressed()) {
                ClientState.enabled = !ClientState.enabled;
                say(client, "Minimap " + (ClientState.enabled ? "on" : "off"));
            }
            while (zoom.wasPressed()) {
                ClientState.zoom = (ClientState.zoom + 1) % ClientState.ZOOMS.length;
                say(client, "Minimap zoom: " + ClientState.ZOOMS[ClientState.zoom] + " block(s) per pixel");
            }
            while (borders.wasPressed()) {
                ClientState.borders = !ClientState.borders;
                say(client, "Territory borders " + (ClientState.borders ? "on" : "off"));
            }
        });

        ClientPlayNetworking.registerGlobalReceiver(Net.SEED, (client, handler, buf, responseSender) -> {
            long seed = buf.readLong();
            client.execute(() -> ClientState.planner = new SettlementPlanner(seed));
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> ClientState.planner = null);

        Minimap.register();
    }

    private static void say(MinecraftClient client, String msg) {
        if (client.player != null) client.player.sendMessage(Text.literal(msg), true);
    }
}
