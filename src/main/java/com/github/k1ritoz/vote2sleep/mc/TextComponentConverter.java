package com.github.k1ritoz.vote2sleep.mc;

import com.github.k1ritoz.vote2sleep.core.text.RichText;
import com.github.k1ritoz.vote2sleep.core.text.TextSpan;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
//? if <=1.18.2 {
/*import net.minecraft.network.chat.TextComponent;*/
//?}

public final class TextComponentConverter {
    private TextComponentConverter() {
    }

    public static MutableComponent literal(String text) {
        //? if <=1.18.2 {
        /*return new TextComponent(text == null ? "" : text);*/
        //?} else {
        return Component.literal(text == null ? "" : text);
        //?}
    }

    public static MutableComponent toComponent(RichText richText) {
        if (richText == null || richText.isEmpty()) {
            return literal("");
        }
        MutableComponent root = literal("");
        for (TextSpan span : richText.spans()) {
            if (span.text().isEmpty()) {
                continue;
            }
            Style style = Style.EMPTY;
            if (span.colorRgb() != null) {
                style = style.withColor(TextColor.fromRgb(span.colorRgb()));
            }
            if (span.bold()) style = style.withBold(true);
            if (span.italic()) style = style.withItalic(true);
            if (span.underlined()) style = style.withUnderlined(true);
            if (span.strikethrough()) style = style.withStrikethrough(true);
            if (span.obfuscated()) style = style.withObfuscated(true);

            if (span.clickCommand() != null && !span.clickCommand().isEmpty()) {
                //? if >=1.21.5 {
                /*style = style.withClickEvent(new ClickEvent.RunCommand(span.clickCommand()));*/
                //?} else {
                style = style.withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, span.clickCommand()));
                //?}
            }
            if (span.hoverText() != null && !span.hoverText().isEmpty()) {
                Component hoverComp = toComponent(span.hoverText());
                //? if >=1.21.5 {
                /*style = style.withHoverEvent(new HoverEvent.ShowText(hoverComp));*/
                //?} else {
                style = style.withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, hoverComp));
                //?}
            }

            root.append(literal(span.text()).withStyle(style));
        }
        return root;
    }
}
