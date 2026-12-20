package com.brainage04.buildtools.client.wand;

import com.brainage04.buildtools.client.BuildToolsClient;
import com.brainage04.buildtools.client.selection.Selection;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.NotNull;

/**
 * Turns wand clicks into selection changes and clipboard copies.
 *
 * <p>A handled click returns {@link InteractionResult#FAIL}, which stops vanilla from breaking,
 * placing or using anything and sends no packet to the server.
 */
public final class WandHandler {
    private static final Identifier WAND_PHASE =
            Identifier.fromNamespaceAndPath(BuildToolsClient.MOD_ID, "wand");

    private final @NotNull Selection selection;
    private boolean wandMode;

    public WandHandler(final @NotNull Selection selection) {
        this.selection = selection;
    }

    public void register() {
        AttackBlockCallback.EVENT.register(WAND_PHASE, this::onAttackBlock);
        UseBlockCallback.EVENT.register(WAND_PHASE, this::onUseBlock);
        UseItemCallback.EVENT.register(WAND_PHASE, this::onUseItem);
        AttackBlockCallback.EVENT.addPhaseOrdering(WAND_PHASE, Event.DEFAULT_PHASE);
        UseBlockCallback.EVENT.addPhaseOrdering(WAND_PHASE, Event.DEFAULT_PHASE);
        UseItemCallback.EVENT.addPhaseOrdering(WAND_PHASE, Event.DEFAULT_PHASE);
    }

    public void toggleWandMode() {
        this.wandMode = !this.wandMode;
        this.sendMessage(
                this.wandMode
                        ? "Wand mode: ON (an empty hand or a held breeze rod is the wand)"
                        : "Wand mode: OFF");
    }

    public void clearSelection() {
        this.selection.clear();
        this.sendMessage("Selection cleared");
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
            this.sendMessage("The wand item needs Creative mode, use wand mode instead");
            return;
        }
        final int hotbarIndex = player.getInventory().getSelectedSlot();
        final ItemStack wand = WandUtil.createWand();
        player.getInventory().setItem(hotbarIndex, wand);
        gameMode.handleCreativeModeItemAdd(wand, InventoryMenu.USE_ROW_SLOT_START + hotbarIndex);
        this.sendMessage("Gave the BuildTools Wand");
    }

    private boolean isHoldingWand(final @NotNull Player player) {
        return WandUtil.isWand(player.getMainHandItem(), this.wandMode);
    }

    private @NotNull InteractionResult onAttackBlock(
            final @NotNull Player player,
            final @NotNull Level level,
            final @NotNull InteractionHand hand,
            final @NotNull BlockPos pos,
            final @NotNull Direction direction) {
        if (!level.isClientSide() || !this.isHoldingWand(player)) {
            return InteractionResult.PASS;
        }
        this.selection.setPos1(pos);
        this.copyAndAnnounce("Pos 1: ");
        return InteractionResult.FAIL;
    }

    private @NotNull InteractionResult onUseBlock(
            final @NotNull Player player,
            final @NotNull Level level,
            final @NotNull InteractionHand hand,
            final @NotNull BlockHitResult hitResult) {
        if (!level.isClientSide()
                || hand != InteractionHand.MAIN_HAND
                || !this.isHoldingWand(player)) {
            return InteractionResult.PASS;
        }
        this.selection.setPos2(hitResult.getBlockPos());
        this.copyAndAnnounce("Pos 2: ");
        return InteractionResult.FAIL;
    }

    private @NotNull InteractionResult onUseItem(
            final @NotNull Player player,
            final @NotNull Level level,
            final @NotNull InteractionHand hand) {
        if (!level.isClientSide()
                || hand != InteractionHand.MAIN_HAND
                || !player.isShiftKeyDown()
                || !this.isHoldingWand(player)) {
            return InteractionResult.PASS;
        }
        this.clearSelection();
        return InteractionResult.FAIL;
    }

    private void copyAndAnnounce(final @NotNull String singleCornerPrefix) {
        final String text = this.selection.clipboardText();
        if (text == null) {
            return;
        }
        Minecraft.getInstance().keyboardHandler.setClipboard(text);
        final String prefix = this.selection.hasBothCorners() ? "Copied: " : singleCornerPrefix;
        this.sendMessage(prefix + text);
    }

    private void sendMessage(final @NotNull String text) {
        final LocalPlayer player = Minecraft.getInstance().player;
        if (player != null) {
            player.sendOverlayMessage(Component.literal(text));
        }
    }
}
