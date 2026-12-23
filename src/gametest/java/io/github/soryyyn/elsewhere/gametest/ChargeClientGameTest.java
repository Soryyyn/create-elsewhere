package io.github.soryyyn.elsewhere.gametest;

import com.mojang.logging.LogUtils;
import com.zurrtum.create.content.kinetics.base.DirectionalAxisKineticBlock;
import com.zurrtum.create.content.kinetics.deployer.DeployerBlockEntity;
import com.zurrtum.create.content.kinetics.motor.CreativeMotorBlockEntity;
import io.github.soryyyn.elsewhere.ElsewhereConfig;
import io.github.soryyyn.elsewhere.depths.pressure.ChargeBlock;
import io.github.soryyyn.elsewhere.depths.pressure.ChargeBlockEntity;
import io.github.soryyyn.elsewhere.depths.pressure.PressureHolder;
import io.github.soryyyn.elsewhere.registry.DepthsItems;
import io.github.soryyyn.elsewhere.registry.ElsewhereDataComponents;
import io.github.soryyyn.elsewhere.registry.PressureBlocks;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

/** A Pelagite Shard makes a Void Lung a Charge, and a redstone signal makes that pull the blocks around it into a heap. */
public class ChargeClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final BlockPos HAND = new BlockPos(0, 100, 0), DEPLOYED = new BlockPos(10, 100, 0), STRONG = new BlockPos(40, 100, 0);
    private static final BlockPos WEAK = new BlockPos(60, 100, 0), FAINT = new BlockPos(70, 100, 0), FIRST = new BlockPos(80, 100, 0);
    private static final BlockPos SECOND = FIRST.east(4), COWS = new BlockPos(20, 100, 30), DEEP = new BlockPos(3000, -480, 0);
    private static final int ROCK = 8, GONE = ElsewhereConfig.CHARGE_FUSE_TICKS + 20;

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
            look(server, Level.OVERWORLD, new Vec3(44, 104, 20));
            context.waitTicks(40);
            made(context, server);
            tears(context, server);
            fizzles(context, server);
            pulls(context, server);
            chains(context, server);
            implodes(context, server);
        }
        if (!failures.isEmpty())
            throw new AssertionError("Charge test failed: " + failures);
    }

    private void made(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runOnServer(s -> {
            ServerLevel level = s.overworld();
            holder(level, HAND, PressureBlocks.VOID_LUNG, 6.6F);
            holder(level, DEPLOYED.east(2), PressureBlocks.VOID_LUNG, 3);
            level.setBlockAndUpdate(DEPLOYED, block("create:deployer").defaultBlockState().setValue(BlockStateProperties.FACING, Direction.EAST)
                .setValue(DirectionalAxisKineticBlock.AXIS_ALONG_FIRST_COORDINATE, true));
            level.setBlockAndUpdate(DEPLOYED.below(), block("create:creative_motor").defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
        });
        context.waitTicks(5);

        // Act
        int left = server.computeOnServer(s -> {
            ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
            ItemStack shards = new ItemStack(DepthsItems.PELAGITE_SHARD, 2);
            s.overworld().getBlockState(HAND).useItemOn(shards, s.overworld(), player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(HAND), Direction.UP, HAND, false));
            ((DeployerBlockEntity) s.overworld().getBlockEntity(DEPLOYED)).getPlayer().cast().setItemInHand(InteractionHand.MAIN_HAND,
                new ItemStack(DepthsItems.PELAGITE_SHARD, 2));
            ((CreativeMotorBlockEntity) s.overworld().getBlockEntity(DEPLOYED.below())).generatedSpeed.setValue(128);
            return shards.getCount();
        });
        context.waitTicks(100);

        // Assert
        check(server.computeOnServer(s -> s.overworld().getBlockState(HAND).is(PressureBlocks.CHARGE)), "a Pelagite Shard on a lung makes it a Charge");
        check(left == 1, "and is used up: " + left);
        float atm = server.computeOnServer(s -> charge(s.overworld(), HAND) == null ? 0 : charge(s.overworld(), HAND).atm());
        check(Math.abs(atm + 6.6F) < 0.01F, "it pulls as hard as the lung did: " + atm);
        float deployed = server.computeOnServer(s -> charge(s.overworld(), DEPLOYED.east(2)) == null ? 0 : charge(s.overworld(), DEPLOYED.east(2)).atm());
        check(Math.abs(deployed + 3) < 0.01F, "a Deployer makes one too: " + deployed);
        int used = server.computeOnServer(s -> ((DeployerBlockEntity) s.overworld().getBlockEntity(DEPLOYED)).getPlayer().cast().getMainHandItem().getCount());
        check(used == 1, "with one shard: " + used + " of 2 left");

        // Act
        float carried = server.computeOnServer(s -> {
            List<ItemStack> drops = Block.getDrops(s.overworld().getBlockState(HAND), s.overworld(), HAND, s.overworld().getBlockEntity(HAND));
            s.overworld().setBlockAndUpdate(HAND, PressureBlocks.CHARGE.defaultBlockState());
            if (!drops.isEmpty())
                s.overworld().getBlockEntity(HAND).applyComponentsFromItemStack(drops.getFirst());
            return charge(s.overworld(), HAND).atm();
        });

        // Assert
        check(Math.abs(carried + 6.6F) < 0.01F, "mined and placed again, it still pulls as hard: " + carried);
    }

    private void tears(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runOnServer(s -> {
            ServerLevel level = s.overworld();
            rock(level, STRONG, 10);
            level.setBlockAndUpdate(STRONG.east(5), Blocks.OBSIDIAN.defaultBlockState());
            level.setBlockAndUpdate(STRONG.west(3), Blocks.BEDROCK.defaultBlockState());
            level.setBlockAndUpdate(STRONG.south(4), Blocks.CHEST.defaultBlockState());
            ((ChestBlockEntity) level.getBlockEntity(STRONG.south(4))).setItem(3, new ItemStack(Items.DIAMOND, 5));
            rock(level, WEAK, 1);
        });
        int before = server.computeOnServer(s -> count(s.overworld(), STRONG));

        // Act
        server.runOnServer(s -> {
            power(s.overworld(), STRONG);
            power(s.overworld(), WEAK);
        });
        context.waitTicks(10);

        // Assert
        check(server.computeOnServer(s -> s.overworld().getBlockState(STRONG).getValue(ChargeBlock.SET_OFF)), "a redstone signal sets it off");
        check(server.computeOnServer(s -> count(s.overworld(), STRONG)) == before - 1, "it takes nothing before it caves in");

        // Act
        context.waitTicks(GONE);

        // Assert
        check(at(server, STRONG).isAir(), "then it is gone");
        for (Direction side : Direction.values()) {
            if (side == Direction.WEST)
                continue;
            check(at(server, STRONG.relative(side, 6)).isAir(), "at -10 atm it takes blocks 6 away, " + side);
            check(at(server, STRONG.relative(side, 7)).is(Blocks.STONE), "and none 7 away, " + side);
            if (side != Direction.UP) {
                check(at(server, WEAK.relative(side, 2)).isAir(), "at -1 atm it takes them 2 away, " + side);
                check(at(server, WEAK.relative(side, 3)).is(Blocks.STONE), "and none 3 away, " + side);
            }
        }
        check(at(server, STRONG.east(5)).isAir() && lying(server, STRONG, Items.OBSIDIAN) == 1, "obsidian comes loose too");
        check(at(server, STRONG.west(3)).is(Blocks.BEDROCK), "bedrock stays");
        check(lying(server, STRONG, Items.DIAMOND) == 5 && lying(server, STRONG, Items.CHEST) == 1, "a chest and what was in it are in the heap: "
            + lying(server, STRONG, Items.DIAMOND) + " of 5 diamonds");
        // the redstone block took the place of one stone, the obsidian, the bedrock and the chest of three
        int after = server.computeOnServer(s -> count(s.overworld(), STRONG)), stones = lying(server, STRONG, Items.COBBLESTONE);
        check(stones == before - 1 - after, "every block it took is in the heap: " + stones + " of " + (before - 1 - after));
        int heaps = server.computeOnServer(s -> s.overworld().getEntitiesOfClass(ItemEntity.class, new AABB(STRONG).inflate(ROCK)).size());
        check(heaps <= stones / 64 + 5, "as few stacks: " + heaps);
        int bits = server.computeOnServer(s -> s.overworld().getEntitiesOfClass(ItemEntity.class, new AABB(STRONG).inflate(ROCK),
            item -> Math.abs(item.getX() - STRONG.getX() - 0.5) > 2 || Math.abs(item.getZ() - STRONG.getZ() - 0.5) > 2).size());
        check(bits == 0, "in one heap: " + bits + " lie elsewhere");
    }

    private void fizzles(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runOnServer(s -> holder(s.overworld(), FAINT, PressureBlocks.CHARGE, 0.8F));

        // Act
        server.runOnServer(s -> power(s.overworld(), FAINT));
        context.waitTicks(GONE);

        // Assert
        check(at(server, FAINT).is(PressureBlocks.CHARGE) && !at(server, FAINT).getValue(ChargeBlock.SET_OFF), "under -1 atm it only fizzles, and stays");
        check(at(server, FAINT.above()).is(Blocks.REDSTONE_BLOCK), "and takes nothing");
    }

    private void pulls(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        BlockPos near = COWS.east(2), far = COWS.west(5), away = COWS.south(12), water = COWS.north(3);
        server.runOnServer(s -> {
            ServerLevel level = s.overworld();
            for (BlockPos floor : BlockPos.betweenClosed(COWS.offset(-14, -1, -14), COWS.offset(14, -1, 14)))
                level.setBlock(floor, Blocks.BEDROCK.defaultBlockState(), Block.UPDATE_CLIENTS);
            level.setBlockAndUpdate(water.below(), Blocks.WATER.defaultBlockState());
            holder(level, COWS, PressureBlocks.CHARGE, 2.2F);
            for (BlockPos stand : List.of(near, far, away))
                cow(level, stand);
        });
        context.waitTicks(20);

        // Act
        server.runOnServer(s -> {
            for (Cow cow : cows(s.overworld()))
                cow.setHealth(cow.getMaxHealth());
            power(s.overworld(), COWS);
        });
        float nearby = server.computeOnServer(s -> charge(s.overworld(), COWS).reach());
        context.waitTicks(GONE);

        // Assert
        check(nearby > 2.4F && nearby < 2.7F, "the reach goes evenly from 2 to 6 blocks, 2.5 at -2.2 atm: " + nearby);
        List<Float> health = server.computeOnServer(s -> cows(s.overworld()).stream().map(LivingEntity::getHealth).sorted().toList());
        check(health.size() == 3 && health.getFirst() < 10 && health.get(1) == 10, "it hurts who stands near, and nobody out of reach: " + health);
        check(at(server, water.below()).is(Blocks.WATER) || at(server, water.below()).is(Blocks.FROSTED_ICE), "water stays where it is");

        // Arrange
        server.runOnServer(s -> {
            cows(s.overworld()).forEach(cow -> cow.discard());
            holder(s.overworld(), COWS, PressureBlocks.CHARGE, 10);
            Cow strong = cow(s.overworld(), far);
            strong.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200);
            strong.setHealth(200);
            Cow stronger = cow(s.overworld(), near);
            stronger.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200);
            stronger.setHealth(200);
            power(s.overworld(), COWS);
        });

        // Act
        context.waitTicks(ElsewhereConfig.CHARGE_FUSE_TICKS + 8);

        // Assert
        List<Float> hurt = server.computeOnServer(s -> cows(s.overworld()).stream().map(cow -> 200 - cow.getHealth()).sorted().toList());
        check(hurt.size() == 2 && hurt.getFirst() > 1 && hurt.getLast() > hurt.getFirst() * 1.5F, "at -10 atm it hurts all in reach, more the closer: " + hurt);
        List<Double> distance = server.computeOnServer(s -> cows(s.overworld()).stream().map(cow -> cow.position().distanceTo(Vec3.atBottomCenterOf(COWS))).sorted().toList());
        check(!distance.isEmpty() && distance.getLast() < 3, "and pulls them to it: " + distance);
        context.waitTicks(15);
        check(at(server, water.below()).is(Blocks.FROSTED_ICE), "water in reach freezes");
    }

    private void chains(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runOnServer(s -> {
            holder(s.overworld(), FIRST, PressureBlocks.CHARGE, 6);
            holder(s.overworld(), SECOND, PressureBlocks.CHARGE, 6);
        });

        // Act
        server.runOnServer(s -> power(s.overworld(), FIRST));
        context.waitTicks(ElsewhereConfig.CHARGE_FUSE_TICKS + 3);

        // Assert
        check(at(server, SECOND).is(PressureBlocks.CHARGE) && at(server, SECOND).getValue(ChargeBlock.SET_OFF), "a Charge sets off the next one in reach");
        context.waitTicks(30);
        check(at(server, FIRST).isAir() && at(server, SECOND).isAir(), "and both are gone");
        check(lying(server, FIRST, PressureBlocks.CHARGE.asItem()) == 0, "neither ends in the other's heap");
    }

    private void implodes(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        look(server, Level.END, Vec3.atCenterOf(DEEP).add(0, 6, 10));
        context.waitTicks(40);
        server.runOnServer(s -> {
            ServerLevel end = s.getLevel(Level.END);
            for (Direction side : Direction.values())
                end.setBlockAndUpdate(DEEP.relative(side), Blocks.STONE.defaultBlockState());
            end.setBlockAndUpdate(DEEP, PressureBlocks.VOID_LUNG.defaultBlockState());
            ItemStack worn = new ItemStack(PressureBlocks.VOID_LUNG);
            worn.set(ElsewhereDataComponents.LUNG_PRESSURE, 9F);
            worn.set(ElsewhereDataComponents.LUNG_STRAIN, 0.995F);
            end.getBlockEntity(DEEP).applyComponentsFromItemStack(worn);
        });

        // Act
        context.waitTicks(60);

        // Assert
        boolean gone = server.computeOnServer(s -> s.getLevel(Level.END).getBlockState(DEEP).isAir());
        boolean stand = server.computeOnServer(s -> {
            for (Direction side : Direction.values())
                if (!s.getLevel(Level.END).getBlockState(DEEP.relative(side)).is(Blocks.STONE))
                    return false;
            return true;
        });
        check(gone && stand, "a lung that implodes from strain takes no blocks: gone " + gone + ", its neighbours stand " + stand);
    }

    private static void look(TestServerContext server, ResourceKey<Level> in, Vec3 from) {
        server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().teleportTo(s.getLevel(in), from.x, from.y, from.z, Set.of(), 180, 15, true));
    }

    /** A Charge in the middle of a cube of stone. */
    private static void rock(ServerLevel level, BlockPos at, float atm) {
        for (BlockPos pos : BlockPos.betweenClosed(at.offset(-ROCK, -ROCK, -ROCK), at.offset(ROCK, ROCK, ROCK)))
            level.setBlock(pos, Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
        holder(level, at, PressureBlocks.CHARGE, atm);
    }

    private static void holder(ServerLevel level, BlockPos at, Block block, float atm) {
        level.setBlockAndUpdate(at, block.defaultBlockState());
        ((PressureHolder) level.getBlockEntity(at)).fill(100, atm, false);
    }

    private static void power(ServerLevel level, BlockPos charge) {
        level.setBlockAndUpdate(charge.above(), Blocks.REDSTONE_BLOCK.defaultBlockState());
    }

    private static Cow cow(ServerLevel level, BlockPos at) {
        Cow cow = EntityTypes.COW.create(level, EntitySpawnReason.COMMAND);
        cow.setPos(Vec3.atBottomCenterOf(at));
        level.addFreshEntity(cow);
        return cow;
    }

    private static List<Cow> cows(ServerLevel level) {
        return level.getEntitiesOfClass(Cow.class, new AABB(COWS).inflate(20), LivingEntity::isAlive);
    }

    private static int count(ServerLevel level, BlockPos middle) {
        int stones = 0;
        for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-ROCK, -ROCK, -ROCK), middle.offset(ROCK, ROCK, ROCK)))
            if (level.getBlockState(pos).is(Blocks.STONE))
                stones++;
        return stones;
    }

    private static int lying(TestServerContext server, BlockPos near, Item item) {
        return server.computeOnServer(s -> s.overworld().getEntitiesOfClass(ItemEntity.class, new AABB(near).inflate(ROCK),
            found -> found.getItem().is(item)).stream().mapToInt(found -> found.getItem().getCount()).sum());
    }

    private static BlockState at(TestServerContext server, BlockPos pos) {
        return server.computeOnServer(s -> s.overworld().getBlockState(pos));
    }

    private static ChargeBlockEntity charge(ServerLevel level, BlockPos at) {
        return level.getBlockEntity(at) instanceof ChargeBlockEntity charge ? charge : null;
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
