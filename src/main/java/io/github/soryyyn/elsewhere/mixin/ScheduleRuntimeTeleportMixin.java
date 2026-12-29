package io.github.soryyyn.elsewhere.mixin;

import com.zurrtum.create.content.trains.entity.Train;
import com.zurrtum.create.content.trains.schedule.Schedule;
import com.zurrtum.create.content.trains.schedule.ScheduleRuntime;
import io.github.soryyyn.elsewhere.depths.pressure.station.Passages;
import io.github.soryyyn.elsewhere.depths.pressure.station.TeleportInstruction;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A train that has come to an Unstable Station to teleport goes on with its schedule once it stands at the other one. */
@Mixin(ScheduleRuntime.class)
public class ScheduleRuntimeTeleportMixin {
    @Shadow
    Train train;
    @Shadow
    Schedule schedule;
    @Shadow
    public int currentEntry;
    @Shadow
    public ScheduleRuntime.State state;

    @Inject(method = "tickConditions", at = @At("HEAD"), cancellable = true)
    private void create_elsewhere$teleport(Level level, CallbackInfo ci) {
        if (level.getServer() == null || !(schedule.entries.get(currentEntry).instruction instanceof TeleportInstruction to))
            return;
        Passages.Answer answer = Passages.ask(level.getServer(), train, to);
        if (answer == Passages.Answer.GO_ON)
            return;
        if (answer == Passages.Answer.FIND_A_STATION)
            state = ScheduleRuntime.State.PRE_TRANSIT;
        ci.cancel();
    }
}
