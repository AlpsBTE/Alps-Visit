package com.alpsbte.visit.common.util;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.text.Normalizer;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Normalization and validation of warp, alias, city and home names.
 */
public final class Names {
    private Names() {}

    public static final int MAX_NAME_LENGTH = 48;
    public static final int MAX_DISPLAY_NAME_LENGTH = 96;

    /**
     * Names are single command tokens, so they must only contain characters Brigadier accepts in unquoted strings.
     */
    private static final Pattern VALID_NAME = Pattern.compile("[A-Za-z0-9_.-]{1," + MAX_NAME_LENGTH + "}");
    private static final Pattern DIACRITICS = Pattern.compile("\\p{M}+");

    /**
     * Words that cannot be used as warp, alias or city names because they are sub commands (/warp random, /visitadmin city create).
     */
    public static final Set<String> RESERVED = Set.of("random", "help", "create");

    /**
     * Normalizes a name for lookups: trims, removes diacritics and lowercases it.
     * {@code "Zürich"}, {@code "ZURICH"} and {@code "zurich"} all normalize to {@code "zurich"}.
     */
    public static @NotNull String normalize(@NotNull String input) {
        String decomposed = Normalizer.normalize(input.trim(), Normalizer.Form.NFD);
        return DIACRITICS.matcher(decomposed).replaceAll("")
                .toLowerCase(Locale.ROOT)
                .replace("ß", "ss");
    }

    public static boolean isValid(@Nullable String name) {
        return name != null && VALID_NAME.matcher(name).matches();
    }

    public static boolean isReserved(@NotNull String name) {
        return RESERVED.contains(normalize(name));
    }

    public static boolean isValidDisplayName(@Nullable String displayName) {
        return displayName != null && !displayName.isBlank() && displayName.length() <= MAX_DISPLAY_NAME_LENGTH;
    }
}
