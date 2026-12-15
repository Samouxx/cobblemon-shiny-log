package io.github.samouxx.shinydex;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.List;
import java.util.UUID;

/** Server to client: a player's name and their logged shinies. */
public record DexPayload(String name, List<Entry> entries) implements CustomPacketPayload {

    /** One shiny: the Pokémon's own id (to never log it twice), what the 3D model needs, its ball, and when (0 = unknown). */
    public record Entry(UUID pokemon, ResourceLocation species, List<String> aspects, ResourceLocation ball, long time) {
    }

    public static final Type<DexPayload> TYPE = new Type<>(ShinyDex.id("dex"));
    public static final StreamCodec<FriendlyByteBuf, DexPayload> CODEC = StreamCodec.ofMember(DexPayload::write, DexPayload::read);

    private void write(FriendlyByteBuf buf) {
        buf.writeUtf(name);
        buf.writeCollection(entries, (b, entry) -> {
            b.writeUUID(entry.pokemon());
            b.writeResourceLocation(entry.species());
            b.writeCollection(entry.aspects(), FriendlyByteBuf::writeUtf);
            b.writeResourceLocation(entry.ball());
            b.writeLong(entry.time());
        });
    }

    // Java evaluates arguments left to right: the reads happen in the order write() wrote them
    private static DexPayload read(FriendlyByteBuf buf) {
        return new DexPayload(buf.readUtf(), buf.readList(b -> new Entry(b.readUUID(), b.readResourceLocation(),
                b.readList(FriendlyByteBuf::readUtf), b.readResourceLocation(), b.readLong())));
    }

    @Override
    public Type<DexPayload> type() {
        return TYPE;
    }
}
