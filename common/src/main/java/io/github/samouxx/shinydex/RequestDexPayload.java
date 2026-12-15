package io.github.samouxx.shinydex;

import net.minecraft.core.UUIDUtil;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.UUID;

/** Client to server: "send me the Shiny Dex of this player". */
public record RequestDexPayload(UUID target) implements CustomPacketPayload {
    public static final Type<RequestDexPayload> TYPE = new Type<>(ShinyDex.id("request_dex"));
    public static final StreamCodec<ByteBuf, RequestDexPayload> CODEC = UUIDUtil.STREAM_CODEC.map(RequestDexPayload::new, RequestDexPayload::target);

    @Override
    public Type<RequestDexPayload> type() {
        return TYPE;
    }
}
