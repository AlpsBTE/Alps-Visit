package com.alpsbte.visit.common.protocol;

import com.alpsbte.visit.common.model.Area;
import com.alpsbte.visit.common.model.City;
import com.alpsbte.visit.common.model.Country;
import com.alpsbte.visit.common.model.Home;
import com.alpsbte.visit.common.model.Region;
import com.alpsbte.visit.common.model.Warp;
import com.alpsbte.visit.common.model.WarpLocation;
import com.alpsbte.visit.common.model.WarpSnapshot;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProtocolTest {
    private static final WarpLocation LOC = new WarpLocation("Terra-1", "world", 1.5, -20.25, 3_000_000.75, 90f, -12.5f);

    @Test
    void snapshotRoundTrip() {
        WarpSnapshot snapshot = new WarpSnapshot(42,
                List.of(new Warp(1, "Vienna", "Wien – Stephansplatz", List.of("Wien", "Stephansdom"), Area.of(Region.AT_9), 7, LOC, "head(123)"),
                        new Warp(2, "Vaduz", "Vaduz", List.of(), new Area(Country.LI, null), null, LOC, null)),
                List.of(new City(7, "Wien", "Wien", Area.of(Region.AT_9), 1, null)));

        byte[] bytes = PacketWriter.message(Labels.SNAPSHOT, 0).writeSnapshot(snapshot).toByteArray();
        PacketReader reader = new PacketReader(bytes);

        assertEquals(Labels.SNAPSHOT, reader.label());
        assertEquals(0, reader.requestId());
        assertEquals(snapshot, reader.readSnapshot());
    }

    @Test
    void responseRoundTrip() {
        UUID owner = UUID.randomUUID();
        byte[] bytes = PacketWriter.response(5, ResultCode.HOME_LIMIT_REACHED, "3")
                .writeInt(1).writeHome(new Home(owner, "base", LOC))
                .toByteArray();
        PacketReader reader = new PacketReader(bytes);
        PacketReader.Response response = reader.readResponse();

        assertEquals(Labels.RESPONSE, reader.label());
        assertEquals(5, reader.requestId());
        assertEquals(ResultCode.HOME_LIMIT_REACHED, response.code());
        assertArrayEquals(new String[]{"3"}, response.args());
        assertEquals(1, response.body().readInt());
        assertEquals(new Home(owner, "base", LOC), response.body().readHome());
    }

    @Test
    void nullableValues() {
        byte[] bytes = PacketWriter.message("x", 1).writeNullableString(null).writeNullableInt(null).writeNullableString("a").toByteArray();
        PacketReader reader = new PacketReader(bytes);
        assertNull(reader.readNullableString());
        assertNull(reader.readNullableInt());
        assertEquals("a", reader.readNullableString());
    }

    @Test
    void smallMessagesAreSentWhole() {
        byte[] message = new byte[100];
        List<byte[]> frames = Frames.encode(message);
        assertEquals(1, frames.size());
        assertArrayEquals(message, new Frames.Reassembler().accept(frames.getFirst()));
    }

    @Test
    void largeMessagesAreFragmentedAndReassembled() {
        byte[] message = new byte[100_000];
        for (int i = 0; i < message.length; i++) message[i] = (byte) (i * 31);

        List<byte[]> frames = new ArrayList<>(Frames.encode(message));
        assertTrue(frames.size() > 1);
        frames.forEach(f -> assertTrue(f.length <= Frames.MAX_FRAME_SIZE));

        // deliver out of order
        Frames.Reassembler reassembler = new Frames.Reassembler();
        byte[] last = frames.removeLast();
        frames.addFirst(last);
        byte[] result = null;
        for (int i = 0; i < frames.size(); i++) {
            result = reassembler.accept(frames.get(i));
            if (i < frames.size() - 1) assertNull(result);
        }
        assertArrayEquals(message, result);
        assertEquals(0, reassembler.pendingTransfers());
    }

    @Test
    void resultCodeLangKeys() {
        assertEquals("result.home-limit-reached", ResultCode.HOME_LIMIT_REACHED.langKey());
        assertEquals(ResultCode.INTERNAL_ERROR, ResultCode.parse("SOMETHING_NEW"));
    }
}
