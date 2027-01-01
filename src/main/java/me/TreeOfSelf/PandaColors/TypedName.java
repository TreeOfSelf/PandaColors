package me.TreeOfSelf.PandaColors;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.PlainTextContents;
import net.minecraft.util.StringUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

public final class TypedName {
    public static final String KEY = "panda_colors_original_name";

    // The name the way it was typed in the anvil (<red>Sword), null without one or when the item got another name since
    public static String of(ItemStack stack) {
        CustomData customData = stack.get(DataComponents.CUSTOM_DATA);
        if (customData == null || !stack.has(DataComponents.CUSTOM_NAME)) return null;
        String typed = customData.copyTag().getString(KEY).orElse(null);
        if (typed == null) return null;
        String current = stack.getHoverName().getString();
        return typed.equals(current) || TextFormattingHelper.formatStyledInput(typed).getString().equals(current)
                || TextFormattingHelper.oldPlainText(typed).equals(current) ? typed : null;
    }

    // Whether the text from the anvil is the name the item already has. The text field holds 50 characters and
    // drops section signs and line breaks, so an untouched name can come back shorter than it is
    public static boolean isSame(ItemStack stack, String sent) {
        if (!stack.has(DataComponents.CUSTOM_NAME)) return false;
        String current = stack.getHoverName().getString();
        return sent.equals(current) || sent.equals(inTextField(current)) || sent.equals(of(stack));
    }

    private static String inTextField(String name) {
        return StringUtil.filterText(name.length() > 50 ? name.substring(0, 50) : name);
    }

    // Translated parts read differently in every client language
    public static boolean hasTranslation(Component name) {
        return !(name.getContents() instanceof PlainTextContents) || name.getSiblings().stream().anyMatch(TypedName::hasTranslation);
    }
}
