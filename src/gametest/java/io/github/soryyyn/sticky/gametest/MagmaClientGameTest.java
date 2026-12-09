package io.github.soryyyn.sticky.gametest;

import com.mojang.logging.LogUtils;
import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.api.boiler.BoilerHeater;
import com.zurrtum.create.content.kinetics.belt.behaviour.DirectBeltInputBehaviour;
import com.zurrtum.create.content.kinetics.motor.CreativeMotorBlockEntity;
import com.zurrtum.create.content.processing.basin.BasinBlockEntity;
import com.zurrtum.create.content.processing.burner.BlazeBurnerBlock;
import com.zurrtum.create.content.processing.burner.BlazeBurnerBlock.HeatLevel;
import com.zurrtum.create.foundation.blockEntity.behaviour.fluid.SmartFluidTankBehaviour;
import com.zurrtum.create.foundation.item.ItemHelper;
import com.zurrtum.create.infrastructure.fluids.FluidStack;
import io.github.soryyyn.sticky.honey.StickyFluids;
import io.github.soryyyn.sticky.magma.MagmaBurnerBlockEntity;
import io.github.soryyyn.sticky.magma.MagmaBurnerFeed;
import io.github.soryyyn.sticky.magma.MagmaBurnerMode;
import io.github.soryyyn.sticky.magma.MagmaFuel;
import io.github.soryyyn.sticky.registry.StickyItems;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.monster.cubemob.MagmaCube;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

/**
 * The Magma Burner: an empty one catches a magma cube; fed by hand, hopper, belt or Liquid Magma by pipe it heats the
 * basin above (a heated mixer melts magma cream into Liquid Magma on it) and a boiler; it eats anything, for longer the
 * better the fuel, until full; a Magma Brulee superheats it; with nothing to heat it pauses; its filter keeps other
 * things out; dispersing, it destroys an item a second and gives no heat.
 */
