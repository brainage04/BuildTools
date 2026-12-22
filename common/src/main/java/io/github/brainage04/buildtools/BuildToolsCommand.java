package io.github.brainage04.buildtools;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;

/** Registers {@code /buildtools wand|clear|mode}. */
public final class BuildToolsCommand {
    private BuildToolsCommand() {}

    public static <S> void register(final CommandDispatcher<S> dispatcher) {
        dispatcher.register(
                LiteralArgumentBuilder.<S>literal(BuildTools.MOD_ID)
                        .then(action("wand", BuildTools.WAND::giveWand))
                        .then(action("clear", BuildTools.WAND::clearSelection))
                        .then(action("mode", BuildTools.WAND::toggleWandMode)));
    }

    private static <S> LiteralArgumentBuilder<S> action(final String name, final Runnable action) {
        return LiteralArgumentBuilder.<S>literal(name)
                .executes(
                        context -> {
                            action.run();
                            return 1;
                        });
    }
}
