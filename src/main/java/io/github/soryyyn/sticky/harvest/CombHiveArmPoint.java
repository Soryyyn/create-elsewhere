package io.github.soryyyn.sticky.harvest;

import com.zurrtum.create.api.registry.CreateRegistries;
import com.zurrtum.create.content.kinetics.mechanicalArm.ArmBlockEntity;
import com.zurrtum.create.content.kinetics.mechanicalArm.ArmInteractionPoint;
import com.zurrtum.create.content.kinetics.mechanicalArm.ArmInteractionPointType;
import io.github.soryyyn.sticky.CreateSticky;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.world.Container;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** A Mechanical Arm puts empty combs into a Comb Hive and takes the capped ones out, like it does at a composter. */
public final class CombHiveArmPoint extends ArmInteractionPoint {
    public static final ArmInteractionPointType TYPE = new ArmInteractionPointType() {
        @Override
        public boolean canCreatePoint(Level level, BlockPos pos, BlockState state) {
            return state.getBlock() instanceof CombHiveBlock;
        }

        @Override
        public ArmInteractionPoint createPoint(Level level, BlockPos pos, BlockState state) {
            return new CombHiveArmPoint(this, level, pos, state);
        }
    };

    private CombHiveArmPoint(ArmInteractionPointType type, Level level, BlockPos pos, BlockState state) {
        super(type, level, pos, state);
    }

    public static void register() {
        Registry.register(CreateRegistries.ARM_INTERACTION_POINT_TYPE, CreateSticky.asResource("comb_hive"), TYPE);
    }

    @Override
    protected Vec3 getInteractionPositionVector() {
        return Vec3.atLowerCornerOf(pos).add(0.5, 1, 0.5);
    }

    @Override
    protected @Nullable Container getHandler(ArmBlockEntity arm) {
        return new CombHiveContainer(level, pos);
    }
}
