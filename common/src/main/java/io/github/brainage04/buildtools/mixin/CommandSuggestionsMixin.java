package io.github.brainage04.buildtools.mixin;

import com.mojang.brigadier.context.StringRange;
import com.mojang.brigadier.suggestion.Suggestion;
import com.mojang.brigadier.suggestion.Suggestions;
import io.github.brainage04.buildtools.BuildTools;
import io.github.brainage04.buildtools.feedback.FeedbackHistory;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.CommandSuggestions;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Offers earlier feedback as chat suggestions while a feedback prompt waits for its answer.
 *
 * <p>For text that is not a command, {@code updateCommandInfo} only prepares the player-name
 * suggestions that Tab shows (CommandSuggestions.java:255-256). This replaces them with the
 * feedback completions and shows them as the command suggestions are shown
 * (CommandSuggestions.java:362), with the selected one as ghost text (CommandSuggestions.java:662),
 * so Tab and the arrow keys work as in vanilla.
 */
@Mixin(CommandSuggestions.class)
abstract class CommandSuggestionsMixin {
    @Shadow @Final private Minecraft minecraft;
    @Shadow @Final private Screen screen;
    @Shadow @Final private EditBox input;
    @Shadow @Final private boolean commandsOnly;
    @Shadow private CompletableFuture<Suggestions> pendingSuggestions;
    @Shadow private boolean allowSuggestions;
    @Shadow private boolean keepSuggestions;

    @Shadow
    public abstract void showSuggestions(boolean immediateNarration);

    @Inject(method = "updateCommandInfo", at = @At("TAIL"))
    private void updateCommandInfo$feedbackCompletions(final CallbackInfo ci) {
        // Applying a suggestion edits the text while vanilla keeps the list it has
        // (CommandSuggestions.java:220, 243, 671-677); a rebuilt list would restart Tab cycling.
        if (this.keepSuggestions
                || this.commandsOnly
                || !(this.screen instanceof ChatScreen)
                || this.input.getValue().startsWith("/")) {
            return;
        }
        final String typed = this.input.getValue().substring(0, this.input.getCursorPosition());
        final List<FeedbackHistory.Completion> completions = BuildTools.FEEDBACK.completions(typed);
        if (completions.isEmpty()) {
            return;
        }
        final StringRange range =
                new StringRange(completions.getFirst().replaceFrom(), typed.length());
        final List<Suggestion> suggestions = new ArrayList<>(completions.size());
        for (final FeedbackHistory.Completion completion : completions) {
            suggestions.add(new Suggestion(range, completion.text()));
        }
        this.pendingSuggestions =
                CompletableFuture.completedFuture(new Suggestions(range, suggestions));
        if (this.allowSuggestions && this.minecraft.options.autoSuggestions().get()) {
            this.showSuggestions(false);
        }
    }
}
