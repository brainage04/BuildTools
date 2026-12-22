package io.github.brainage04.buildtools;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;

/** Runs the showcase film, which checks everything it shows. */
@SuppressWarnings("UnstableApiUsage") // Fabric's client GameTest API is experimental
public final class BuildToolsClientGameTest implements FabricClientGameTest {
    @Override
    public void runTest(final ClientGameTestContext context) {
        BuildToolsShowcase.run(context);
    }
}
