package com.alpsbte.visit.common.protocol;

import com.alpsbte.visit.common.model.City;
import com.alpsbte.visit.common.model.Home;
import com.alpsbte.visit.common.model.Warp;
import com.alpsbte.visit.common.model.WarpLocation;
import com.alpsbte.visit.common.model.WarpSnapshot;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Collection;
import java.util.UUID;

/**
 * Writes a message body. Counterpart of {@link PacketReader}.
 */
public final class PacketWriter {
    private final ByteArrayOutputStream bytes = new ByteArrayOutputStream(256);
    private final DataOutputStream out = new DataOutputStream(bytes);

    private PacketWriter() {}

    /**
     * Starts a new message.
     *
     * @param label     one of {@link Labels}
     * @param requestId id the response will carry, or 0 if no response is expected
     */
    public static @NotNull PacketWriter message(@NotNull String label, int requestId) {
        return new PacketWriter().writeString(label).writeInt(requestId);
    }

    /**
     * Starts a response to the request with the given id.
     */
    public static @NotNull PacketWriter response(int requestId, @NotNull ResultCode code, @NotNull String... args) {
        PacketWriter writer = message(Labels.RESPONSE, requestId).writeString(code.name()).writeInt(args.length);
        for (String arg : args) writer.writeString(arg);
        return writer;
    }

    public @NotNull PacketWriter writeString(@NotNull String value) {
        return io(() -> out.writeUTF(value));
    }

    public @NotNull PacketWriter writeNullableString(@Nullable String value) {
        writeBoolean(value != null);
        return value != null ? writeString(value) : this;
    }

    public @NotNull PacketWriter writeStrings(@NotNull Collection<String> values) {
        writeInt(values.size());
        values.forEach(this::writeString);
        return this;
    }

    public @NotNull PacketWriter writeInt(int value) {
        return io(() -> out.writeInt(value));
    }

    public @NotNull PacketWriter writeNullableInt(@Nullable Integer value) {
        writeBoolean(value != null);
        return value != null ? writeInt(value) : this;
    }

    public @NotNull PacketWriter writeLong(long value) {
        return io(() -> out.writeLong(value));
    }

    public @NotNull PacketWriter writeDouble(double value) {
        return io(() -> out.writeDouble(value));
    }

    public @NotNull PacketWriter writeFloat(float value) {
        return io(() -> out.writeFloat(value));
    }

    public @NotNull PacketWriter writeBoolean(boolean value) {
        return io(() -> out.writeBoolean(value));
    }

    public @NotNull PacketWriter writeUuid(@NotNull UUID uuid) {
        writeLong(uuid.getMostSignificantBits());
        return writeLong(uuid.getLeastSignificantBits());
    }

    public @NotNull PacketWriter writeLocation(@NotNull WarpLocation location) {
        writeString(location.server());
        writeString(location.world());
        writeDouble(location.x());
        writeDouble(location.y());
        writeDouble(location.z());
        writeFloat(location.yaw());
        return writeFloat(location.pitch());
    }

    public @NotNull PacketWriter writeWarp(@NotNull Warp warp) {
        writeInt(warp.id());
        writeString(warp.name());
        writeString(warp.displayName());
        writeStrings(warp.aliases());
        writeString(warp.area().code());
        writeNullableInt(warp.cityId());
        writeLocation(warp.location());
        return writeNullableString(warp.item());
    }

    public @NotNull PacketWriter writeCity(@NotNull City city) {
        writeInt(city.id());
        writeString(city.name());
        writeString(city.displayName());
        writeString(city.area().code());
        writeNullableInt(city.mainWarpId());
        return writeNullableString(city.item());
    }

    public @NotNull PacketWriter writeHome(@NotNull Home home) {
        writeUuid(home.owner());
        writeString(home.name());
        return writeLocation(home.location());
    }

    public @NotNull PacketWriter writeSnapshot(@NotNull WarpSnapshot snapshot) {
        writeLong(snapshot.version());
        writeInt(snapshot.warps().size());
        snapshot.warps().forEach(this::writeWarp);
        writeInt(snapshot.cities().size());
        snapshot.cities().forEach(this::writeCity);
        return this;
    }

    public byte @NotNull [] toByteArray() {
        return bytes.toByteArray();
    }

    private PacketWriter io(IoAction action) {
        try {
            action.run();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return this;
    }

    @FunctionalInterface
    private interface IoAction {
        void run() throws IOException;
    }
}
