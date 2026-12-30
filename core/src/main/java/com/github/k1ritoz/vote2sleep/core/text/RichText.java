package com.github.k1ritoz.vote2sleep.core.text;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class RichText {
    public static final RichText EMPTY = new RichText(Collections.emptyList());

    private final List<TextSpan> spans;

    public RichText(List<TextSpan> spans) {
        this.spans = Collections.unmodifiableList(new ArrayList<>(spans));
    }

    public static RichText plain(String text) {
        if (text == null || text.isEmpty()) {
            return EMPTY;
        }
        return new RichText(List.of(new TextSpan(text, null, false, false, false, false, false, null, null)));
    }

    public List<TextSpan> spans() {
        return spans;
    }

    public boolean isEmpty() {
        if (spans.isEmpty()) {
            return true;
        }
        for (TextSpan span : spans) {
            if (!span.text().isEmpty()) {
                return false;
            }
        }
        return true;
    }

    public String toPlainText() {
        StringBuilder sb = new StringBuilder();
        for (TextSpan span : spans) {
            sb.append(span.text());
        }
        return sb.toString();
    }

    public RichText withInteraction(String clickCommand, RichText hoverText) {
        if (spans.isEmpty()) {
            return this;
        }
        List<TextSpan> updated = new ArrayList<>(spans.size());
        for (TextSpan span : spans) {
            updated.add(span.withInteraction(clickCommand, hoverText));
        }
        return new RichText(updated);
    }

    @Override
    public String toString() {
        return toPlainText();
    }
}
