package io.github.soryyyn.sticky.gametest;

import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.alchemy.PotionContents;
import java.util.Arrays;
import com.zurrtum.create.content.trains.entity.Train;
import io.github.soryyyn.sticky.tracks.HoneyedTracks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.BlockState;
import io.github.soryyyn.sticky.duster.PollenDusterBlockEntity;
import com.mojang.logging.LogUtils;
import com.zurrtum.create.AllFluids;
import com.zurrtum.create.content.kinetics.base.KineticBlockEntity;
import com.zurrtum.create.content.kinetics.mechanicalArm.ArmInteractionPoint;
import com.zurrtum.create.content.kinetics.mechanicalArm.ArmInteractionPointType;
import io.github.soryyyn.sticky.grease.Grease;
import io.github.soryyyn.sticky.grease.GreaseArmPoint;
import io.github.soryyyn.sticky.grease.GreasedMachine;
import io.github.soryyyn.sticky.grease.HoneyGreaseItem;
import com.zurrtum.create.content.kinetics.deployer.DeployerBlockEntity;
import com.zurrtum.create.content.logistics.box.PackageItem;
import com.zurrtum.create.content.processing.basin.BasinBlockEntity;
import com.zurrtum.create.content.processing.burner.BlazeBurnerBlockEntity;
import com.zurrtum.create.infrastructure.fluids.FluidStack;
import io.github.soryyyn.sticky.CreateSticky;
import io.github.soryyyn.sticky.bee.BeeVariant;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.crafting.Recipe;
import io.github.soryyyn.sticky.flight.BeeFlights;
import io.github.soryyyn.sticky.hive.ApiaryBlockEntity;
import io.github.soryyyn.sticky.honey.StickyFluids;
import io.github.soryyyn.sticky.registry.StickyBlocks;
import io.github.soryyyn.sticky.registry.StickyItems;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.animal.bee.Bee;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.BlockHitResult;
import com.zurrtum.create.content.kinetics.fan.EncasedFanBlockEntity;
import com.zurrtum.create.content.kinetics.motor.CreativeMotorBlockEntity;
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
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

/**
 * The honey features: Bulk Waxing (an encased fan blowing through a honeycomb block waxes copper, also Create's, and
 * turns string into candles; mobs in the stream get slow), and Royal Jelly: pollen sheared off bees full of nectar (by
 * hand and by a deployer), mixed with honey and glow berries over a superheated blaze burner, and a hive running on it
 * whose bees fly 1.5 times as fast. Honey Grease: a greased machine puts a quarter less stress on its network until
 * it wears off; a Mechanical Arm can bring the tube.
 */
