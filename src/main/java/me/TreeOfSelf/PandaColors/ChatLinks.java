package me.TreeOfSelf.PandaColors;

import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.TextColor;

import java.net.URI;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// http:// and https:// links in chat show as a short [Link]: hover shows the link, click opens it,
// shift-click puts it in the chat box. The insertion also lets the Discord relay send the real link.
public final class ChatLinks {

    private static final Pattern URL = Pattern.compile("https?://[^\\s<>\"]*[^\\s<>\".,!?;:)\\]}']", Pattern.CASE_INSENSITIVE);
    private static final TextColor BLURPLE = TextColor.fromRgb(0x5865F2);

    public static boolean hasLink(String text) {
        return URL.matcher(text).find();
    }

    // Splits the text at links. Text parts go through `text`, links become [Link] tags.
    public static Component build(String message, Function<String, Component> text) {
        Matcher m = URL.matcher(message);
        if (!m.find()) return text.apply(message);
        MutableComponent out = Component.empty();
        int pos = 0;
        do {
            if (m.start() > pos) out.append(text.apply(message.substring(pos, m.start())));
            out.append(tag(m.group()));
            pos = m.end();
        } while (m.find());
        if (pos < message.length()) out.append(text.apply(message.substring(pos)));
        return out;
    }

    private static Component tag(String url) {
        URI uri;
        try {
            uri = URI.create(url);
        } catch (IllegalArgumentException e) {
            return Component.literal(url);
        }
        return Component.literal("[Link]").withStyle(s -> s
                .withColor(BLURPLE)
                .withHoverEvent(new HoverEvent.ShowText(Component.literal(url)))
                .withClickEvent(new ClickEvent.OpenUrl(uri))
                .withInsertion(url));
    }
}
