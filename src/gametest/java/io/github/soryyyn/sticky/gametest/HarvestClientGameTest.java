package io.github.soryyyn.sticky.gametest;

import com.mojang.logging.LogUtils;
import com.zurrtum.create.content.kinetics.base.KineticBlockEntity;
import com.zurrtum.create.content.kinetics.mechanicalArm.ArmInteractionPoint;
import com.zurrtum.create.content.kinetics.motor.CreativeMotorBlockEntity;
import com.zurrtum.create.content.kinetics.mixer.MixingRecipe;
import com.zurrtum.create.content.processing.basin.BasinBlockEntity;
import com.zurrtum.create.content.processing.basin.BasinInput;
import com.zurrtum.create.content.processing.burner.BlazeBurnerBlock;
import com.zurrtum.create.content.processing.burner.BlazeBurnerBlockEntity;
import com.zurrtum.create.foundation.blockEntity.behaviour.fluid.SmartFluidTankBehaviour;
import com.zurrtum.create.foundation.item.ItemHelper;
import com.zurrtum.create.infrastructure.fluids.FluidStack;
import io.github.soryyyn.sticky.StickyConfig;
import io.github.soryyyn.sticky.harvest.CombHiveArmPoint;
import io.github.soryyyn.sticky.harvest.CombHiveBlock;
import io.github.soryyyn.sticky.harvest.CombHiveContainer;
import io.github.soryyyn.sticky.honey.StickyFluids;
import io.github.soryyyn.sticky.registry.StickyBlocks;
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
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.PoiTypeTags;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BeehiveBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTypes;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.item.component.TypedEntityData;
import org.slf4j.Logger;

/**
 * The honey harvest: a Comb Hive takes empty combs (by hand and from a hopper above), bees bringing nectar cap them, a
 * hopper below takes the capped ones out (Create sees the hive as an inventory too, and an arm can work it), a
 * Mechanical Saw uncaps a comb into an uncapped comb and wax cappings, and a mixer over a heated basin spins 250 mB of
 * honey and the empty comb out of it and melts the cappings into Molten Wax.
 */
