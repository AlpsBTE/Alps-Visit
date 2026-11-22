package com.alpsbte.visit.common.protocol;

/**
 * Message labels. Every message starts with its label and a request id (0 if no response is expected).
 * <p>
 * Messages from a server to the proxy always concern the player whose connection carries them,
 * so they never contain a player UUID that could be spoofed.
 */
public final class Labels {
    private Labels() {}

    // ---- Server -> Proxy ----

    /** The player joined the server and is ready to receive data. Body: known snapshot version (long). */
    public static final String PLAYER_READY = "player_ready";
    /** Body: warp id (int), current location. Response: result. */
    public static final String WARP_TELEPORT = "warp_teleport";
    /** Body: home name, current location. Response: result. */
    public static final String HOME_TELEPORT = "home_teleport";
    /** Body: current location. Response: result. */
    public static final String BACK_TELEPORT = "back_teleport";
    /** The player teleported by other means. Body: location before the teleport. */
    public static final String BACK_UPDATE = "back_update";
    /** Response: result, home list. */
    public static final String HOME_LIST = "home_list";
    /** Body: home name, location, overwrite (boolean), home limit (int). Response: result. */
    public static final String HOME_SET = "home_set";
    /** Body: home name. Response: result. */
    public static final String HOME_DELETE = "home_delete";
    /** Body: warp name, area code, display name, location, overwrite (boolean). Response: result. */
    public static final String WARP_SET = "warp_set";
    /** Body: warp name. Response: result. */
    public static final String WARP_DELETE = "warp_delete";
    /** Body: warp name, {@link WarpField} name, value, location. Response: result. */
    public static final String WARP_EDIT = "warp_edit";
    /** Body: warp name, alias, add (boolean). Response: result. */
    public static final String WARP_ALIAS = "warp_alias";
    /** Body: city name, area code, display name. Response: result. */
    public static final String CITY_CREATE = "city_create";
    /** Body: city name. Response: result. */
    public static final String CITY_DELETE = "city_delete";
    /** Body: city name, {@link CityField} name, value. Response: result. */
    public static final String CITY_EDIT = "city_edit";

    // ---- Proxy -> Server ----

    /** Body: result code, arguments, optional label specific payload. */
    public static final String RESPONSE = "response";
    /** Body: snapshot. */
    public static final String SNAPSHOT = "snapshot";
    /** Body: player UUID, {@link TeleportKind} name, reference (warp display name / home name), location. */
    public static final String TELEPORT = "teleport";
}
