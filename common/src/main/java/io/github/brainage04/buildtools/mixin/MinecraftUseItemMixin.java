package io.github.brainage04.buildtools.mixin;

import io.github.brainage04.buildtools.BuildTools;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Lets the wand take an air click with an empty hand in wand mode. Fabric's item-use event only
 * runs for a non-empty stack, and vanilla skips {@code useItem} for an empty hand, so without this
 * the documented sneak + right-click air clear would not work on Fabric when the hand is empty.
 */
@Mixin(Minecraft.class)
abstract class MinecraftUseItemMixin {
    @Shadow @Nullable public LocalPlayer player;

    // Intercept before the hand loop, after vanilla has checked busy hands and set the cooldown.
    @Inject(
            method = "startUseItem",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/world/InteractionHand;values()[Lnet/minecraft/world/InteractionHand;"),
            cancellable = true)
    private void startUseItem$useWandWithEmptyHand(final CallbackInfo ci) {
        final LocalPlayer player = this.player;
        if (player != null
                && player.getMainHandItem().isEmpty()
                && BuildTools.WAND.useItem(player, player.level(), InteractionHand.MAIN_HAND)) {
            ci.cancel();
        }
    }
}
