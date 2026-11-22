package com.alpsbte.visit.paper.util;

import org.jetbrains.annotations.NotNull;

import java.text.Normalizer;
import java.util.regex.Pattern;

/**
 * Converts text to Unicode small capitals (ᴡᴇʟᴄᴏᴍᴇ!), which render smaller than regular letters without a resource pack.
 */
public final class SmallCaps {
    private SmallCaps() {}

    private static final String LETTERS = "abcdefghijklmnopqrstuvwxyz";
    private static final String SMALL_CAPS = "ᴀʙᴄᴅᴇꜰɢʜɪᴊᴋʟᴍɴᴏᴘǫʀꜱᴛᴜᴠᴡxʏᴢ";
    private static final Pattern DIACRITICS = Pattern.compile("\\p{M}+");

    /**
     * Strips diacritics and replaces the letters a-z (any case) with their small capital form.
     * All other characters are kept as they are.
     */
    public static @NotNull String convert(@NotNull String text) {
        String plain = DIACRITICS.matcher(Normalizer.normalize(text, Normalizer.Form.NFD)).replaceAll("");
        StringBuilder result = new StringBuilder(plain.length());
        plain.codePoints().forEach(cp -> {
            int index = cp < 128 ? LETTERS.indexOf(Character.toLowerCase(cp)) : -1;
            if (index >= 0) result.append(SMALL_CAPS.charAt(index));
            else result.appendCodePoint(cp);
        });
        return result.toString();
    }
}
