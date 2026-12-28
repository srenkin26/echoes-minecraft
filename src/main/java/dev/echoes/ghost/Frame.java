package dev.echoes.ghost;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/** One recorded moment of a player. */
public record Frame(double x, double y, double z, float yaw, float pitch, boolean crouching, boolean attacking) {
    public static final Codec<Frame> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.DOUBLE.fieldOf("x").forGetter(Frame::x),
            Codec.DOUBLE.fieldOf("y").forGetter(Frame::y),
            Codec.DOUBLE.fieldOf("z").forGetter(Frame::z),
            Codec.FLOAT.fieldOf("yaw").forGetter(Frame::yaw),
            Codec.FLOAT.fieldOf("pitch").forGetter(Frame::pitch),
            Codec.BOOL.fieldOf("crouching").forGetter(Frame::crouching),
            Codec.BOOL.fieldOf("attacking").forGetter(Frame::attacking)
    ).apply(i, Frame::new));
}
