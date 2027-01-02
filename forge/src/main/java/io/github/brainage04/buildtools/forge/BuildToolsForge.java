package io.github.brainage04.buildtools.forge;

import io.github.brainage04.buildtools.BuildTools;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;

@Mod(BuildTools.MOD_ID)
public final class BuildToolsForge {
    public BuildToolsForge() {
        if (FMLEnvironment.dist == Dist.CLIENT) {
            BuildToolsForgeClient.init();
        }
    }
}