public class MagmaClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int Y = 200;
    private static final int Y1 = Y + 1;
    /** Under a basin and mixer. */
    private static final BlockPos BURNER = new BlockPos(0, Y1, 0);
    private static final BlockPos BASIN = BURNER.above();
    private static final BlockPos MIXER = BASIN.above(2);
    /** Nothing to heat above it: a hopper feeds it. */
    private static final BlockPos LONE = new BlockPos(4, Y1, 0);
    /** Three burners, small, medium and large, for the screenshot. */
    private static final BlockPos SIZES = new BlockPos(-2, Y1, 4);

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
            for (String command : scene())
                server.runCommand(command);
            context.waitTicks(10);
            server.runOnServer(s -> {
                if (s.overworld().getBlockEntity(MIXER.east().above()) instanceof CreativeMotorBlockEntity motor)
                    motor.generatedSpeed.setValue(64);
            });

            // an empty burner catches a magma cube, whatever its size
            server.runOnServer(s -> {
                ServerLevel level = s.overworld();
                ServerPlayer p = player(s);
                MagmaCube cube = EntityTypes.MAGMA_CUBE.create(level, EntitySpawnReason.COMMAND);
                cube.setSize(3, true);
                cube.snapTo(2.5, Y1, 3.5);
                cube.setNoAi(true);
                level.addFreshEntity(cube);
                ItemStack empty = new ItemStack(StickyItems.EMPTY_MAGMA_BURNER);
                p.setItemInHand(InteractionHand.MAIN_HAND, empty);
                InteractionResult caught = empty.interactLivingEntity(p, cube, InteractionHand.MAIN_HAND);
                check(caught.consumesAction() && cube.isRemoved() && p.getMainHandItem().is(StickyItems.MAGMA_BURNER),
                    "an empty Magma Burner catches a big magma cube: " + p.getMainHandItem());
            });

            // it starts smouldering; the basin above isn't heated yet
            server.runOnServer(s -> {
                check(heat(s, BURNER) == HeatLevel.SMOULDERING, "a fresh burner smoulders: " + heat(s, BURNER));
                check(BasinBlockEntity.getHeatLevelOf(s.overworld().getBlockState(BURNER)) == HeatLevel.SMOULDERING,
                    "the basin reads its heat");
            });
            // anything goes in by hand: cobblestone (junk) for 5 s, then coal for 30 s
            server.runOnServer(s -> {
                check(use(s, BURNER, new ItemStack(Items.COBBLESTONE, 4)).consumesAction()
                    && burner(s, BURNER).burn() == MagmaFuel.JUNK, "it eats junk by hand, one at a time: "
                    + burner(s, BURNER).burn());
                check(player(s).getMainHandItem().getCount() == 3, "one cobblestone taken: "
                    + player(s).getMainHandItem());
                use(s, BURNER, new ItemStack(Items.COAL));
                check(burner(s, BURNER).burn() == MagmaFuel.JUNK + MagmaFuel.COAL, "coal heats 30 s: "
                    + burner(s, BURNER).burn());
                check(heat(s, BURNER) == HeatLevel.KINDLED, "fed, it is heated: " + heat(s, BURNER));
                ItemStack lava = new ItemStack(Items.LAVA_BUCKET);
                use(s, BURNER, lava);
                check(player(s).getMainHandItem().is(Items.BUCKET), "a lava bucket comes back empty: "
                    + player(s).getMainHandItem());
                check(burner(s, BURNER).burn() == MagmaFuel.JUNK + MagmaFuel.COAL + MagmaFuel.LAVA, "lava heats 60 s");
                check(BoilerHeater.findHeat(s.overworld(), BURNER, s.overworld().getBlockState(BURNER)) >= 1,
                    "a boiler would be heated by it");
            });
            // with a basin above it burns down
            int[] before = new int[1];
            server.runOnServer(s -> before[0] = burner(s, BURNER).burn());
            context.waitTicks(20);
            server.runOnServer(s -> check(burner(s, BURNER).burn() < before[0] - 10, "under a basin it burns down: "
                + before[0] + " -> " + burner(s, BURNER).burn()));

            // a heated mixer melts magma cream into Liquid Magma on it
            server.runOnServer(s -> {
                if (s.overworld().getBlockEntity(BASIN) instanceof BasinBlockEntity basin) {
                    basin.itemCapability.setItem(0, new ItemStack(Items.MAGMA_CREAM, 2));
                    basin.itemCapability.setChanged();
                }
                for (String id : List.of("mixing/liquid_magma", "mixing/liquid_magma_from_lava", "compacting/magma_cream",
                    "mixing/brulee_base", "filling/magma_brulee", "mechanical_crafting/empty_magma_burner"))
                    check(s.getRecipeManager().byKey(ResourceKey.create(Registries.RECIPE,
                        Identifier.parse("create_sticky:" + id))).isPresent(), "recipe " + id + " is there");
            });
            waitUntil(context, server, s -> fluid(s, StickyFluids.LIQUID_MAGMA) >= 100, 600,
                "the heated mixer melts magma cream into Liquid Magma");

            // a Magma Brulee superheats it; full, it takes nothing more
            server.runOnServer(s -> {
                use(s, BURNER, new ItemStack(StickyItems.MAGMA_BRULEE));
                check(heat(s, BURNER) == HeatLevel.SEETHING && burner(s, BURNER).superheat() == MagmaFuel.BRULEE,
                    "a Magma Brulee superheats it: " + heat(s, BURNER));
                use(s, BURNER, new ItemStack(Items.COAL_BLOCK));
                int heat = burner(s, BURNER).heat();
                use(s, BURNER, new ItemStack(Items.COAL_BLOCK));
                check(burner(s, BURNER).heat() == heat && heat <= MagmaFuel.MAX,
                    "half full, it has no room for another coal block: " + burner(s, BURNER).heat());
                check(MagmaBurnerBlockEntity.size(burner(s, BURNER).fill()) == 1, "the cube is medium half full");
                // the refused coal block was placed against it, as against any block
                check(s.overworld().getBlockState(BURNER.south()).is(net.minecraft.world.level.block.Blocks.COAL_BLOCK),
                    "what it won't eat is placed as a block");
                s.overworld().removeBlock(BURNER.south(), false);
            });

            // from a belt: Create's belt input takes one at a time
            server.runOnServer(s -> {
                DirectBeltInputBehaviour belt = BlockEntityBehaviour.get(s.overworld(), LONE,
                    DirectBeltInputBehaviour.TYPE);
                ItemStack left = belt == null ? ItemStack.EMPTY
                    : belt.handleInsertion(new ItemStack(Items.OAK_PLANKS, 2), Direction.NORTH, false);
                check(belt != null && left.getCount() == 1, "a belt hands it one plank at a time: " + left);
                Container inventory = ItemHelper.getInventory(s.overworld(), LONE, s.overworld().getBlockState(LONE),
                    null, Direction.UP);
                check(inventory instanceof MagmaBurnerFeed, "Create finds where it is fed: " + inventory);
            });
            context.waitTicks(2);
            server.runOnServer(s -> check(burner(s, LONE).burn() == MagmaFuel.WOOD, "a plank heats 15 s: "
                + burner(s, LONE).burn()));

            // a hopper feeds the lone burner; with nothing above to heat it pauses and keeps its fuel
            server.runOnServer(s -> {
                if (s.overworld().getBlockEntity(LONE.north()) instanceof HopperBlockEntity hopper)
                    hopper.setItem(0, new ItemStack(Items.COAL, 2));
            });
            waitUntil(context, server, s -> burner(s, LONE).burn() == MagmaFuel.WOOD + 2 * MagmaFuel.COAL, 100,
                "a hopper feeds it two coal");
            context.waitTicks(40);
            server.runOnServer(s -> check(burner(s, LONE).burn() == MagmaFuel.WOOD + 2 * MagmaFuel.COAL,
                "with nothing to heat it keeps its fuel: " + burner(s, LONE).burn()));

            // Liquid Magma by pipe: 100 mB heats as long as a magma cream
            server.runOnServer(s -> burner(s, LONE).magma.insert(new FluidStack(StickyFluids.LIQUID_MAGMA,
                2 * MagmaFuel.MAGMA_DROPLETS)));
            context.waitTicks(5);
            server.runOnServer(s -> {
                MagmaBurnerBlockEntity lone = burner(s, LONE);
                check(lone.burn() == MagmaFuel.WOOD + 2 * MagmaFuel.COAL + 2 * MagmaFuel.MAGMA_CREAM
                    && lone.magma.millibuckets() == 0, "200 mB of Liquid Magma heats 180 s: " + lone.burn() + ", "
                    + lone.magma.millibuckets() + " mB left");
            });

            // its filter: only coal goes in
            server.runOnServer(s -> {
                MagmaBurnerBlockEntity lone = burner(s, LONE);
                lone.filtering().setFilter(new ItemStack(Items.COAL));
                int burn = lone.burn();
                use(s, LONE, new ItemStack(Items.ROTTEN_FLESH));
                check(lone.burn() == burn, "the filter keeps rotten flesh out");
                check(use(s, LONE, new ItemStack(Items.COAL)).consumesAction() && lone.burn() == burn + MagmaFuel.COAL,
                    "coal passes the filter");
                lone.filtering().setFilter(ItemStack.EMPTY);
            });

            // dispersing: no heat, one item a second destroyed
            int[] kept = new int[1];
            server.runOnServer(s -> {
                MagmaBurnerBlockEntity lone = burner(s, LONE);
                lone.setMode(MagmaBurnerMode.DISPERSE);
                kept[0] = lone.burn();
                use(s, LONE, new ItemStack(Items.ROTTEN_FLESH, 3));
                check(lone.feed.getItem(0).getCount() == 3, "dispersing, it takes the whole stack: "
                    + lone.feed.getItem(0));
            });
            context.waitTicks(2);
            server.runOnServer(s -> check(heat(s, LONE) == HeatLevel.NONE, "dispersing gives no heat: "
                + heat(s, LONE)));
            context.waitTicks(25);
            server.runOnServer(s -> check(burner(s, LONE).feed.getItem(0).getCount() == 2,
                "one rotten flesh destroyed a second: " + burner(s, LONE).feed.getItem(0)));
            waitUntil(context, server, s -> burner(s, LONE).feed.getItem(0).isEmpty(), 60, "all three destroyed");
            server.runOnServer(s -> check(burner(s, LONE).burn() == kept[0], "its fuel is kept while dispersing"));

            // small, medium, large: how full they are shows in the cube's size
            server.runCommand("gamemode creative @a");
            server.runOnServer(s -> {
                use(s, SIZES, new ItemStack(Items.COBBLESTONE));
                use(s, SIZES.east(2), new ItemStack(Items.COAL_BLOCK));
                use(s, SIZES.east(4), new ItemStack(Items.COAL_BLOCK));
                use(s, SIZES.east(4), new ItemStack(Items.MAGMA_CREAM));
                use(s, SIZES.east(4), new ItemStack(Items.MAGMA_CREAM));
                check(MagmaBurnerBlockEntity.size(burner(s, SIZES).fill()) == 0
                    && MagmaBurnerBlockEntity.size(burner(s, SIZES.east(2)).fill()) == 1
                    && MagmaBurnerBlockEntity.size(burner(s, SIZES.east(4)).fill()) == 2, "small, medium, large");
                burner(s, LONE).setMode(MagmaBurnerMode.HEAT);
                burner(s, LONE).filtering().setFilter(new ItemStack(Items.COAL));
                look(player(s), new Vec3(0.5, Y1 + 1.6, 8.6), new Vec3(1.5, Y1 + 0.4, 4.5));
            });
            context.waitTicks(30);
            context.takeScreenshot("magma_sizes");
            server.runOnServer(s -> look(player(s), new Vec3(5.8, Y1 + 2.2, 3.6), new Vec3(2, Y1 + 1.2, 0.5)));
            context.waitTicks(20);
            context.takeScreenshot("magma_mixer");
            context.runOnClient(mc -> {
                if (mc.gui.hud.isHidden())
                    mc.gui.hud.toggle();
            });
        }
        if (!failures.isEmpty())
            throw new AssertionError("Magma test failed: " + failures);
        LOGGER.info("Magma test done");
    }

    private static List<String> scene() {
        return List.of(
            "gamerule advance_time false", "gamerule advance_weather false", "weather clear", "time set 6000",
            // survival: what it eats is used up
            "gamemode survival @a",
            "fill -6 " + Y + " -6 12 " + Y + " 10 minecraft:smooth_stone",
            "fill -6 " + Y1 + " -6 12 " + (Y + 10) + " 10 minecraft:air",
            // a burner under a basin, a mixer two above it turned by a cogwheel beside it
            setblock(BURNER, "create_sticky:magma_burner"),
            setblock(BASIN, "create:basin"),
            setblock(MIXER, "create:mechanical_mixer"),
            setblock(MIXER.east(), "create:cogwheel[axis=y]"),
            setblock(MIXER.east().above(), "create:creative_motor[facing=down]"),
            // a lone burner fed by a hopper behind it
            setblock(LONE, "create_sticky:magma_burner"),
            setblock(LONE.north(), "minecraft:hopper[facing=south]"),
            setblock(SIZES, "create_sticky:magma_burner"),
            setblock(SIZES.east(2), "create_sticky:magma_burner"),
            setblock(SIZES.east(4), "create_sticky:magma_burner"),
            setblock(SIZES.east(6), "create_sticky:empty_magma_burner"),
            "tp @a 2 " + Y1 + " 6");
    }

    private static MagmaBurnerBlockEntity burner(MinecraftServer s, BlockPos pos) {
        return (MagmaBurnerBlockEntity) s.overworld().getBlockEntity(pos);
    }

    private static HeatLevel heat(MinecraftServer s, BlockPos pos) {
        return s.overworld().getBlockState(pos).getValue(BlazeBurnerBlock.HEAT_LEVEL);
    }

    /** Millibuckets of {@code fluid} in the basin. */
    private static int fluid(MinecraftServer s, Fluid fluid) {
        if (!(s.overworld().getBlockEntity(BASIN) instanceof BasinBlockEntity basin))
            return 0;
        int droplets = 0;
        for (SmartFluidTankBehaviour tanks : basin.getTanks())
            for (int i = 0; i < tanks.getCapability().size(); i++) {
                FluidStack stack = tanks.getCapability().getStack(i);
                if (!stack.isEmpty() && stack.getFluid().isSame(fluid))
                    droplets += stack.getAmount();
            }
        return droplets / 81;
    }

    /** The player uses {@code stack} on the block's side. */
    private static InteractionResult use(MinecraftServer s, BlockPos pos, ItemStack stack) {
        ServerPlayer player = player(s);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos).add(0, 0, 0.45), Direction.SOUTH, pos, false);
        return player.gameMode.useItemOn(player, s.overworld(), stack, InteractionHand.MAIN_HAND, hit);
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

    private void waitUntil(ClientGameTestContext context, TestServerContext server,
        Function<MinecraftServer, Boolean> condition, int maxTicks, String what) {
        for (int waited = 0; waited <= maxTicks; waited += 2) {
            if (server.computeOnServer(condition::apply)) {
                check(true, what + " (" + waited + " ticks)");
                return;
            }
            context.waitTicks(2);
        }
        check(false, what + " (not within " + maxTicks + " ticks)");
    }
}
