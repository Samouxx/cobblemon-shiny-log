package io.github.samouxx.shinydex.client;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.samouxx.shinydex.DexPayload;
import io.github.samouxx.shinydex.RequestDexPayload;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;

public final class ShinyDexClient {
    public static final KeyMapping KEY = new KeyMapping("key.cobblemon_shiny_log.open", InputConstants.KEY_J, "key.categories.cobblemon_shiny_log");

    private ShinyDexClient() {
    }

    /** Each client tick: the request to send if the key was pressed, else null. Aims at the player under the crosshair, else at yourself. */
    public static RequestDexPayload onTick(Minecraft minecraft) {
        if (!KEY.consumeClick()) {
            return null;
        }
        while (KEY.consumeClick()) {
            // Several presses in one tick: one request is enough
        }
        if (minecraft.player == null) {
            return null;
        }
        return new RequestDexPayload(minecraft.crosshairPickEntity instanceof Player target ? target.getUUID() : minecraft.player.getUUID());
    }

    public static void open(DexPayload dex) {
        Minecraft.getInstance().setScreen(new ShinyDexScreen(dex));
    }
}