public class HoneyClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int Y = 200;
    private static final int Y1 = Y + 1;
    private static final BlockPos FAN = new BlockPos(0, Y1, 0);
    private static final BlockPos SHEAR_BEE = new BlockPos(-6, Y1, -5);
    private static final BlockPos DEPLOYER = new BlockPos(2, Y1, -6);
    private static final BlockPos BURNER = new BlockPos(-6, Y1, 4);
    private static final BlockPos BASIN = BURNER.above();
    private static final BlockPos MIXER = BURNER.above(3);
    private static final BlockPos HIVE_A = new BlockPos(-8, Y1, 7);
    private static final BlockPos HIVE_B = new BlockPos(8, Y1, 7);
    private static final BlockPos GREASE_MIXER = new BlockPos(6, Y1, -2);
    private static final BlockPos JELLY_PISTON = new BlockPos(-12, Y1, -6);
    private static final BlockPos GREASE_MILLSTONE = new BlockPos(10, Y1, -2);
    private static final BlockPos DUSTER = new BlockPos(-8, Y1 + 3, -2);
    private static final BlockPos TRACK = new BlockPos(3, Y1, 3);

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

            // a fast creative motor turns the fan; the honeycomb block goes on the side the air comes out of
            Direction[] flow = new Direction[1];
            server.runOnServer(s -> {
                if (s.overworld().getBlockEntity(FAN.west()) instanceof CreativeMotorBlockEntity motor)
                    motor.generatedSpeed.setValue(128);
            });
            context.waitTicks(10);
            server.runOnServer(s -> {
                EncasedFanBlockEntity fan = s.overworld().getBlockEntity(FAN) instanceof EncasedFanBlockEntity f ? f : null;
                flow[0] = fan == null ? null : fan.getAirFlowDirection();
                check(flow[0] == Direction.EAST, "fan blows east, away from the motor: " + flow[0]);
            });
            Direction d = Direction.EAST;
            BlockPos items = FAN.relative(d, 3);
            server.runOnServer(s -> {
                ServerLevel level = s.overworld();
                level.setBlockAndUpdate(FAN.relative(d), Blocks.HONEYCOMB_BLOCK.defaultBlockState());
                level.setBlockAndUpdate(FAN.relative(d, 5), Blocks.GLASS.defaultBlockState());
                for (Item item : List.of(item("minecraft:copper_block"), item("create:copper_shingles"), Items.STRING, Items.COBBLESTONE)) {
                    ItemEntity entity = new ItemEntity(level, items.getX() + 0.5, Y1 + 0.2, items.getZ() + 0.5,
                        new ItemStack(item, 8));
                    entity.setDeltaMovement(Vec3.ZERO);
                    entity.setPickUpDelay(32767);
                    level.addFreshEntity(entity);
                }
                Pig pig = EntityTypes.PIG.create(level, EntitySpawnReason.COMMAND);
                if (pig != null) {
                    pig.snapTo(FAN.relative(d, 2).getX() + 0.5, Y1, FAN.relative(d, 2).getZ() + 0.5, 0, 0);
                    pig.setNoAi(true);
                    level.addFreshEntity(pig);
                }
            });
            shot(context, server, "bulk_waxing", Vec3.atBottomCenterOf(FAN.relative(d, 3)).add(0, 1.5, 4.5),
                Vec3.atCenterOf(FAN.relative(d, 2)));
            AABB stream = new AABB(FAN).expandTowards(Vec3.atLowerCornerOf(d.getUnitVec3i()).scale(5)).inflate(1.5, 1, 1.5);
            waitUntil(context, server, s -> found(s, stream, item("minecraft:waxed_copper_block")) == 8
                && found(s, stream, item("create:waxed_copper_shingles")) == 8 && found(s, stream, Items.CANDLE) == 8,
                600, "waxing: copper, Create shingles and string done");
            server.runOnServer(s -> {
                check(found(s, stream, item("minecraft:waxed_copper_block")) == 8, "copper blocks waxed: "
                    + found(s, stream, item("minecraft:waxed_copper_block")));
                check(found(s, stream, item("create:waxed_copper_shingles")) == 8, "Create's copper shingles waxed: "
                    + found(s, stream, item("create:waxed_copper_shingles")));
                check(found(s, stream, Items.CANDLE) == 8, "string made into candles: " + found(s, stream, Items.CANDLE));
                check(found(s, stream, Items.COBBLESTONE) == 8, "cobblestone left alone: "
                    + found(s, stream, Items.COBBLESTONE));
                List<Pig> pigs = s.overworld().getEntitiesOfClass(Pig.class, stream);
                check(!pigs.isEmpty() && pigs.getFirst().hasEffect(MobEffects.SLOWNESS), "a pig in the stream gets slow");
            });
            context.takeScreenshot("bulk_waxing_done");

            // pollen: shears on a bee full of nectar, once; then it needs a flower again
            server.runOnServer(s -> {
                ServerLevel level = s.overworld();
                Bee bee = nectarBee(level, Vec3.atBottomCenterOf(SHEAR_BEE).add(0, 0.3, 0));
                ServerPlayer player = player(s);
                player.teleportTo(SHEAR_BEE.getX() + 0.5, Y1, SHEAR_BEE.getZ() + 2.5);
                // in creative, tools don't wear
                player.setGameMode(GameType.SURVIVAL);
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SHEARS));
                InteractionResult first = player.interactOn(bee, InteractionHand.MAIN_HAND, bee.position());
                check(first.consumesAction() && !bee.hasNectar(), "shears take the pollen: " + first);
                InteractionResult second = player.interactOn(bee, InteractionHand.MAIN_HAND, bee.position());
                check(!second.consumesAction(), "no nectar, no pollen: " + second);
                check(player.getMainHandItem().getDamageValue() == 1, "shears worn once: "
                    + player.getMainHandItem().getDamageValue());
                player.setGameMode(GameType.CREATIVE);
            });
            context.waitTicks(5);
            server.runOnServer(s -> check(found(s, new AABB(SHEAR_BEE).inflate(3), StickyItems.POLLEN) == 1,
                "one pollen dropped: " + found(s, new AABB(SHEAR_BEE).inflate(3), StickyItems.POLLEN)));

            // honeycomb holds stored pollen: crushing wheels get it out
            server.runOnServer(s -> {
                ResourceKey<Recipe<?>> key = ResourceKey.create(Registries.RECIPE,
                    CreateSticky.asResource("crushing/honeycomb"));
                check(s.getRecipeManager().byKey(key).isPresent(), "honeycomb crushes into pollen");
            });

            // a deployer with shears does it too
            server.runOnServer(s -> {
                ServerLevel level = s.overworld();
                if (level.getBlockEntity(DEPLOYER.north()) instanceof CreativeMotorBlockEntity motor)
                    motor.generatedSpeed.setValue(64);
                if (level.getBlockEntity(DEPLOYER) instanceof DeployerBlockEntity deployer) {
                    deployer.mode = DeployerBlockEntity.Mode.USE;
                    // the deployer holds what its player holds
                    deployer.getPlayer().cast().setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SHEARS));
                    deployer.heldItem = deployer.getPlayer().cast().getMainHandItem();
                    deployer.notifyUpdate();
                }
                nectarBee(level, Vec3.atBottomCenterOf(DEPLOYER.east(2)).add(0, 0.3, 0));
            });
            AABB reach = new AABB(DEPLOYER).inflate(4);
            waitUntil(context, server, s -> s.overworld().getEntitiesOfClass(Bee.class, reach).stream()
                .noneMatch(Bee::hasNectar), 200, "the deployer shears the bee");
            context.waitTicks(10);
            server.runOnServer(s -> {
                int kept = s.overworld().getBlockEntity(DEPLOYER) instanceof DeployerBlockEntity deployer
                    ? deployer.overflowItems.stream().filter(stack -> stack.is(StickyItems.POLLEN))
                    .mapToInt(ItemStack::getCount).sum()
                    + deployer.getPlayer().cast().getInventory().countItem(StickyItems.POLLEN) : 0;
                check(found(s, reach, StickyItems.POLLEN) + kept == 1, "the deployer's bee gave one pollen: "
                    + found(s, reach, StickyItems.POLLEN) + " dropped, " + kept + " in the deployer");
            });
            shot(context, server, "pollen_deployer", Vec3.atBottomCenterOf(DEPLOYER.east()).add(0, 0.5, 4),
                Vec3.atCenterOf(DEPLOYER.east()));

            // Royal Jelly: honey, 4 pollen and a glow berry in a basin, mixed over a superheated blaze burner
            server.runOnServer(s -> {
                ServerLevel level = s.overworld();
                // a blaze cake superheats the burner
                check(use(s, BURNER, new ItemStack(com.zurrtum.create.AllItems.BLAZE_CAKE)).consumesAction()
                    && level.getBlockEntity(BURNER) instanceof BlazeBurnerBlockEntity burner
                    && burner.getActiveFuel() == BlazeBurnerBlockEntity.FuelType.SPECIAL, "the burner takes a blaze cake");
                if (level.getBlockEntity(MIXER.east().above()) instanceof CreativeMotorBlockEntity motor)
                    motor.generatedSpeed.setValue(128);
                if (level.getBlockEntity(BASIN) instanceof BasinBlockEntity basin)
                    check(basin.fluidCapability.insert(new FluidStack(AllFluids.HONEY, 81000)) == 81000,
                        "1000 mB honey in the basin");
                for (ItemStack stack : List.of(new ItemStack(StickyItems.POLLEN, 4), new ItemStack(Items.GLOW_BERRIES))) {
                    ItemEntity entity = new ItemEntity(level, BASIN.getX() + 0.5, BASIN.getY() + 0.9,
                        BASIN.getZ() + 0.5, stack);
                    entity.setDeltaMovement(Vec3.ZERO);
                    level.addFreshEntity(entity);
                }
            });
            waitUntil(context, server, s -> jelly(s) >= 20250, 600, "the mixer makes Royal Jelly");
            server.runOnServer(s -> check(jelly(s) == 20250, "250 mB of Royal Jelly: " + jelly(s) / 81 + " mB"));
            shot(context, server, "royal_jelly_mixing", Vec3.atBottomCenterOf(BASIN).add(2.5, 0.5, 2.5),
                Vec3.atCenterOf(BASIN.above()));

            // a hive on Royal Jelly: bucket in, honey refused while jelly is in, bees fly 1.5 times as fast
            server.runOnServer(s -> {
                ServerLevel level = s.overworld();
                level.setBlockAndUpdate(HIVE_A, StickyBlocks.APIARY.defaultBlockState());
                level.setBlockAndUpdate(HIVE_B, StickyBlocks.APIARY.defaultBlockState());
            });
            context.waitTicks(5);
            long[] left = new long[1];
            server.runOnServer(s -> {
                ApiaryBlockEntity a = hive(s, HIVE_A);
                ApiaryBlockEntity b = hive(s, HIVE_B);
                ServerPlayer player = player(s);
                player.setGameMode(GameType.SURVIVAL);
                InteractionResult bucket = use(s, HIVE_A, new ItemStack(StickyFluids.ROYAL_JELLY_BUCKET));
                check(bucket.consumesAction() && a.honey().royalJelly() && a.honey().millibuckets() == 1000,
                    "Royal Jelly bucket fills the hive: " + a.honey().millibuckets() + " mB");
                check(player.getMainHandItem().is(Items.BUCKET), "empty bucket comes back");
                InteractionResult honey = use(s, HIVE_A, new ItemStack(Items.HONEY_BOTTLE));
                check(!honey.consumesAction() && a.honey().millibuckets() == 1000, "no honey on top of jelly: " + honey);
                player.setGameMode(GameType.CREATIVE);
                a.addBee(BeeVariant.COMMON);
                a.addressFilter = "Jelly A";
                a.filterChanged();
                b.addressFilter = "Jelly B";
                b.filterChanged();
                a.receive(box(List.of(new ItemStack(Items.APPLE, 3)), "Jelly B"), true);
            });
            waitUntil(context, server, s -> BeeFlights.get(s).size() == 1, 40, "a bee leaves the jelly hive");
            server.runOnServer(s -> left[0] = BeeFlights.now(s));
            waitUntil(context, server, s -> packages(hive(s, HIVE_B)) == 1, 120, "the package arrives");
            server.runOnServer(s -> {
                long took = BeeFlights.now(s) - left[0];
                // 16 blocks: 2 s + 1 s per 16 blocks = 60 ticks on honey, 40 on jelly (1.5 times as fast)
                check(took >= 36 && took <= 46, "on jelly the trip takes 40 ticks: " + took + " ticks");
            });

            // a Royal Jelly Block is a honey block: a piston drags what sticks to it, but not slime
            server.runOnServer(s -> {
                ServerLevel level = s.overworld();
                level.setBlockAndUpdate(JELLY_PISTON, Blocks.PISTON.defaultBlockState()
                    .setValue(net.minecraft.world.level.block.piston.PistonBaseBlock.FACING, Direction.EAST));
                level.setBlockAndUpdate(JELLY_PISTON.east(), StickyBlocks.ROYAL_JELLY_BLOCK.defaultBlockState());
                level.setBlockAndUpdate(JELLY_PISTON.east().south(), Blocks.STONE.defaultBlockState());
                level.setBlockAndUpdate(JELLY_PISTON.east().above(), Blocks.SLIME_BLOCK.defaultBlockState());
                level.setBlockAndUpdate(JELLY_PISTON.west(), Blocks.REDSTONE_BLOCK.defaultBlockState());
            });
            context.waitTicks(10);
            server.runOnServer(s -> {
                ServerLevel level = s.overworld();
                check(level.getBlockState(JELLY_PISTON.east(2)).is(StickyBlocks.ROYAL_JELLY_BLOCK), "jelly pushed");
                check(level.getBlockState(JELLY_PISTON.east(2).south()).is(Blocks.STONE), "stone stuck to it moved");
                check(level.getBlockState(JELLY_PISTON.east().above()).is(Blocks.SLIME_BLOCK), "slime stayed");
            });

            // Honey Grease: a quarter less stress until the machine has turned 10,000 times; one coat at a time
            float[] stress = new float[1];
            server.runOnServer(s -> {
                if (s.overworld().getBlockEntity(GREASE_MIXER.east().above()) instanceof CreativeMotorBlockEntity motor)
                    motor.generatedSpeed.setValue(256);
            });
            context.waitTicks(10);
            server.runOnServer(s -> {
                KineticBlockEntity mixer = kinetic(s, GREASE_MIXER);
                stress[0] = mixer.getOrCreateNetwork().calculateStress();
                check(stress[0] > 0 && !Grease.greased(mixer), "the mixer loads its network: " + stress[0]);
                ServerPlayer player = player(s);
                player.setGameMode(GameType.SURVIVAL);
                InteractionResult first = use(s, GREASE_MIXER, new ItemStack(StickyItems.HONEY_GREASE));
                float greased = mixer.getOrCreateNetwork().calculateStress();
                check(first.consumesAction() && Grease.greased(mixer), "the tube greases the mixer: " + first);
                check(Math.abs(greased - stress[0] * 0.75f) < 0.01f, "a quarter less stress: " + stress[0] + " -> "
                    + greased);
                check(HoneyGreaseItem.uses(player.getMainHandItem()) == 4, "one coat used: "
                    + HoneyGreaseItem.uses(player.getMainHandItem()));
                InteractionResult second = player.gameMode.useItemOn(player, s.overworld(), player.getMainHandItem(),
                    InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(GREASE_MIXER), Direction.NORTH,
                        GREASE_MIXER, false));
                check(!second.consumesAction() && HoneyGreaseItem.uses(player.getMainHandItem()) == 4,
                    "no second coat while greased: " + second);
                ItemStack last = new ItemStack(StickyItems.HONEY_GREASE);
                last.set(io.github.soryyyn.sticky.registry.StickyDataComponents.GREASE_USES, 1);
                check(HoneyGreaseItem.useUp(last).is(StickyItems.GREASE_TUBE), "the last coat leaves an empty tube");
                player.setGameMode(GameType.CREATIVE);
                // nearly worn: at 256 RPM a turn takes under 5 ticks
                ((GreasedMachine) mixer).create_sticky$setGrease(5);
            });
            waitUntil(context, server, s -> !Grease.greased(kinetic(s, GREASE_MIXER)), 100, "the grease wears off");
            server.runOnServer(s -> {
                float after = kinetic(s, GREASE_MIXER).getOrCreateNetwork().calculateStress();
                check(Math.abs(after - stress[0]) < 0.01f, "full stress again: " + after);
            });

            // a Mechanical Arm brings the tube: the mixer is a grease target, the millstone keeps its own target
            server.runOnServer(s -> {
                ServerLevel level = s.overworld();
                ArmInteractionPoint point = ArmInteractionPoint.create(level, GREASE_MIXER,
                    level.getBlockState(GREASE_MIXER));
                check(point instanceof GreaseArmPoint, "the arm sees the mixer as a grease target: " + point);
                check(ArmInteractionPointType.getPrimaryType(level, GREASE_MILLSTONE,
                    level.getBlockState(GREASE_MILLSTONE)) != GreaseArmPoint.TYPE, "the millstone stays a millstone");
                ItemStack tube = new ItemStack(StickyItems.HONEY_GREASE);
                ItemStack apple = new ItemStack(Items.APPLE);
                check(point.insert(null, apple, true) == apple, "the arm only greases with a tube");
                ItemStack back = point.insert(null, tube, false);
                check(Grease.greased(kinetic(s, GREASE_MIXER)) && HoneyGreaseItem.uses(back) == 4,
                    "the arm greases and keeps the tube: " + HoneyGreaseItem.uses(back));
                check(point.insert(null, back, true) == back, "and refuses a second coat");
            });

            // Pollen Duster: hung 3 blocks above a field, facing down, it grows the crops in the 5x5x5 under it
            BlockPos field = DUSTER.below(3);
            List<BlockPos> inside = List.of(field.offset(-2, 0, -2), field.offset(2, 0, 2), field);
            BlockPos outside = field.offset(3, 0, 0);
            server.runCommand("gamerule random_tick_speed 0");
            server.runOnServer(s -> {
                ServerLevel level = s.overworld();
                for (int dx = -2; dx <= 3; dx++)
                    for (int dz = -2; dz <= 2; dz++)
                        level.setBlockAndUpdate(field.offset(dx, -1, dz), Blocks.FARMLAND.defaultBlockState());
                for (BlockPos crop : inside)
                    level.setBlockAndUpdate(crop, Blocks.WHEAT.defaultBlockState());
                level.setBlockAndUpdate(outside, Blocks.WHEAT.defaultBlockState());
                if (level.getBlockEntity(DUSTER) instanceof PollenDusterBlockEntity duster) {
                    duster.pollen.setItem(0, new ItemStack(StickyItems.POLLEN, 3));
                    duster.pollen.setChanged();
                }
                if (level.getBlockEntity(DUSTER.above()) instanceof CreativeMotorBlockEntity motor)
                    motor.generatedSpeed.setValue(64);
                check(PollenDusterBlockEntity.interval(16) == 120 && PollenDusterBlockEntity.interval(64) == 30
                    && PollenDusterBlockEntity.interval(256) == 10, "faster shafts dust more often");
            });
            waitUntil(context, server, s -> inside.stream().anyMatch(crop -> wheatAge(s, crop) > 0), 200,
                "the duster grows a crop under it");
            server.runOnServer(s -> {
                PollenDusterBlockEntity duster = (PollenDusterBlockEntity) s.overworld().getBlockEntity(DUSTER);
                check(duster.pollenCount() == 2, "the first pollen dusts several times: " + duster.pollenCount() + " left");
                if (s.overworld().getBlockEntity(DUSTER.above()) instanceof CreativeMotorBlockEntity motor)
                    motor.generatedSpeed.setValue(128);
            });
            context.waitTicks(10);
            check(context.computeOnClient(mc -> mc.level.getBlockEntity(DUSTER) instanceof PollenDusterBlockEntity seen
                && seen.dusting()), "the client knows it blows pollen");
            shot(context, server, "pollen_duster", Vec3.atBottomCenterOf(field).add(0, 1, 7),
                Vec3.atBottomCenterOf(field).add(0, 1.2, 0));
            waitUntil(context, server, s -> inside.stream().allMatch(crop -> wheatAge(s, crop) > 0), 900,
                "it reaches the corners of its 5x5");
            server.runOnServer(s -> check(wheatAge(s, outside) == 0, "it leaves the wheat outside its 5x5 alone"));
            server.runCommand("gamerule random_tick_speed 3");

            // Honeyed Tracks: a honey bottle coats a track, water washes it off, trains on it brake to a quarter
            server.runCommand(setblock(TRACK, "create:track[shape=xo]"));
            server.runCommand(setblock(TRACK.east(), "create:track[shape=xo]"));
            context.waitTicks(5);
            server.runOnServer(s -> {
                ServerLevel level = s.overworld();
                ServerPlayer player = player(s);
                player.setGameMode(GameType.SURVIVAL);
                InteractionResult honey = use(s, TRACK, new ItemStack(Items.HONEY_BOTTLE));
                check(honey.consumesAction() && HoneyedTracks.honeyed(level, TRACK), "a honey bottle honeys the track: "
                    + honey);
                check(player.getMainHandItem().is(Items.GLASS_BOTTLE), "the bottle comes back empty: "
                    + player.getMainHandItem());
                check(!use(s, TRACK, new ItemStack(Items.HONEY_BOTTLE)).consumesAction(), "no second coat");
                check(use(s, TRACK.east(), new ItemStack(Items.HONEY_BOTTLE)).consumesAction()
                    && HoneyedTracks.honeyed(level, TRACK.east()), "the next track too");
                ItemStack water = PotionContents.createItemStack(Items.POTION, Potions.WATER);
                check(use(s, TRACK.east(), water).consumesAction() && !HoneyedTracks.honeyed(level, TRACK.east()),
                    "a water bottle washes it off");
                player.setGameMode(GameType.CREATIVE);
            });
            context.waitTicks(10);
            check(context.computeOnClient(mc -> HoneyedTracks.in(mc.level.getChunkAt(TRACK)).equals(List.of(TRACK))),
                "the client knows which track is honeyed");
            shot(context, server, "honeyed_track", Vec3.atBottomCenterOf(TRACK).add(0.5, 1.5, 2.5),
                Vec3.atCenterOf(TRACK));
            double[] speed = {1.0};
            for (int tick = 0; tick < 60; tick++)
                speed[0] = HoneyedTracks.brakedSpeed(speed[0], 1.0, 0.01);
            check(Math.abs(speed[0] - 0.25) < 1e-9, "on honey a train brakes to a quarter of its top speed: " + speed[0]);
            double once = HoneyedTracks.brakedSpeed(-1.0, 1.0, 0.01);
            check(once < -0.25 && once > -1.0, "it brakes backwards too, not all at once: " + once);
            check(HoneyedTracks.brakedSpeed(0.2, 1.0, 0.01) == 0.2, "a slow train isn't held back");
            check(Arrays.stream(Train.class.getDeclaredFields()).anyMatch(f -> f.getName().contains("onHoney")),
                "the train mixin applies");
            server.runOnServer(s -> {
                s.overworld().removeBlock(TRACK, false);
                check(!HoneyedTracks.honeyed(s.overworld(), TRACK)
                    && HoneyedTracks.in(s.overworld().getChunkAt(TRACK)).isEmpty(), "breaking the track drops its honey");
            });
        }
        if (!failures.isEmpty())
            throw new AssertionError("Honey test failed: " + failures);
        LOGGER.info("Honey test passed");
    }

    private static Bee nectarBee(ServerLevel level, Vec3 pos) {
        Bee bee = EntityTypes.BEE.create(level, EntitySpawnReason.COMMAND);
        bee.snapTo(pos.x, pos.y, pos.z, 0, 0);
        bee.setNoAi(true);
        bee.setNoGravity(true);
        level.addFreshEntity(bee);
        // a bee back from a flower (nectar is private: set it the way a saved bee loads)
        net.minecraft.world.level.storage.TagValueOutput out = net.minecraft.world.level.storage.TagValueOutput
            .createWithContext(net.minecraft.util.ProblemReporter.DISCARDING, level.registryAccess());
        bee.saveWithoutId(out);
        net.minecraft.nbt.CompoundTag tag = out.buildResult();
        tag.putBoolean(Bee.TAG_HAS_NECTAR, true);
        bee.load(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING,
            level.registryAccess(), tag));
        return bee;
    }

    private static int wheatAge(MinecraftServer s, BlockPos pos) {
        BlockState state = s.overworld().getBlockState(pos);
        return state.is(Blocks.WHEAT) ? state.getValue(BlockStateProperties.AGE_7) : -1;
    }

    private static KineticBlockEntity kinetic(MinecraftServer s, BlockPos pos) {
        return (KineticBlockEntity) s.overworld().getBlockEntity(pos);
    }

    private static int jelly(MinecraftServer s) {
        return s.overworld().getBlockEntity(BASIN) instanceof BasinBlockEntity basin
            ? basin.fluidCapability.count(stack -> StickyFluids.isRoyalJelly(stack.getFluid())).getAmount() : 0;
    }

    private static ApiaryBlockEntity hive(MinecraftServer s, BlockPos pos) {
        return s.overworld().getBlockEntity(pos) instanceof ApiaryBlockEntity hive ? hive : null;
    }

    private static int packages(ApiaryBlockEntity hive) {
        int count = 0;
        for (int slot = 0; hive != null && slot < hive.inventory.getContainerSize(); slot++)
            if (PackageItem.isPackage(hive.inventory.getItem(slot)))
                count++;
        return count;
    }

    private static ItemStack box(List<ItemStack> stacks, String address) {
        ItemStack box = PackageItem.containing(stacks);
        PackageItem.addAddress(box, address);
        return box;
    }

    private static InteractionResult use(MinecraftServer s, BlockPos pos, ItemStack stack) {
        ServerPlayer player = player(s);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos).add(0, 0.5, 0), Direction.UP, pos, false);
        return player.gameMode.useItemOn(player, s.overworld(), stack, InteractionHand.MAIN_HAND, hit);
    }

    private static Item item(String id) {
        return BuiltInRegistries.ITEM.getValue(Identifier.parse(id));
    }

    private static int found(MinecraftServer s, AABB area, Item item) {
        int count = 0;
        for (ItemEntity entity : s.overworld().getEntitiesOfClass(ItemEntity.class, area))
            if (entity.getItem().is(item))
                count += entity.getItem().getCount();
        return count;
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

    private static List<String> scene() {
        return List.of(
            "gamerule advance_time false", "gamerule advance_weather false", "weather clear", "time set 6000",
            "gamemode creative @a",
            "fill -10 " + Y + " -8 10 " + Y + " 8 minecraft:smooth_stone",
            "fill -10 " + Y1 + " -8 10 " + (Y + 10) + " 8 minecraft:air",
            "setblock " + (FAN.getX() - 1) + " " + Y1 + " " + FAN.getZ() + " create:creative_motor[facing=east]",
            "setblock " + FAN.getX() + " " + Y1 + " " + FAN.getZ() + " create:encased_fan[facing=east]",
            // a deployer takes its shaft from the side (along z when it faces east)
            setblock(DEPLOYER.north(), "create:creative_motor[facing=south]"),
            setblock(DEPLOYER, "create:deployer[facing=east,axis_along_first=false]"),
            setblock(BURNER, "create:blaze_burner[blaze=seething]"),
            setblock(BASIN, "create:basin"),
            setblock(MIXER, "create:mechanical_mixer"),
            // a mixer is a cog: it turns with a cogwheel beside it, not a shaft above
            setblock(MIXER.east(), "create:cogwheel[axis=y]"),
            setblock(MIXER.east().above(), "create:creative_motor[facing=down]"),
            setblock(GREASE_MIXER, "create:mechanical_mixer"),
            setblock(GREASE_MIXER.east(), "create:cogwheel[axis=y]"),
            setblock(GREASE_MIXER.east().above(), "create:creative_motor[facing=down]"),
            setblock(GREASE_MILLSTONE, "create:millstone"),
            setblock(DUSTER.above(), "create:creative_motor[facing=down]"),
            setblock(DUSTER, "create_sticky:pollen_duster[facing=down]"),
            "tp @a 0 " + Y1 + " 6");
    }

    private static String setblock(BlockPos pos, String block) {
        return "setblock " + pos.getX() + " " + pos.getY() + " " + pos.getZ() + " " + block;
    }

    private static void shot(ClientGameTestContext context, TestServerContext server, String name, Vec3 feet,
        Vec3 target) {
        server.runOnServer(s -> look(player(s), feet, target));
        context.waitTicks(30);
        context.takeScreenshot(name);
    }

    private static ServerPlayer player(MinecraftServer server) {
        return server.getPlayerList().getPlayers().getFirst();
    }

    private static void look(ServerPlayer player, Vec3 feet, Vec3 target) {
        Vec3 eye = feet.add(0, player.getEyeHeight(), 0);
        Vec3 d = target.subtract(eye);
        float yaw = (float) (Mth.atan2(-d.x, d.z) * Mth.RAD_TO_DEG);
        float pitch = (float) (-Mth.atan2(d.y, d.horizontalDistance()) * Mth.RAD_TO_DEG);
        player.getAbilities().flying = true;
        player.onUpdateAbilities();
        player.teleportTo(player.level(), feet.x, feet.y, feet.z, Set.of(), yaw, pitch, true);
    }
}
