package kr.hqservice.ms.airdrop;

import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AirdropMessageTest {
    private static final UUID ID = UUID.fromString("5b0f3a52-9c1e-4c55-8d0a-3f6f0a7b9c11");

    private interface Writer {
        void write(DataOutputStream output) throws IOException;
    }

    private static byte[] bytes(Writer writer) throws IOException {
        var buffer = new ByteArrayOutputStream();
        try (var output = new DataOutputStream(buffer)) {
            writer.write(output);
        }
        return buffer.toByteArray();
    }

    private static void writeId(DataOutputStream output) throws IOException {
        output.writeLong(ID.getMostSignificantBits());
        output.writeLong(ID.getLeastSignificantBits());
    }

    @Test
    void start() throws IOException {
        var message = AirdropMessage.parse(bytes(output -> {
            output.writeByte(AirdropMessage.START);
            writeId(output);
            output.writeInt(12);
            output.writeInt(70);
            output.writeInt(-345);
            output.writeFloat(271.5F);
            output.writeInt(640);
            output.writeByte(2);
        }));
        assertEquals(new AirdropMessage.Start(ID, new BlockPos(12, 70, -345), 271.5F, 640, 2), message);
        assertEquals(AirdropKind.FOOD, AirdropKind.byId(2));
        assertEquals(AirdropKind.WEAPON, AirdropKind.byId(9));
    }

    @Test
    void startWithoutKind() throws IOException {
        var message = AirdropMessage.parse(bytes(output -> {
            output.writeByte(AirdropMessage.START);
            writeId(output);
            output.writeInt(1);
            output.writeInt(2);
            output.writeInt(3);
            output.writeFloat(0F);
            output.writeInt(0);
        }));
        assertEquals(new AirdropMessage.Start(ID, new BlockPos(1, 2, 3), 0F, 0, 0), message);
    }

    @Test
    void landedStopClear() throws IOException {
        assertEquals(new AirdropMessage.Landed(ID), AirdropMessage.parse(bytes(output -> {
            output.writeByte(AirdropMessage.LANDED);
            writeId(output);
        })));
        assertEquals(new AirdropMessage.Stop(ID), AirdropMessage.parse(bytes(output -> {
            output.writeByte(AirdropMessage.STOP);
            writeId(output);
        })));
        assertInstanceOf(AirdropMessage.Clear.class, AirdropMessage.parse(new byte[]{AirdropMessage.CLEAR}));
    }

    @Test
    void invalid() {
        assertThrows(IOException.class, () -> AirdropMessage.parse(new byte[]{9}));
        assertThrows(IOException.class, () -> AirdropMessage.parse(new byte[]{AirdropMessage.START, 1, 2}));
        assertThrows(IOException.class, () -> AirdropMessage.parse(new byte[0]));
    }
}
