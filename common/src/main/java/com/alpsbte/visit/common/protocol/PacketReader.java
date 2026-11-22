package com.alpsbte.visit.common.protocol;

import com.alpsbte.visit.common.model.Area;
import com.alpsbte.visit.common.model.City;
import com.alpsbte.visit.common.model.Home;
import com.alpsbte.visit.common.model.Warp;
import com.alpsbte.visit.common.model.WarpLocation;
import com.alpsbte.visit.common.model.WarpSnapshot;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Reads a message. The label and request id are read on construction. Counterpart of {@link PacketWriter}.
 */
public final class PacketReader {
    private final DataInputStream in;
    private final String label;
    private final int requestId;

    public PacketReader(byte @NotNull [] data) {
        this.in = new DataInputStream(new ByteArrayInputStream(data));
        this.label = readString();
        this.requestId = readInt();
    }

    public @NotNull String label() {
        return label;
    }

    /**
     * @return the request id, 0 if the sender expects no response
     */
    public int requestId() {
        return requestId;
    }

    /**
     * Reads the header of a {@link Labels#RESPONSE response} message.
     */
    public @NotNull Response readResponse() {
        ResultCode code = ResultCode.parse(readString());
        int argCount = readInt();
        String[] args = new String[argCount];
        for (int i = 0; i < argCount; i++) args[i] = readString();
        return new Response(code, args, this);
    }

    public @NotNull String readString() {
        return io(in::readUTF);
    }

    public @Nullable String readNullableString() {
        return readBoolean() ? readString() : null;
    }

    public @NotNull List<String> readStrings() {
        int size = readInt();
        List<String> values = new ArrayList<>(size);
        for (int i = 0; i < size; i++) values.add(readString());
        return values;
    }

    public int readInt() {
        return io(in::readInt);
    }

    public @Nullable Integer readNullableInt() {
        return readBoolean() ? readInt() : null;
    }

    public long readLong() {
        return io(in::readLong);
    }

    public double readDouble() {
        return io(in::readDouble);
    }

    public float readFloat() {
        return io(in::readFloat);
    }

    public boolean readBoolean() {
        return io(in::readBoolean);
    }

    public @NotNull UUID readUuid() {
        return new UUID(readLong(), readLong());
    }

    public @NotNull WarpLocation readLocation() {
        return new WarpLocation(readString(), readString(), readDouble(), readDouble(), readDouble(), readFloat(), readFloat());
    }

    public @NotNull Warp readWarp() {
        int id = readInt();
        String name = readString();
        String displayName = readString();
        List<String> aliases = readStrings();
        Area area = readArea();
        Integer cityId = readNullableInt();
        WarpLocation location = readLocation();
        String item = readNullableString();
        return new Warp(id, name, displayName, aliases, area, cityId, location, item);
    }

    public @NotNull City readCity() {
        int id = readInt();
        String name = readString();
        String displayName = readString();
        Area area = readArea();
        Integer mainWarpId = readNullableInt();
        String item = readNullableString();
        return new City(id, name, displayName, area, mainWarpId, item);
    }

    public @NotNull Home readHome() {
        return new Home(readUuid(), readString(), readLocation());
    }

    public @NotNull WarpSnapshot readSnapshot() {
        long version = readLong();
        int warpCount = readInt();
        List<Warp> warps = new ArrayList<>(warpCount);
        for (int i = 0; i < warpCount; i++) warps.add(readWarp());
        int cityCount = readInt();
        List<City> cities = new ArrayList<>(cityCount);
        for (int i = 0; i < cityCount; i++) cities.add(readCity());
        return new WarpSnapshot(version, warps, cities);
    }

    private @NotNull Area readArea() {
        String code = readString();
        Area area = Area.fromCode(code);
        if (area == null) throw new IllegalStateException("Invalid area code in message: " + code);
        return area;
    }

    private <T> T io(IoSupplier<T> supplier) {
        try {
            return supplier.get();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @FunctionalInterface
    private interface IoSupplier<T> {
        T get() throws IOException;
    }

    /**
     * A decoded response header. Label specific payload can be read from {@link #body()}.
     */
    public record Response(@NotNull ResultCode code, @NotNull String[] args, @NotNull PacketReader body) {}
}
