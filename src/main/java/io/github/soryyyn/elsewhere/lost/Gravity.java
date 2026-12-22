package io.github.soryyyn.elsewhere.lost;

import com.zurrtum.create.content.contraptions.behaviour.MovementContext;
import java.util.Collection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** How much things weigh in front of Gravity Inverters. */
public final class Gravity {
    static final Fields<Field> FIELDS = new Fields<>();

    public record Field(AABB box, double weight) {
    }

    private Gravity() {
    }

    public static Collection<Field> in(Level level) {
        return FIELDS.in(level);
    }

    /** 1: as everywhere, 0: weightless, below 0: things fall up. Fields that overlap add up. */
    public static double weight(Level level, Vec3 at) {
        double weight = 1;
        for (Field field : in(level))
            if (field.box.contains(at))
                weight += field.weight - 1;
        return weight;
    }

    public static double weight(Entity entity) {
        return weight(entity.level(), entity.getBoundingBox().getCenter());
    }

    /** The block that a falling block at this place would fall to: itself if it is weightless. */
    public static BlockPos below(Level level, BlockPos pos) {
        double weight = weight(level, Vec3.atCenterOf(pos));
        return weight > 0 ? pos.below() : weight < 0 ? pos.above() : pos;
    }

    public static final class Movement extends LostMachineMovement {
        public Movement() {
            super("Speed");
        }

        @Override
        void work(MovementContext context, BlockPos at, Direction facing, float speed) {
            AABB box = LostMachineBlockEntity.from(at, facing, 0, GravityInverterBlockEntity.DEEP, GravityInverterBlockEntity.SIDE);
            FIELDS.tell(context.world, key(context), new Field(box, GravityInverterBlockEntity.weight(speed)));
        }
    }
}
