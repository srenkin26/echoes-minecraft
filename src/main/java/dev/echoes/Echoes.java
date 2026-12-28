package dev.echoes;

import dev.echoes.bloodstain.BloodstainBlocks;
import dev.echoes.bloodstain.BloodstainService;
import dev.echoes.ghost.GhostManager;
import dev.echoes.ghost.WanderingEchoes;
import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.Identifier;

public final class Echoes implements ModInitializer {
    public static final String MOD_ID = "echoes";

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }

    @Override
    public void onInitialize() {
        BloodstainBlocks.register();
        BloodstainService.register();
        GhostManager.register();
        WanderingEchoes.register();
    }
}
