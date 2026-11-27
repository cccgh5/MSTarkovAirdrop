package kr.hqservice.ms.airdrop;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record AirdropPayload(byte[] data) implements CustomPacketPayload {
    public static final Type<AirdropPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(MSAirdrop.ID, "event"));
    public static final StreamCodec<ByteBuf, AirdropPayload> STREAM_CODEC = StreamCodec.of(
            (buffer, payload) -> buffer.writeBytes(payload.data()),
            buffer -> {
                byte[] data = new byte[buffer.readableBytes()];
                buffer.readBytes(data);
                return new AirdropPayload(data);
            });

    @Override
    public Type<AirdropPayload> type() {
        return TYPE;
    }
}
