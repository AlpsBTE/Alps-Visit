package com.alpsbte.visit.common.model;

import com.alpsbte.visit.common.util.Names;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;

/**
 * Austrian states and Swiss cantons, identified by their ISO 3166-2 code.
 * Display names are not stored here, they are translated via the {@link #langKey() language key}.
 * The slug is a stable, ASCII-only identifier used in commands.
 */
public enum Region {
    // Austria (Bundesländer)
    AT_1("AT-1", Country.AT, "burgenland"),
    AT_2("AT-2", Country.AT, "kaernten", "karnten", "carinthia"),
    AT_3("AT-3", Country.AT, "niederoesterreich", "niederosterreich", "noe"),
    AT_4("AT-4", Country.AT, "oberoesterreich", "oberosterreich", "ooe"),
    AT_5("AT-5", Country.AT, "salzburg"),
    AT_6("AT-6", Country.AT, "steiermark", "styria"),
    AT_7("AT-7", Country.AT, "tirol", "tyrol"),
    AT_8("AT-8", Country.AT, "vorarlberg"),
    AT_9("AT-9", Country.AT, "wien", "vienna"),

    // Switzerland (Kantone / cantons / cantoni)
    CH_AG("CH-AG", Country.CH, "aargau", "argovie", "argovia"),
    CH_AI("CH-AI", Country.CH, "appenzell-innerrhoden"),
    CH_AR("CH-AR", Country.CH, "appenzell-ausserrhoden"),
    CH_BE("CH-BE", Country.CH, "bern", "berne", "berna"),
    CH_BL("CH-BL", Country.CH, "basel-landschaft"),
    CH_BS("CH-BS", Country.CH, "basel-stadt"),
    CH_FR("CH-FR", Country.CH, "fribourg", "freiburg"),
    CH_GE("CH-GE", Country.CH, "geneve", "genf", "geneva", "ginevra"),
    CH_GL("CH-GL", Country.CH, "glarus"),
    CH_GR("CH-GR", Country.CH, "graubuenden", "graubunden", "grisons", "grigioni"),
    CH_JU("CH-JU", Country.CH, "jura"),
    CH_LU("CH-LU", Country.CH, "luzern", "lucerne"),
    CH_NE("CH-NE", Country.CH, "neuchatel", "neuenburg"),
    CH_NW("CH-NW", Country.CH, "nidwalden"),
    CH_OW("CH-OW", Country.CH, "obwalden"),
    CH_SG("CH-SG", Country.CH, "st-gallen", "sankt-gallen"),
    CH_SH("CH-SH", Country.CH, "schaffhausen"),
    CH_SO("CH-SO", Country.CH, "solothurn"),
    CH_SZ("CH-SZ", Country.CH, "schwyz"),
    CH_TG("CH-TG", Country.CH, "thurgau"),
    CH_TI("CH-TI", Country.CH, "ticino", "tessin"),
    CH_UR("CH-UR", Country.CH, "uri"),
    CH_VD("CH-VD", Country.CH, "vaud", "waadt"),
    CH_VS("CH-VS", Country.CH, "valais", "wallis"),
    CH_ZG("CH-ZG", Country.CH, "zug"),
    CH_ZH("CH-ZH", Country.CH, "zuerich", "zurich");

    private final String iso;
    private final Country country;
    private final String slug;
    private final List<String> aliases;

    Region(String iso, Country country, String slug, String... aliases) {
        this.iso = iso;
        this.country = country;
        this.slug = slug;
        this.aliases = List.of(aliases);
    }

    /**
     * @return the ISO 3166-2 code, e.g. {@code AT-9} or {@code CH-ZH}
     */
    public @NotNull String iso() {
        return iso;
    }

    public @NotNull Country country() {
        return country;
    }

    /**
     * @return a stable ASCII identifier used in commands, e.g. {@code wien} or {@code zuerich}
     */
    public @NotNull String slug() {
        return slug;
    }

    public @NotNull String langKey() {
        return "region." + iso.toLowerCase(Locale.ROOT);
    }

    /**
     * Parses a region from user input. Accepts the slug, the ISO code ({@code CH-ZH}), the ISO suffix ({@code ZH}),
     * the enum name ({@code CH_ZH}) or one of the known aliases. Matching is case- and accent-insensitive.
     *
     * @param input   the user input
     * @param country if not null, only regions of this country are considered
     * @return the matching region or null
     */
    public static @Nullable Region parse(@Nullable String input, @Nullable Country country) {
        if (input == null || input.isBlank()) return null;
        String normalized = Names.normalize(input);
        for (Region region : values()) {
            if (country != null && region.country != country) continue;
            if (region.matches(normalized, country != null)) return region;
        }
        return null;
    }

    public static @Nullable Region fromIso(@Nullable String iso) {
        if (iso == null) return null;
        for (Region region : values()) {
            if (region.iso.equalsIgnoreCase(iso)) return region;
        }
        return null;
    }

    private boolean matches(String normalized, boolean allowSuffix) {
        String isoLower = iso.toLowerCase(Locale.ROOT);
        if (normalized.equals(slug) || normalized.equals(isoLower) || normalized.equals(name().toLowerCase(Locale.ROOT))) return true;
        // The ISO suffix (e.g. "9" for Vienna) is only unambiguous if the country is known
        if (allowSuffix && normalized.equals(isoLower.substring(3))) return true;
        // Swiss canton abbreviations (ZH, BE, ...) are unique on their own and commonly used
        if (country == Country.CH && normalized.equals(isoLower.substring(3))) return true;
        return aliases.contains(normalized);
    }
}
