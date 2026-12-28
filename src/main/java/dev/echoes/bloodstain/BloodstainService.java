package dev.echoes.bloodstain;

import dev.echoes.ghost.GhostManager;
import dev.echoes.ghost.Recorder;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;

import java.time.Duration;
import java.util.List;

public final class BloodstainService {
    private static final int MAX_PER_PLAYER = 5;
    private static final int MAX_TOTAL = 500;
    private static final long LIFETIME_MS = Duration.ofDays(7).toMillis();
    private static final int SWEEP_INTERVAL_TICKS = 200;

    private static int ticks;

    public static void register() {
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (entity instanceof ServerPlayer player) {
                create(player);
            }
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (++ticks >= SWEEP_INTERVAL_TICKS) {
                ticks = 0;
                sweep(server);
            }
        });
    }

    private static void create(ServerPlayer player) {
        ServerLevel level = player.level();
        var frames = Recorder.take(player);
        BlockPos pos = findSpot(level, player.blockPosition());
        if (pos == null) {
            return; // void or no free surface nearby
        }
        BloodstainData data = BloodstainData.get(level.getServer());
        level.setBlock(pos, BloodstainBlocks.BLOODSTAIN.defaultBlockState(), Block.UPDATE_ALL);
        data.add(new BloodstainRecord(player.getUUID(), player.getGameProfile().name(),
                level.dimension(), pos.immutable(), System.currentTimeMillis(), frames));
        enforceLimits(level.getServer(), data, player);
    }

    /** Looks for free space on a solid surface: the death position, then below, then above. */
    private static BlockPos findSpot(ServerLevel level, BlockPos origin) {
        for (int offset = 0; offset >= -16; offset--) {
            if (isFree(level, origin.above(offset))) return origin.above(offset);
        }
        for (int offset = 1; offset <= 4; offset++) {
            if (isFree(level, origin.above(offset))) return origin.above(offset);
        }
        return null;
    }

    private static boolean isFree(ServerLevel level, BlockPos pos) {
        var state = level.getBlockState(pos);
        return pos.getY() > level.getMinY()
                && state.canBeReplaced()
                && state.getFluidState().isEmpty()
                && BloodstainBlocks.BLOODSTAIN.defaultBlockState().canSurvive(level, pos);
    }

    private static void enforceLimits(MinecraftServer server, BloodstainData data, Player owner) {
        List<BloodstainRecord> own = data.all().stream()
                .filter(r -> r.owner().equals(owner.getUUID())).toList();
        for (int i = 0; i < own.size() - MAX_PER_PLAYER; i++) {
            remove(server, data, own.get(i));
        }
        List<BloodstainRecord> all = data.all();
        for (int i = 0; i < all.size() - MAX_TOTAL; i++) {
            remove(server, data, all.get(i));
        }
    }

    /** The block in an unloaded chunk is left behind and removes itself later (randomTick). */
    private static void remove(MinecraftServer server, BloodstainData data, BloodstainRecord record) {
        ServerLevel level = server.getLevel(record.dimension());
        if (level != null && level.isLoaded(record.pos())
                && level.getBlockState(record.pos()).is(BloodstainBlocks.BLOODSTAIN)) {
            level.removeBlock(record.pos(), false);
        }
        data.removeIf(record::equals);
    }

    private static void sweep(MinecraftServer server) {
        BloodstainData data = BloodstainData.get(server);
        long now = System.currentTimeMillis();
        for (BloodstainRecord record : data.all()) {
            ServerLevel level = server.getLevel(record.dimension());
            boolean destroyed = level != null && level.isLoaded(record.pos())
                    && !level.getBlockState(record.pos()).is(BloodstainBlocks.BLOODSTAIN);
            if (destroyed || now - record.createdAt() > LIFETIME_MS) {
                remove(server, data, record);
            }
        }
    }

    static void inspect(ServerLevel level, BlockPos pos, Player player) {
        BloodstainData.get(level.getServer()).find(level.dimension(), pos).ifPresentOrElse(
                record -> {
                    player.sendOverlayMessage(
                            Component.translatable("echoes.bloodstain.inspect", record.ownerName()));
                    GhostManager.play(level, "stain:" + pos.asLong(), record.frames(), true);
                },
                () -> level.removeBlock(pos, false));
    }
}
