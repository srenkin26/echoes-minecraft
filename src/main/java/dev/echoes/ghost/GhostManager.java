package dev.echoes.ghost;

import dev.echoes.mixin.ItemDisplayAccessor;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class GhostManager {
    private static final Map<String, Ghost> ACTIVE = new HashMap<>();
    private static final Set<Entity> OWNED = new HashSet<>();
    private static final List<Entity> ORPHANS = new ArrayList<>();
    private static int ticks;

    public static void register() {
        Recorder.register();
        ServerTickEvents.END_SERVER_TICK.register(GhostManager::tick);
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            ACTIVE.values().forEach(Ghost::remove);
            ACTIVE.clear();
            ORPHANS.clear();
            Recorder.clear();
        });
        // Ghost parts saved with a chunk (crash, unload) are removed when they load again.
        ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
            if (entity instanceof Display.ItemDisplay && !OWNED.contains(entity)) {
                var model = entity.getEntityData().get(ItemDisplayAccessor.getDATA_ITEM_STACK_ID())
                        .get(DataComponents.ITEM_MODEL);
                if (model != null && model.getPath().startsWith("ghost_")
                        && model.getNamespace().equals("echoes")) {
                    ORPHANS.add(entity);
                }
            }
        });
    }

    /** Starts a replay unless one with the same id is already running. */
    public static void play(ServerLevel level, String id, List<Frame> frames, boolean fromBloodstain) {
        if (!frames.isEmpty() && !ACTIVE.containsKey(id)) {
            ACTIVE.put(id, new Ghost(level, frames, fromBloodstain ? "ghost_red" : "ghost_white"));
        }
    }

    static void track(Entity entity) {
        OWNED.add(entity);
    }

    static void untrack(Entity entity) {
        OWNED.remove(entity);
    }

    private static void tick(MinecraftServer server) {
        ORPHANS.forEach(Entity::discard);
        ORPHANS.clear();
        if (++ticks % Recorder.TICKS_PER_FRAME != 0) return;
        Recorder.tick(server);
        ACTIVE.values().removeIf(ghost -> {
            if (ghost.step()) return false;
            ghost.remove();
            return true;
        });
    }
}
