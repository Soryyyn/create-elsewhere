package io.github.soryyyn.elsewhere.client.mixin;

import com.zurrtum.create.client.content.contraptions.pulley.AbstractPulleyRenderer;
import io.github.soryyyn.elsewhere.client.depths.SwingView;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(AbstractPulleyRenderer.PulleyRenderState.class)
public abstract class PulleyRenderStateSwingMixin implements SwingView.Leaning {
    @Unique private Vec3 create_elsewhere$lean = Vec3.ZERO;

    @Override
    public Vec3 create_elsewhere$lean() {
        return create_elsewhere$lean;
    }

    @Override
    public void create_elsewhere$lean(Vec3 lean) {
        create_elsewhere$lean = lean;
    }
}
