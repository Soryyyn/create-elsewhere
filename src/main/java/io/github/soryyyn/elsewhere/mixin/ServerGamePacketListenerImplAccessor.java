package io.github.soryyyn.elsewhere.mixin;

import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ServerGamePacketListenerImpl.class)
public interface ServerGamePacketListenerImplAccessor {
    @Accessor("aboveGroundTickCount")
    void create_elsewhere$setAboveGroundTickCount(int ticks);

    @Accessor("aboveGroundVehicleTickCount")
    void create_elsewhere$setAboveGroundVehicleTickCount(int ticks);
}
