package me.TreeOfSelf.PandaColors;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.PlayerChatMessage;
import net.minecraft.server.level.ServerPlayer;


// Formats a chat message (chat, /say, /me, /msg, /r) the way the sender's permissions allow:
// formatting with pandacolors.chat, stripped without it; [item]/[inv]/[echest] with pandacolors.chatitems;
// http(s) links as [Link] for everyone (config chatLinks)
public final class ChatFormatter {

    public static PlayerChatMessage format(ServerPlayer sender, PlayerChatMessage message) {
        PandaColorsConfig cfg = PandaColorsConfig.get();
        boolean colors = cfg.chat && Perms.can(sender, Perms.CHAT);
        String text = message.signedContent();
        boolean links = cfg.chatLinks && ChatLinks.hasLink(text);
        boolean items = sender != null && cfg.chatItems && Perms.can(sender, Perms.CHAT_ITEMS) && ChatItems.hasTag(text);
        if (!cfg.chat && !links && !items) {
            return message;
        }
        ChatParts parts = new ChatParts();
        text = ChatParts.clean(text);
        if (links) text = ChatLinks.replace(text, parts);
        if (items) text = ChatItems.replace(sender, text, parts);
        return message.withUnsignedContent(parts.fill(format(sender, text, cfg.chat, colors)));
    }

    // Styles and markdown (pandacolors.basicformat, everyone by default); colors need pandacolors.chat
    private static Component plain(ServerPlayer sender, String text) {
        if (sender == null || Perms.can(sender, Perms.BASIC_FORMAT)) {
            return TextFormattingHelper.formatBasicMarkdown(text);
        }
        return Component.literal(TextFormattingHelper.stripFormatting(text));
    }

    private static Component format(ServerPlayer sender, String text, boolean enabled, boolean colors) {
        if (!enabled) return Component.literal(text);
        return colors ? TextFormattingHelper.formatWithSpoilers(text) : plain(sender, text);
    }
}