public class HarvestClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int Y = 200;
    private static final int Y1 = Y + 1;
    private static final BlockPos HIVE = new BlockPos(0, Y1 + 1, 0);
    private static final BlockPos CHEST = new BlockPos(1, Y1, 0);
    private static final BlockPos SAW = new BlockPos(6, Y1, 0);
    private static final BlockPos BASIN = new BlockPos(10, Y1 + 1, 0);
    private static final BlockPos MIXER = BASIN.above(2);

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
            // a mixer needs medium speed (30 RPM); a creative motor starts at 16
            server.runOnServer(s -> {
                if (s.overworld().getBlockEntity(MIXER.east().above()) instanceof CreativeMotorBlockEntity motor)
                    motor.generatedSpeed.setValue(64);
            });

            // a beehive to bees: the vanilla block entity, a bee home
            server.runOnServer(s -> {
                ServerLevel level = s.overworld();
                check(level.getBlockEntity(HIVE, BlockEntityTypes.BEEHIVE).isPresent(),
                    "the Comb Hive has the vanilla beehive block entity");
                check(level.getPoiManager().exists(HIVE, type -> type.is(PoiTypeTags.BEE_HOME)), "the Comb Hive is a bee home");
                check(level.getBlockState(HIVE).is(net.minecraft.tags.BlockTags.BEEHIVES), "the Comb Hive is a beehive");
            });

            // by hand: an empty comb goes in; with nothing capped an empty hand takes nothing
            server.runOnServer(s -> {
                InteractionResult in = use(s, HIVE, new ItemStack(StickyItems.EMPTY_COMB));
                check(in.consumesAction() && CombHiveBlock.combs(hive(s)) == 1, "an empty comb goes in by hand: "
                    + hive(s));
                check(!use(s, HIVE, ItemStack.EMPTY).consumesAction(), "nothing capped to take yet");
            });
            // a hopper above puts two more in; the one below takes none of the empty ones
            server.runOnServer(s -> {
                if (s.overworld().getBlockEntity(HIVE.above()) instanceof HopperBlockEntity hopper)
                    hopper.setItem(0, new ItemStack(StickyItems.EMPTY_COMB, 2));
            });
            waitUntil(context, server, s -> CombHiveBlock.combs(hive(s)) == 3, 100, "a hopper puts empty combs in");
            context.waitTicks(20);
            server.runOnServer(s -> check(count(s, StickyItems.EMPTY_COMB) == 0, "empty combs stay in the hive"));

            // Create sees an inventory, an arm a target of its own
            server.runOnServer(s -> {
                ServerLevel level = s.overworld();
                Container inventory = ItemHelper.getInventory(level, HIVE, level.getBlockState(HIVE), null,
                    Direction.UP);
                check(inventory instanceof CombHiveContainer, "Create finds the hive's combs: " + inventory);
                check(ArmInteractionPoint.create(level, HIVE, level.getBlockState(HIVE)) instanceof CombHiveArmPoint,
                    "a Mechanical Arm can work the hive");
            });

            // bees bring nectar: every few loads cap a comb, the capped ones come out below. One bee at a time: bees
            // leaving a hive in the same tick all start from its state before the tick, so together they bring one load
            for (int load = 0; load < 6; load++) {
                server.runOnServer(s -> {
                    if (s.overworld().getBlockEntity(HIVE) instanceof BeehiveBlockEntity hive)
                        hive.storeBee(nectarBee());
                });
                context.waitTicks(4);
                server.runCommand("kill @e[type=minecraft:bee]");
            }
            waitUntil(context, server, s -> count(s, StickyItems.CAPPED_COMB) >= 1, 100,
                "6 loads of nectar cap a comb, the hopper below takes it out");
            server.runOnServer(s -> {
                BlockState state = hive(s);
                check(CombHiveBlock.capped(state) == 0 && CombHiveBlock.combs(state) == 2,
                    "two empty combs left in the hive: " + state);
                check(state.getValue(CombHiveBlock.HONEY_LEVEL) == 6 - StickyConfig.NECTAR_PER_COMB
                    || state.getValue(CombHiveBlock.HONEY_LEVEL) == 7 - StickyConfig.NECTAR_PER_COMB,
                    "the rest of the nectar waits for the next comb: " + state);
                check(count(s, StickyItems.EMPTY_COMB) == 0, "still no empty comb taken out");
                // by hand too, sneaking for an empty one
                BlockState capped = CombHiveBlock.with(state, 1, 1);
                s.overworld().setBlock(HIVE, capped, Block.UPDATE_ALL);
            });
            server.runOnServer(s -> {
                ServerPlayer player = player(s);
                player.getInventory().clearContent();
                check(use(s, HIVE, ItemStack.EMPTY).consumesAction()
                    && player.getInventory().countItem(StickyItems.CAPPED_COMB) == 1, "an empty hand takes a capped comb");
            });

            // the saw cuts the caps off
            server.runOnServer(s -> drop(s, SAW.above(), new ItemStack(StickyItems.CAPPED_COMB)));
            AABB sawTop = new AABB(SAW.above()).inflate(1.5);
            waitUntil(context, server, s -> found(s, sawTop, StickyItems.UNCAPPED_COMB) == 1
                && found(s, sawTop, StickyItems.WAX_CAPPINGS) == 1, 300,
                "the saw uncaps a comb: uncapped comb and wax cappings");
            server.runOnServer(s -> LOGGER.info("saw speed {}", s.overworld().getBlockEntity(SAW)
                instanceof KineticBlockEntity saw ? saw.getSpeed() : "no saw"));

            // the mixer spins the honey out and melts the cappings (the basin is heated)
            server.runOnServer(s -> {
                if (!(s.overworld().getBlockEntity(BASIN) instanceof BasinBlockEntity basin))
                    return;
                basin.itemCapability.setItem(0, new ItemStack(StickyItems.UNCAPPED_COMB));
                basin.itemCapability.setItem(1, new ItemStack(StickyItems.WAX_CAPPINGS));
                basin.itemCapability.setChanged();
                // a creative burner stays lit
                if (s.overworld().getBlockEntity(BASIN.below()) instanceof BlazeBurnerBlockEntity burner) {
                    burner.isCreative = true;
                    s.overworld().setBlock(BASIN.below(), s.overworld().getBlockState(BASIN.below())
                        .setValue(BlazeBurnerBlock.HEAT_LEVEL, BlazeBurnerBlock.HeatLevel.KINDLED), Block.UPDATE_ALL);
                }
                check(s.getRecipeManager().byKey(ResourceKey.create(Registries.RECIPE,
                    Identifier.parse("create_sticky:mixing/uncapped_comb"))).isPresent(), "the extracting recipe is there");
            });
            context.waitTicks(40);
            server.runOnServer(s -> {
                if (!(s.overworld().getBlockEntity(BASIN) instanceof BasinBlockEntity basin))
                    return;
                BasinInput input = new BasinInput(basin);
                for (String id : List.of("create_sticky:mixing/uncapped_comb", "create_sticky:mixing/molten_wax_from_cappings"))
                    s.getRecipeManager().byKey(ResourceKey.create(Registries.RECIPE, Identifier.parse(id)))
                        .ifPresent(holder -> check(holder.value() instanceof MixingRecipe r
                            && r.matches(input, s.overworld()), id + " matches the basin"));
            });
            waitUntil(context, server, s -> fluid(s, honey()) >= 250 && fluid(s, StickyFluids.MOLTEN_WAX) >= 100
                && basinHas(s, StickyItems.EMPTY_COMB), 600, "the mixer makes 250 mB honey, the empty comb and 100 mB "
                + "Molten Wax");
            server.runOnServer(s -> {
                LOGGER.info("basin: honey {} mB, wax {} mB, burner {}", fluid(s, honey()),
                    fluid(s, StickyFluids.MOLTEN_WAX), s.overworld().getBlockState(BASIN.below()));
                if (s.overworld().getBlockEntity(MIXER) instanceof KineticBlockEntity mixer)
                    LOGGER.info("mixer speed {}", mixer.getSpeed());
                if (s.overworld().getBlockEntity(BASIN) instanceof BasinBlockEntity basin)
                    for (int i = 0; i < basin.itemCapability.getContainerSize(); i++)
                        if (!basin.itemCapability.getItem(i).isEmpty())
                            LOGGER.info("basin slot {}: {}", i, basin.itemCapability.getItem(i));
            });

            // a full hive, for the screenshot
            server.runOnServer(s -> {
                s.overworld().setBlock(HIVE, CombHiveBlock.with(hive(s), 1, 3), Block.UPDATE_ALL);
                look(player(s), Vec3.atBottomCenterOf(HIVE).add(-2.2, 1.2, 2.6), Vec3.atCenterOf(HIVE));
            });
            context.waitTicks(20);
            context.takeScreenshot("harvest_comb_hive");
            server.runOnServer(s -> look(player(s), new Vec3(6, Y1 + 2.5, 5.5), new Vec3(8, Y1 + 1, 0.5)));
            context.waitTicks(20);
            context.takeScreenshot("harvest_saw_mixer");
            context.runOnClient(mc -> {
                if (mc.gui.hud.isHidden())
                    mc.gui.hud.toggle();
            });
        }
        if (!failures.isEmpty())
            throw new AssertionError("Harvest test failed: " + failures);
        LOGGER.info("Harvest test done");
    }

    private static List<String> scene() {
        return List.of(
            "gamerule advance_time false", "gamerule advance_weather false", "weather clear", "time set 6000",
            "gamemode creative @a",
            "fill -6 " + Y + " -6 16 " + Y + " 6 minecraft:smooth_stone",
            "fill -6 " + Y1 + " -6 16 " + (Y + 10) + " 6 minecraft:air",
            // the hive faces south (bees go out there), a hopper above, one below into a chest
            setblock(HIVE, "create_sticky:comb_hive[facing=south]"),
            setblock(HIVE.above(), "minecraft:hopper[facing=down]"),
            setblock(HIVE.below(), "minecraft:hopper[facing=east]"),
            setblock(CHEST, "minecraft:chest"),
            // a saw facing up, turned along x by a motor beside it
            setblock(SAW, "create:mechanical_saw[facing=up,axis_along_first=true]"),
            setblock(SAW.west(), "create:creative_motor[facing=east]"),
            // a lit blaze burner under a basin, a mixer two above it, turned by a cogwheel beside it
            setblock(BASIN.below(), "create:blaze_burner[blaze=kindled]"),
            setblock(BASIN, "create:basin"),
            setblock(MIXER, "create:mechanical_mixer"),
            setblock(MIXER.east(), "create:cogwheel[axis=y]"),
            setblock(MIXER.east().above(), "create:creative_motor[facing=down]"),
            "tp @a 4 " + Y1 + " 6");
    }

    /** A bee with nectar that leaves the hive on its next tick. */
    private static BeehiveBlockEntity.Occupant nectarBee() {
        CompoundTag tag = new CompoundTag();
        tag.putBoolean("HasNectar", true);
        return new BeehiveBlockEntity.Occupant(TypedEntityData.of(EntityTypes.BEE, tag), 0, 0);
    }

    private static Fluid honey() {
        return BuiltInRegistries.FLUID.getValue(Identifier.parse("create:honey"));
    }

    /** Millibuckets of {@code fluid} in the basin's output. */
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

    private static boolean basinHas(MinecraftServer s, Item item) {
        if (!(s.overworld().getBlockEntity(BASIN) instanceof BasinBlockEntity basin))
            return false;
        for (int i = 0; i < basin.itemCapability.getContainerSize(); i++)
            if (basin.itemCapability.getItem(i).is(item))
                return true;
        return false;
    }

    private static BlockState hive(MinecraftServer s) {
        return s.overworld().getBlockState(HIVE);
    }

    /** How many of {@code item} the chest under the hive got. */
    private static int count(MinecraftServer s, Item item) {
        return s.overworld().getBlockEntity(CHEST) instanceof ChestBlockEntity chest ? chest.countItem(item) : 0;
    }

    private static void drop(MinecraftServer s, BlockPos pos, ItemStack stack) {
        ItemEntity entity = new ItemEntity(s.overworld(), pos.getX() + 0.5, pos.getY() + 0.1, pos.getZ() + 0.5, stack);
        entity.setDeltaMovement(Vec3.ZERO);
        s.overworld().addFreshEntity(entity);
    }

    private static int found(MinecraftServer s, AABB area, Item item) {
        int count = 0;
        for (ItemEntity entity : s.overworld().getEntitiesOfClass(ItemEntity.class, area))
            if (entity.getItem().is(item))
                count += entity.getItem().getCount();
        return count;
    }

    private static InteractionResult use(MinecraftServer s, BlockPos pos, ItemStack stack) {
        ServerPlayer player = player(s);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos).add(0, 0.5, 0), Direction.UP, pos, false);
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
