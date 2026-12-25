package me.TreeOfSelf.PandaColors;

import net.minecraft.core.component.DataComponents;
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
        return typed.equals(current) || TextFormattingHelper.formatStyledInput(typed).getString().equals(current) ? typed : null;
    }
}
