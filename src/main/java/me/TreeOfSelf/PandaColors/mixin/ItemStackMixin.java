package me.TreeOfSelf.PandaColors.mixin;

import me.TreeOfSelf.PandaColors.ItemHover;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// Vanilla messages with an item in them, like "was slain by ... using [item]"
@Mixin(ItemStack.class)
public class ItemStackMixin {
    @Inject(method = "getDisplayName", at = @At("RETURN"), cancellable = true)
    private void pandaColors$hover(CallbackInfoReturnable<Component> cir) {
        ItemStack stack = (ItemStack) (Object) this;
        if (ItemHover.hasNewEffect(stack)) {
            cir.setReturnValue(cir.getReturnValue().copy().withStyle(s -> s.withHoverEvent(ItemHover.text(stack))));
        }
    }
}
