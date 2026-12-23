package io.github.soryyyn.elsewhere.gametest;

import com.mojang.logging.LogUtils;
import com.zurrtum.create.content.contraptions.AbstractContraptionEntity;
import com.zurrtum.create.content.contraptions.behaviour.MovementContext;
import com.zurrtum.create.content.contraptions.pulley.PulleyBlockEntity;
import com.zurrtum.create.content.kinetics.motor.CreativeMotorBlockEntity;
import io.github.soryyyn.elsewhere.depths.CrystalRopeItem;
import io.github.soryyyn.elsewhere.depths.pressure.Pressure;
import io.github.soryyyn.elsewhere.depths.pressure.AtmosphericEngineBlockEntity;
import io.github.soryyyn.elsewhere.depths.pressure.PressureHolder;
import io.github.soryyyn.elsewhere.depths.pressure.VoidLungBlock;
import io.github.soryyyn.elsewhere.depths.pressure.VoidLungBlockEntity;
import io.github.soryyyn.elsewhere.registry.DepthsItems;
import io.github.soryyyn.elsewhere.registry.ElsewhereDataComponents;
import io.github.soryyyn.elsewhere.registry.PressureBlocks;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureBlockInfo;
import org.apache.commons.lang3.tuple.MutablePair;
import org.slf4j.Logger;

