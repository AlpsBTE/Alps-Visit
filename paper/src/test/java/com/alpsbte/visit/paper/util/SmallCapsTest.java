package com.alpsbte.visit.paper.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SmallCapsTest {
    @Test
    void convertsLettersAndKeepsEverythingElse() {
        assertEquals("ᴡᴇʟᴄᴏᴍᴇ!", SmallCaps.convert("Welcome!"));
        assertEquals("ᴡɪʟʟᴋᴏᴍᴍᴇɴ!", SmallCaps.convert("Willkommen!"));
        assertEquals("ʙɪᴇɴᴠᴇɴᴜᴇ !", SmallCaps.convert("Bienvenue !"));
        assertEquals("ʙᴇɴᴠᴇɴᴜᴛᴏ!", SmallCaps.convert("Benvenuto!"));
        assertEquals("ᴢᴜʀɪᴄʜ 2", SmallCaps.convert("Zürich 2"));
    }
}
