package com.alpsbte.visit.velocity.data;

import com.alpsbte.visit.common.protocol.ResultCode;
import org.jetbrains.annotations.NotNull;

/**
 * Result of an operation, sent back to the requesting server as a {@link com.alpsbte.visit.common.protocol.Labels#RESPONSE response}.
 */
public record Outcome(@NotNull ResultCode code, @NotNull String... args) {
    public static @NotNull Outcome of(@NotNull ResultCode code, @NotNull String... args) {
        return new Outcome(code, args);
    }
}