/** A Void Lung fills and strains in the void, eases off above it, implodes, and runs an Atmospheric Engine. */
public class VoidLungClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    /** Deep in the Event Horizon, at a pressure of about 9.4, and above the void at the same place. */
    private static final BlockPos DEEP = new BlockPos(3000, -480, 0), ABOVE = new BlockPos(3000, 10, 0), PULLEY = new BlockPos(3020, -440, 0);

    private final List<String> failures = new ArrayList<>();

    @Override
    public void runTest(ClientGameTestContext context) {
        if (TestFilter.skip(getClass()))
            return;
        try (TestSingleplayerContext singleplayer = context.worldBuilder().setUseConsistentSettings(true).create()) {
            TestServerContext server = singleplayer.getServer();
            for (String command : List.of("gamerule advance_time false", "gamerule advance_weather false", "gamerule spawn_mobs false",
                "gamemode spectator @a"))
                server.runCommand(command);
            server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().teleportTo(s.getLevel(Level.END), DEEP.getX() + 10.5, -455,
                DEEP.getZ() + 12.5, Set.of(), 0, 0, true));
            context.waitTicks(60);
            placed(context, server);
            engine(context, server);
            hanging(context, server);
            looks(context, server);
        }
        if (!failures.isEmpty())
            throw new AssertionError("Void lung test failed: " + failures);
    }

    private void placed(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runOnServer(s -> {
            ServerLevel end = s.getLevel(Level.END);
            lung(end, DEEP, 0, 0);
            lung(end, DEEP.west(2), 9.3F, 0);
            end.setBlockAndUpdate(DEEP.west(4), PressureBlocks.VOID_LUNG.defaultBlockState());
            ((PressureHolder) end.getBlockEntity(DEEP.west(4))).fill(10, 1, false);
            lung(end, DEEP.east(2), 0, 0.99F);
            end.setBlockAndUpdate(DEEP.east(3).below(), Blocks.STONE.defaultBlockState());
            end.setBlockAndUpdate(DEEP.east(3), Blocks.WATER.defaultBlockState());
            lung(end, ABOVE, 0, 0);
            lung(end, ABOVE.east(2), 0, 0.5F);
        });

        // Act
        context.waitTicks(100);

        // Assert
        float deep = server.computeOnServer(s -> lung(s.getLevel(Level.END), DEEP).pressure());
        float strained = server.computeOnServer(s -> lung(s.getLevel(Level.END), DEEP).strain());
        check(deep > 1.2F && deep < 2F, "in the void a lung empties, to about -1.5 atm in 5 seconds near the bottom: " + deep);
        check(strained > 0.06F && strained < 0.1F, "and strains: " + strained);
        List<Integer> strengths = server.computeOnServer(s -> ((PressureHolder) s.getLevel(Level.END).getBlockEntity(DEEP.west(4))).held().strengths());
        check(strengths.equals(List.of(94)), "what a lung brought down from higher up pulls as hard as the void there too: " + strengths);
        float most = server.computeOnServer(s -> lung(s.getLevel(Level.END), DEEP.west(2)).pressure());
        float there = server.computeOnServer(s -> Pressure.at(s.getLevel(Level.END), DEEP.getY()));
        check(Math.abs(most - there) < 0.01F, "until it pulls as hard as the void where it hangs, -9.4 atm at y -480: " + most);
        check(server.computeOnServer(s -> s.getLevel(Level.END).getBlockState(DEEP.east(2)).isAir()), "a lung strained to the end implodes and is gone");
        check(server.computeOnServer(s -> s.getLevel(Level.END).getBlockState(DEEP.east(3)).is(Blocks.FROSTED_ICE)),
            "and the water beside it freezes");
        float above = server.computeOnServer(s -> lung(s.getLevel(Level.END), ABOVE).pressure());
        check(above == 0, "above the void a lung does not fill: " + above);
        float eased = server.computeOnServer(s -> lung(s.getLevel(Level.END), ABOVE.east(2)).strain());
        check(eased > 0.38F && eased < 0.45F, "above the void its strain eases off, all of it in a minute: " + eased);
        List<ItemStack> drops = server.computeOnServer(s -> Block.getDrops(s.getLevel(Level.END).getBlockState(DEEP), s.getLevel(Level.END), DEEP,
            s.getLevel(Level.END).getBlockEntity(DEEP)));
        float kept = drops.isEmpty() ? -1 : drops.getFirst().getOrDefault(ElsewhereDataComponents.LUNG_PRESSURE, 0F);
        check(Math.abs(kept - deep) < 0.01F, "mined, it keeps its pressure: " + kept);
    }

    private void engine(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        BlockPos weak = ABOVE.east(10), strong = weak.south(3), between = weak.south(6), faint = weak.south(9);
        server.runOnServer(s -> {
            ServerLevel end = s.getLevel(Level.END);
            lung(end, weak.west(), 1, 0);
            lung(end, strong.west(), 6.6F, 0);
            lung(end, between.west(), 6.2F, 0);
            lung(end, faint.west(), 0.8F, 0);
            for (BlockPos engine : List.of(weak, strong, between, faint))
                end.setBlockAndUpdate(engine, PressureBlocks.ATMOSPHERIC_ENGINE.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.EAST));
        });

        // Act
        context.waitTicks(40);

        // Assert
        float speed = server.computeOnServer(s -> ((AtmosphericEngineBlockEntity) s.getLevel(Level.END).getBlockEntity(weak)).getSpeed());
        float left = server.computeOnServer(s -> lung(s.getLevel(Level.END), weak.west()).pressure());
        check(speed == AtmosphericEngineBlockEntity.SPEED, "an engine on a lung at -1 atm turns at 64 RPM: " + speed);
        check(left < 0.95F && left > 0.92F, "and lets air into it, -1 atm in 30 seconds: " + left);
        int[] strengths = server.computeOnServer(s -> List.of(weak, strong, between).stream()
            .mapToInt(at -> ((AtmosphericEngineBlockEntity) s.getLevel(Level.END).getBlockEntity(at)).strength()).toArray());
        check(Arrays.equals(strengths, new int[] {1, 7, 6}), "it is as strong as its lung's gauge shows: -1 atm 1, -6.5 atm 7, -6.1 atm 6: "
            + Arrays.toString(strengths));
        float capacity = server.computeOnServer(s -> ((AtmosphericEngineBlockEntity) s.getLevel(Level.END).getBlockEntity(strong)).calculateAddedStressCapacity());
        check(capacity == 16 * 7, "and gives 16 SU an RPM for each: " + capacity);
        float still = server.computeOnServer(s -> ((AtmosphericEngineBlockEntity) s.getLevel(Level.END).getBlockEntity(faint)).getSpeed());
        check(still == 0, "it does not start on a lung under a whole atm, -0.8: " + still);
        check(server.computeOnServer(s -> s.getLevel(Level.END).getBlockState(strong.west()).getValue(VoidLungBlock.ATM)) == 7,
            "a lung's gauge shows its atm: " + server.computeOnServer(s -> s.getLevel(Level.END).getBlockState(strong.west()).getValue(VoidLungBlock.ATM)));
    }

    private void hanging(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runOnServer(s -> {
            ServerLevel end = s.getLevel(Level.END);
            end.setBlockAndUpdate(PULLEY, block("create:rope_pulley").defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_AXIS, Direction.Axis.X));
            ((CrystalRopeItem.Holder) end.getBlockEntity(PULLEY)).create_elsewhere$rope(new ItemStack(DepthsItems.UMBRITE_ROPE));
            lung(end, PULLEY.below(), 0.7F, 0);
            turn(end, -64);
        });

        // Act
        context.waitTicks(80);
        server.runOnServer(s -> turn(s.getLevel(Level.END), -8));
        context.waitTicks(80);

        // Assert
        float filled = server.computeOnServer(s -> hung(s.getLevel(Level.END)) == null ? -1 : hung(s.getLevel(Level.END)).nbt().getFloatOr("Pressure", -1));
        check(filled > 2F, "on a rope pulley in the void a lung empties too: " + filled);
        int shown = context.computeOnClient(mc -> hung(mc.level) == null ? -1 : hung(mc.level).state().getValue(VoidLungBlock.ATM));
        check(shown >= 2, "and the contraption shows its atm, on the client too: " + shown);

        // Act
        server.runOnServer(s -> {
            for (MutablePair<StructureBlockInfo, MovementContext> actor : contraption(s.getLevel(Level.END)).getContraption().getActors())
                if (actor.right.blockEntityData != null)
                    actor.right.blockEntityData.putFloat("Strain", 0.995F);
        });
        context.waitTicks(40);

        // Assert
        boolean gone = server.computeOnServer(s -> contraption(s.getLevel(Level.END)) != null
            && !contraption(s.getLevel(Level.END)).getContraption().getBlocks().get(BlockPos.ZERO).state().is(PressureBlocks.VOID_LUNG));
        check(gone, "a lung on a contraption that is strained to the end implodes, and the contraption still hangs");
        server.runOnServer(s -> turn(s.getLevel(Level.END), 0));
    }

    private void looks(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        BlockPos row = ABOVE.east(20).above(110);
        server.runOnServer(s -> {
            ServerLevel end = s.getLevel(Level.END);
            for (int i = 0; i <= 4; i++) {
                lung(end, row.east(i * 2), i * 2.5F, 0);
                end.setBlockAndUpdate(row.east(i * 2).south(2).above(), Blocks.LIGHT.defaultBlockState());
            }
            end.setBlockAndUpdate(row.east(10), PressureBlocks.ATMOSPHERIC_ENGINE.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.SOUTH));
            end.setBlockAndUpdate(row.east(10).south(2).above(), Blocks.LIGHT.defaultBlockState());
        });

        // Act & Assert
        for (int shot = 0; shot < 2; shot++) {
            double x = shot == 0 ? 5.5 : 5, z = shot == 0 ? 5.5 : 2.8, y = shot == 0 ? 1.8 : -1;
            float pitch = shot == 0 ? 14 : 4;
            server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().teleportTo(s.getLevel(Level.END), row.getX() + x, row.getY() + y,
                row.getZ() + z, Set.of(), 180, pitch, true));
            context.waitTicks(30);
            context.takeScreenshot(TestScreenshotOptions.of(shot == 0 ? "void_lungs" : "void_lungs_near").withSize(1280, 720)
                .disableCounterPrefix());
        }
    }

    private static void lung(ServerLevel end, BlockPos at, float pressure, float strain) {
        end.setBlockAndUpdate(at, PressureBlocks.VOID_LUNG.defaultBlockState());
        ItemStack carried = new ItemStack(PressureBlocks.VOID_LUNG);
        carried.set(ElsewhereDataComponents.LUNG_PRESSURE, pressure);
        carried.set(ElsewhereDataComponents.LUNG_STRAIN, strain);
        end.getBlockEntity(at).applyComponentsFromItemStack(carried);
    }

    private static VoidLungBlockEntity lung(Level level, BlockPos at) {
        return (VoidLungBlockEntity) level.getBlockEntity(at);
    }

    private static void turn(ServerLevel end, int rpm) {
        BlockPos motor = PULLEY.east();
        if (!end.getBlockState(motor).is(block("create:creative_motor")))
            end.setBlockAndUpdate(motor, block("create:creative_motor").defaultBlockState().setValue(BlockStateProperties.FACING, Direction.WEST));
        ((CreativeMotorBlockEntity) end.getBlockEntity(motor)).generatedSpeed.setValue(rpm);
    }

    private static AbstractContraptionEntity contraption(Level level) {
        if (!(level.getBlockEntity(PULLEY) instanceof PulleyBlockEntity rope))
            return null;
        Entity entity = rope.getAttachedContraption();
        return entity instanceof AbstractContraptionEntity hanging && !hanging.isRemoved() ? hanging : null;
    }

    /** The lung on the rope. */
    private static StructureBlockInfo hung(Level level) {
        AbstractContraptionEntity hanging = contraption(level);
        return hanging == null ? null : hanging.getContraption().getBlocks().get(BlockPos.ZERO);
    }

    private static Block block(String id) {
        return BuiltInRegistries.BLOCK.getValue(Identifier.parse(id));
    }

    private void check(boolean ok, String what) {
        LOGGER.info("{}: {}", ok ? "ok" : "FAILED", what);
        if (!ok)
            failures.add(what);
    }
}
