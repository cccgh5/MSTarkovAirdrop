package kr.hqservice.ms.airdrop;

import net.minecraft.core.BlockPos;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.util.UUID;

public sealed interface AirdropMessage {
    int START = 0;
    int LANDED = 1;
    int STOP = 2;
    int CLEAR = 3;

    record Start(UUID id, BlockPos ground, float heading, int age, int kind) implements AirdropMessage {}
    record Landed(UUID id) implements AirdropMessage {}
    record Stop(UUID id) implements AirdropMessage {}
    record Clear() implements AirdropMessage {}

    static AirdropMessage parse(byte[] data) throws IOException {
        try (var input = new DataInputStream(new ByteArrayInputStream(data))) {
            int op = input.readByte();
            return switch (op) {
                case START -> new Start(new UUID(input.readLong(), input.readLong()),
                        new BlockPos(input.readInt(), input.readInt(), input.readInt()), input.readFloat(), input.readInt(),
                        input.available() > 0 ? input.readByte() : 0);
                case LANDED -> new Landed(new UUID(input.readLong(), input.readLong()));
                case STOP -> new Stop(new UUID(input.readLong(), input.readLong()));
                case CLEAR -> new Clear();
                default -> throw new IOException("Unknown airdrop message " + op);
            };
        }
    }
}
