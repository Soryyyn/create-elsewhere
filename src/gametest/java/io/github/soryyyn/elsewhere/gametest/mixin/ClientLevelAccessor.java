package io.github.soryyyn.elsewhere.gametest.mixin;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.attribute.EnvironmentAttributeSystem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Puts other fog and sky settings into a level, as Atmospherics does every tick. */
@Mixin(ClientLevel.class)
public interface ClientLevelAccessor {
    @Accessor("environmentAttributes")
    EnvironmentAttributeSystem create_elsewhere$attributes();

    @Mutable
    @Accessor("environmentAttributes")
    void create_elsewhere$swapAttributes(EnvironmentAttributeSystem attributes);
}
