package io.github.soryyyn.sticky.honey;

import com.zurrtum.create.infrastructure.fluids.FlowableFluid;
import com.zurrtum.create.infrastructure.fluids.FluidBlock;
import com.zurrtum.create.infrastructure.fluids.FluidEntry;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.InsideBlockEffectType;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import org.jspecify.annotations.Nullable;

/**
 * A Create fluid that burns like lava: like {@link FluidEntry}'s still and flowing fluids, except that what is in it is set on
 * fire and hurt as in lava instead of put out as in water (Create's fluids are water underneath). With the fluid in
 * the lava tag and a {@link LavaFluidBlock}, it is lava but for its looks.
 */
public class LavaFluidEntry {
    public final FlowableFluid flowing = new Flowing();
    public final FlowableFluid still = new Still();
    public @Nullable BucketItem bucket;
    public @Nullable FluidBlock block;

    private abstract class Burning extends FlowableFluid {
        @Override
        public Item getBucket() {
            return bucket != null ? bucket : Items.AIR;
        }

        @Override
        public boolean isSame(Fluid fluid) {
            return fluid == still || fluid == flowing;
        }

        @Override
        public BlockState createLegacyBlock(FluidState state) {
            return block == null ? Blocks.AIR.defaultBlockState()
                : block.defaultBlockState().setValue(LiquidBlock.LEVEL, getLegacyLevel(state));
        }

        /** As lava does: thaws, sets on fire, then hurts. */
        @Override
        protected void entityInside(Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effects) {
            effects.apply(InsideBlockEffectType.CLEAR_FREEZE);
            effects.apply(InsideBlockEffectType.LAVA_IGNITE);
            effects.runAfter(InsideBlockEffectType.LAVA_IGNITE, Entity::lavaHurt);
        }

        @Override
        public Optional<SoundEvent> getPickupSound() {
            return Optional.of(SoundEvents.BUCKET_FILL_LAVA);
        }
    }

    private class Flowing extends Burning {
        @Override
        public Fluid getFlowing() {
            return this;
        }

        @Override
        public Fluid getSource() {
            return still;
        }

        @Override
        protected void createFluidStateDefinition(StateDefinition.Builder<Fluid, FluidState> builder) {
            super.createFluidStateDefinition(builder);
            builder.add(LEVEL);
        }

        @Override
        public int getAmount(FluidState state) {
            return state.getValue(LEVEL);
        }

        @Override
        public boolean isSource(FluidState state) {
            return false;
        }
    }

    private class Still extends Burning {
        @Override
        public Fluid getFlowing() {
            return flowing;
        }

        @Override
        public Fluid getSource() {
            return this;
        }

        @Override
        public int getAmount(FluidState state) {
            return 8;
        }

        @Override
        public boolean isSource(FluidState state) {
            return true;
        }
    }
}
