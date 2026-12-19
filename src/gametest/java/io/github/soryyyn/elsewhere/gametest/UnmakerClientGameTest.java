package io.github.soryyyn.elsewhere.gametest;

import com.mojang.logging.LogUtils;
import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.content.kinetics.belt.BeltBlockEntity;
import com.zurrtum.create.content.kinetics.belt.behaviour.DirectBeltInputBehaviour;
import com.zurrtum.create.content.kinetics.belt.item.BeltConnectorItem;
import com.zurrtum.create.content.kinetics.belt.transport.TransportedItemStack;
import com.zurrtum.create.content.kinetics.motor.CreativeMotorBlockEntity;
import com.zurrtum.create.content.logistics.depot.DepotBlockEntity;
import com.zurrtum.create.foundation.item.ItemHelper;
import io.github.soryyyn.elsewhere.ElsewhereConfig;
import io.github.soryyyn.elsewhere.registry.ElsewhereBlocks;
import io.github.soryyyn.elsewhere.registry.ElsewhereItems;
import io.github.soryyyn.elsewhere.registry.EndBlocks;
import io.github.soryyyn.elsewhere.unmaker.UnmakerBlockEntity;
import io.github.soryyyn.elsewhere.unmaker.UnmakerBlockEntity.Status;
import io.github.soryyyn.elsewhere.unmaker.Unmaking;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import org.slf4j.Logger;

/**
 * The Unmaker takes an item off the depot or the belt under it and lets its parts rise into the chest above. It takes apart what one
 * recipe makes one of, and nothing else. A damaged item gives fewer parts. Without rotation, Gloam or room it waits and
 * loses nothing. An Upwell hands what it carries up on to the block at its top, an Unmaker too.
 */
