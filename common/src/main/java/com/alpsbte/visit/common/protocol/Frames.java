package com.alpsbte.visit.common.protocol;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Splits messages into plugin message frames and joins them again.
 * <p>
 * Plugin messages from the proxy to a server are limited to 32767 bytes by the server, which a snapshot of all warps
 * can exceed. Messages that fit are sent as a single {@link #WHOLE} frame, larger ones as multiple {@link #FRAGMENT} frames.
 */
public final class Frames {
    private Frames() {}

    /** Maximum size of one frame, leaving room for the vanilla packet overhead. */
    public static final int MAX_FRAME_SIZE = 30_000;
    private static final int FRAGMENT_HEADER_SIZE = 1 + 4 + 4 + 4;

    static final byte WHOLE = 0;
    static final byte FRAGMENT = 1;

    private static final AtomicInteger TRANSFER_IDS = new AtomicInteger();

    /**
     * Encodes a message into one or more frames.
     */
    public static @NotNull List<byte[]> encode(byte @NotNull [] message) {
        return encode(message, MAX_FRAME_SIZE);
    }

    static @NotNull List<byte[]> encode(byte @NotNull [] message, int maxFrameSize) {
        if (message.length + 1 <= maxFrameSize) {
            byte[] frame = new byte[message.length + 1];
            frame[0] = WHOLE;
            System.arraycopy(message, 0, frame, 1, message.length);
            return List.of(frame);
        }

        int chunkSize = maxFrameSize - FRAGMENT_HEADER_SIZE;
        int count = (message.length + chunkSize - 1) / chunkSize;
        int transferId = TRANSFER_IDS.incrementAndGet();
        List<byte[]> frames = new ArrayList<>(count);
        for (int index = 0; index < count; index++) {
            int offset = index * chunkSize;
            int length = Math.min(chunkSize, message.length - offset);
            ByteArrayOutputStream bytes = new ByteArrayOutputStream(FRAGMENT_HEADER_SIZE + length);
            try (DataOutputStream out = new DataOutputStream(bytes)) {
                out.writeByte(FRAGMENT);
                out.writeInt(transferId);
                out.writeInt(index);
                out.writeInt(count);
                out.write(message, offset, length);
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
            frames.add(bytes.toByteArray());
        }
        return frames;
    }

    /**
     * Collects fragments until a message is complete. Use one instance per sender.
     * Incomplete transfers are dropped after {@link #TIMEOUT_MILLIS}.
     */
    public static final class Reassembler {
        static final long TIMEOUT_MILLIS = 30_000;

        private final Map<Integer, Transfer> transfers = new HashMap<>();

        /**
         * @param frame a received frame
         * @return the complete message, or null if more fragments are needed
         * @throws IllegalArgumentException if the frame is malformed
         */
        public synchronized byte @Nullable [] accept(byte @NotNull [] frame) {
            if (frame.length == 0) throw new IllegalArgumentException("Empty frame");
            if (frame[0] == WHOLE) {
                byte[] message = new byte[frame.length - 1];
                System.arraycopy(frame, 1, message, 0, message.length);
                return message;
            }
            if (frame[0] != FRAGMENT) throw new IllegalArgumentException("Unknown frame type " + frame[0]);

            long now = System.currentTimeMillis();
            transfers.values().removeIf(t -> now - t.startedAt > TIMEOUT_MILLIS);

            try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(frame))) {
                in.readByte();
                int transferId = in.readInt();
                int index = in.readInt();
                int count = in.readInt();
                if (count <= 0 || index < 0 || index >= count) throw new IllegalArgumentException("Invalid fragment " + index + "/" + count);
                byte[] chunk = in.readAllBytes();

                Transfer transfer = transfers.computeIfAbsent(transferId, id -> new Transfer(count, now));
                if (transfer.chunks.length != count) throw new IllegalArgumentException("Fragment count mismatch");
                if (transfer.chunks[index] == null) transfer.received++;
                transfer.chunks[index] = chunk;
                if (transfer.received < count) return null;

                transfers.remove(transferId);
                ByteArrayOutputStream message = new ByteArrayOutputStream();
                for (byte[] part : transfer.chunks) message.write(part);
                return message.toByteArray();
            } catch (IOException e) {
                throw new IllegalArgumentException("Malformed fragment", e);
            }
        }

        synchronized int pendingTransfers() {
            return transfers.size();
        }

        private static final class Transfer {
            private final byte[][] chunks;
            private final long startedAt;
            private int received;

            private Transfer(int count, long startedAt) {
                this.chunks = new byte[count][];
                this.startedAt = startedAt;
            }
        }
    }
}
