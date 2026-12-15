package io.github.samouxx.shinydex.fabric;

import io.github.samouxx.shinydex.DexPayload;
import io.github.samouxx.shinydex.RequestDexPayload;
import io.github.samouxx.shinydex.ShinyDex;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

public final class ShinyDexFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        ShinyDex.init();
        PayloadTypeRegistry.playC2S().register(RequestDexPayload.TYPE, RequestDexPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(DexPayload.TYPE, DexPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(RequestDexPayload.TYPE, (request, context) -> {
            DexPayload dex = ShinyDex.buildDex(context.player(), request.target());
            if (dex != null) {
                context.responseSender().sendPacket(dex);
            }
        });
    }
}