public class UnmakerClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final BlockPos UNMAKER = new BlockPos(0, 151, 0), CHEST = UNMAKER.above(), UPWELL = new BlockPos(8, 150, 0);

    private final List<String> failures = new ArrayList<>();

    @Override
    public void runTest(ClientGameTestContext context) {
        if (TestFilter.skip(getClass()))
            return;
        try (TestSingleplayerContext singleplayer = context.worldBuilder().setUseConsistentSettings(true).create()) {
            TestServerContext server = singleplayer.getServer();
            for (String command : List.of("gamerule spawn_mobs false", "gamerule advance_time false", "time set 6000", "gamemode creative @a",
                "fill -6 149 -6 14 149 6 create_elsewhere:fallstone", "setblock 0 150 0 create:depot",
                "setblock 0 151 0 create_elsewhere:unmaker[axis=x]", "setblock -1 151 0 create:creative_motor[facing=east]",
                "setblock 0 152 0 minecraft:chest[facing=south]"))
                server.runCommand(command);
            context.runOnClient(mc -> mc.gui.hud.toggle());
            server.runOnServer(s -> {
                player(s).teleportTo(s.overworld(), 1.4, 151, 2.6, Set.of(), 152, 18, true);
                knows();
                wears();
            });
            turn(server, 0);
            waits(context, server);
            takesApart(context, server);
            blocks(context, server);
            rises(context, server);
            belt(context, server);
            upwell(context, server);
            context.runOnClient(mc -> mc.gui.hud.toggle());
        }
        if (!failures.isEmpty())
            throw new AssertionError("Unmaker test failed: " + failures);
        LOGGER.info("Unmaker test passed");
    }

    private void knows() {
        // Act
        Unmaking unmaking = Unmaking.onServer();

        // Assert
        Map<Item, List<ItemStack>> all = unmaking.all();
        LOGGER.info("{} items come apart", all.size());
        all.forEach((item, parts) -> LOGGER.info("unmade {}: {}", BuiltInRegistries.ITEM.getKey(item), parts.stream()
            .map(part -> part.getCount() + " " + BuiltInRegistries.ITEM.getKey(part.getItem())).collect(Collectors.joining(", "))));
        check(counts(unmaking.partsOf(Items.DIAMOND_CHESTPLATE)).equals(Map.of(Items.DIAMOND, 8)), "a diamond chestplate is 8 diamonds");
        check(all.values().stream().flatMap(List::stream).allMatch(part -> part.getItem().getCraftingRemainder() == null),
            "nothing gives a part that crafting gives back, like a bucket");
        check(unmaking.partsOf(ElsewhereItems.UNMAKER).size() == 5, "an Unmaker comes apart too: " + unmaking.partsOf(ElsewhereItems.UNMAKER));
        for (Item item : List.of(Items.IRON_INGOT, Items.STICK, Items.OAK_PLANKS, Items.TORCH, Items.NETHERITE_INGOT, Items.APPLE,
            ElsewhereItems.GLOAM_GULLET, EndBlocks.UPWELL.asItem()))
            check(unmaking.partsOf(item).isEmpty(), item + " has several recipes, makes several or none: " + unmaking.partsOf(item));
        ItemStack box = new ItemStack(Items.CHEST), named = new ItemStack(Items.DIAMOND_CHESTPLATE);
        box.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(new ItemStack(Items.DIAMOND))));
        named.set(DataComponents.CUSTOM_NAME, Component.literal("Old"));
        check(unmaking.canUnmake(new ItemStack(Items.CHEST)) && !unmaking.canUnmake(box), "a chest with contents stays whole");
        check(unmaking.canUnmake(named), "a named chestplate doesn't");
    }

    private void wears() {
        // Arrange
        ItemStack worn = new ItemStack(Items.DIAMOND_CHESTPLATE);
        worn.setDamageValue(worn.getMaxDamage() * 3 / 4);
        RandomSource random = RandomSource.create(5);

        // Act
        double left = 0;
        for (int i = 0; i < 500; i++)
            left += Unmaking.onServer().unmake(worn, random).stream().mapToInt(ItemStack::getCount).sum();

        // Assert
        check(Math.abs(left / 500 - 2) < 0.2, "with a quarter of its durability it gives " + left / 500 + " of 8 diamonds");
    }

    private void waits(ClientGameTestContext context, TestServerContext server) {
        // Act
        server.runOnServer(s -> depot(s).setHeldItem(new TransportedItemStack(new ItemStack(Items.STICK, 8))));
        context.waitTicks(5);

        // Assert
        check(server.computeOnServer(s -> unmaker(s).input().stack().isEmpty() && depot(s).getHeldItem() != null),
            "sticks stay on the depot");

        // Act
        server.runOnServer(s -> depot(s).setHeldItem(new TransportedItemStack(new ItemStack(Items.DIAMOND_CHESTPLATE))));
        context.waitTicks(5);

        // Assert
        check(server.computeOnServer(s -> unmaker(s).input().stack().is(Items.DIAMOND_CHESTPLATE) && depot(s).getHeldItem() == null),
            "it takes the chestplate off the depot");
        expect(server, Status.NOT_TURNING);
        turn(server, 256);
        context.waitTicks(5);
        expect(server, Status.NO_GLOAM);
    }

    private void takesApart(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        turn(server, 16);
        server.runOnServer(s -> unmaker(s).tank().fill(1000));

        // Act
        context.waitTicks(130);
        context.takeScreenshot("unmaker_half");
        context.waitTicks(130);
        context.takeScreenshot("unmaker_nearly");
        turn(server, 256);
        context.waitTicks(12);

        // Assert
        check(server.computeOnServer(s -> inChest(s).equals(Map.of(Items.DIAMOND, 8))), "8 diamonds are in the chest above");
        check(server.computeOnServer(s -> unmaker(s).tank().millibuckets()) == 1000 - ElsewhereConfig.UNMAKER_MB, "it used "
            + ElsewhereConfig.UNMAKER_MB + " mB");
        expect(server, Status.EMPTY);

        // Act
        server.runOnServer(s -> unmaker(s).input().insertExist(new ItemStack(Items.IRON_BLOCK, 5)));
        context.waitTicks(5 * ElsewhereConfig.UNMAKER_TICKS + 5);

        // Assert
        check(server.computeOnServer(s -> inChest(s).get(Items.IRON_INGOT)) == 45, "5 blocks of iron took 5 seconds at 256 RPM");
    }

    private void blocks(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runOnServer(s -> {
            Container chest = chest(s);
            for (int i = 0; i < chest.getContainerSize(); i++)
                chest.setItem(i, new ItemStack(Items.DIRT, 64));
            chest.setItem(0, new ItemStack(Items.IRON_INGOT, 60));
            unmaker(s).input().insertExist(new ItemStack(Items.IRON_BLOCK, 2));
        });

        // Act
        context.waitTicks(60);

        // Assert
        expect(server, Status.BLOCKED);
        check(server.computeOnServer(s -> inChest(s).get(Items.IRON_INGOT) == 64 && unmaker(s).input().stack().getCount() == 1),
            "a full chest stops it, the second block stays whole");

        // Act
        server.runOnServer(s -> chest(s).clearContent());
        context.waitTicks(60);

        // Assert
        check(server.computeOnServer(s -> inChest(s).get(Items.IRON_INGOT)) == 14, "no ingot got lost");
    }

    private void rises(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runCommand("setblock 0 152 0 minecraft:air");
        server.runOnServer(s -> unmaker(s).input().insertExist(new ItemStack(Items.BEACON)));

        // Act
        context.waitTicks(ElsewhereConfig.UNMAKER_TICKS + 5);
        context.takeScreenshot("unmaker_parts_rise");

        // Assert
        List<ItemEntity> parts = server.computeOnServer(s -> List.copyOf(s.overworld().getEntities(EntityTypes.ITEM,
            new AABB(UNMAKER).inflate(3), Entity::isAlive)));
        check(parts.stream().anyMatch(part -> part.getItem().is(Items.NETHER_STAR) && part.getY() > UNMAKER.getY() + 1),
            "a beacon gives its Nether Star back into the world: " + parts);
        server.runCommand("kill @e[type=item]");
        server.runCommand("setblock 0 152 0 minecraft:chest");
    }

    /** A belt runs under an Unmaker: of what is on it, the Unmaker takes only what it can take apart. */
    private void belt(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        BlockPos from = new BlockPos(1, 150, -4), to = from.east(4), over = from.offset(2, 1, 0);
        for (String command : List.of("setblock 1 150 -4 create:shaft[axis=z]", "setblock 5 150 -4 create:shaft[axis=z]",
            "setblock 1 150 -5 create:creative_motor[facing=south]", "setblock 3 151 -4 create_elsewhere:unmaker[axis=x]"))
            server.runCommand(command);
        server.runOnServer(s -> BeltConnectorItem.createBelts(s.overworld(), from, to));
        context.waitTicks(10);
        boolean eastward = server.computeOnServer(s -> ((BeltBlockEntity) s.overworld().getBlockEntity(from)).getMovementFacing() == Direction.EAST);
        BlockPos start = eastward ? from : to;

        // Act
        for (ItemStack stack : List.of(new ItemStack(Items.STICK, 3), new ItemStack(Items.GOLDEN_SWORD))) {
            check(server.computeOnServer(s -> BlockEntityBehaviour.get(s.overworld(), start, DirectBeltInputBehaviour.TYPE)
                .handleInsertion(stack.copy(), Direction.UP, false).isEmpty()), stack + " is on the belt");
            context.waitTicks(60);
        }
        context.waitTicks(80);

        // Assert
        check(server.computeOnServer(s -> s.overworld().getBlockEntity(over) instanceof UnmakerBlockEntity unmaker
            && unmaker.input().stack().is(Items.GOLDEN_SWORD)), "off a belt it takes the golden sword");
        check(server.computeOnServer(s -> s.overworld().getEntities(EntityTypes.ITEM, new AABB(from).inflate(8),
            item -> item.getItem().is(Items.STICK)).size() == 1), "and lets the sticks pass");
        server.runCommand("kill @e[type=item]");
    }

    private void upwell(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runOnServer(s -> {
            s.overworld().setBlockAndUpdate(UPWELL, EndBlocks.UPWELL.defaultBlockState());
            s.overworld().setBlockAndUpdate(UPWELL.above(6), Blocks.CHEST.defaultBlockState());
        });
        context.waitTicks(12);

        // Act
        server.runOnServer(s -> {
            for (int i = 0; i < 3; i++)
                s.overworld().addFreshEntity(new ItemEntity(s.overworld(), UPWELL.getX() + i * 0.5, UPWELL.getY() + 1.2, UPWELL.getZ() + 0.5,
                    new ItemStack(i == 2 ? Items.STICK : Items.GOLDEN_SWORD)));
        });
        context.waitTicks(60);

        // Assert
        check(server.computeOnServer(s -> counts(contents(ItemHelper.getInventory(s.overworld(), UPWELL.above(6), null)))
            .equals(Map.of(Items.GOLDEN_SWORD, 2, Items.STICK, 1))), "an Upwell puts what it carries up into the chest at its top");
        server.runOnServer(s -> player(s).teleportTo(s.overworld(), 11, 152, 5, Set.of(), 152, 0, true));

        // Act
        server.runOnServer(s -> {
            s.overworld().setBlockAndUpdate(UPWELL.above(6), ElsewhereBlocks.UNMAKER.defaultBlockState());
            s.overworld().addFreshEntity(new ItemEntity(s.overworld(), UPWELL.getX() + 0.5, UPWELL.getY() + 1.2, UPWELL.getZ() + 0.5,
                new ItemStack(Items.GOLDEN_SWORD)));
        });
        context.waitTicks(60);

        // Assert
        check(server.computeOnServer(s -> s.overworld().getBlockEntity(UPWELL.above(6)) instanceof UnmakerBlockEntity above
            && above.input().stack().is(Items.GOLDEN_SWORD)), "and into an Unmaker");
        context.takeScreenshot("unmaker_over_upwell");
    }

    private void expect(TestServerContext server, Status status) {
        Status is = server.computeOnServer(s -> unmaker(s).status());
        check(is == status, "it is " + is + ", expected " + status);
    }

    private static void turn(TestServerContext server, int rpm) {
        server.runOnServer(s -> ((CreativeMotorBlockEntity) s.overworld().getBlockEntity(UNMAKER.west())).generatedSpeed.setValue(rpm));
    }

    private static UnmakerBlockEntity unmaker(MinecraftServer server) {
        return (UnmakerBlockEntity) server.overworld().getBlockEntity(UNMAKER);
    }

    private static DepotBlockEntity depot(MinecraftServer server) {
        return (DepotBlockEntity) server.overworld().getBlockEntity(UNMAKER.below());
    }

    private static Container chest(MinecraftServer server) {
        return ItemHelper.getInventory(server.overworld(), CHEST, null);
    }

    private static Map<Item, Integer> inChest(MinecraftServer server) {
        return counts(contents(chest(server)));
    }

    private static List<ItemStack> contents(Container container) {
        List<ItemStack> all = new ArrayList<>();
        for (int i = 0; i < container.getContainerSize(); i++)
            all.add(container.getItem(i));
        return all;
    }

    private static Map<Item, Integer> counts(List<ItemStack> stacks) {
        return stacks.stream().filter(stack -> !stack.isEmpty())
            .collect(Collectors.toMap(ItemStack::getItem, ItemStack::getCount, Integer::sum));
    }

    private static ServerPlayer player(MinecraftServer server) {
        return server.getPlayerList().getPlayers().getFirst();
    }

    private void check(boolean ok, String what) {
        LOGGER.info("{}: {}", ok ? "ok" : "FAILED", what);
        if (!ok)
            failures.add(what);
    }
}
