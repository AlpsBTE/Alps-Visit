package com.alpsbte.visit.paper.lang;

/**
 * Keys of the language files ({@code lang/*.yml}). Country, region and result keys are derived from
 * {@link com.alpsbte.visit.common.model.Country#langKey()}, {@link com.alpsbte.visit.common.model.Region#langKey()}
 * and {@link com.alpsbte.visit.common.protocol.ResultCode#langKey()}.
 */
public final class LangPaths {
    private LangPaths() {}

    public static final class Message {
        private Message() {}

        private static final String MESSAGE = "message.";
        public static final String REQUEST_TIMEOUT = MESSAGE + "request-timeout";
        public static final String NOT_LOADED = MESSAGE + "not-loaded";
        public static final String WORLD_NOT_FOUND = MESSAGE + "world-not-found";
        public static final String TELEPORT_FAILED = MESSAGE + "teleport-failed";
        public static final String USAGE = MESSAGE + "usage";
        public static final String USAGE_CLICK = MESSAGE + "usage-click";

        private static final String WARP = MESSAGE + "warp.";
        public static final String WARP_WELCOME = WARP + "welcome";
        public static final String NO_WARPS = WARP + "no-warps";
        public static final String NO_WARPS_HERE = WARP + "no-warps-here";
        public static final String NO_RESULTS = WARP + "no-results";

        private static final String HOME = MESSAGE + "home.";
        public static final String HOME_TELEPORTED = HOME + "teleported";
        public static final String NO_HOMES = HOME + "none";
        public static final String CONFIRM_OVERWRITE_HOME = HOME + "confirm-overwrite";
        public static final String HOME_WORLD_NOT_ALLOWED = HOME + "world-not-allowed";

        public static final String BACK_TELEPORTED = MESSAGE + "back.teleported";

        private static final String ADMIN = MESSAGE + "admin.";
        public static final String CONFIRM_OVERWRITE_WARP = ADMIN + "confirm-overwrite-warp";
        public static final String CONFIRM_DELETE_WARP = ADMIN + "confirm-delete-warp";
        public static final String CONFIRM_DELETE_CITY = ADMIN + "confirm-delete-city";
        public static final String WARP_UNKNOWN_AREA = ADMIN + "warp-unknown-area";
        public static final String CONFIG_RELOADED = ADMIN + "config-reloaded";
        public static final String CONFIG_RELOAD_FAILED = ADMIN + "config-reload-failed";
        public static final String RESYNC_REQUESTED = ADMIN + "resync-requested";
    }

    public static final class Info {
        private Info() {}

        private static final String INFO = "message.info.";
        public static final String WARP_HEADER = INFO + "warp-header";
        public static final String CITY_HEADER = INFO + "city-header";
        public static final String ALIASES = INFO + "aliases";
        public static final String AREA = INFO + "area";
        public static final String CITY = INFO + "city";
        public static final String MAIN_WARP = INFO + "main-warp";
        public static final String WARPS = INFO + "warps";
        public static final String LOCATION = INFO + "location";
        public static final String ITEM = INFO + "item";
        public static final String NONE = INFO + "none";
    }

    public static final class Title {
        private Title() {}

        public static final String WELCOME = "title.welcome";
    }

    public static final class MenuTitle {
        private MenuTitle() {}

        private static final String MENU_TITLE = "menu-title.";
        public static final String WARPS = MENU_TITLE + "warps";
        public static final String COUNTRY = MENU_TITLE + "country";
        public static final String WARP_LIST = MENU_TITLE + "warp-list";
        public static final String CITY = MENU_TITLE + "city";
        public static final String SEARCH = MENU_TITLE + "search";
        public static final String HOMES = MENU_TITLE + "homes";
    }

    public static final class MenuItem {
        private MenuItem() {}

        private static final String MENU_ITEM = "menu-item.";
        public static final String BACK = MENU_ITEM + "back";
        public static final String CLOSE = MENU_ITEM + "close";
        public static final String NEXT_PAGE = MENU_ITEM + "next-page";
        public static final String PREVIOUS_PAGE = MENU_ITEM + "previous-page";
        public static final String RANDOM_WARP = MENU_ITEM + "random-warp";
        public static final String RANDOM_WARP_DESC = MENU_ITEM + "random-warp-desc";
        public static final String RANDOM_WARP_DESC_SCOPE = MENU_ITEM + "random-warp-desc-scope";
        public static final String RANDOM_WARP_DESC_SEARCH = MENU_ITEM + "random-warp-desc-search";
        public static final String HOMES = MENU_ITEM + "homes";
        public static final String HOMES_DESC = MENU_ITEM + "homes-desc";
        public static final String WARP_COUNT = MENU_ITEM + "warp-count";
        public static final String CLICK_TO_TELEPORT = MENU_ITEM + "click-to-teleport";
        public static final String CLICK_TO_OPEN_CITY = MENU_ITEM + "click-to-open-city";
        public static final String CITY = MENU_ITEM + "city";
        public static final String MAIN_WARP = MENU_ITEM + "main-warp";
        public static final String MAIN_WARP_DESC = MENU_ITEM + "main-warp-desc";
        public static final String ALIASES = MENU_ITEM + "aliases";
        public static final String HOME_LOCATION = MENU_ITEM + "home-location";
        public static final String HOME_TELEPORT = MENU_ITEM + "home-teleport";
        public static final String HOME_DELETE = MENU_ITEM + "home-delete";
        public static final String NO_HOMES = MENU_ITEM + "no-homes";
        public static final String NO_HOMES_DESC = MENU_ITEM + "no-homes-desc";
        public static final String NO_ENTRIES = MENU_ITEM + "no-entries";
    }
}
