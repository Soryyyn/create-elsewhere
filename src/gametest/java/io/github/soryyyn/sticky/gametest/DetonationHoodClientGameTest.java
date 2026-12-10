package io.github.soryyyn.sticky.gametest;

import com.mojang.logging.LogUtils;
import com.zurrtum.create.content.kinetics.motor.CreativeMotorBlockEntity;
import com.zurrtum.create.content.processing.basin.BasinBlockEntity;
import io.github.soryyyn.sticky.detonation.DetonationHoodBlockEntity;
import io.github.soryyyn.sticky.registry.StickyItems;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.cubemob.SulfurCube;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

/**
 * The Detonation Hood over a basin: a grown sulfur cube goes into its bell from its bucket (a baby is refused); with
 * TNT and a batch in the basin and the shaft turning, the bell comes down, the cube swallows one TNT, the fuse runs
 * and it blows, and up to a stack in the basin goes through its recipe at once: ingots into sheets, gravel into sand,
 * stone into gravel, coal blocks into Diamond Dust now and then. Without a cube or without rotation nothing happens;
 * the blast hurts nothing outside; an empty bucket takes the cube back out, and breaking the hood lets it out alive.
 * Screenshots: the row, a hood close with its bell down and the fuse lit, and a film of a whole blast.
 */
