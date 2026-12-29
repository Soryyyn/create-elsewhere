package io.github.soryyyn.elsewhere.gametest;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.logging.LogUtils;
import com.zurrtum.create.AllBlocks;
import com.zurrtum.create.client.flywheel.api.backend.BackendManager;
import com.zurrtum.create.content.kinetics.belt.item.BeltConnectorItem;
import io.github.soryyyn.elsewhere.depths.pressure.Held;
import io.github.soryyyn.elsewhere.depths.pressure.voidport.VoidportBlockEntity;
import io.github.soryyyn.elsewhere.registry.ElsewhereDataComponents;
import io.github.soryyyn.elsewhere.registry.ElsewhereItems;
import io.github.soryyyn.elsewhere.registry.PressureMachines;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ARGB;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

/**
 * Our machines can be placed where the Create machine they follow can, and nowhere else. A Destabilizer goes one block above a Basin or a belt,
 * never right on a Basin, and no Basin goes right under it; on a block its hood is not black. A Voidport goes only on a level belt, and
 * drops with all it has when the belt is broken.
 */
public class PlacingClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final BlockPos BASE = new BlockPos(60, 160, 60), LOOKS = BASE.north(20);
    /** Where the hood of the Destabilizer on stone is in the pictures. */
    private static final int HOOD_X = 335, HOOD_Y = 438, HOOD_WIDE = 60, HOOD_TALL = 5;
    /** A hood in its own light is at 53 to 60 there, one in the light of the block it hangs in at 6. */
    private static final int DARK = 40;

    private final List<String> failures = new ArrayList<>();

    @Override
    public void runTest(ClientGameTestContext context) {
        if (TestFilter.skip(getClass()))
            return;
        try (TestSingleplayerContext singleplayer = context.worldBuilder().setUseConsistentSettings(true).create()) {
            TestServerContext server = singleplayer.getServer();
            for (String command : List.of("gamerule advance_time false", "gamerule advance_weather false", "gamerule spawn_mobs false",
                "gamemode spectator @a", "time set noon", "forceload add 40 30 90 90"))
                server.runCommand(command);
            context.waitTicks(20);
            destabilizer(server);
            voidport(server);
            beltGoes(context, server);
            onABlock(context, server);
        }
        if (!failures.isEmpty())
            throw new AssertionError("Placing test failed: " + failures);
    }

    private void destabilizer(TestServerContext server) {
        // Arrange
        BlockPos basin = BASE, belt = BASE.east(4), hung = BASE.offset(10, 1, 0);
        server.runOnServer(s -> {
            ServerLevel level = s.overworld();
            level.setBlockAndUpdate(basin, AllBlocks.BASIN.defaultBlockState());
            level.setBlockAndUpdate(basin.offset(1, 1, 0), Blocks.STONE.defaultBlockState());
            belt(level, belt, belt.east(2));
            level.setBlockAndUpdate(hung, PressureMachines.DESTABILIZER.defaultBlockState());
            level.setBlockAndUpdate(hung.offset(1, -1, 0), Blocks.STONE.defaultBlockState());
        });

        // Act
        server.runOnServer(s -> {
            click(s, PressureMachines.DESTABILIZER, basin.offset(1, 1, 0), Direction.WEST);
            click(s, PressureMachines.DESTABILIZER, belt.east(), Direction.UP);
            click(s, AllBlocks.BASIN, hung.offset(1, -1, 0), Direction.WEST);
        });

        // Assert
        check(server.computeOnServer(s -> s.overworld().getBlockState(basin.above()).isAir()), "a Destabilizer does not go right on a Basin");
        check(server.computeOnServer(s -> s.overworld().getBlockState(belt.offset(1, 2, 0)).is(PressureMachines.DESTABILIZER)), "over a belt it leaves the gap for its hood");
        check(server.computeOnServer(s -> s.overworld().getBlockState(hung.below()).isAir()), "a Basin does not go right under it");
    }

    private void voidport(TestServerContext server) {
        // Arrange
        BlockPos level = BASE.south(6), slope = BASE.offset(6, 0, 6), stone = BASE.offset(14, 0, 6);
        server.runOnServer(s -> {
            belt(s.overworld(), level, level.east(2));
            belt(s.overworld(), slope, slope.offset(3, 3, 0));
            s.overworld().setBlockAndUpdate(stone, Blocks.STONE.defaultBlockState());
        });

        // Act
        server.runOnServer(s -> {
            click(s, PressureMachines.VOIDPORT, level.east(), Direction.UP);
            click(s, PressureMachines.VOIDPORT, slope.offset(1, 1, 0), Direction.UP);
            click(s, PressureMachines.VOIDPORT, stone, Direction.UP);
        });

        // Assert
        BlockState placed = server.computeOnServer(s -> s.overworld().getBlockState(level.offset(1, 1, 0)));
        check(placed.is(PressureMachines.VOIDPORT) && placed.getValue(BlockStateProperties.HORIZONTAL_AXIS) == Direction.Axis.X, "a Voidport goes on a level belt, along it: " + placed);
        check(server.computeOnServer(s -> s.overworld().getBlockState(slope.offset(1, 1, 0)).is(AllBlocks.BELT)), "there is a sloped belt to click");
        check(server.computeOnServer(s -> s.overworld().getBlockState(slope.offset(1, 2, 0)).isAir()), "not on a sloped one");
        check(server.computeOnServer(s -> s.overworld().getBlockState(stone.above()).isAir()), "nor on stone");
    }

    private void beltGoes(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        BlockPos start = BASE.south(12), at = start.offset(1, 1, 0);
        server.runOnServer(s -> {
            ServerLevel level = s.overworld();
            belt(level, start, start.east(2));
            level.setBlockAndUpdate(at, PressureMachines.VOIDPORT.defaultBlockState());
            VoidportBlockEntity voidport = (VoidportBlockEntity) level.getBlockEntity(at);
            voidport.fill(Held.BOTTOM, 4, false);
            voidport.matter().setItem(0, new ItemStack(ElsewhereItems.STABILIZED_MATTER, 3));
        });
        context.waitTicks(5);
        boolean stood = server.computeOnServer(s -> s.overworld().getBlockState(at).is(PressureMachines.VOIDPORT));

        // Act
        server.runOnServer(s -> s.overworld().destroyBlock(start, false));
        context.waitTicks(5);

        // Assert
        List<ItemStack> drops = server.computeOnServer(s -> s.overworld().getEntitiesOfClass(ItemEntity.class, new AABB(at).inflate(3, 80, 3)).stream().map(item -> item.getItem().copy()).toList());
        check(stood, "a Voidport stands on its belt");
        check(server.computeOnServer(s -> s.overworld().getBlockState(at).isAir()), "it goes with the belt");
        check(drops.stream().filter(drop -> drop.is(PressureMachines.VOIDPORT.asItem()) && drop.has(ElsewhereDataComponents.STORED_VACUUM)).count() == 1, "it drops with its vacuum: " + drops);
        check(drops.stream().filter(drop -> drop.is(ElsewhereItems.STABILIZED_MATTER)).mapToInt(ItemStack::getCount).sum() == 3, "and so does its matter: " + drops);
    }

    /** A Destabilizer and a Mechanical Mixer on stone, and both over a Basin. */
    private void onABlock(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runOnServer(s -> {
            ServerLevel level = s.overworld();
            for (BlockPos floor : BlockPos.betweenClosed(LOOKS.offset(-4, -1, -4), LOOKS.offset(10, -1, 6)))
                level.setBlock(floor, Blocks.SMOOTH_STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
            for (int x : new int[] {4, 6})
                level.setBlockAndUpdate(LOOKS.east(x), AllBlocks.BASIN.defaultBlockState());
            for (int x : new int[] {2, 6})
                level.setBlockAndUpdate(LOOKS.offset(x, x == 6 ? 2 : 0, 0), AllBlocks.MECHANICAL_MIXER.defaultBlockState());
            for (int x : new int[] {0, 4})
                level.setBlockAndUpdate(LOOKS.offset(x, x == 4 ? 2 : 0, 0), PressureMachines.DESTABILIZER.defaultBlockState());
            s.getPlayerList().getPlayers().getFirst().teleportTo(level, LOOKS.getX() + 3.5, LOOKS.getY() + 0.3, LOOKS.getZ() + 5.5, Set.of(), 180, 12, true);
        });
        context.waitTicks(60);

        // Act
        int first = hood(context, "placing_flywheel");
        context.runOnClient(mc -> mc.player.connection.sendCommand("flywheel backend flywheel:off"));
        context.waitTicks(20);
        int plain = hood(context, "placing_plain");

        // Assert
        check(!BackendManager.isBackendOn(), "the block entity renderers draw the last one");
        check(first > DARK, "on a block the hood is not dark: " + first);
        check(plain > DARK, "nor without Flywheel: " + plain);
    }

    /** Takes the picture and says how bright the hood on stone is in it, from 0 to 255. */
    private static int hood(ClientGameTestContext context, String name) {
        long all = 0;
        try (InputStream file = Files.newInputStream(context.takeScreenshot(TestScreenshotOptions.of(name).withSize(1280, 720).disableCounterPrefix()));
            NativeImage picture = NativeImage.read(file)) {
            for (int x = 0; x < HOOD_WIDE; x++)
                for (int y = 0; y < HOOD_TALL; y++)
                    all += ARGB.green(picture.getPixel(HOOD_X + x, HOOD_Y + y));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return (int) (all / (HOOD_WIDE * HOOD_TALL));
    }

    private static void belt(ServerLevel level, BlockPos from, BlockPos to) {
        for (BlockPos end : List.of(from, to))
            level.setBlockAndUpdate(end, AllBlocks.SHAFT.defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.Z));
        BeltConnectorItem.createBelts(level, from, to);
    }

    /** A player clicks that side of the block at {@code at} with one in hand. */
    private static void click(MinecraftServer server, ItemLike item, BlockPos at, Direction side) {
        ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
        player.setGameMode(GameType.CREATIVE);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item));
        Vec3 hit = Vec3.atCenterOf(at).add(Vec3.atLowerCornerOf(side.getUnitVec3i()).scale(0.5));
        player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(hit, side, at, false)));
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.setGameMode(GameType.SPECTATOR);
    }

    private void check(boolean ok, String what) {
        LOGGER.info("{}: {}", ok ? "ok" : "FAILED", what);
        if (!ok)
            failures.add(what);
    }
}
