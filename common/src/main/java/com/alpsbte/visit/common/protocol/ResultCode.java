package com.alpsbte.visit.common.protocol;

import org.jetbrains.annotations.NotNull;

import java.util.Locale;

/**
 * Outcome of a request sent to the proxy. The server plugin translates it via {@link #langKey()}.
 */
public enum ResultCode {
    // Success
    OK(true),
    TELEPORTING(true),
    WARP_CREATED(true),
    WARP_MOVED(true),
    WARP_UPDATED(true),
    WARP_DELETED(true),
    ALIAS_ADDED(true),
    ALIAS_REMOVED(true),
    CITY_CREATED(true),
    CITY_UPDATED(true),
    CITY_DELETED(true),
    HOME_SET(true),
    HOME_UPDATED(true),
    HOME_DELETED(true),

    // Needs confirmation
    WARP_EXISTS(false),
    HOME_EXISTS(false),

    // Failure
    WARP_NOT_FOUND(false),
    CITY_NOT_FOUND(false),
    HOME_NOT_FOUND(false),
    ALIAS_NOT_FOUND(false),
    NO_BACK_LOCATION(false),
    HOME_LIMIT_REACHED(false),
    NAME_INVALID(false),
    NAME_RESERVED(false),
    NAME_TAKEN(false),
    DISPLAY_NAME_INVALID(false),
    INVALID_AREA(false),
    INVALID_VALUE(false),
    WARP_NOT_IN_CITY(false),
    SERVER_UNAVAILABLE(false),
    INTERNAL_ERROR(false);

    private final boolean success;

    ResultCode(boolean success) {
        this.success = success;
    }

    public boolean isSuccess() {
        return success;
    }

    public @NotNull String langKey() {
        return "result." + name().toLowerCase(Locale.ROOT).replace('_', '-');
    }

    public static @NotNull ResultCode parse(String name) {
        try {
            return valueOf(name);
        } catch (IllegalArgumentException e) {
            return INTERNAL_ERROR;
        }
    }
}
