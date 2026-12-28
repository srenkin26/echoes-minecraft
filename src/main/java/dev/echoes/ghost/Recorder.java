package dev.echoes.ghost;

import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.Level;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Keeps the last few seconds of every online player in memory. */
public final class Recorder {
    public static final int TICKS_PER_FRAME = 2;
    private static final int MAX_FRAMES = 100; // 10 seconds

    private static final class Track {
        ResourceKey<Level> dimension;
        final ArrayDeque<Frame> frames = new ArrayDeque<>();
    }

    private static final Map<UUID, Track> TRACKS = new HashMap<>();
    private static final Set<UUID> ATTACKED = new HashSet<>();

    static void register() {
        AttackBlockCallback.EVENT.register((player, level, hand, pos, direction) -> {
            if (!level.isClientSide()) ATTACKED.add(player.getUUID());
            return InteractionResult.PASS;
        });
        AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            if (!level.isClientSide()) ATTACKED.add(player.getUUID());
            return InteractionResult.PASS;
        });
    }

    static void tick(MinecraftServer server) {
        Set<UUID> online = new HashSet<>();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            online.add(player.getUUID());
            if (player.isAlive() && !player.isSpectator()) sample(player);
        }
        TRACKS.keySet().retainAll(online);
        ATTACKED.clear();
    }

    private static void sample(ServerPlayer player) {
        Track track = TRACKS.computeIfAbsent(player.getUUID(), id -> new Track());
        Frame last = track.frames.peekLast();
        boolean jumped = last != null && player.distanceToSqr(last.x(), last.y(), last.z()) > 64;
        if (track.dimension != player.level().dimension() || jumped) {
            track.frames.clear();
            track.dimension = player.level().dimension();
        }
        track.frames.addLast(new Frame(player.getX(), player.getY(), player.getZ(), player.getYRot(),
                player.getXRot(), player.isCrouching(), ATTACKED.contains(player.getUUID())));
        if (track.frames.size() > MAX_FRAMES) track.frames.removeFirst();
    }

    /** Returns the recording of a player who has just died and starts a new one. */
    public static List<Frame> take(ServerPlayer player) {
        sample(player);
        return new ArrayList<>(TRACKS.remove(player.getUUID()).frames);
    }

    static void clear() {
        TRACKS.clear();
        ATTACKED.clear();
    }
}
