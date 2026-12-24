package io.github.soryyyn.elsewhere.gametest;

import com.mojang.logging.LogUtils;
import com.zurrtum.create.AllRecipeTypes;
import com.zurrtum.create.content.contraptions.AbstractContraptionEntity;
import com.zurrtum.create.content.contraptions.pulley.PulleyBlockEntity;
import com.zurrtum.create.content.kinetics.motor.CreativeMotorBlockEntity;
import com.zurrtum.create.content.kinetics.saw.CuttingRecipe;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.depths.CableItem;
import io.github.soryyyn.elsewhere.registry.DepthsBlocks;
import io.github.soryyyn.elsewhere.registry.DepthsItems;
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
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

/** Crystal ores give only dust, Crushing Wheels turn crystals back into it, a Rope Pulley in the End reaches as deep as its cable, and Littorite hangs under the islands. */
public class CrystalsClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    /** Over the void between the main island and the others. */
    private static final BlockPos BARE = new BlockPos(600, 40, 40), CABLED = new BlockPos(600, 40, 80), BROKEN = new BlockPos(600, 40, 120);
    private final List<String> failures = new ArrayList<>();

    @Override
    public void runTest(ClientGameTestContext context) {
        if (TestFilter.skip(getClass()))
            return;
        try (TestSingleplayerContext singleplayer = context.worldBuilder().setUseConsistentSettings(true).create()) {
            TestServerContext server = singleplayer.getServer();
            for (String command : List.of("gamerule advance_time false", "gamerule advance_weather false", "gamerule spawn_mobs false", "gamemode creative @a"))
                server.runCommand(command);
            dust(server);
            crushed(context, server);
            wood(server);
            chests(server);
            pulleys(context, server);
            shore(server);
        }
        if (!failures.isEmpty())
            throw new AssertionError("Crystals test failed: " + failures);
    }

    private void dust(TestServerContext server) {
        // Arrange
        record Ore(Block block, Item dust) {
        }
        List<Ore> ores = List.of(new Ore(DepthsBlocks.LITTORITE_CLUSTER, DepthsItems.LITTORITE_DUST), new Ore(DepthsBlocks.PELAGITE_CLUSTER, DepthsItems.PELAGITE_DUST),
            new Ore(DepthsBlocks.UMBRITE_CLUSTER, DepthsItems.UMBRITE_DUST), new Ore(DepthsBlocks.HADALITE_CLUSTER, DepthsItems.HADALITE_DUST));
        List<Ore> blocks = List.of(new Ore(DepthsBlocks.LITTORITE_BLOCK, DepthsItems.LITTORITE_DUST), new Ore(DepthsBlocks.PELAGITE_BLOCK, DepthsItems.PELAGITE_DUST),
            new Ore(DepthsBlocks.UMBRITE_BLOCK, DepthsItems.UMBRITE_DUST), new Ore(DepthsBlocks.HADALITE_BLOCK, DepthsItems.HADALITE_DUST));

        // Act & Assert
        server.runOnServer(s -> {
            ServerLevel level = s.overworld();
            ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
            ItemStack pickaxe = new ItemStack(Items.DIAMOND_PICKAXE), silk = new ItemStack(Items.DIAMOND_PICKAXE);
            silk.enchant(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SILK_TOUCH), 1);
            BlockPos at = BlockPos.ZERO.above(200);
            for (Ore ore : ores)
                for (ItemStack tool : List.of(pickaxe, silk)) {
                    List<ItemStack> drops = Block.getDrops(ore.block.defaultBlockState(), level, at, null, player, tool);
                    check(!drops.isEmpty() && drops.stream().allMatch(drop -> drop.is(ore.dust)),
                        ore.block + " gives only its dust" + (tool == silk ? ", even with Silk Touch: " : ": ") + drops);
                }
            for (Ore block : blocks) {
                List<ItemStack> mined = Block.getDrops(block.block.defaultBlockState(), level, at, null, player, pickaxe);
                check(!mined.isEmpty() && mined.stream().allMatch(drop -> drop.is(block.dust)), block.block + " gives its dust: " + mined);
                List<ItemStack> kept = Block.getDrops(block.block.defaultBlockState(), level, at, null, player, silk);
                check(kept.size() == 1 && kept.getFirst().is(block.block.asItem()), "and itself with Silk Touch: " + kept);
            }
        });
    }

    private void crushed(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        record Crystal(Item shard, Block block, Item dust) {
        }
        List<Crystal> crystals = List.of(new Crystal(DepthsItems.LITTORITE_SHARD, DepthsBlocks.LITTORITE_BLOCK, DepthsItems.LITTORITE_DUST),
            new Crystal(DepthsItems.PELAGITE_SHARD, DepthsBlocks.PELAGITE_BLOCK, DepthsItems.PELAGITE_DUST),
            new Crystal(DepthsItems.UMBRITE_SHARD, DepthsBlocks.UMBRITE_BLOCK, DepthsItems.UMBRITE_DUST),
            new Crystal(DepthsItems.HADALITE_SHARD, DepthsBlocks.HADALITE_BLOCK, DepthsItems.HADALITE_DUST));
        BlockPos first = server.computeOnServer(s -> s.getPlayerList().getPlayers().getFirst().blockPosition().above(20));
        server.runOnServer(s -> {
            ServerLevel level = s.overworld();
            for (int i = 0; i < crystals.size(); i++) {
                BlockPos between = first.south(i * 6);
                for (BlockPos floor : BlockPos.betweenClosed(between.offset(-2, -3, -2), between.offset(2, -3, 2)))
                    level.setBlockAndUpdate(floor, Blocks.STONE.defaultBlockState());
                for (int side : new int[] {-1, 1}) {
                    BlockPos wheel = between.east(side), motor = wheel.north();
                    level.setBlockAndUpdate(wheel, block("create:crushing_wheel").defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.Z));
                    level.setBlockAndUpdate(motor, block("create:creative_motor").defaultBlockState().setValue(BlockStateProperties.FACING, Direction.SOUTH));
                    ((CreativeMotorBlockEntity) level.getBlockEntity(motor)).generatedSpeed.setValue(256 * side);
                }
            }
        });
        context.waitTicks(20);

        for (boolean whole : new boolean[] {false, true}) {
            // Act
            server.runOnServer(s -> {
                for (int i = 0; i < crystals.size(); i++) {
                    Vec3 over = Vec3.atCenterOf(first.south(i * 6)).add(0, 1, 0);
                    ItemStack stack = whole ? new ItemStack(crystals.get(i).block, 16) : new ItemStack(crystals.get(i).shard, 64);
                    s.overworld().addFreshEntity(new ItemEntity(s.overworld(), over.x, over.y, over.z, stack, 0, 0, 0));
                }
            });
            context.waitTicks(160);

            // Assert
            server.runOnServer(s -> {
                for (int i = 0; i < crystals.size(); i++) {
                    Crystal crystal = crystals.get(i);
                    List<ItemEntity> out = s.overworld().getEntitiesOfClass(ItemEntity.class, new AABB(first.south(i * 6)).inflate(2.5, 3.5, 2.5));
                    int dusts = out.stream().map(ItemEntity::getItem).filter(stack -> stack.is(crystal.dust)).mapToInt(ItemStack::getCount).sum();
                    check(out.stream().allMatch(item -> item.getItem().is(crystal.dust)) && dusts > 72 && dusts < 120,
                        "Crushing Wheels make about 96 dust of " + (whole ? "16 " + crystal.block : "64 " + crystal.shard) + ": " + dusts);
                    out.forEach(ItemEntity::discard);
                }
            });
        }
    }

    private void wood(TestServerContext server) {
        // Arrange
        ItemStack log = new ItemStack(DepthsBlocks.PLUMBWOOD_LOG), planks = new ItemStack(DepthsBlocks.PLUMBWOOD_PLANKS), stick = new ItemStack(Items.STICK);

        // Act
        ItemStack fromLog = crafted(server, 1, log), slabs = crafted(server, 3, planks, planks, planks),
            fences = crafted(server, 3, planks, stick, planks, planks, stick, planks), sticks = crafted(server, 1, planks, planks);
        ItemStack sawn = sawn(server, log);
        List<String> sawnPlanks = server.computeOnServer(s -> s.getRecipeManager().getRecipes().stream().map(RecipeHolder::value)
            .filter(recipe -> recipe instanceof CuttingRecipe cutting && cutting.ingredient().test(planks))
            .map(recipe -> ((CuttingRecipe) recipe).results().getFirst().create().toString()).sorted().toList());

        // Assert
        check(fromLog.is(DepthsBlocks.PLUMBWOOD_PLANKS.asItem()) && fromLog.getCount() == 4, "a log makes 4 planks: " + fromLog);
        check(sawn.is(DepthsBlocks.PLUMBWOOD_PLANKS.asItem()) && sawn.getCount() == 6, "and 6 in a Mechanical Saw: " + sawn);
        check(slabs.is(DepthsBlocks.PLUMBWOOD_SLAB.asItem()) && slabs.getCount() == 6, "planks make slabs: " + slabs);
        check(fences.is(DepthsBlocks.PLUMBWOOD_FENCE.asItem()) && fences.getCount() == 3, "and fences: " + fences);
        check(sawnPlanks.size() == 2, "a Mechanical Saw makes both too: " + sawnPlanks);
        check(sticks.is(Items.STICK), "planks work where any planks do: " + sticks);
        for (ItemStack wood : List.of(log, planks, slabs, fences))
            check(wood.has(DataComponents.COOKING_FUEL), wood + " burns");
    }

    private static ItemStack crafted(TestServerContext server, int width, ItemStack... items) {
        CraftingInput grid = CraftingInput.of(width, items.length / width, List.of(items));
        return server.computeOnServer(s -> s.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, grid, s.overworld())
            .map(recipe -> recipe.value().assemble(grid)).orElse(ItemStack.EMPTY));
    }

    private static ItemStack sawn(TestServerContext server, ItemStack stack) {
        return server.computeOnServer(s -> s.getRecipeManager().getRecipeFor(AllRecipeTypes.CUTTING, new SingleRecipeInput(stack), s.overworld())
            .map(recipe -> recipe.value().results().getFirst().create()).orElse(ItemStack.EMPTY));
    }

    private void chests(TestServerContext server) {
        // Arrange
        record Chest(String table, Item dust) {
        }
        List<Item> shards = List.of(DepthsItems.LITTORITE_SHARD, DepthsItems.PELAGITE_SHARD, DepthsItems.UMBRITE_SHARD, DepthsItems.HADALITE_SHARD);

        for (Chest chest : List.of(new Chest("hut", null), new Chest("lost_rig", DepthsItems.UMBRITE_DUST), new Chest("digging", DepthsItems.UMBRITE_DUST),
            new Chest("ruins", DepthsItems.HADALITE_DUST))) {
            // Act
            List<ItemStack> found = server.computeOnServer(s -> {
                LootTable table = s.reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, CreateElsewhere.asResource("chests/" + chest.table)));
                LootParams params = new LootParams.Builder(s.overworld()).withParameter(LootContextParams.ORIGIN, Vec3.ZERO).create(LootContextParamSets.CHEST);
                List<ItemStack> items = new ArrayList<>();
                for (int i = 0; i < 200; i++)
                    items.addAll(table.getRandomItems(params));
                return items;
            });

            // Assert
            check(!found.isEmpty() && found.stream().noneMatch(stack -> shards.contains(stack.getItem())), "200 chests of kind " + chest.table + " hold no shard");
            if (chest.dust != null)
                check(found.stream().anyMatch(stack -> stack.is(chest.dust)), "but " + chest.dust);
        }
    }

    private void pulleys(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runOnServer(s -> {
            ServerLevel end = s.getLevel(Level.END);
            ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
            for (BlockPos pulley : List.of(BARE, CABLED, BROKEN)) {
                end.setBlockAndUpdate(pulley, block("create:rope_pulley").defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_AXIS, Direction.Axis.X));
                end.setBlockAndUpdate(pulley.below(), DepthsBlocks.DRIFTSTONE.defaultBlockState());
            }
            end.setBlockAndUpdate(CABLED.offset(3, 1, 0), Blocks.END_STONE.defaultBlockState());
            player.teleportTo(end, CABLED.getX() + 3.5, CABLED.getY() + 2, CABLED.getZ() + 0.5, Set.of(), 90, 10, true);
        });
        context.waitTicks(20);

        // Act
        server.runOnServer(s -> {
            ServerLevel end = s.getLevel(Level.END);
            ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
            use(player, CABLED, DepthsItems.LITTORITE_CABLE);
            use(player, BROKEN, DepthsItems.LITTORITE_CABLE);
            use(player, BROKEN, DepthsItems.PELAGITE_CABLE);
            turn(end, BARE, -256);
            turn(end, CABLED, -256);
        });

        // Assert
        check(server.computeOnServer(s -> cable(s.getLevel(Level.END), CABLED).is(DepthsItems.LITTORITE_CABLE)), "a Littorite Cable goes into a Rope Pulley");
        check(server.computeOnServer(s -> cable(s.getLevel(Level.END), BROKEN).is(DepthsItems.PELAGITE_CABLE)), "another cable takes its place");
        check(server.computeOnServer(s -> s.getPlayerList().getPlayers().getFirst().getInventory().contains(stack -> stack.is(DepthsItems.LITTORITE_CABLE))),
            "and the player gets the first one back");

        // Act
        double bare = Double.NaN, cabled = Double.NaN;
        for (int i = 0; i < 600 && !(cabled < -120); i += 20) {
            context.waitTicks(20);
            bare = server.computeOnServer(s -> hanging(s.getLevel(Level.END), BARE));
            cabled = server.computeOnServer(s -> hanging(s.getLevel(Level.END), CABLED));
        }
        context.waitTicks(60);
        bare = server.computeOnServer(s -> hanging(s.getLevel(Level.END), BARE));
        LOGGER.info("CRYSTALS bare pulley hangs at {}, cabled at {}", bare, cabled);

        // Assert
        check(bare >= -0.5 && bare < 1.5, "without a cable a Rope Pulley in the End stops at y 0: " + bare);
        check(cabled < -100, "with a Littorite Cable it reaches below -100: " + cabled);
        check(server.computeOnServer(s -> CableItem.reach(s.overworld(), BARE, ItemStack.EMPTY, 384)) == 384,
            "out of the End a Rope Pulley reaches as far as ever");

        // Act
        server.runOnServer(s -> {
            ServerLevel end = s.getLevel(Level.END);
            turn(end, BARE, 0);
            turn(end, CABLED, 0);
            end.destroyBlock(BROKEN, true);
        });
        context.waitTicks(5);

        // Assert
        check(server.computeOnServer(s -> !s.getLevel(Level.END).getEntitiesOfClass(ItemEntity.class, new AABB(BROKEN).inflate(3),
            item -> item.getItem().is(DepthsItems.PELAGITE_CABLE)).isEmpty()), "a broken pulley drops its cable");
    }

    private void shore(TestServerContext server) {
        // Arrange
        List<BlockPos> found = new ArrayList<>();

        // Act
        server.runOnServer(s -> {
            ServerLevel end = s.getLevel(Level.END);
            for (int i = 0; i < 8; i++) {
                double angle = i * Math.PI / 4;
                BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
                int far = 40;
                while (far < 240 && end.getHeight(Heightmap.Types.WORLD_SURFACE, (int) (Math.cos(angle) * far), (int) (Math.sin(angle) * far)) > 0)
                    far += 2;
                int x = (int) (Math.cos(angle) * far), z = (int) (Math.sin(angle) * far);
                for (int u = x - 16; u <= x + 16; u++)
                    for (int v = z - 16; v <= z + 16; v++)
                        for (int y = 1; y < 80; y++) {
                            BlockState state = end.getBlockState(at.set(u, y, v));
                            if (state.is(DepthsBlocks.LITTORITE_CLUSTER) && state.getValue(AmethystClusterBlock.FACING) == Direction.DOWN
                                && end.getBlockState(at.above()).is(Blocks.END_STONE))
                                found.add(at.immutable());
                        }
            }
        });

        // Assert
        LOGGER.info("CRYSTALS Littorite under the edge of the main island at {}", found);
        check(!found.isEmpty(), "Littorite hangs under the edge of the main island, pointing down");
    }

    private static void use(ServerPlayer player, BlockPos pulley, Item cable) {
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(cable));
        cable.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pulley), Direction.UP, pulley, false)));
    }

    private static ItemStack cable(Level level, BlockPos pulley) {
        return level.getBlockEntity(pulley) instanceof CableItem.Holder holder ? holder.create_elsewhere$cable() : ItemStack.EMPTY;
    }

    private static void turn(ServerLevel end, BlockPos pulley, int rpm) {
        BlockPos motor = pulley.east();
        if (!end.getBlockState(motor).is(block("create:creative_motor")))
            end.setBlockAndUpdate(motor, block("create:creative_motor").defaultBlockState().setValue(BlockStateProperties.FACING, Direction.WEST));
        ((CreativeMotorBlockEntity) end.getBlockEntity(motor)).generatedSpeed.setValue(rpm);
    }

    /** Where what hangs on the pulley is, or NaN. */
    private static double hanging(Level level, BlockPos pulley) {
        if (!(level.getBlockEntity(pulley) instanceof PulleyBlockEntity rope))
            return Double.NaN;
        Entity entity = rope.getAttachedContraption();
        if (entity instanceof AbstractContraptionEntity hangs && !hangs.isRemoved())
            return hangs.getY();
        return level.getBlockState(pulley.below(Math.round(rope.offset) + 1)).is(DepthsBlocks.DRIFTSTONE) ? pulley.getY() - Math.round(rope.offset) - 1 : Double.NaN;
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
