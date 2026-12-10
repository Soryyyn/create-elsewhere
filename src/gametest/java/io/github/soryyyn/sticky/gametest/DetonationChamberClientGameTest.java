package io.github.soryyyn.sticky.gametest;

import com.mojang.logging.LogUtils;
import io.github.soryyyn.sticky.detonation.DetonationChamberBlockEntity;
import io.github.soryyyn.sticky.detonation.DetonationChamberInventory;
import io.github.soryyyn.sticky.registry.StickyItems;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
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
import net.minecraft.world.entity.monster.cubemob.SulfurCube;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

/**
 * The Detonation Chamber: a grown sulfur cube goes in from its bucket (a baby is refused), TNT and a batch by hand or
 * by hopper; the cube swallows a TNT, the fuse runs, it blows, and the whole stack is made into its results: ingots
 * into sheets, gravel into sand, stone into gravel, coal blocks into Diamond Dust now and then. Without a cube nothing
 * happens; the blast hurts nothing outside; an empty hand takes the results, an empty bucket the cube, and breaking it
 * lets the cube out alive. Screenshots: the row, a chamber close with its fuse lit, and a film of a fuse and blast.
 */
public class DetonationChamberClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int Y = 200;
    private static final int Y1 = Y + 1;
    /** Iron, gravel, coal blocks; the stone one sits between two hoppers. */
    private static final BlockPos IRON = new BlockPos(3, Y1, 3), GRAVEL = new BlockPos(6, Y1, 3),
        COAL = new BlockPos(9, Y1, 3), STONE = new BlockPos(12, Y1 + 1, 3), EMPTY = new BlockPos(15, Y1, 3);
    private static final int WAIT = DetonationChamberBlockEntity.FUSE + 10;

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
                "fill -2 " + Y1 + " -2 24 " + (Y + 8) + " 14 minecraft:air", "tp @a 9 " + Y1 + " 8"))
                server.runCommand(command);
            context.waitTicks(20);
            List<String> commands = new ArrayList<>(List.of(
                // hoppers: the one above feeds the stone chamber, the one below takes what it made
                setblock(STONE.above(), "minecraft:hopper[facing=down]"),
                setblock(STONE.below(), "minecraft:hopper[facing=down]"),
                // glass round the coal chamber: the blast must leave it be
                setblock(COAL.west(), "minecraft:glass"), setblock(COAL.north(), "minecraft:glass")));
            for (BlockPos chamber : List.of(IRON, GRAVEL, COAL, STONE, EMPTY))
                commands.add(setblock(chamber, "create_sticky:detonation_chamber"));
            commands.forEach(server::runCommand);
            context.waitTicks(5);

            float[] health = new float[1];
            server.runOnServer(s -> {
                ServerPlayer player = player(s);
                health[0] = player.getHealth();
                for (String recipe : List.of("crafting/detonation_chamber", "crafting/diamond_from_dust",
                    "detonating/iron_ingot", "detonating/gravel", "detonating/stone", "detonating/coal_block"))
                    check(s.getRecipeManager().byKey(recipe(recipe)).isPresent(), "the recipe " + recipe + " loads");

                // no cube yet: the batch and TNT go in, but nothing happens
                hold(player, new ItemStack(Items.IRON_INGOT, 64));
                check(use(player, IRON) && player.getMainHandItem().isEmpty(), "64 iron ingots go in by hand");
                hold(player, new ItemStack(Items.TNT, 2));
                check(use(player, IRON) && player.getMainHandItem().isEmpty(), "2 TNT go in by hand");
                hold(player, new ItemStack(Items.STICK, 64));
                use(player, IRON);
                check(player.getMainHandItem().getCount() == 64, "sticks have no blast recipe: they stay in the hand");
                check(chamber(s, IRON).status() == DetonationChamberBlockEntity.Status.NO_CUBE, "no cube, no blast");

                // a baby can't swallow TNT
                hold(player, bucket(-24000));
                use(player, IRON);
                check(!chamber(s, IRON).hasCube() && player.getMainHandItem().is(Items.SULFUR_CUBE_BUCKET),
                    "a baby sulfur cube is refused");
                for (BlockPos pos : List.of(GRAVEL, COAL, STONE, EMPTY)) {
                    hold(player, bucket(0));
                    check(use(player, pos) && chamber(s, pos).hasCube() && player.getMainHandItem().is(Items.BUCKET),
                        "a grown sulfur cube goes in from its bucket at " + pos.toShortString());
                }
                hold(player, new ItemStack(Items.GRAVEL, 64));
                use(player, GRAVEL);
                hold(player, new ItemStack(Items.COAL_BLOCK, 64));
                use(player, COAL);
                hold(player, new ItemStack(Items.TNT, 1));
                use(player, GRAVEL);
                hold(player, new ItemStack(Items.TNT, 1));
                use(player, EMPTY);
                // the stone and its TNT through the hopper above
                Container hopper = (Container) s.overworld().getBlockEntity(STONE.above());
                hopper.setItem(0, new ItemStack(Items.STONE, 8));
                hopper.setItem(1, new ItemStack(Items.TNT, 1));
                hold(player, ItemStack.EMPTY);
            });
            context.waitTicks(100);
            server.runOnServer(s -> check(chamber(s, IRON).inventory.getItem(DetonationChamberInventory.BATCH)
                .getCount() == 64, "without a cube the iron is still there after 5 s"));

            // the cube goes into the iron one: it lights at once
            server.runOnServer(s -> {
                ServerPlayer player = player(s);
                hold(player, bucket(0));
                use(player, IRON);
                hold(player, ItemStack.EMPTY);
            });
            context.waitTicks(3);
            server.runOnServer(s -> {
                DetonationChamberBlockEntity iron = chamber(s, IRON);
                check(iron.status() == DetonationChamberBlockEntity.Status.LIT
                    && iron.inventory.getItem(DetonationChamberInventory.TNT).getCount() == 1,
                    "with a cube in, it swallows one TNT and the fuse is lit: " + iron.status());
                ServerPlayer player = player(s);
                hold(player, new ItemStack(Items.BUCKET));
                use(player, IRON);
                check(iron.hasCube() && player.getMainHandItem().is(Items.BUCKET), "a lit cube can't be taken out");
                hold(player, ItemStack.EMPTY);
            });
            // close on the iron one while its fuse runs
            server.runOnServer(s -> look(player(s), new Vec3(3.5, Y1 - 0.2, 1.4), Vec3.atCenterOf(IRON)));
            context.waitTicks(40);
            context.takeScreenshot("detonation_lit");
            context.waitTicks(WAIT);
            server.runOnServer(s -> {
                DetonationChamberBlockEntity iron = chamber(s, IRON);
                check(count(iron, Items.IRON_INGOT) == 0 && output(iron, item("create:iron_sheet")) == 64,
                    "one blast made all 64 ingots into 64 iron sheets");
                check(iron.hasCube(), "the cube lived through it");
                DetonationChamberBlockEntity gravel = chamber(s, GRAVEL);
                check(output(gravel, Items.SAND) == 64, "64 gravel into 64 sand: " + output(gravel, Items.SAND));
                DetonationChamberBlockEntity coal = chamber(s, COAL);
                check(coal.status() == DetonationChamberBlockEntity.Status.NO_TNT
                    && count(coal, Items.COAL_BLOCK) == 64, "the coal waits for TNT");
                check(chamber(s, EMPTY).status() == DetonationChamberBlockEntity.Status.NOTHING_TO_BLAST
                    && chamber(s, EMPTY).inventory.getItem(DetonationChamberInventory.TNT).getCount() == 1,
                    "with nothing to blast it keeps its TNT");
                check(player(s).getHealth() == health[0], "the blasts hurt nobody standing by");

                // an empty hand takes the sheets
                ServerPlayer player = player(s);
                hold(player, ItemStack.EMPTY);
                use(player, IRON);
                check(player.getInventory().countItem(item("create:iron_sheet")) == 64
                    && output(iron, item("create:iron_sheet")) == 0, "an empty hand took the 64 sheets");
                hold(player, new ItemStack(Items.BUCKET));
                use(player, IRON);
                check(!iron.hasCube() && player.getMainHandItem().is(Items.SULFUR_CUBE_BUCKET),
                    "an empty bucket takes the cube back out");
                hold(player, ItemStack.EMPTY);
            });

            // the film: the coal one, its TNT going in, the fuse, the blast
            server.runOnServer(s -> look(player(s), new Vec3(9.5, Y1 - 0.2, 5.6), Vec3.atCenterOf(COAL)));
            context.waitTicks(10);
            context.takeScreenshot("detonation_row_close");
            server.runOnServer(s -> {
                ServerPlayer player = player(s);
                hold(player, new ItemStack(Items.TNT, 1));
                use(player, COAL);
                hold(player, ItemStack.EMPTY);
            });
            for (int frame = 0; frame < WAIT + 30; frame++) {
                context.takeScreenshot(String.format("detonation_film_%03d", frame));
            }
            server.runOnServer(s -> {
                DetonationChamberBlockEntity coal = chamber(s, COAL);
                int dust = output(coal, StickyItems.DIAMOND_DUST);
                check(count(coal, Items.COAL_BLOCK) == 0 && dust >= 2 && dust <= 30,
                    "64 coal blocks blasted gave " + dust + " Diamond Dust (about one in five)");
                check(s.overworld().getBlockState(COAL.west()).is(net.minecraft.world.level.block.Blocks.GLASS)
                    && s.overworld().getBlockState(COAL.north()).is(net.minecraft.world.level.block.Blocks.GLASS),
                    "the glass next to it is whole");
                Container below = (Container) s.overworld().getBlockEntity(STONE.below());
                int gravel = 0;
                for (int slot = 0; slot < below.getContainerSize(); slot++)
                    if (below.getItem(slot).is(Items.GRAVEL))
                        gravel += below.getItem(slot).getCount();
                check(gravel + output(chamber(s, STONE), Items.GRAVEL) == 8,
                    "the hopper fed it stone and TNT, and the one below took the gravel: " + gravel);
            });

            // the row from the front
            server.runOnServer(s -> look(player(s), new Vec3(9.5, Y1 + 1.5, 8.5), new Vec3(9.5, Y1 + 0.3, 3.5)));
            context.waitTicks(10);
            context.takeScreenshot("detonation_row");

            // broken, the cube hops out alive and the sand drops
            server.runOnServer(s -> s.overworld().destroyBlock(GRAVEL, true, player(s)));
            context.waitTicks(5);
            server.runOnServer(s -> {
                AABB around = new AABB(GRAVEL).inflate(2);
                check(!s.overworld().getEntitiesOfClass(SulfurCube.class, around).isEmpty(),
                    "breaking it let the cube out alive");
                int sand = s.overworld().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, around)
                    .stream().filter(e -> e.getItem().is(Items.SAND)).mapToInt(e -> e.getItem().getCount()).sum();
                check(sand == 64, "and dropped its 64 sand: " + sand);
            });
        }
        if (!failures.isEmpty())
            throw new AssertionError("Detonation Chamber test failed: " + failures);
        LOGGER.info("Detonation Chamber test done");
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

    private static DetonationChamberBlockEntity chamber(MinecraftServer s, BlockPos pos) {
        return (DetonationChamberBlockEntity) s.overworld().getBlockEntity(pos);
    }

    private static int count(DetonationChamberBlockEntity chamber, Item item) {
        ItemStack batch = chamber.inventory.getItem(DetonationChamberInventory.BATCH);
        return batch.is(item) ? batch.getCount() : 0;
    }

    private static int output(DetonationChamberBlockEntity chamber, Item item) {
        int total = 0;
        for (int slot = DetonationChamberInventory.OUTPUT; slot < DetonationChamberInventory.SIZE; slot++)
            if (chamber.inventory.getItem(slot).is(item))
                total += chamber.inventory.getItem(slot).getCount();
        return total;
    }

    private static void hold(ServerPlayer player, ItemStack stack) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
    }

    /** Uses the held item (or the empty hand) on the top of the block at pos, as a click would. */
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
