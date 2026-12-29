package io.github.soryyyn.elsewhere.mixin;

import com.zurrtum.create.content.trains.entity.Carriage;
import com.zurrtum.create.content.trains.entity.CarriageContraptionEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Carriage.DimensionalCarriageEntity.class)
public interface DimensionalCarriageEntityInvoker {
    @Invoker("removeAndSaveEntity")
    void create_elsewhere$removeAndSaveEntity(CarriageContraptionEntity entity, boolean portal);
}
