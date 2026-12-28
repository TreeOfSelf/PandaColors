package me.TreeOfSelf.PandaColors.mixin;

import me.TreeOfSelf.PandaColors.PandaColorsConfig;
import me.TreeOfSelf.PandaColors.Perms;
import me.TreeOfSelf.PandaColors.TextFormattingHelper;
import me.TreeOfSelf.PandaColors.TypedName;
import me.TreeOfSelf.PandaColors.mixin.accessor.ForgingScreenHandlerAccessor;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.StringUtil;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AnvilMenu.class)
public abstract class AnvilScreenHandlerMixin {

    @Shadow
    private String itemName;

    // Without the permission the name keeps its plain text but loses the formatting
    @Unique
    private <T> T pandaColors$stripped(T value) {
        if (!PandaColorsConfig.get().anvil || this.itemName == null) return value;
        return (T) pandaColors$notBlank(Component.literal(TextFormattingHelper.stripFormatting(this.itemName)));
    }

    // Vanilla never gives an item a blank name; a name that is only tags (like "<red>") keeps its typed text
    @Unique
    private Component pandaColors$notBlank(Component name) {
        if (StringUtil.isBlank(name.getString()) && this.itemName != null && !StringUtil.isBlank(this.itemName)) {
            return Component.literal(this.itemName);
        }
        return name;
    }

    @Unique
    private boolean pandaColors$enabled() {
        return PandaColorsConfig.get().anvil && Perms.can(((ForgingScreenHandlerAccessor) this).pandaColors$getPlayer(), Perms.ANVIL);
    }

    // Enchanting, repairing or combining without touching the text field never changes the name, whoever does it
    @WrapOperation(method = "createResult", at = @At(value = "INVOKE", target = "Ljava/lang/String;equals(Ljava/lang/Object;)Z"))
    private boolean pandaColors$sameName(String sent, Object current, Operation<Boolean> original) {
        return original.call(sent, current) || pandaColors$unchanged(((ForgingScreenHandlerAccessor) this).pandaColors$getInput().getItem(0));
    }

    // No name received at all (a blocked rename packet) is not the same as a cleared name
    @WrapOperation(method = "createResult", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;has(Lnet/minecraft/core/component/DataComponentType;)Z"))
    private boolean pandaColors$keepWithoutName(ItemStack stack, DataComponentType<?> type, Operation<Boolean> original) {
        return original.call(stack, type) && (type != DataComponents.CUSTOM_NAME || this.itemName != null);
    }

    // The name typed for one item is not for the next one
    @Inject(method = "createResult", at = @At("HEAD"))
    private void pandaColors$forgetName(CallbackInfo ci) {
        ForgingScreenHandlerAccessor access = (ForgingScreenHandlerAccessor) this;
        if (access.pandaColors$getPlayer() instanceof ServerPlayer && access.pandaColors$getInput().getItem(0).isEmpty()) this.itemName = null;
    }

    @Unique
    private boolean pandaColors$unchanged(ItemStack inputStack) {
        return this.itemName != null && TypedName.isSame(inputStack, this.itemName);
    }

    @Inject(method = "setItemName", at = @At("TAIL"))
    private void handleNameChanges(String name, CallbackInfoReturnable<Boolean> cir) {
        if (!pandaColors$enabled()) {
            return;
        }
        if (cir.getReturnValue()) {
            ForgingScreenHandlerAccessor access = (ForgingScreenHandlerAccessor) this;
            ItemStack resultStack = access.pandaColors$getResult().getItem(0);
            if (!resultStack.isEmpty()) {
                String sanitizedName = StringUtil.filterText(name);
                if (StringUtil.isBlank(sanitizedName)) {
                    CustomData existingData = resultStack.get(DataComponents.CUSTOM_DATA);
                    if (existingData != null) {
                        CompoundTag nbtData = existingData.copyTag();
                        nbtData.remove(TypedName.KEY);
                        if (nbtData.isEmpty()) {
                            resultStack.remove(DataComponents.CUSTOM_DATA);
                        } else {
                            resultStack.set(DataComponents.CUSTOM_DATA, CustomData.of(nbtData));
                        }
                    }
                } else if (this.itemName != null && !this.itemName.isEmpty() && !pandaColors$unchanged(access.pandaColors$getInput().getItem(0))) {
                    CustomData existingData = resultStack.get(DataComponents.CUSTOM_DATA);
                    CompoundTag finalData;
                    if (existingData != null) {
                        finalData = existingData.copyTag();
                    } else {
                        finalData = new CompoundTag();
                    }
                    finalData.putString(TypedName.KEY, this.itemName);

                    resultStack.set(DataComponents.CUSTOM_DATA, CustomData.of(finalData));
                }
            }
        }
    }

    @ModifyArg(method = "createResult",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/item/ItemStack;set(Lnet/minecraft/core/component/DataComponentType;Ljava/lang/Object;)Ljava/lang/Object;", ordinal = 0),
            index = 1)
    public <T> T pandaColors$formatResultName(T value) {
        if (!pandaColors$enabled()) {
            return pandaColors$stripped(value);
        }
        return (T) pandaColors$notBlank(TextFormattingHelper.formatStyledInput(this.itemName));
    }

    @ModifyArg(method = "setItemName", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;set(Lnet/minecraft/core/component/DataComponentType;Ljava/lang/Object;)Ljava/lang/Object;"))
    public <T> T pandaColors$formatSetName(T value) {
        if (!pandaColors$enabled()) {
            return pandaColors$stripped(value);
        }
        return (T) pandaColors$notBlank(TextFormattingHelper.formatStyledInput(this.itemName));
    }
}
