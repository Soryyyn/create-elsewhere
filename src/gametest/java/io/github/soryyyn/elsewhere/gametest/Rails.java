package io.github.soryyyn.elsewhere.gametest;

import com.zurrtum.create.Create;
import com.zurrtum.create.content.trains.entity.Train;
import com.zurrtum.create.content.trains.station.StationBlockEntity;
import com.zurrtum.create.content.trains.track.TrackBlock;
import com.zurrtum.create.content.trains.track.TrackShape;
import java.util.UUID;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;

/** A straight track east with a station three blocks north of its start, and the train that is put together there. */
final class Rails {
    private Rails() {
    }

    /** The first bogey of a train belongs on the block over the track, one to the east of {@code start}. */
    static void lay(ClientGameTestContext context, TestServerContext server, BlockPos start, int length) {
        server.runOnServer(s -> {
            for (int x = -4; x <= length; x++)
                s.overworld().setBlockAndUpdate(start.east(x), BuiltInRegistries.BLOCK.getValue(Identifier.parse("create:track")).defaultBlockState()
                    .setValue(TrackBlock.SHAPE, TrackShape.XO));
        });
        context.waitTicks(20);
        server.runCommand("setblock %d %d %d create:track_station{TargetTrack:[I;0,0,3],TargetDirection:1b}".formatted(start.getX(), start.getY(), start.getZ() - 3));
        context.waitTicks(20);
    }

    /** Makes a train of what stands there, and says what is wrong with it, if anything. */
    static String assemble(ServerLevel level, BlockPos start) {
        StationBlockEntity station = (StationBlockEntity) level.getBlockEntity(start.north(3));
        station.enterAssemblyMode(null);
        station.assemble(UUID.randomUUID());
        return station.lastException == null ? "" : station.lastException.component.getString();
    }

    /** Where the first train is along x, NaN without one. */
    static double at() {
        return Create.RAILWAYS.trains.values().stream().findFirst().map(train -> train.carriages.getFirst().leadingBogey().getAnchorPosition().x).orElse(Double.NaN);
    }

    /** Keeps the first train going east that fast for a tick, in blocks a tick: 1.4 is as fast as they get. */
    static void drive(double speed) {
        Train train = Create.RAILWAYS.trains.values().iterator().next();
        train.manualTick = true;
        train.speed = train.targetSpeed = -speed;
    }
}
