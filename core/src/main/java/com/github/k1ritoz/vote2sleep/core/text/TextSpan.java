package com.github.k1ritoz.vote2sleep.core.text;

public final class TextSpan {
    private final String text;
    private final Integer colorRgb;
    private final boolean bold;
    private final boolean italic;
    private final boolean underlined;
    private final boolean strikethrough;
    private final boolean obfuscated;
    private final String clickCommand;
    private final RichText hoverText;

    public TextSpan(String text, Integer colorRgb, boolean bold, boolean italic,
                    boolean underlined, boolean strikethrough, boolean obfuscated,
                    String clickCommand, RichText hoverText) {
        this.text = text == null ? "" : text;
        this.colorRgb = colorRgb;
        this.bold = bold;
        this.italic = italic;
        this.underlined = underlined;
        this.strikethrough = strikethrough;
        this.obfuscated = obfuscated;
        this.clickCommand = clickCommand;
        this.hoverText = hoverText;
    }

    public String text() { return text; }
    public Integer colorRgb() { return colorRgb; }
    public boolean bold() { return bold; }
    public boolean italic() { return italic; }
    public boolean underlined() { return underlined; }
    public boolean strikethrough() { return strikethrough; }
    public boolean obfuscated() { return obfuscated; }
    public String clickCommand() { return clickCommand; }
    public RichText hoverText() { return hoverText; }

    public TextSpan withInteraction(String newClickCommand, RichText newHoverText) {
        return new TextSpan(text, colorRgb, bold, italic, underlined, strikethrough, obfuscated,
                newClickCommand != null ? newClickCommand : clickCommand,
                newHoverText != null ? newHoverText : hoverText);
    }
}
