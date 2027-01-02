package io.github.brainage04.buildtools.forge.mixin;

import io.github.brainage04.buildtools.BuildTools;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelRenderer.class)
public final class LevelRendererMixin {
    @Inject(
            method = "submitFeatures",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/client/renderer/LevelRenderer;"
                                            + "finalizeGizmoCollection()V"))
    private void submitFeatures$submitSelection(
            final LevelRenderState levelRenderState,
            final SubmitNodeCollector submitNodeCollector,
            final boolean renderBlockOutline,
            final CallbackInfo ci) {
        BuildTools.RENDERER.submit(submitNodeCollector);
    }
}
