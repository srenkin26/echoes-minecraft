package dev.echoes.ghost;

import dev.echoes.Echoes;
import dev.echoes.mixin.DisplayAccessor;
import dev.echoes.mixin.ItemDisplayAccessor;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/** A translucent silhouette built from six item displays. */
final class Ghost {
    private static final int FULL_BRIGHT = 12 << 4 | 12 << 20;

    /** Pivot point, size and direction from the pivot (1 = up, -1 = down). */
    private enum Part {
        HEAD(0, 1.40F, 0.47F, 0.47F, 0.47F, 1),
        BODY(0, 0.70F, 0.47F, 0.70F, 0.23F, 1),
        RIGHT_ARM(-0.35F, 1.38F, 0.22F, 0.70F, 0.22F, -1),
        LEFT_ARM(0.35F, 1.38F, 0.22F, 0.70F, 0.22F, -1),
        RIGHT_LEG(-0.12F, 0.70F, 0.23F, 0.70F, 0.23F, -1),
        LEFT_LEG(0.12F, 0.70F, 0.23F, 0.70F, 0.23F, -1);

        final float x, y, width, height, depth;
        final int direction;

        Part(float x, float y, float width, float height, float depth, int direction) {
            this.x = x;
            this.y = y;
            this.width = width;
            this.height = height;
            this.depth = depth;
            this.direction = direction;
        }
    }

    private final ServerLevel level;
    private final List<Frame> frames;
    private final List<Display.ItemDisplay> displays = new ArrayList<>();
    private int index;
    private float walk;

    Ghost(ServerLevel level, List<Frame> frames, String model) {
        this.level = level;
        this.frames = frames;
        for (Part part : Part.values()) {
            var display = new Display.ItemDisplay(EntityTypes.ITEM_DISPLAY, level);
            var stack = new ItemStack(Items.PAPER);
            stack.set(DataComponents.ITEM_MODEL, Echoes.id(model));
            var data = display.getEntityData();
            data.set(ItemDisplayAccessor.getDATA_ITEM_STACK_ID(), stack);
            data.set(DisplayAccessor.getDATA_SCALE_ID(), new Vector3f(part.width, part.height, part.depth));
            data.set(DisplayAccessor.getDATA_BRIGHTNESS_OVERRIDE_ID(), FULL_BRIGHT);
            data.set(DisplayAccessor.getDATA_POS_ROT_INTERPOLATION_DURATION_ID(), Recorder.TICKS_PER_FRAME);
            data.set(DisplayAccessor.getDATA_TRANSFORMATION_INTERPOLATION_DURATION_ID(), Recorder.TICKS_PER_FRAME);
            displays.add(display);
        }
        pose(frames.getFirst(), 0);
        for (var display : displays) {
            GhostManager.track(display);
            level.addFreshEntity(display);
        }
    }

    /** Plays the next frame. Returns false when the recording is over. */
    boolean step() {
        if (++index >= frames.size()) return false;
        Frame now = frames.get(index);
        Frame before = frames.get(index - 1);
        float distance = (float) Math.hypot(now.x() - before.x(), now.z() - before.z());
        walk += distance * 4;
        pose(now, (float) Math.sin(walk) * Math.min(1, distance * 3));
        return true;
    }

    private void pose(Frame frame, float swing) {
        float drop = frame.crouching() ? 0.18F : 0;
        float lean = frame.crouching() ? 0.45F : 0;
        for (Part part : Part.values()) {
            float angle = switch (part) {
                case HEAD -> (float) Math.toRadians(frame.pitch());
                case BODY -> lean;
                case RIGHT_ARM -> frame.attacking() ? -1.5F : swing;
                case LEFT_ARM, RIGHT_LEG -> -swing;
                case LEFT_LEG -> swing;
            };
            var rotation = new Quaternionf().rotateX(angle);
            // the box is centred on its origin, so move its centre around the pivot
            var offset = rotation.transform(new Vector3f(0, part.direction * part.height / 2, 0));
            boolean upperBody = part != Part.RIGHT_LEG && part != Part.LEFT_LEG;
            offset.add(part.x, part.y - (upperBody ? drop : 0), 0);
            if (part == Part.HEAD) offset.add(0, 0, frame.crouching() ? 0.28F : 0);

            var display = displays.get(part.ordinal());
            display.setPos(frame.x(), frame.y(), frame.z());
            display.setYRot(frame.yaw());
            var data = display.getEntityData();
            data.set(DisplayAccessor.getDATA_TRANSLATION_ID(), offset);
            data.set(DisplayAccessor.getDATA_LEFT_ROTATION_ID(), rotation);
            data.set(DisplayAccessor.getDATA_TRANSFORMATION_INTERPOLATION_START_DELTA_TICKS_ID(), 0, true);
        }
    }

    void remove() {
        for (var display : displays) {
            GhostManager.untrack(display);
            display.discard();
        }
    }
}
