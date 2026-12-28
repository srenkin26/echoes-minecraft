package dev.echoes.bloodstain;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.echoes.ghost.Frame;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.UUID;

public record BloodstainRecord(UUID owner, String ownerName, ResourceKey<Level> dimension,
                               BlockPos pos, long createdAt, List<Frame> frames) {
    public static final Codec<BloodstainRecord> CODEC = RecordCodecBuilder.create(i -> i.group(
            UUIDUtil.CODEC.fieldOf("owner").forGetter(BloodstainRecord::owner),
            Codec.STRING.fieldOf("owner_name").forGetter(BloodstainRecord::ownerName),
            Level.RESOURCE_KEY_CODEC.fieldOf("dimension").forGetter(BloodstainRecord::dimension),
            BlockPos.CODEC.fieldOf("pos").forGetter(BloodstainRecord::pos),
            Codec.LONG.fieldOf("created_at").forGetter(BloodstainRecord::createdAt),
            Frame.CODEC.listOf().optionalFieldOf("frames", List.of()).forGetter(BloodstainRecord::frames)
    ).apply(i, BloodstainRecord::new));

    public boolean isAt(ResourceKey<Level> otherDimension, BlockPos otherPos) {
        return dimension.equals(otherDimension) && pos.equals(otherPos);
    }
}
