package com.github.k1ritoz.vote2sleep.core.text;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Parses legacy '&'/'§' color codes, '&#RRGGBB' hex codes, and MiniMessage-style tags
 * (<red>, <#RRGGBB>, <bold>, <italic>, <underlined>, <strikethrough>, <obfuscated>, <reset>,
 * <gradient:#hex1:#hex2>...</gradient>) into immutable {@link RichText}.
 */
public final class TextParser {

    private static final Map<Character, Integer> LEGACY_COLORS = new HashMap<>();
    private static final Map<String, Integer> NAMED_COLORS = new HashMap<>();

    static {
        LEGACY_COLORS.put('0', 0x000000);
        LEGACY_COLORS.put('1', 0x0000AA);
        LEGACY_COLORS.put('2', 0x00AA00);
        LEGACY_COLORS.put('3', 0x00AAAA);
        LEGACY_COLORS.put('4', 0xAA0000);
        LEGACY_COLORS.put('5', 0xAA00AA);
        LEGACY_COLORS.put('6', 0xFFAA00);
        LEGACY_COLORS.put('7', 0xAAAAAA);
        LEGACY_COLORS.put('8', 0x555555);
        LEGACY_COLORS.put('9', 0x5555FF);
        LEGACY_COLORS.put('a', 0x55FF55);
        LEGACY_COLORS.put('b', 0x55FFFF);
        LEGACY_COLORS.put('c', 0xFF5555);
        LEGACY_COLORS.put('d', 0xFF55FF);
        LEGACY_COLORS.put('e', 0xFFFF55);
        LEGACY_COLORS.put('f', 0xFFFFFF);

        NAMED_COLORS.put("black", 0x000000);
        NAMED_COLORS.put("dark_blue", 0x0000AA);
        NAMED_COLORS.put("dark_green", 0x00AA00);
        NAMED_COLORS.put("dark_aqua", 0x00AAAA);
        NAMED_COLORS.put("dark_red", 0xAA0000);
        NAMED_COLORS.put("dark_purple", 0xAA00AA);
        NAMED_COLORS.put("gold", 0xFFAA00);
        NAMED_COLORS.put("gray", 0xAAAAAA);
        NAMED_COLORS.put("grey", 0xAAAAAA);
        NAMED_COLORS.put("dark_gray", 0x555555);
        NAMED_COLORS.put("dark_grey", 0x555555);
        NAMED_COLORS.put("blue", 0x5555FF);
        NAMED_COLORS.put("green", 0x55FF55);
        NAMED_COLORS.put("aqua", 0x55FFFF);
        NAMED_COLORS.put("red", 0xFF5555);
        NAMED_COLORS.put("light_purple", 0xFF55FF);
        NAMED_COLORS.put("yellow", 0xFFFF55);
        NAMED_COLORS.put("white", 0xFFFFFF);
    }

    private TextParser() {
    }

    public static RichText parse(String input) {
        if (input == null || input.isEmpty()) {
            return RichText.EMPTY;
        }

        List<TextSpan> spans = new ArrayList<>();
        StringBuilder buffer = new StringBuilder();
        StyleState state = new StyleState();

        int i = 0;
        int len = input.length();
        while (i < len) {
            char c = input.charAt(i);

            // Legacy '&' or '§' codes (including &#RRGGBB)
            if ((c == '&' || c == '§') && i + 1 < len) {
                char next = input.charAt(i + 1);
                if (next == '#' && i + 7 < len) {
                    Integer rgb = parseHex(input.substring(i + 2, i + 8));
                    if (rgb != null) {
                        flush(spans, buffer, state);
                        state.resetDecorations();
                        state.color = rgb;
                        i += 8;
                        continue;
                    }
                }
                char lower = Character.toLowerCase(next);
                Integer legacyColor = LEGACY_COLORS.get(lower);
                if (legacyColor != null) {
                    flush(spans, buffer, state);
                    state.resetDecorations();
                    state.color = legacyColor;
                    i += 2;
                    continue;
                }
                if (lower == 'l') { flush(spans, buffer, state); state.bold = true; i += 2; continue; }
                if (lower == 'o') { flush(spans, buffer, state); state.italic = true; i += 2; continue; }
                if (lower == 'n') { flush(spans, buffer, state); state.underlined = true; i += 2; continue; }
                if (lower == 'm') { flush(spans, buffer, state); state.strikethrough = true; i += 2; continue; }
                if (lower == 'k') { flush(spans, buffer, state); state.obfuscated = true; i += 2; continue; }
                if (lower == 'r') { flush(spans, buffer, state); state.resetAll(); i += 2; continue; }
            }

            // MiniMessage-style tags
            if (c == '<') {
                int close = input.indexOf('>', i + 1);
                if (close > i + 1) {
                    String tag = input.substring(i + 1, close).trim();
                    String lowerTag = tag.toLowerCase(Locale.ROOT);

                    // Gradient tag: <gradient:#hex1:#hex2>text</gradient>
                    if (lowerTag.startsWith("gradient:")) {
                        int endTag = input.toLowerCase(Locale.ROOT).indexOf("</gradient>", close + 1);
                        String[] parts = tag.substring("gradient:".length()).split(":");
                        if (endTag >= 0 && parts.length >= 2) {
                            Integer startRgb = resolveColor(parts[0]);
                            Integer endRgb = resolveColor(parts[parts.length - 1]);
                            if (startRgb != null && endRgb != null) {
                                flush(spans, buffer, state);
                                String inner = input.substring(close + 1, endTag);
                                appendGradient(spans, stripFormatting(inner), startRgb, endRgb, state);
                                i = endTag + "</gradient>".length();
                                continue;
                            }
                        }
                    }

                    if (applyMiniMessageTag(lowerTag, state, spans, buffer)) {
                        i = close + 1;
                        continue;
                    }
                }
            }

            buffer.append(c);
            i++;
        }

        flush(spans, buffer, state);
        return spans.isEmpty() ? RichText.EMPTY : new RichText(spans);
    }

    public static String stripFormatting(String input) {
        if (input == null || input.isEmpty()) {
            return "";
        }
        return parse(input).toPlainText();
    }

    private static boolean applyMiniMessageTag(String tag, StyleState state, List<TextSpan> spans, StringBuilder buffer) {
        if (tag.equals("reset") || tag.equals("r")) {
            flush(spans, buffer, state);
            state.resetAll();
            return true;
        }
        if (tag.equals("bold") || tag.equals("b")) {
            flush(spans, buffer, state);
            state.bold = true;
            return true;
        }
        if (tag.equals("/bold") || tag.equals("/b")) {
            flush(spans, buffer, state);
            state.bold = false;
            return true;
        }
        if (tag.equals("italic") || tag.equals("i") || tag.equals("em")) {
            flush(spans, buffer, state);
            state.italic = true;
            return true;
        }
        if (tag.equals("/italic") || tag.equals("/i") || tag.equals("/em")) {
            flush(spans, buffer, state);
            state.italic = false;
            return true;
        }
        if (tag.equals("underlined") || tag.equals("u")) {
            flush(spans, buffer, state);
            state.underlined = true;
            return true;
        }
        if (tag.equals("/underlined") || tag.equals("/u")) {
            flush(spans, buffer, state);
            state.underlined = false;
            return true;
        }
        if (tag.equals("strikethrough") || tag.equals("st")) {
            flush(spans, buffer, state);
            state.strikethrough = true;
            return true;
        }
        if (tag.equals("/strikethrough") || tag.equals("/st")) {
            flush(spans, buffer, state);
            state.strikethrough = false;
            return true;
        }
        if (tag.equals("obfuscated") || tag.equals("obf")) {
            flush(spans, buffer, state);
            state.obfuscated = true;
            return true;
        }
        if (tag.equals("/obfuscated") || tag.equals("/obf")) {
            flush(spans, buffer, state);
            state.obfuscated = false;
            return true;
        }

        if (tag.startsWith("/")) {
            String closed = tag.substring(1);
            if (NAMED_COLORS.containsKey(closed) || closed.startsWith("#") || closed.startsWith("color:")) {
                flush(spans, buffer, state);
                state.color = null;
                return true;
            }
            return false;
        }

        String colorToken = tag.startsWith("color:") ? tag.substring("color:".length()) : tag;
        Integer rgb = resolveColor(colorToken);
        if (rgb != null) {
            flush(spans, buffer, state);
            state.color = rgb;
            return true;
        }
        return false;
    }

    private static void appendGradient(List<TextSpan> spans, String text, int startRgb, int endRgb, StyleState state) {
        if (text.isEmpty()) {
            return;
        }
        int len = text.length();
        int r1 = (startRgb >> 16) & 0xFF;
        int g1 = (startRgb >> 8) & 0xFF;
        int b1 = startRgb & 0xFF;
        int r2 = (endRgb >> 16) & 0xFF;
        int g2 = (endRgb >> 8) & 0xFF;
        int b2 = endRgb & 0xFF;

        for (int i = 0; i < len; i++) {
            double t = len == 1 ? 0.0 : (double) i / (len - 1);
            int r = (int) Math.round(r1 + (r2 - r1) * t);
            int g = (int) Math.round(g1 + (g2 - g1) * t);
            int b = (int) Math.round(b1 + (b2 - b1) * t);
            int rgb = (r << 16) | (g << 8) | b;
            spans.add(new TextSpan(
                    String.valueOf(text.charAt(i)),
                    rgb,
                    state.bold,
                    state.italic,
                    state.underlined,
                    state.strikethrough,
                    state.obfuscated,
                    null,
                    null
            ));
        }
    }

    private static Integer resolveColor(String token) {
        if (token == null || token.isEmpty()) {
            return null;
        }
        String normalized = token.trim().toLowerCase(Locale.ROOT);
        if (normalized.startsWith("#") && normalized.length() == 7) {
            return parseHex(normalized.substring(1));
        }
        return NAMED_COLORS.get(normalized);
    }

    private static Integer parseHex(String hex) {
        if (hex == null || hex.length() != 6) {
            return null;
        }
        try {
            return Integer.parseInt(hex, 16) & 0xFFFFFF;
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    private static void flush(List<TextSpan> spans, StringBuilder buffer, StyleState state) {
        if (buffer.isEmpty()) {
            return;
        }
        spans.add(new TextSpan(
                buffer.toString(),
                state.color,
                state.bold,
                state.italic,
                state.underlined,
                state.strikethrough,
                state.obfuscated,
                null,
                null
        ));
        buffer.setLength(0);
    }

    private static final class StyleState {
        Integer color;
        boolean bold;
        boolean italic;
        boolean underlined;
        boolean strikethrough;
        boolean obfuscated;

        void resetDecorations() {
            bold = false;
            italic = false;
            underlined = false;
            strikethrough = false;
            obfuscated = false;
        }

        void resetAll() {
            color = null;
            resetDecorations();
        }
    }
}
