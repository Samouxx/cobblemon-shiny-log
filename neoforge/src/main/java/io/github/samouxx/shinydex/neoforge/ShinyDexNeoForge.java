package io.github.samouxx.shinydex.neoforge;

import io.github.samouxx.shinydex.DexPayload;
import io.github.samouxx.shinydex.RequestDexPayload;
import io.github.samouxx.shinydex.ShinyDex;
import io.github.samouxx.shinydex.client.ShinyDexClient;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

@Mod(ShinyDex.MOD_ID)
public final class ShinyDexNeoForge {
    public ShinyDexNeoForge(IEventBus modBus) {
        ShinyDex.init();
        modBus.addListener(ShinyDexNeoForge::registerPayloads);
        if (FMLEnvironment.dist == Dist.CLIENT) {
            ShinyDexNeoForgeClient.init(modBus);
        }
    }

    private static void registerPayloads(RegisterPayloadHandlersEvent event) {
        // optional(): players with the addon can still join servers without it
        PayloadRegistrar registrar = event.registrar("1").optional();
        registrar.playToServer(RequestDexPayload.TYPE, RequestDexPayload.CODEC, (request, context) -> {
            DexPayload dex = ShinyDex.buildDex((ServerPlayer) context.player(), request.target());
            if (dex != null) {
                context.reply(dex);
            }
        });
        // Only runs on a client, so the client class is never loaded on a dedicated server
        registrar.playToClient(DexPayload.TYPE, DexPayload.CODEC, (dex, context) -> ShinyDexClient.open(dex));
    }
}
