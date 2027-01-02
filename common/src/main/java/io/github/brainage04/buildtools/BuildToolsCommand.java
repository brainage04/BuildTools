package io.github.brainage04.buildtools;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;

/** Registers {@code /buildtools wand|deselect|copy|list|undo|clear|mode}. */
public final class BuildToolsCommand {
    /** The subcommands that chat click actions run too. */
    public static final String COPY = "copy";

    public static final String UNDO = "undo";
    public static final String CLEAR = "clear";

    private BuildToolsCommand() {}

    /** The slash command that runs the subcommand, as a chat click action sends it. */
    public static String commandLine(final String subcommand) {
        return "/" + BuildTools.MOD_ID + " " + subcommand;
    }

    public static <S> void register(final CommandDispatcher<S> dispatcher) {
        dispatcher.register(
                LiteralArgumentBuilder.<S>literal(BuildTools.MOD_ID)
                        .then(action("wand", BuildTools.WAND::giveWand))
                        .then(action("deselect", BuildTools.WAND::clearSelection))
                        .then(action(COPY, BuildTools.FEEDBACK::copyAll))
                        .then(action("list", BuildTools.FEEDBACK::list))
                        .then(action(UNDO, BuildTools.FEEDBACK::undo))
                        .then(action(CLEAR, BuildTools.FEEDBACK::clear))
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
