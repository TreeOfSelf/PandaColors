package me.TreeOfSelf.PandaColors.mixin;

import me.TreeOfSelf.PandaColors.PandaColorsConfig;
import me.TreeOfSelf.PandaColors.Perms;
import me.TreeOfSelf.PandaColors.TypedName;
import me.TreeOfSelf.PandaColors.mixin.accessor.ForgingScreenHandlerAccessor;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.Filterable;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.ItemCombinerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.WrittenBookContent;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemCombinerMenu.class)
public class ForgingScreenHandlerMixin {

    @Shadow
    @Final
    protected Player player;

    @Inject(method = "slotsChanged", at = @At("HEAD"))
    private void restoreOriginalNameFromInput(Container inventory, CallbackInfo ci) {
        boolean allowed = PandaColorsConfig.get().anvil && Perms.can(this.player, Perms.ANVIL);
        ItemCombinerMenu self = (ItemCombinerMenu) (Object) this;

        if (self instanceof AnvilMenu) {
            ForgingScreenHandlerAccessor accessor = (ForgingScreenHandlerAccessor) self;

            if (inventory == accessor.pandaColors$getInput()) {
                ItemStack inputStack = accessor.pandaColors$getInput().getItem(0);
                if (!inputStack.isEmpty()) {
                    ItemStack displayStack = null;

                    String typedName = allowed ? TypedName.of(inputStack) : null;
                    if (typedName == null && inputStack.has(DataComponents.CUSTOM_NAME) && TypedName.hasTranslation(inputStack.get(DataComponents.CUSTOM_NAME))) {
                        typedName = inputStack.getHoverName().getString();
                    }
                    if (typedName != null) {
                        displayStack = inputStack.copy();
                        displayStack.set(DataComponents.CUSTOM_NAME, Component.literal(typedName));
                    }

                    if (displayStack == null && allowed) {
                        WrittenBookContent bookContent = inputStack.get(DataComponents.WRITTEN_BOOK_CONTENT);
                        if (bookContent != null) {
                            String titleRaw = bookContent.title().raw();
                            if (titleRaw.contains("§")) {
                                String strippedTitle = titleRaw.replaceAll("§.", "");
                                Filterable<String> newTitle = Filterable.passThrough(strippedTitle);

                                displayStack = inputStack.copy();
                                WrittenBookContent newContent = new WrittenBookContent(
                                        newTitle,
                                        bookContent.author(),
                                        bookContent.generation(),
                                        bookContent.pages(),
                                        bookContent.resolved()
                                );
                                displayStack.set(DataComponents.WRITTEN_BOOK_CONTENT, newContent);
                            }
                        }
                    }

                    if (displayStack != null && this.player instanceof ServerPlayer serverPlayer) {
                        ClientboundContainerSetSlotPacket fakePacket = new ClientboundContainerSetSlotPacket(
                                self.containerId, self.incrementStateId(), 0, displayStack
                        );
                        serverPlayer.connection.send(fakePacket);
                    }
                }
            }
        }
    }
}
