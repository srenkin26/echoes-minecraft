package dev.echoes.bloodstain;

import com.mojang.serialization.Codec;
import dev.echoes.Echoes;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

/** Server-side storage for all dimensions, saved with the overworld. Ordered oldest first. */
public final class BloodstainData extends SavedData {
    private static final Codec<BloodstainData> CODEC = BloodstainRecord.CODEC.listOf()
            .xmap(BloodstainData::new, data -> data.records);
    private static final SavedDataType<BloodstainData> TYPE =
            new SavedDataType<>(Echoes.id("bloodstains"), BloodstainData::new, CODEC, null);

    private final List<BloodstainRecord> records;

    private BloodstainData() {
        this(List.of());
    }

    private BloodstainData(List<BloodstainRecord> loaded) {
        records = new ArrayList<>(loaded);
    }

    public static BloodstainData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(TYPE);
    }

    public Optional<BloodstainRecord> find(ResourceKey<Level> dimension, BlockPos pos) {
        return records.stream().filter(r -> r.isAt(dimension, pos)).findFirst();
    }

    public List<BloodstainRecord> all() {
        return List.copyOf(records);
    }

    public void add(BloodstainRecord record) {
        records.removeIf(r -> r.isAt(record.dimension(), record.pos()));
        records.add(record);
        setDirty();
    }

    public void removeIf(Predicate<BloodstainRecord> condition) {
        if (records.removeIf(condition)) {
            setDirty();
        }
    }
}
