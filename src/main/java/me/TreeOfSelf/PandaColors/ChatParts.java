package me.TreeOfSelf.PandaColors;

import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

// Links and [item] tags inside a formatted message. Each one is a single stand-in character while the whole message is
// formatted, so styles around it carry through; afterwards the stand-ins become the real components.
public final class ChatParts {

    // Private use characters no font uses; typed ones are removed from the message first
    private static final int FIRST = 0x10F000;
    private static final int MAX = 0xFFE;

    private record Part(Component shown, String hidden) {}

    private final List<Part> parts = new ArrayList<>();

    public static String clean(String text) {
        if (text.codePoints().noneMatch(ChatParts::isStandIn)) return text;
        StringBuilder out = new StringBuilder(text.length());
        text.codePoints().filter(c -> !isStandIn(c)).forEach(out::appendCodePoint);
        return out.toString();
    }

    private static boolean isStandIn(int c) {
        return c >= FIRST && c < FIRST + MAX;
    }

    public boolean isEmpty() {
        return parts.isEmpty();
    }

    public boolean isFull() {
        return parts.size() >= MAX;
    }

    // `hidden` is the text shown for it on the hover of a ||spoiler||
    public String add(Component shown, String hidden) {
        parts.add(new Part(shown, hidden));
        return Character.toString(FIRST + parts.size() - 1);
    }

    public Component fill(Component formatted) {
        if (parts.isEmpty()) return formatted;
        MutableComponent out = Component.empty();
        formatted.visitUnbounded((style, text) -> {
            append(out, text, spoiler(style));
            return Optional.empty();
        }, Style.EMPTY);
        return out;
    }

    private void append(MutableComponent out, String text, Style style) {
        StringBuilder plain = new StringBuilder();
        text.codePoints().forEach(c -> {
            if (!isStandIn(c) || c - FIRST >= parts.size()) {
                plain.appendCodePoint(c);
                return;
            }
            if (!plain.isEmpty()) out.append(Component.literal(plain.toString()).withStyle(style));
            plain.setLength(0);
            out.append(Component.empty().withStyle(style).append(parts.get(c - FIRST).shown()));
        });
        if (!plain.isEmpty()) out.append(Component.literal(plain.toString()).withStyle(style));
    }

    // A spoiler holds its text on the hover, which can't be clicked: clicking the spoiler does what its first link or item does
    private Style spoiler(Style style) {
        if (!(style.getHoverEvent() instanceof HoverEvent.ShowText(Component hover))) return style;
        MutableComponent shown = Component.empty();
        ClickEvent[] click = new ClickEvent[1];
        boolean[] found = new boolean[1];
        hover.visitUnbounded((s, text) -> {
            StringBuilder out = new StringBuilder();
            text.codePoints().forEach(c -> {
                if (!isStandIn(c) || c - FIRST >= parts.size()) {
                    out.appendCodePoint(c);
                    return;
                }
                Part part = parts.get(c - FIRST);
                out.append(part.hidden());
                found[0] = true;
                if (click[0] == null) click[0] = part.shown().getStyle().getClickEvent();
            });
            shown.append(Component.literal(out.toString()).withStyle(s));
            return Optional.empty();
        }, Style.EMPTY);
        if (!found[0]) return style;
        return style.withHoverEvent(new HoverEvent.ShowText(shown)).withClickEvent(click[0]);
    }
}
