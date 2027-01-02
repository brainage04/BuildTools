package io.github.brainage04.buildtools;

import io.github.brainage04.buildtools.feedback.FeedbackHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;

/**
 * Turns wand clicks into selection changes and clipboard copies.
 *
 * <p>Each click method returns whether the wand took the click. The loader then cancels it, so
 * vanilla breaks, places and uses nothing and sends no packet to the server.
 */
public final class WandHandler {
    private final Selection selection;
    private final FeedbackHandler feedback;
    private boolean wandMode;

    WandHandler(final Selection selection, final FeedbackHandler feedback) {
        this.selection = selection;
        this.feedback = feedback;
    }

    public void toggleWandMode() {
        this.wandMode = !this.wandMode;
        sendMessage(this.wandMode ? "Wand on: empty hand or breeze rod" : "Wand off");
    }

    public void clearSelection() {
        this.selection.clear();
        sendMessage("Selection cleared");
        this.feedback.cancelPrompt();
    }

    /** Drops the selection and wand mode without messages, for leaving a world. */
    public void reset() {
        this.selection.clear();
        this.wandMode = false;
    }

    /** Puts a tagged wand in the selected hotbar slot, which only Creative mode can do. */
    public void giveWand() {
        final Minecraft minecraft = Minecraft.getInstance();
        final LocalPlayer player = minecraft.player;
        final MultiPlayerGameMode gameMode = minecraft.gameMode;
        if (player == null || gameMode == null) {
            return;
        }
        if (!player.hasInfiniteMaterials()) {
            sendMessage("The wand item needs Creative mode, use wand mode instead");
            return;
        }
        final int hotbarIndex = player.getInventory().getSelectedSlot();
        final ItemStack wand = WandUtil.createWand();
        player.getInventory().setItem(hotbarIndex, wand);
        gameMode.handleCreativeModeItemAdd(wand, InventoryMenu.USE_ROW_SLOT_START + hotbarIndex);
        sendMessage("Gave the BuildTools Wand");
    }

    public boolean attackBlock(final Player player, final Level level, final BlockPos pos) {
        if (!this.isWandClick(player, level, InteractionHand.MAIN_HAND)) {
            return false;
        }
        this.selection.setPos1(pos);
        this.copyAndAnnounce("Pos 1: ");
        return true;
    }

    public boolean useBlock(
            final Player player,
            final Level level,
            final InteractionHand hand,
            final BlockPos pos) {
        if (!this.isWandClick(player, level, hand)) {
            return false;
        }
        this.selection.setPos2(pos);
        this.copyAndAnnounce("Pos 2: ");
        return true;
    }

    public boolean useItem(final Player player, final Level level, final InteractionHand hand) {
        if (!player.isShiftKeyDown() || !this.isWandClick(player, level, hand) || !isAirClick()) {
            return false;
        }
        this.clearSelection();
        return true;
    }

    private boolean isWandClick(
            final Player player, final Level level, final InteractionHand hand) {
        return level.isClientSide()
                && !player.isSpectator()
                && hand == InteractionHand.MAIN_HAND
                && WandUtil.isWand(player.getMainHandItem(), this.wandMode);
    }

    private static boolean isAirClick() {
        final HitResult hit = Minecraft.getInstance().hitResult;
        return hit == null || hit.getType() == HitResult.Type.MISS;
    }

    private void copyAndAnnounce(final String singleCornerPrefix) {
        final String text = this.selection.clipboardText();
        Minecraft.getInstance().keyboardHandler.setClipboard(text);
        sendMessage((this.selection.hasBothCorners() ? "Copied: " : singleCornerPrefix) + text);
        this.feedback.promptFor(text);
    }

    private static void sendMessage(final String text) {
        final LocalPlayer player = Minecraft.getInstance().player;
        if (player != null) {
            player.sendOverlayMessage(Component.literal(text));
        }
    }
}
