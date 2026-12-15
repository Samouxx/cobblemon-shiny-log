package io.github.samouxx.shinydex.neoforge;

import io.github.samouxx.shinydex.RequestDexPayload;
import io.github.samouxx.shinydex.client.ShinyDexClient;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;

final class ShinyDexNeoForgeClient {
    private ShinyDexNeoForgeClient() {
    }

    static void init(IEventBus modBus) {
        modBus.addListener((RegisterKeyMappingsEvent event) -> event.register(ShinyDexClient.KEY));
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> {
            Minecraft minecraft = Minecraft.getInstance();
            RequestDexPayload request = ShinyDexClient.onTick(minecraft);
            if (request == null) {
                return;
            }
            if (minecraft.getConnection().hasChannel(RequestDexPayload.TYPE)) {
                PacketDistributor.sendToServer(request);
            } else {
                minecraft.player.displayClientMessage(Component.translatable("cobblemon_shiny_dex.server_missing"), true);
            }
        });
    }
}
