package dev.echoes.ghost;

import dev.echoes.bloodstain.BloodstainData;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/** Now and then shows an old memory near a player. */
public final class WanderingEchoes {
    private static final int INTERVAL_TICKS = 20 * 60;
    private static final double RADIUS_SQR = 32 * 32;
    private static int ticks;

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (++ticks >= INTERVAL_TICKS) {
                ticks = 0;
                server.getPlayerList().getPlayers().forEach(player -> maybeShow(server, player));
            }
        });
    }

    private static void maybeShow(MinecraftServer server, ServerPlayer player) {
        var level = player.level();
        if (level.getRandom().nextInt(3) != 0) return;
        var nearby = BloodstainData.get(server).all().stream()
                .filter(r -> r.dimension().equals(level.dimension()) && !r.frames().isEmpty()
                        && r.pos().distSqr(player.blockPosition()) < RADIUS_SQR)
                .toList();
        if (nearby.isEmpty()) return;
        var record = nearby.get(level.getRandom().nextInt(nearby.size()));
        GhostManager.play(level, "wander:" + record.pos().asLong(), record.frames(), false);
    }
}
