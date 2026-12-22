package io.github.soryyyn.elsewhere.depths.pressure;

import com.zurrtum.create.api.behaviour.movement.MovementBehaviour;
import com.zurrtum.create.content.contraptions.behaviour.MovementContext;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureBlockInfo;

/**
 * A Void Lung on a contraption fills and strains where the contraption takes it. What it holds stays in its block's data, so it is
 * there when the contraption is put down. When it implodes, {@link Strain} takes it off, after the contraption has ticked its blocks.
 */
public class LungMovement extends MovementBehaviour {
    static final String IMPLODES = "Implodes";

    @Override
    public void tick(MovementContext context) {
        CompoundTag saved = context.blockEntityData;
        if (!(context.world instanceof ServerLevel level) || context.position == null || saved == null
            || context.data.getBooleanOr(IMPLODES, false))
            return;
        Lung lung = Lung.of(saved);
        boolean implodes = lung.tick(level, context.position);
        lung.into(saved);
        if (implodes) {
            context.data.putBoolean(IMPLODES, true);
            return;
        }
        if (lung.shown(context.state) != context.state) {
            context.state = lung.shown(context.state);
            context.contraption.entity.setBlock(context.localPos, new StructureBlockInfo(context.localPos, context.state, saved));
        }
    }
}
