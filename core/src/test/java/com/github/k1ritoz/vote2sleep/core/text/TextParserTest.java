package com.github.k1ritoz.vote2sleep.core.text;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TextParserTest {
    @Test
    void parsesLegacyAndHexColors() {
        RichText text = TextParser.parse("&aHello &#112233World&r!");
        assertEquals("Hello World!", text.toPlainText());
        assertEquals(0x55FF55, text.spans().get(0).colorRgb());
        assertEquals(0x112233, text.spans().get(1).colorRgb());
        assertNull(text.spans().get(2).colorRgb());
    }

    @Test
    void parsesMiniMessageAndGradient() {
        RichText text = TextParser.parse("<bold><gradient:#000000:#ffffff>Hi</gradient></bold>");
        assertEquals("Hi", text.toPlainText());
        assertEquals(2, text.spans().size());
        assertTrue(text.spans().get(0).bold());
        assertEquals(0x000000, text.spans().get(0).colorRgb());
        assertEquals(0xFFFFFF, text.spans().get(1).colorRgb());
    }

    @Test
    void attachesClickAndHoverToAllSpans() {
        RichText base = TextParser.parse("&aVote &enow").withInteraction("/sleep", RichText.plain("Click!"));
        for (TextSpan span : base.spans()) {
            assertEquals("/sleep", span.clickCommand());
            assertEquals("Click!", span.hoverText().toPlainText());
        }
    }
}
