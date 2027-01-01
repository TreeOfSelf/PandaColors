package me.TreeOfSelf.PandaColors;

import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.TextColor;

import java.net.URI;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// http:// and https:// links in chat show as a short [Link]: hover shows the link, click opens it,
// shift-click puts it in the chat box. The insertion also lets the Discord relay send the real link.
public final class ChatLinks {

    // | is never part of a link, and * or ~ at the end is markdown around it
    private static final Pattern URL = Pattern.compile("https?://[^\\s<>\"|]*[^\\s<>\"|.,!?;:)\\]}'*~]", Pattern.CASE_INSENSITIVE);
    private static final TextColor BLURPLE = TextColor.fromRgb(0x5865F2);

    public static boolean hasLink(String text) {
        return URL.matcher(text).find();
    }

    // Swaps each link for its stand-in
    public static String replace(String message, ChatParts parts) {
        Matcher m = URL.matcher(message);
        StringBuilder out = new StringBuilder();
        int pos = 0;
        while (!parts.isFull() && m.find()) {
            Component tag = tag(m.group());
            if (tag == null) continue;
            out.append(message, pos, m.start()).append(parts.add(tag, m.group()));
            pos = m.end();
        }
        return out.append(message, pos, message.length()).toString();
    }

    // null if it isn't a valid link
    private static Component tag(String url) {
        URI uri;
        try {
            uri = URI.create(url);
        } catch (IllegalArgumentException e) {
            return null;
        }
        return Component.literal("[Link]").withStyle(s -> s
                .withColor(BLURPLE)
                .withHoverEvent(new HoverEvent.ShowText(Component.literal(url)))
                .withClickEvent(new ClickEvent.OpenUrl(uri))
                .withInsertion(url));
    }
}
