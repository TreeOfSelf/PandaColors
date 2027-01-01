package me.TreeOfSelf.PandaColors.mixin;

import me.TreeOfSelf.PandaColors.ChatFormatter;
import me.TreeOfSelf.PandaColors.PandaColorsConfig;
import me.TreeOfSelf.PandaColors.Perms;
import me.TreeOfSelf.PandaColors.TextFormattingHelper;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.ChatType;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.PlayerChatMessage;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.Filterable;
import net.minecraft.server.network.FilteredText;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.WrittenBookContent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ServerPlayNetworkHandlerMixin {

    @Shadow
    public ServerPlayer player;

    @Shadow
    protected abstract Filterable<String> filterableFromOutgoing(FilteredText text);

    // &-codes become colors with the permission and are removed without it
    @Unique
    private String pandaColors$bookText(String raw) {
        return Perms.can(this.player, Perms.BOOK)
                ? TextFormattingHelper.applyAmpersandColorCodes(raw)
                : TextFormattingHelper.stripAmpersandColorCodes(raw);
    }

    @ModifyVariable(
            method = "broadcastChatMessage",
            at = @At("HEAD"),
            argsOnly = true,
            ordinal = 0
    )
    private PlayerChatMessage pandaColors$formatChatBeforeBroadcast(PlayerChatMessage message) {
        return ChatFormatter.format(this.player, message);
    }

    // A draft shows as typed and signing removes the formatting without the permission, so only section-sign codes go here
    // The filtered page list is immutable, so build a new list instead of mutating it (mutating threw and silently dropped the edit)
    @ModifyVariable(method = "updateBookContents", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private List<FilteredText> pandaColors$mapBookPages(List<FilteredText> contents) {
        if (!PandaColorsConfig.get().book) return contents;

        if (!Perms.can(this.player, Perms.BOOK)) {
            return contents.stream()
                    .map(page -> new FilteredText(
                            page.raw().replaceAll("§.?", ""),
                            page.mask()
                    ))
                    .toList();
        }
        return contents;
    }

    @Inject(method = "signBook", at = @At("HEAD"), cancellable = true)
    private void pandaColors$signBook(FilteredText title, List<FilteredText> contents, int slot, CallbackInfo ci) {
        if (!PandaColorsConfig.get().book) return;

        boolean canFormat = Perms.can(this.player, Perms.BOOK);

        FilteredText newTitle = new FilteredText(
                canFormat
                        ? TextFormattingHelper.applyAmpersandColorCodes(title.raw())
                        : TextFormattingHelper.stripAmpersandColorCodes(title.raw()),
                title.mask()
        );

        List<Filterable<Component>> pages = contents.stream()
                .map(page -> this.filterableFromOutgoing(page).map(raw ->
                        canFormat
                                ? TextFormattingHelper.formatWithSpoilers(raw)
                                : Component.literal(TextFormattingHelper.stripFormatting(raw))
                ))
                .toList();

        ItemStack carried = this.player.getInventory().getItem(slot);
        if (carried.has(DataComponents.WRITABLE_BOOK_CONTENT)) {
            ItemStack writtenBook = carried.transmuteCopy(Items.WRITTEN_BOOK);
            writtenBook.remove(DataComponents.WRITABLE_BOOK_CONTENT);
            writtenBook.set(DataComponents.WRITTEN_BOOK_CONTENT, new WrittenBookContent(
                    this.filterableFromOutgoing(newTitle),
                    this.player.getPlainTextName(),
                    0,
                    pages,
                    true
            ));
            this.player.getInventory().setItem(slot, writtenBook);
        }
        ci.cancel();
    }
}
