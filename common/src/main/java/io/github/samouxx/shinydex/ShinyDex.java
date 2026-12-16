package io.github.samouxx.shinydex;

import com.cobblemon.mod.common.Cobblemon;
import com.cobblemon.mod.common.api.events.CobblemonEvents;
import com.cobblemon.mod.common.pokemon.Pokemon;
import com.cobblemon.mod.common.util.DistributionUtilsKt;
import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.LevelResource;
import org.slf4j.Logger;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Server side: each player's log of shiny Pokémon, one JSON file per player in the world folder. */
public final class ShinyDex {
    public static final String MOD_ID = "cobblemon_shiny_log";
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Gson GSON = new Gson();
    // Loaded logs, by player. Only touched on the server thread (Cobblemon events and payload handlers run there)
    private static final Map<UUID, List<DexPayload.Entry>> LOGS = new HashMap<>();
    // The server LOGS belong to: in singleplayer, each world opened gets a new server, with its own logs
    private static MinecraftServer logsServer;

    private ShinyDex() {
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }

    /** Called once by each platform at startup. */
    public static void init() {
        // Fires for every new Pokémon: capture, egg, trade, command
        CobblemonEvents.POKEMON_GAINED.subscribe(event -> {
            if (event.getPokemon().getShiny()) {
                MinecraftServer server = DistributionUtilsKt.server();
                if (server != null) {
                    record(server, event.getPlayerId(), event.getPokemon(), System.currentTimeMillis());
                }
            }
        });
    }

    /** Server side: the log of the player {@code targetId}, or null if that player is not online. */
    public static DexPayload buildDex(ServerPlayer requester, UUID targetId) {
        ServerPlayer target = requester.getServer().getPlayerList().getPlayer(targetId);
        if (target == null) {
            return null;
        }
        return new DexPayload(target.getGameProfile().getName(), List.copyOf(log(target.getServer(), targetId)));
    }

    private static void record(MinecraftServer server, UUID playerId, Pokemon pokemon, long time) {
        List<DexPayload.Entry> log = log(server, playerId);
        if (add(log, pokemon, time)) {
            save(server, playerId, log);
        }
    }

    /** Adds the Pokémon unless it is already logged (the same Pokémon traded back, for example). */
    private static boolean add(List<DexPayload.Entry> log, Pokemon pokemon, long time) {
        UUID id = pokemon.getUuid();
        for (int i = 0; i < log.size(); i++) {
            if (log.get(i).pokemon().equals(id)) {
                // Logged without a date when the log was first filled from the party: now we know the date
                if (log.get(i).time() != 0 || time == 0) {
                    return false;
                }
                log.remove(i);
                break;
            }
        }
        log.add(new DexPayload.Entry(id, pokemon.getSpecies().getResourceIdentifier(), List.copyOf(pokemon.getAspects()),
                pokemon.getCaughtBall().getName(), time));
        return true;
    }

    private static List<DexPayload.Entry> log(MinecraftServer server, UUID playerId) {
        if (server != logsServer) {
            LOGS.clear();
            logsServer = server;
        }
        return LOGS.computeIfAbsent(playerId, id -> {
            Path file = file(server, id);
            if (Files.exists(file)) {
                try {
                    return read(Files.readString(file, StandardCharsets.UTF_8));
                } catch (IOException | RuntimeException e) {
                    // Keep the broken file as it is: saving an empty log over it would lose the player's history
                    LOGGER.error("Cobblemon Shiny Log could not read {}, the log stays empty until it is fixed", file, e);
                    return new ArrayList<>();
                }
            }
            // First time: start from the shinies the player already owns, with no date
            List<DexPayload.Entry> log = new ArrayList<>();
            for (Pokemon pokemon : Cobblemon.INSTANCE.getStorage().getParty(id, server.registryAccess())) {
                if (pokemon.getShiny()) {
                    add(log, pokemon, 0);
                }
            }
            for (Pokemon pokemon : Cobblemon.INSTANCE.getStorage().getPC(id, server.registryAccess())) {
                if (pokemon.getShiny()) {
                    add(log, pokemon, 0);
                }
            }
            save(server, id, log);
            return log;
        });
    }

    private static Path file(MinecraftServer server, UUID playerId) {
        return server.getWorldPath(LevelResource.ROOT).resolve(MOD_ID).resolve(playerId + ".json");
    }

    private static void save(MinecraftServer server, UUID playerId, List<DexPayload.Entry> log) {
        Path file = file(server, playerId);
        try {
            Files.createDirectories(file.getParent());
            // Write then rename, so a crash mid-write never leaves a half-written log
            Path temp = file.resolveSibling(file.getFileName() + ".tmp");
            Files.writeString(temp, write(log), StandardCharsets.UTF_8);
            Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException e) {
            LOGGER.error("Cobblemon Shiny Log could not save {}", file, e);
        }
    }

    private static String write(List<DexPayload.Entry> log) {
        JsonArray array = new JsonArray();
        for (DexPayload.Entry entry : log) {
            JsonObject json = new JsonObject();
            json.addProperty("pokemon", entry.pokemon().toString());
            json.addProperty("species", entry.species().toString());
            JsonArray aspects = new JsonArray();
            entry.aspects().forEach(aspects::add);
            json.add("aspects", aspects);
            json.addProperty("ball", entry.ball().toString());
            json.addProperty("time", entry.time());
            array.add(json);
        }
        return GSON.toJson(array);
    }

    private static List<DexPayload.Entry> read(String text) {
        List<DexPayload.Entry> log = new ArrayList<>();
        for (var element : JsonParser.parseString(text).getAsJsonArray()) {
            JsonObject json = element.getAsJsonObject();
            List<String> aspects = new ArrayList<>();
            json.getAsJsonArray("aspects").forEach(aspect -> aspects.add(aspect.getAsString()));
            log.add(new DexPayload.Entry(UUID.fromString(json.get("pokemon").getAsString()),
                    ResourceLocation.parse(json.get("species").getAsString()), aspects,
                    ResourceLocation.parse(json.get("ball").getAsString()), json.get("time").getAsLong()));
        }
        return log;
    }
}
