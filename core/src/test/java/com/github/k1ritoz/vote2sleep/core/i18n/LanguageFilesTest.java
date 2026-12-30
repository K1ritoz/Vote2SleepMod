package com.github.k1ritoz.vote2sleep.core.i18n;

import com.github.k1ritoz.vote2sleep.core.config.AutoConfigUpdater;
import com.github.k1ritoz.vote2sleep.core.config.YamlDocument;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class LanguageFilesTest {
    @Test
    void allBundledLanguagesMatchEnglishKeys() throws Exception {
        YamlDocument en = load("messages_en.yml");
        Set<String> enKeys = en.getAllLeafPaths();
        assertFalse(enKeys.isEmpty());

        for (String lang : MessageManager.BUNDLED_LANGUAGES) {
            YamlDocument doc = load("messages_" + lang + ".yml");
            assertEquals(enKeys, doc.getAllLeafPaths(), "Key mismatch in messages_" + lang + ".yml");
        }
    }

    private YamlDocument load(String name) throws Exception {
        try (InputStream stream = AutoConfigUpdater.getResourceStream(name)) {
            assertNotNull(stream, "Missing bundled resource: " + name);
            return YamlDocument.load(stream);
        }
    }
}
