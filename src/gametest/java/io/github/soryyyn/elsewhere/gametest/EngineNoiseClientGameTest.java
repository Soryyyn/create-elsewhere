package io.github.soryyyn.elsewhere.gametest;

import io.github.soryyyn.elsewhere.gametest.HeardSounds.Played;
import io.github.soryyyn.elsewhere.registry.PressureBlocks;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

/** Many Atmospheric Engines side by side thump like one, and one on weak vacuum as loud as one on strong. */
public class EngineNoiseClientGameTest implements FabricClientGameTest {
    private static final BlockPos TANK = new BlockPos(0, -58, 0), WEAK = new BlockPos(80, -58, 0);
    private static final int HIGH = 3, TURNS = 5;
    /** At 64 RPM. */
    private static final double TICKS_A_TURN = 18.75;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (TestFilter.skip(getClass()))
            return;
        try (TestSingleplayerContext singleplayer = context.worldBuilder().create()) {
            // Arrange
            TestServerContext server = singleplayer.getServer();
            server.runOnServer(s -> {
                build(s.overworld());
                s.getCommands().performPrefixedCommand(s.createCommandSourceStack(), "gamemode spectator @a");
                s.getPlayerList().getPlayers().getFirst().teleportTo(s.overworld(), 4.5, TANK.getY(), 0.5, Set.of(), 90, 0, true);
            });
            context.waitTicks(60);
            HeardSounds.CLIENT.clear();
            // Act
            context.waitTicks((int) (TURNS * TICKS_A_TURN));
            // Assert
            List<Played> thumps = HeardSounds.CLIENT.stream().filter(played -> played.sound().toString().equals("create:steam")).toList();
            if (thumps.size() < TURNS - 1 || thumps.size() > TURNS + 1)
                throw new AssertionError(HIGH * 4 + " engines thumped " + thumps.size() + " times in " + TURNS + " turns");
            Vec3 nearest = Vec3.atCenterOf(TANK.offset(1, 1, 0));
            for (Played thump : thumps)
                if (thump.at().distanceTo(nearest) > 1.1)
                    throw new AssertionError("A thump came from " + thump.at() + ", the nearest engine is at " + nearest);

            // Arrange
            server.runOnServer(s -> {
                ServerLevel level = s.overworld();
                level.setBlockAndUpdate(WEAK, PressureBlocks.VACUUM_TANK.defaultBlockState());
                Vacuums.put(level, WEAK, 1, 80);
                level.setBlockAndUpdate(WEAK.east(), PressureBlocks.ATMOSPHERIC_ENGINE.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.EAST));
                s.getPlayerList().getPlayers().getFirst().teleportTo(level, WEAK.getX() + 4.5, WEAK.getY(), 0.5, Set.of(), 90, 0, true);
            });
            context.waitTicks(60);
            HeardSounds.CLIENT.clear();
            // Act
            context.waitTicks((int) (TURNS * TICKS_A_TURN));
            // Assert
            List<Float> strong = volumes(thumps), weak = volumes(HeardSounds.CLIENT.stream().filter(played -> played.sound().toString().equals("create:steam")).toList());
            if (weak.size() != 1 || !weak.equals(strong))
                throw new AssertionError("On vacuum of strength 1 it thumps as loud as on 10: " + weak + ", " + strong);
        }
    }

    private static List<Float> volumes(List<Played> thumps) {
        return thumps.stream().map(Played::volume).distinct().toList();
    }

    private static void build(ServerLevel level) {
        for (int up = 0; up < HIGH; up++) {
            BlockPos at = TANK.above(up);
            level.setBlockAndUpdate(at, PressureBlocks.CREATIVE_VACUUM_TANK.defaultBlockState());
            for (Direction side : Direction.Plane.HORIZONTAL)
                level.setBlockAndUpdate(at.relative(side), PressureBlocks.ATMOSPHERIC_ENGINE.defaultBlockState()
                    .setValue(BlockStateProperties.FACING, side));
        }
    }
}
