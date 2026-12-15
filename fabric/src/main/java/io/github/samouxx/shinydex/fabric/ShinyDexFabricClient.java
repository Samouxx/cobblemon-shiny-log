package io.github.samouxx.shinydex.fabric;

import io.github.samouxx.shinydex.DexPayload;
import io.github.samouxx.shinydex.RequestDexPayload;
import io.github.samouxx.shinydex.client.ShinyDexClient;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.network.chat.Component;

public final class ShinyDexFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        KeyBindingHelper.registerKeyBinding(ShinyDexClient.KEY);
        ClientTickEvents.END_CLIENT_TICK.register(minecraft -> {
            RequestDexPayload request = ShinyDexClient.onTick(minecraft);
            if (request == null) {
                return;
            }
            if (ClientPlayNetworking.canSend(RequestDexPayload.TYPE)) {
                ClientPlayNetworking.send(request);
            } else {
                minecraft.player.displayClientMessage(Component.translatable("cobblemon_shiny_dex.server_missing"), true);
            }
        });
        ClientPlayNetworking.registerGlobalReceiver(DexPayload.TYPE, (dex, context) -> ShinyDexClient.open(dex));
    }
}