public class DetonationHoodClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int Y = 200;
    private static final int Y1 = Y + 1;
    /** The basins; each hood is two blocks over its basin, its motor north of it. STILL has no motor. */
    private static final BlockPos IRON = new BlockPos(3, Y1, 3), GRAVEL = new BlockPos(7, Y1, 3),
        COAL = new BlockPos(11, Y1, 3), STONE = new BlockPos(15, Y1, 3), STILL = new BlockPos(19, Y1, 3);
    private static final int RPM = 64;
    /** A whole go at 64 RPM: the bell down (20 ticks), the fuse (80), the bell up (20), and some slack. */
    private static final int CYCLE = 20 + DetonationHoodBlockEntity.FUSE + 20 + 15;

    private final List<String> failures = new ArrayList<>();

    @Override
    public void runTest(ClientGameTestContext context) {
        if (TestFilter.skip(getClass()))
            return;
        try (TestSingleplayerContext singleplayer = context.worldBuilder().setUseConsistentSettings(true).create()) {
            TestServerContext server = singleplayer.getServer();
            context.runOnClient(mc -> {
                if (!mc.gui.hud.isHidden())
                    mc.gui.hud.toggle();
            });
            for (String command : List.of(
                "gamerule advance_time false", "gamerule advance_weather false", "gamerule spawn_mobs false",
                "weather clear", "time set 6000", "gamemode survival @a",
                // the floor first, then the player on it: falling there would kill them
                "fill -2 " + (Y - 1) + " -2 24 " + Y + " 14 minecraft:smooth_stone",
                "fill -2 " + Y1 + " -2 24 " + (Y + 8) + " 14 minecraft:air", "tp @a 11 " + Y1 + " 9"))
                server.runCommand(command);
            context.waitTicks(20);
            List<String> commands = new ArrayList<>();
            for (BlockPos basin : List.of(IRON, GRAVEL, COAL, STONE, STILL)) {
                commands.add(setblock(basin, "create:basin"));
                commands.add(setblock(hood(basin), "create_sticky:detonation_hood[axis=z]"));
                if (!basin.equals(STILL))
                    commands.add(setblock(hood(basin).north(), "create:creative_motor[facing=south]"));
            }
            // a hopper feeds the stone basin from the side; glass by the coal basin must stay whole
            commands.add(setblock(STONE.east(), "minecraft:hopper[facing=west]"));
            commands.add(setblock(COAL.west(), "minecraft:glass"));
            commands.add(setblock(COAL.south(), "minecraft:glass"));
            commands.forEach(server::runCommand);
            context.waitTicks(3);
            server.runOnServer(s -> {
                for (BlockPos basin : List.of(IRON, GRAVEL, COAL, STONE))
                    ((CreativeMotorBlockEntity) s.overworld().getBlockEntity(hood(basin).north())).generatedSpeed
                        .setValue(RPM);
            });
            context.waitTicks(10);

            float[] health = new float[1];
            server.runOnServer(s -> {
                ServerPlayer player = player(s);
                health[0] = player.getHealth();
                for (String recipe : List.of("crafting/detonation_hood", "crafting/diamond_from_dust",
                    "detonating/iron_ingot", "detonating/gravel", "detonating/stone", "detonating/cobblestone",
                    "detonating/coal_block"))
                    check(s.getRecipeManager().byKey(recipe(recipe)).isPresent(), "the recipe " + recipe + " loads");
                check(hood(s, IRON).getSpeed() != 0, "the motor turns the hood: " + hood(s, IRON).getSpeed());
                check(hood(s, IRON).status() == DetonationHoodBlockEntity.Status.NO_CUBE, "no cube yet");

                // no cube yet: iron and TNT in the basin, nothing happens
                fill(s, IRON, new ItemStack(Items.IRON_INGOT, 64));
                fill(s, IRON, new ItemStack(Items.TNT, 2));
                // a baby can't swallow TNT
                hold(player, bucket(-24000));
                use(player, hood(IRON));
                check(!hood(s, IRON).hasCube() && player.getMainHandItem().is(Items.SULFUR_CUBE_BUCKET),
                    "a baby sulfur cube is refused");
                for (BlockPos basin : List.of(GRAVEL, COAL, STONE, STILL)) {
                    hold(player, bucket(0));
                    check(use(player, hood(basin)) && hood(s, basin).hasCube()
                        && player.getMainHandItem().is(Items.BUCKET),
                        "a grown sulfur cube goes into the bell from its bucket at " + basin.toShortString());
                }
                hold(player, ItemStack.EMPTY);
                fill(s, GRAVEL, new ItemStack(Items.GRAVEL, 64));
                fill(s, GRAVEL, new ItemStack(Items.TNT, 1));
                fill(s, COAL, new ItemStack(Items.COAL_BLOCK, 64));
                fill(s, STILL, new ItemStack(Items.GRAVEL, 16));
                fill(s, STILL, new ItemStack(Items.TNT, 1));
                // the stone and its TNT through the hopper at the side
                Container hopper = (Container) s.overworld().getBlockEntity(STONE.east());
                hopper.setItem(0, new ItemStack(Items.STONE, 8));
                hopper.setItem(1, new ItemStack(Items.TNT, 1));
            });
            context.waitTicks(60);
            server.runOnServer(s -> {
                check(input(s, IRON, Items.IRON_INGOT) == 64 && hood(s, IRON).phase()
                    == DetonationHoodBlockEntity.Phase.IDLE, "without a cube the iron is still there after 3 s");
                check(hood(s, STILL).status() == DetonationHoodBlockEntity.Status.STOPPED,
                    "without rotation it waits: " + hood(s, STILL).status());
                check(hood(s, COAL).status() == DetonationHoodBlockEntity.Status.NO_TNT,
                    "the coal waits for TNT: " + hood(s, COAL).status());
                // the cube goes into the iron one: the bell comes down
                ServerPlayer player = player(s);
                hold(player, bucket(0));
                use(player, hood(IRON));
                hold(player, ItemStack.EMPTY);
            });
            context.waitTicks(30);
            server.runOnServer(s -> {
                DetonationHoodBlockEntity iron = hood(s, IRON);
                check(iron.phase() == DetonationHoodBlockEntity.Phase.LIT && input(s, IRON, Items.TNT) == 1,
                    "the bell came down and the cube swallowed one TNT: " + iron.phase());
                ServerPlayer player = player(s);
                hold(player, new ItemStack(Items.BUCKET));
                use(player, hood(IRON));
                check(iron.hasCube() && player.getMainHandItem().is(Items.BUCKET),
                    "the cube can't be taken out while the bell is down");
                hold(player, ItemStack.EMPTY);
                look(player, new Vec3(3.5, Y1 + 0.2, 0.9), new Vec3(3.5, Y1 + 1.2, 3.5));
            });
            context.waitTicks(20);
            context.takeScreenshot("detonation_hood_lit");
            context.waitTicks(CYCLE);
            server.runOnServer(s -> {
                check(input(s, IRON, Items.IRON_INGOT) == 0 && output(s, IRON, item("create:iron_sheet")) == 64,
                    "one blast made all 64 ingots into 64 iron sheets: " + output(s, IRON, item("create:iron_sheet")));
                check(hood(s, IRON).hasCube() && hood(s, IRON).phase() == DetonationHoodBlockEntity.Phase.IDLE,
                    "the cube lived through it and the bell is back up");
                check(input(s, IRON, Items.TNT) == 1, "with nothing left to blast the last TNT stays in the basin");
                check(output(s, GRAVEL, Items.SAND) == 64, "64 gravel into 64 sand: " + output(s, GRAVEL, Items.SAND));
                check(input(s, STILL, Items.GRAVEL) == 16 && input(s, STILL, Items.TNT) == 1,
                    "the hood that isn't turned did nothing");
                check(player(s).getHealth() == health[0], "the blasts hurt nobody standing by");
                ServerPlayer player = player(s);
                hold(player, new ItemStack(Items.BUCKET));
                use(player, hood(IRON));
                check(!hood(s, IRON).hasCube() && player.getMainHandItem().is(Items.SULFUR_CUBE_BUCKET),
                    "an empty bucket takes the cube back out");
                hold(player, ItemStack.EMPTY);
                look(player, new Vec3(11.5, Y1 + 0.3, 7.2), new Vec3(11.5, Y1 + 1.2, 3.5));
            });

            // the film: the coal one gets its TNT, the bell comes down, the fuse, the blast, the bell goes up
            context.waitTicks(10);
            server.runOnServer(s -> fill(s, COAL, new ItemStack(Items.TNT, 1)));
            for (int frame = 0; frame < CYCLE; frame++)
                context.takeScreenshot(String.format("detonation_hood_film_%03d", frame));
            context.waitTicks(10);
            server.runOnServer(s -> {
                int dust = output(s, COAL, StickyItems.DIAMOND_DUST);
                check(input(s, COAL, Items.COAL_BLOCK) == 0 && dust >= 2 && dust <= 30,
                    "64 coal blocks blasted gave " + dust + " Diamond Dust (about one in five)");
                check(s.overworld().getBlockState(COAL.west()).is(Blocks.GLASS)
                    && s.overworld().getBlockState(COAL.south()).is(Blocks.GLASS), "the glass next to it is whole");
                check(output(s, STONE, Items.GRAVEL) == 8,
                    "the hopper fed the basin stone and TNT, and it made 8 gravel: " + output(s, STONE, Items.GRAVEL));
                look(player(s), new Vec3(11.5, Y1 + 2.2, 11.5), new Vec3(11.5, Y1 + 1, 3.5));
            });
            context.waitTicks(10);
            context.takeScreenshot("detonation_hood_row");

            // broken, the hood lets its cube out alive
            server.runOnServer(s -> s.overworld().destroyBlock(hood(GRAVEL), true, player(s)));
            context.waitTicks(5);
            server.runOnServer(s -> {
                AABB around = new AABB(hood(GRAVEL)).inflate(3);
                check(!s.overworld().getEntitiesOfClass(SulfurCube.class, around).isEmpty(),
                    "breaking the hood let the cube out alive");
                check(s.overworld().getEntitiesOfClass(ItemEntity.class, around).stream()
                    .anyMatch(e -> e.getItem().is(StickyItems.DETONATION_HOOD)), "and the hood dropped");
            });
        }
        if (!failures.isEmpty())
            throw new AssertionError("Detonation Hood test failed: " + failures);
        LOGGER.info("Detonation Hood test done");
    }

    private static BlockPos hood(BlockPos basin) {
        return basin.above(2);
    }

    private static DetonationHoodBlockEntity hood(MinecraftServer s, BlockPos basin) {
        return (DetonationHoodBlockEntity) s.overworld().getBlockEntity(hood(basin));
    }

    private static BasinBlockEntity basin(MinecraftServer s, BlockPos basin) {
        return (BasinBlockEntity) s.overworld().getBlockEntity(basin);
    }

    /** Puts a stack into a basin from above, as a funnel or chute would. */
    private void fill(MinecraftServer s, BlockPos basin, ItemStack stack) {
        Storage<ItemVariant> storage = ItemStorage.SIDED.find(s.overworld(), basin, Direction.UP);
        long moved = 0;
        if (storage != null)
            try (Transaction transaction = Transaction.openOuter()) {
                moved = storage.insert(ItemVariant.of(stack), stack.getCount(), transaction);
                transaction.commit();
            }
        check(moved == stack.getCount(), "the basin took " + stack.getCount() + " " + stack.getItem() + ": " + moved);
    }

    private static int input(MinecraftServer s, BlockPos basin, Item item) {
        return count(basin(s, basin), item, 0, 9);
    }

    private static int output(MinecraftServer s, BlockPos basin, Item item) {
        return count(basin(s, basin), item, 9, 18);
    }

    private static int count(BasinBlockEntity basin, Item item, int from, int to) {
        int total = 0;
        for (int slot = from; slot < to; slot++)
            if (basin.itemCapability.getItem(slot).is(item))
                total += basin.itemCapability.getItem(slot).getCount();
        return total;
    }

    private static ItemStack bucket(int age) {
        ItemStack bucket = new ItemStack(Items.SULFUR_CUBE_BUCKET);
        CompoundTag tag = new CompoundTag();
        tag.putInt("age", age);
        bucket.set(DataComponents.BUCKET_ENTITY_DATA, CustomData.of(tag));
        return bucket;
    }

    private static Item item(String id) {
        return BuiltInRegistries.ITEM.getValue(Identifier.parse(id));
    }

    private static void hold(ServerPlayer player, ItemStack stack) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
    }

    /** Uses the held item on the top of the block at pos, as a click would. */
    private static boolean use(ServerPlayer player, BlockPos pos) {
        ServerLevel level = player.level();
        Vec3 at = Vec3.atCenterOf(pos).add(0, 0.5, 0);
        return player.gameMode.useItemOn(player, level, player.getMainHandItem(), InteractionHand.MAIN_HAND,
            new BlockHitResult(at, Direction.UP, pos, false)).consumesAction();
    }

    private static ResourceKey<net.minecraft.world.item.crafting.Recipe<?>> recipe(String path) {
        return ResourceKey.create(Registries.RECIPE, Identifier.fromNamespaceAndPath("create_sticky", path));
    }

    private static String setblock(BlockPos pos, String block) {
        return "setblock " + pos.getX() + " " + pos.getY() + " " + pos.getZ() + " " + block;
    }

    private static ServerPlayer player(MinecraftServer server) {
        return server.getPlayerList().getPlayers().getFirst();
    }

    private static void look(ServerPlayer player, Vec3 feet, Vec3 target) {
        Vec3 eye = feet.add(0, player.getEyeHeight(), 0);
        Vec3 d = target.subtract(eye);
        float yaw = (float) (Math.atan2(-d.x, d.z) * 180 / Math.PI);
        float pitch = (float) (-Math.atan2(d.y, d.horizontalDistance()) * 180 / Math.PI);
        player.getAbilities().mayfly = true;
        player.getAbilities().flying = true;
        player.onUpdateAbilities();
        player.teleportTo(player.level(), feet.x, feet.y, feet.z, Set.of(), yaw, pitch, true);
    }

    private void check(boolean ok, String what) {
        if (ok)
            LOGGER.info("ok: {}", what);
        else {
            LOGGER.error("FAILED: {}", what);
            failures.add(what);
        }
    }
}
