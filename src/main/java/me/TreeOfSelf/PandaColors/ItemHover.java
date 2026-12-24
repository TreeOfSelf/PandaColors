package me.TreeOfSelf.PandaColors;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.component.BundleContents;
import net.minecraft.world.item.component.ChargedProjectiles;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.component.SuspiciousStewEffects;

import java.util.stream.Stream;

// The hover of an item in chat. Clients older than 26.4 don't know the freezing effect and disconnect when a chat
// message holds an item with it (ViaBackwards doesn't translate it there), so those items show their tooltip as text
public final class ItemHover {
    private static final int MAX_DEPTH = 16;

    public static HoverEvent of(ItemStack stack) {
        return hasNewEffect(stack, 0) ? text(stack) : new HoverEvent.ShowItem(ItemStackTemplate.fromNonEmptyStack(stack));
    }

    public static HoverEvent text(ItemStack stack) {
        return new HoverEvent.ShowText(ComponentUtils.formatList(stack.getTooltipLines(Item.TooltipContext.EMPTY, null, TooltipFlag.NORMAL),
                Component.literal("\n")));
    }

    public static boolean hasNewEffect(ItemStack stack) {
        return !stack.isEmpty() && hasNewEffect(stack, 0);
    }

    private static boolean hasNewEffect(ItemStack stack, int depth) {
        if (depth > MAX_DEPTH) return true;
        PotionContents potion = stack.get(DataComponents.POTION_CONTENTS);
        if (potion != null) {
            for (MobEffectInstance effect : potion.getAllEffects()) {
                if (effect.is(MobEffects.FREEZING)) return true;
            }
        }
        SuspiciousStewEffects stew = stack.get(DataComponents.SUSPICIOUS_STEW_EFFECTS);
        if (stew != null && stew.effects().stream().anyMatch(e -> e.effect().is(MobEffects.FREEZING))) return true;
        ItemContainerContents container = stack.get(DataComponents.CONTAINER);
        BundleContents bundle = stack.get(DataComponents.BUNDLE_CONTENTS);
        ChargedProjectiles charged = stack.get(DataComponents.CHARGED_PROJECTILES);
        return Stream.of(container == null ? Stream.<ItemStack>empty() : container.nonEmptyItemCopyStream(),
                        bundle == null ? Stream.<ItemStack>empty() : bundle.itemCopies(),
                        charged == null ? Stream.<ItemStack>empty() : charged.itemCopies())
                .flatMap(s -> s).anyMatch(inner -> hasNewEffect(inner, depth + 1));
    }
}
