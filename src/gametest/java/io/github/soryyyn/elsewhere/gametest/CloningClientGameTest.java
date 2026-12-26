package io.github.soryyyn.elsewhere.gametest;

import com.mojang.logging.LogUtils;
import com.zurrtum.create.AllItems;
import com.zurrtum.create.api.stress.BlockStressValues;
import com.zurrtum.create.content.fluids.FluidPropagator;
import com.zurrtum.create.content.kinetics.base.IRotate;
import com.zurrtum.create.content.kinetics.motor.CreativeMotorBlockEntity;
import com.zurrtum.create.content.processing.basin.BasinBlockEntity;
import com.zurrtum.create.infrastructure.fluids.FluidStack;
import io.github.soryyyn.elsewhere.ElsewhereConfig;
import io.github.soryyyn.elsewhere.fluid.ElsewhereFluids;
import io.github.soryyyn.elsewhere.unstablematter.CloneSamples;
import io.github.soryyyn.elsewhere.unstablematter.Cloning;
import io.github.soryyyn.elsewhere.unstablematter.CloningChamberBlockEntity;
import io.github.soryyyn.elsewhere.unstablematter.UnstableMatterTank;
import io.github.soryyyn.elsewhere.unstablematter.SamplingSyringeItem;
import io.github.soryyyn.elsewhere.registry.ElsewhereBlocks;
import io.github.soryyyn.elsewhere.registry.ElsewhereDataComponents;
import io.github.soryyyn.elsewhere.registry.ElsewhereItems;
import io.github.soryyyn.elsewhere.registry.ElsewhereSounds;
import java.util.ArrayList;
import java.util.DoubleSummaryStatistics;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.protocol.game.ServerboundInteractPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.client.renderer.item.TrackingItemStackRenderState;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.data.AtlasIds;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.ConversionParams;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.cubemob.Slime;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

/**
 * Cloning: the Sampling Syringe samples mobs (through the real interact packet, so a villager does not trade), once each,
 * one kind per syringe, 30 at most, never a boss; a full one sets a Cloning Chamber's mob; the chamber turns
 * Unstable Matter (piped in from the top only) into unstable copies, 3 to 6 a batch like a spawner, bubbling before each
 * batch comes out, with nothing turning it, waits when crowded or out of Unstable Matter; copies do not breed or trade, give a quarter of the
 * experience, half the drops and at most 1 Stabilized Matter, however often they split (half leave one, all do with the Looting III
 * the tests kill with). The recipes: a mechanical crafter makes
 * the chamber, a mixer makes Unstable Matter of Stabilized Matter, sticky
 * things take slimeballs again.
 * Sampled mobs turn into such copies.
 * Screenshots: cloning_sampled (the sampled cows in Unstable Matter, beside the one that is not), cloning_pour_n and cloning_bubble_n (one a tick, for a
 * video), cloning_copies (unstable copies next to a real cow, and a pool of Unstable Matter).
 */
public class CloningClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int Y = 200;
    private static final int Y1 = Y + 1;
    /** the cow pen: one cow more than a syringe takes, in rows along x, z -12..-8 */
    private static final int PEN_Z = -12;
    private static final BlockPos CHAMBER = new BlockPos(0, Y1 + 1, 6);
    private static final BlockPos BASIN = new BlockPos(-11, Y1, 8);
    private static final String FARMER =
        "{NoAI:1b,VillagerData:{profession:\"minecraft:farmer\",level:1,type:\"minecraft:plains\"}}";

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
            context.waitTicks(5);

            // sampling, through the interact packet a client sends
            server.runOnServer(s -> {
                ServerPlayer player = player(s);
                player.setGameMode(GameType.SURVIVAL);
                List<Mob> cows = mobs(s, EntityTypes.COW, new AABB(-8, Y, PEN_Z - 1, 8, Y + 3, PEN_Z + 6));
                check(cows.size() == Cloning.SAMPLES + 1, "a cow more than it takes in the pen: " + cows.size());
                hold(player, new ItemStack(ElsewhereItems.SAMPLING_SYRINGE));
                interact(player, cows.get(0));
                Mob first = cows.get(0);
                check(samples(player) != null && samples(player).count() == 1
                    && Math.abs(first.getHealth() - (first.getMaxHealth() - Cloning.POKE_DAMAGE)) < 0.01f,
                    "a cow gives a sample and takes a " + Cloning.POKE_DAMAGE + " poke: " + first.getHealth());
                check(Cloning.isCopy(first) && !Cloning.coagulates(first), "it turns into an unstable copy that leaves no Stabilized Matter");
                interact(player, first);
                check(samples(player).count() == 1
                    && Math.abs(first.getHealth() - (first.getMaxHealth() - Cloning.POKE_DAMAGE)) < 0.01f,
                    "the same cow gives no second one and is not poked again");
                Mob pig = mobs(s, EntityTypes.PIG, new AABB(-12, Y, -4, 12, Y + 4, 4)).getFirst();
                interact(player, pig);
                check(samples(player).count() == 1 && !Cloning.isCopy(pig)
                    && pig.getHealth() == pig.getMaxHealth(),
                    "a pig does not go into a cow syringe, is not poked and stays a pig");
                for (int i = 1; i < Cloning.SAMPLES; i++)
                    interact(player, cows.get(i));
                check(samples(player).count() == Cloning.SAMPLES && samples(player).full(),
                    Cloning.SAMPLES + " cows fill it");
                interact(player, cows.get(Cloning.SAMPLES));
                check(samples(player).count() == Cloning.SAMPLES
                    && !Cloning.isCopy(cows.get(Cloning.SAMPLES)),
                    "a full one takes no more");

                // a villager gives a sample instead of opening its trades
                hold(player, new ItemStack(ElsewhereItems.SAMPLING_SYRINGE));
                Mob villager = villagerAt(s, -3);
                interact(player, villager);
                check(samples(player) != null && samples(player).type() == EntityTypes.VILLAGER
                    && player.containerMenu == player.inventoryMenu, "a villager gives a sample and does not trade");
                hold(player, ItemStack.EMPTY);
                interact(player, villager);
                check(player.containerMenu == player.inventoryMenu, "sampled, it no longer trades");

                // bosses give none
                for (EntityType<?> boss : List.of(EntityTypes.WITHER, EntityTypes.WARDEN, EntityTypes.ENDER_DRAGON)) {
                    hold(player, new ItemStack(ElsewhereItems.SAMPLING_SYRINGE));
                    Mob mob = mobs(s, boss, new AABB(-40, Y, -40, 40, Y + 12, 40)).getFirst();
                    interact(player, mob);
                    check(samples(player) == null && !Cloning.isCopy(mob),
                        "no sample from the " + BuiltInRegistries.ENTITY_TYPE.getKey(boss).getPath());
                    mob.discard();
                }
            });

            int sampledId = server.computeOnServer(s ->
                mobs(s, EntityTypes.COW, new AABB(-8, Y, PEN_Z - 1, 8, Y + 3, PEN_Z + 6)).stream()
                    .filter(Cloning::isCopy).findFirst().orElseThrow().getId());
            context.waitTicks(3);
            check(context.computeOnClient(mc -> Cloning.isCopy(mc.level.getEntity(sampledId))),
                "the client knows a sampled mob is a copy");
            server.runOnServer(s -> {
                player(s).setGameMode(GameType.CREATIVE);
                hold(player(s), new ItemStack(ElsewhereItems.SAMPLING_SYRINGE));
                look(player(s), new Vec3(0.5, Y1 + 0.5, PEN_Z + 8.5), new Vec3(0.5, Y1 + 0.8, PEN_Z + 1.5));
            });
            context.waitTicks(40);
            context.takeScreenshot("cloning_sampled");
            check(server.computeOnServer(s -> s.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE)
                .get(Cloning.POKE).isPresent()) && context.computeOnClient(mc ->
                net.minecraft.locale.Language.getInstance().has("death.attack.create_elsewhere.sampling_syringe")),
                "the poke has its own damage and death message");
            check(context.computeOnClient(mc -> {
                var sound = mc.getSoundManager().getSoundEvent(ElsewhereSounds.SAMPLING_SYRINGE_SAMPLE.location());
                return sound != null && sound.getWeight() == 3 && sound.getSubtitle() != null;
            }), "the poke has a sound at three pitches, with a subtitle");
            check(context.computeOnClient(mc -> {
                var sound = mc.getSoundManager().getSoundEvent(ElsewhereSounds.SAMPLING_SYRINGE_EMPTY.location());
                return sound != null && sound.getWeight() == 1 && sound.getSubtitle() != null;
            }), "emptying the syringe has a sound, with a subtitle");

            List<Integer> changes = context.computeOnClient(mc -> {
                List<Integer> counts = new ArrayList<>();
                for (int count = 1; count <= Cloning.SAMPLES; count++)
                    if (!syringeModel(mc, count).equals(syringeModel(mc, count - 1)))
                        counts.add(count);
                return counts;
            });
            check(changes.equals(List.of(8, 15, 23, 30)), "the syringe's texture changes as it fills: " + changes);

            // the chamber: a syringe that is not full does nothing, a full one sets the mob and is emptied
            server.runOnServer(s -> {
                ServerPlayer player = player(s);
                ItemStack partial = new ItemStack(ElsewhereItems.SAMPLING_SYRINGE);
                partial.set(ElsewhereDataComponents.CLONE_SAMPLES, new CloneSamples(EntityTypes.PIG, 12));
                check(!use(s, CHAMBER, partial).consumesAction() && chamber(s).mob() == null,
                    "12 samples do not set it");
                ItemStack full = new ItemStack(ElsewhereItems.SAMPLING_SYRINGE);
                full.set(ElsewhereDataComponents.CLONE_SAMPLES, new CloneSamples(EntityTypes.COW, Cloning.SAMPLES));
                check(use(s, CHAMBER, full).consumesAction() && chamber(s).mob() == EntityTypes.COW
                    && SamplingSyringeItem.samples(player.getMainHandItem()) == null,
                    "a full syringe sets it to cows and is emptied");
                check(recipe(s, "create_elsewhere:mechanical_crafting/cloning_chamber")
                    && !recipe(s, "create_elsewhere:cloning_chamber"), "only a mechanical crafter makes the chamber");
                check(takesSlime(s, "minecraft:sticky_piston") && takesSlime(s, "create:crafting/kinetics/super_glue")
                    && takesSlime(s, "create:crafting/kinetics/sticker"), "sticky things take slimeballs again");
            });
            waitUntil(context, server, s -> chamber(s).status() == CloningChamberBlockEntity.Status.NO_UNSTABLE_MATTER, 40,
                "without Unstable Matter it waits for Unstable Matter");
            server.runOnServer(s -> {
                ServerLevel level = s.overworld();
                check(FluidPropagator.hasFluidCapability(level, CHAMBER, Direction.UP)
                    && !FluidPropagator.hasFluidCapability(level, CHAMBER, Direction.NORTH)
                    && !FluidPropagator.hasFluidCapability(level, CHAMBER, Direction.DOWN),
                    "Unstable Matter goes in from the top only");
                check(chamber(s).tank().fill(Fluids.WATER, 1000) == 0, "it takes no other fluid");
                player(s).setGameMode(GameType.CREATIVE);
                look(player(s), new Vec3(CHAMBER.getX() + 1.4, CHAMBER.getY() - 0.75, CHAMBER.getZ() + 1.7),
                    Vec3.atCenterOf(CHAMBER).add(0, -0.1, 0));
            });
            float growing = 0;
            for (int i = 0; i < 48; i++) {
                if (i % 4 == 0 && i < 40)
                    server.runOnServer(s -> chamber(s).tank().fill(100));
                if (i == 21)
                    growing = context.computeOnClient(mc -> clientChamber(mc).unstableMatterLevel(1));
                context.takeScreenshot(String.format("cloning_fill_%03d", i));
            }
            check(growing > 0.05f && growing < 0.45f, "the Unstable Matter grows while it is piped in: " + growing);
            check(server.computeOnServer(s -> chamber(s).tank().millibuckets()) == 1000, "1000 mB went in");
            check(server.computeOnServer(s -> s.overworld().getBlockState(CHAMBER).getAnalogOutputSignal(s.overworld(),
                CHAMBER, Direction.NORTH)) == 8, "a comparator reads half full as 8");
            check(server.computeOnServer(s -> chamber(s).batch() >= CloningChamberBlockEntity.MIN_BATCH
                && chamber(s).batch() <= CloningChamberBlockEntity.MAX_BATCH), "it picked a batch of 3 to 6");
            server.runOnServer(s -> chamber(s).tank().fill(500));
            waitUntil(context, server, s -> chamber(s).status() == CloningChamberBlockEntity.Status.GROWING, 40,
                "with Unstable Matter it grows a batch");
            check(server.computeOnServer(s -> chamber(s).secondsLeft() > 0 && chamber(s).secondsLeft() <= 10),
                "goggles can tell the seconds left");
            context.waitTicks(30);
            check(context.computeOnClient(mc -> Math.abs(clientChamber(mc).unstableMatterLevel(1) - 0.75f) < 0.01f),
                "the Unstable Matter shows three quarters");
            check(context.computeOnClient(mc -> Stream.of(ElsewhereSounds.CLONING_CHAMBER_BUBBLE, ElsewhereSounds.CLONING_CHAMBER_BURST)
                .map(sound -> mc.getSoundManager().getSoundEvent(sound.location()))
                .allMatch(sound -> sound != null && sound.getWeight() > 0)), "the bubbling and the burst have sounds of their own");
            int batch = server.computeOnServer(s -> chamber(s).batch());
            waitUntil(context, server, s -> chamber(s).status() == CloningChamberBlockEntity.Status.BUBBLING, 260,
                "a grown batch bubbles first");
            check(server.computeOnServer(s -> copies(s, EntityTypes.COW).isEmpty()), "nothing comes out yet");
            for (int i = 0; i < CloningChamberBlockEntity.BUBBLE_TICKS + 16; i++)
                context.takeScreenshot(String.format("cloning_bubble_%03d", i));
            waitUntil(context, server, s -> !copies(s, EntityTypes.COW).isEmpty(), 40, "then the copies climb out");
            server.runOnServer(s -> {
                List<Mob> out = copies(s, EntityTypes.COW);
                check(out.size() == batch, "the whole batch came out at once: " + out.size() + " of " + batch);
                check(chamber(s).tank().millibuckets() == 1500 - 100 * out.size(),
                    "it used 100 mB a copy: " + chamber(s).tank().millibuckets() + " mB left");
                check(out.stream().allMatch(Cloning::coagulates), "what the chamber grew leaves Stabilized Matter");
                Mob copy = out.getFirst();
                check(!copy.isBaby() && !((Animal) copy).canFallInLove(), "the copy is grown and does not breed");
                hold(player(s), new ItemStack(ElsewhereItems.SAMPLING_SYRINGE));
                interact(player(s), copy);
                check(samples(player(s)) == null && copy.getHealth() == copy.getMaxHealth(), "a copy gives no sample");
                check(copy.getExperienceReward(s.overworld(), player(s)) == 0, "a copied cow gives no experience");
            });
            int copyId = server.computeOnServer(s -> copies(s, EntityTypes.COW).getFirst().getId());
            context.waitTicks(5);
            check(context.computeOnClient(mc -> mc.level.getEntity(copyId) != null
                && Cloning.isCopy(mc.level.getEntity(copyId))), "the client knows it is a copy");

            // copies do not trade (a real farmer does), and drop half
            server.runOnServer(s -> {
                ServerPlayer player = player(s);
                hold(player, ItemStack.EMPTY);
                interact(player, villagerAt(s, -9));
                check(player.containerMenu != player.inventoryMenu, "a real farmer trades");
                player.closeContainer();
                Mob villager = villagerAt(s, -6);
                Cloning.markCopy(villager);
                interact(player, villager);
                check(player.containerMenu == player.inventoryMenu, "an unstable farmer does not trade");
                DoubleSummaryStatistics real = voice(villagerAt(s, -9));
                DoubleSummaryStatistics copied = voice(villager);
                check(real.getMin() >= 0.8 && copied.getMax() < 0.8 && copied.getMin() >= 0.5,
                    "a copy has its mob's voice, only lower: " + copied + ", the farmer: " + real);
                List<ItemStack> drops = new ArrayList<>(List.of(new ItemStack(Items.BEEF, 3),
                    new ItemStack(Items.LEATHER, 2), new ItemStack(Items.FEATHER, 1)));
                Cloning.halve(drops, RandomSource.create(1));
                int beef = count(drops, Items.BEEF);
                check((beef == 1 || beef == 2) && count(drops, Items.LEATHER) == 1
                    && count(drops, Items.FEATHER) <= 1, "drops are halved: " + drops);
            });

            server.runOnServer(s -> {
                ServerLevel level = s.overworld();
                Slime slime = EntityTypes.SLIME.create(level, EntitySpawnReason.COMMAND);
                slime.setSize(2, true);
                slime.snapTo(9.5, Y1, 2.5, 0, 0);
                Cloning.markGrown(slime);
                level.addFreshEntity(slime);
                killWithLooting(slime);
                Zombie zombie = EntityTypes.ZOMBIE.create(level, EntitySpawnReason.COMMAND);
                zombie.snapTo(9.5, Y1, -2.5, 0, 0);
                zombie.setNoAi(true);
                Cloning.markGrown(zombie);
                level.addFreshEntity(zombie);
                Mob drowned = zombie.convertTo(EntityTypes.DROWNED, ConversionParams.single(zombie, true, true),
                    d -> { });
                check(drowned != null && Cloning.isCopy(drowned) && Cloning.coagulates(drowned), "a grown zombie that drowns is a grown drowned");
                Mob villager = villagerAt(s, -3);
                Mob witch = villager.convertTo(EntityTypes.WITCH, ConversionParams.single(villager, false, false),
                    w -> { });
                check(witch != null && Cloning.isCopy(witch) && !Cloning.coagulates(witch),
                    "a sampled villager struck into a witch is a copied witch that leaves none either");
                if (witch != null)
                    witch.discard();
            });
            context.waitTicks(30);
            check(server.computeOnServer(s -> {
                List<Slime> small = s.overworld().getEntitiesOfClass(Slime.class,
                    new AABB(9.5, Y1, 2.5, 9.5, Y1, 2.5).inflate(3));
                return small.size() >= 2 && small.stream().allMatch(Cloning::isCopy);
            }), "a copied slime splits into copies");
            // not the chamber's cows, which wander: one that came this far would leave matter here too
            server.runOnServer(s -> s.overworld().getEntitiesOfClass(Mob.class, new AABB(9.5, Y1, 0, 9.5, Y1, 0).inflate(5),
                mob -> mob instanceof Slime || mob.is(EntityTypes.DROWNED)).forEach(CloningClientGameTest::killWithLooting));
            context.waitTicks(30);
            check(server.computeOnServer(s -> stabilized(s, new Vec3(9.5, Y1, 2.5))) == 1,
                "a slime and all it splits into leave 1 Stabilized Matter: "
                    + server.computeOnServer(s -> stabilized(s, new Vec3(9.5, Y1, 2.5))));
            check(server.computeOnServer(s -> stabilized(s, new Vec3(9.5, Y1, -2.5))) == 1,
                "a copy that turned into another mob leaves 1: "
                    + server.computeOnServer(s -> stabilized(s, new Vec3(9.5, Y1, -2.5))));
            testCoagulating(context, server);

            server.runOnServer(s -> {
                chamber(s).tank().fill(CloningChamberBlockEntity.CAPACITY_MB);
                for (int i = 0; i < CloningChamberBlockEntity.MAX_NEARBY; i++) {
                    Mob cow = (Mob) EntityTypes.COW.create(s.overworld(), EntitySpawnReason.COMMAND);
                    cow.snapTo(CHAMBER.getX() + 2.5, Y1, CHAMBER.getZ() - 1.5 + i * 0.5);
                    cow.setNoAi(true);
                    Cloning.markCopy(cow);
                    s.overworld().addFreshEntity(cow);
                }
            });
            waitUntil(context, server, s -> chamber(s).status() == CloningChamberBlockEntity.Status.CROWDED, 400,
                "six copies around: it waits");
            // a redstone signal pauses it, and it carries on once the signal goes
            server.runCommand(setblock(CHAMBER.west(), "minecraft:redstone_block"));
            waitUntil(context, server, s -> chamber(s).status() == CloningChamberBlockEntity.Status.POWERED, 20,
                "powered by redstone: it stops");
            server.runCommand(setblock(CHAMBER.west(), "minecraft:air"));
            waitUntil(context, server, s -> chamber(s).status() == CloningChamberBlockEntity.Status.CROWDED, 60,
                "the signal gone: it carries on");
            server.runOnServer(this::testBatchTime);

            // broken, it keeps its mob
            server.runOnServer(s -> {
                player(s).setGameMode(GameType.SURVIVAL);
                hold(player(s), new ItemStack(Items.DIAMOND_PICKAXE));
                s.overworld().destroyBlock(CHAMBER, true, player(s));
            });
            context.waitTicks(5);
            check(server.computeOnServer(s -> {
                for (ItemEntity item : s.overworld().getEntitiesOfClass(ItemEntity.class, new AABB(CHAMBER).inflate(2)))
                    if (item.getItem().is(ElsewhereItems.CLONING_CHAMBER))
                        return item.getItem().get(ElsewhereDataComponents.CLONED_MOB) == EntityTypes.COW;
                return false;
            }), "a broken chamber keeps its cows");

            server.runOnServer(s -> {
                ServerLevel level = s.overworld();
                level.getEntitiesOfClass(Mob.class, new AABB(-12, Y, -2, 12, Y + 6, 14)).forEach(Entity::discard);
                List<EntityType<? extends Mob>> kinds = List.of(EntityTypes.COW, EntityTypes.SPIDER, EntityTypes.VILLAGER,
                    EntityTypes.CREEPER, EntityTypes.SHEEP, EntityTypes.CHICKEN);
                for (int i = 0; i < kinds.size(); i++) {
                    Mob mob = kinds.get(i).create(level, EntitySpawnReason.COMMAND);
                    mob.snapTo(-4.5 + i * 1.6, Y1, 10.5, 180, 0);
                    mob.setNoAi(true);
                    mob.setYHeadRot(180);
                    mob.setYBodyRot(180);
                    Cloning.markCopy(mob);
                    level.addFreshEntity(mob);
                }
                Mob real = EntityTypes.COW.create(level, EntitySpawnReason.COMMAND);
                real.snapTo(5.5, Y1, 10.5, 180, 0);
                real.setNoAi(true);
                real.setYHeadRot(180);
                real.setYBodyRot(180);
                level.addFreshEntity(real);
                look(player(s), new Vec3(0.5, Y1 + 1.2, 15.5), new Vec3(0.5, Y1 + 0.6, 10.5));
            });
            context.waitTicks(30);
            context.takeScreenshot("cloning_copies");

            context.runOnClient(mc -> {
                TextureAtlas blocks = mc.getAtlasManager().getAtlasOrThrow(AtlasIds.BLOCKS);
                int still = blocks.getSprite(Identifier.parse("create_elsewhere:block/unstable_matter_still")).contents()
                    .getUniqueFrames().size();
                int flow = blocks.getSprite(Identifier.parse("create_elsewhere:block/unstable_matter_flow")).contents()
                    .getUniqueFrames().size();
                check(still == 38 && flow == 32, "the Unstable Matter is animated, still and flowing: " + still + " and " + flow
                    + " frames");
            });
            server.runCommand(setblock(new BlockPos(11, Y1, 10), "create_elsewhere:unstable_matter"));
            server.runOnServer(s -> look(player(s), new Vec3(10.5, Y1 + 2.5, 14.5), new Vec3(10, Y, 10.5)));
            context.waitTicks(40);
            context.takeScreenshot("unstable_matter_flowing");
        }
        if (!failures.isEmpty())
            throw new AssertionError("Cloning test failed: " + failures);
        LOGGER.info("Cloning test passed");
    }

    /** Only copies leave Stabilized Matter, and only while mobs drop loot; a mixer makes Unstable Matter of it. */
    private void testCoagulating(ClientGameTestContext context, TestServerContext server) {
        Vec3 real = new Vec3(-11.5, Y1, -2.5);
        Vec3 ruled = new Vec3(-11.5, Y1, 2.5);
        Vec3 sampled = new Vec3(-5.5, Y1, 2.5);
        Vec3 young = new Vec3(5.5, Y1, -2.5);
        server.runOnServer(s -> {
            Mob cow = spawnCow(s, sampled);
            hold(player(s), new ItemStack(ElsewhereItems.SAMPLING_SYRINGE));
            interact(player(s), cow);
            killWithLooting(cow);
            Mob calf = spawnCow(s, young);
            calf.setBaby(true);
            Cloning.markGrown(calf);
            killWithLooting(calf);
            killWithLooting(spawnCow(s, real));
            Mob copy = spawnCow(s, ruled);
            Cloning.markGrown(copy);
            s.overworld().getGameRules().set(GameRules.MOB_DROPS, false, s);
            killWithLooting(copy);
            s.overworld().getGameRules().set(GameRules.MOB_DROPS, true, s);
        });
        context.waitTicks(5);
        server.runOnServer(s -> {
            check(stabilized(s, sampled) + carried(player(s)) == 0, "a sampled cow leaves none");
            check(stabilized(s, young) == 0, "a calf leaves none");
            check(stabilized(s, real) == 0, "a real cow leaves none");
            check(stabilized(s, ruled) == 0, "without mob drops a copy leaves none");

            ServerLevel level = s.overworld();
            Difficulty before = level.getDifficulty();
            s.setDifficulty(Difficulty.HARD, true);
            Zombie zombie = EntityTypes.ZOMBIE.create(level, EntitySpawnReason.COMMAND);
            zombie.snapTo(real.x, real.y, real.z, 0, 0);
            zombie.setNoAi(true);
            level.addFreshEntity(zombie);
            Mob villager = EntityTypes.VILLAGER.create(level, EntitySpawnReason.COMMAND);
            villager.snapTo(real.x, real.y, real.z, 0, 0);
            villager.setNoAi(true);
            Cloning.markGrown(villager);
            level.addFreshEntity(villager);
            villager.hurtServer(level, level.damageSources().mobAttack(zombie), 1000);
            zombie.discard();
            List<Mob> infected = mobs(s, EntityTypes.ZOMBIE_VILLAGER, new AABB(real, real).inflate(1));
            check(infected.size() == 1 && Cloning.isCopy(infected.getFirst()) && stabilized(s, real) == 0,
                "a copied villager a zombie infects leaves none yet");
            s.setDifficulty(before, true);
            infected.forEach(CloningClientGameTest::killWithLooting);
            check(stabilized(s, real) == 1, "it leaves 1 once it dies as a zombie: " + stabilized(s, real));

            Mob grown = spawnCow(s, ruled);
            Cloning.markGrown(grown);
            int plain = rolls(grown, level.damageSources().generic());
            check(plain > 400 && plain < 600, "about half the copies leave one: " + plain + " of 1000");
            int looting = rolls(grown, level.damageSources().mobAttack(butcher(level, 1)));
            check(looting > 610 && looting < 790, "about 70% do with Looting I: " + looting + " of 1000");
            int all = rolls(grown, level.damageSources().mobAttack(butcher(level, 3)));
            check(all == 1000, "all do with Looting III: " + all + " of 1000");
            LOGGER.info("Stabilized Matter from 1000 copies: {}, with Looting I: {}, with Looting III: {}", plain, looting, all);
            grown.discard();
        });

        for (String command : List.of(setblock(BASIN, "create:basin"), setblock(BASIN.above(2), "create:mechanical_mixer"),
            setblock(BASIN.south().above(2), "create:cogwheel[axis=y]"),
            setblock(BASIN.south().above(), "create:creative_motor[facing=up]")))
            server.runCommand(command);
        context.waitTicks(5);
        server.runOnServer(s -> {
            if (s.overworld().getBlockEntity(BASIN.south().above()) instanceof CreativeMotorBlockEntity motor)
                motor.generatedSpeed.setValue(128);
            BasinBlockEntity basin = basin(s);
            basin.itemCapability.setItem(0, new ItemStack(ElsewhereItems.STABILIZED_MATTER, 4));
            basin.itemCapability.setItem(1, new ItemStack(AllItems.EXP_NUGGET));
            basin.itemCapability.setChanged();
            basin.fluidCapability.setStack(2, new FluidStack(Fluids.WATER, 250 * UnstableMatterTank.MB));
            basin.fluidCapability.markDirty();
        });
        waitUntil(context, server, s -> {
            FluidStack out = basin(s).fluidCapability.getStack(0);
            return out.getFluid() == ElsewhereFluids.UNSTABLE_MATTER && out.getAmount() == 200 * UnstableMatterTank.MB;
        }, 400, "4 Stabilized Matter, a Nugget of Experience and 250 mB of water mix into 200 mB of Unstable Matter");
        check(server.computeOnServer(s -> basin(s).itemCapability.isEmpty()
            && basin(s).fluidCapability.getStack(2).isEmpty()), "nothing else is left in the basin");
        check(200 / 4 < CloningChamberBlockEntity.COST_MB, "one Stabilized Matter, the most a copy leaves, gives back less than the copy cost");
    }

    private static int rolls(Mob copy, DamageSource source) {
        List<ItemStack> drops = new ArrayList<>();
        for (int i = 0; i < 1000; i++)
            copy.dropFromLootTable((ServerLevel) copy.level(), source, false, Cloning.COAGULATED_LOOT, drops::add);
        return drops.stream().mapToInt(ItemStack::getCount).sum();
    }

    /** Looting III makes Stabilized Matter a sure drop. */
    private static void killWithLooting(Mob mob) {
        ServerLevel level = (ServerLevel) mob.level();
        mob.hurtServer(level, level.damageSources().mobAttack(butcher(level, 3)), 1000);
    }

    private static Mob butcher(ServerLevel level, int looting) {
        Mob butcher = EntityTypes.SKELETON.create(level, EntitySpawnReason.COMMAND);
        ItemStack sword = new ItemStack(Items.IRON_SWORD);
        sword.enchant(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.LOOTING), looting);
        butcher.setItemSlot(EquipmentSlot.MAINHAND, sword);
        return butcher;
    }

    private static Mob spawnCow(MinecraftServer s, Vec3 at) {
        Mob cow = EntityTypes.COW.create(s.overworld(), EntitySpawnReason.COMMAND);
        cow.snapTo(at.x, at.y, at.z, 0, 0);
        s.overworld().addFreshEntity(cow);
        return cow;
    }

    private static int stabilized(MinecraftServer s, Vec3 at) {
        return s.overworld().getEntitiesOfClass(ItemEntity.class, new AABB(at, at).inflate(2.4)).stream()
            .map(ItemEntity::getItem).filter(stack -> stack.is(ElsewhereItems.STABILIZED_MATTER))
            .mapToInt(ItemStack::getCount).sum();
    }

    /** The player stands next to a mob it samples, close enough to pick up its loot. */
    private static int carried(ServerPlayer player) {
        return player.getInventory().countItem(ElsewhereItems.STABILIZED_MATTER);
    }

    private static BasinBlockEntity basin(MinecraftServer s) {
        return (BasinBlockEntity) s.overworld().getBlockEntity(BASIN);
    }

    /** A batch that follows another takes the batch time too, and no shaft or stress is involved. */
    private void testBatchTime(MinecraftServer s) {
        // Arrange
        clearCopiesAndFill(s);
        ticksUntil(s, CloningChamberBlockEntity.Status.BUBBLING);
        ticksUntil(s, CloningChamberBlockEntity.Status.GROWING);
        clearCopiesAndFill(s);

        // Act
        int ticks = ticksUntil(s, CloningChamberBlockEntity.Status.BUBBLING);

        // Assert
        check(Math.abs(ticks - ElsewhereConfig.CHAMBER_BATCH_TICKS) <= 2, "the next batch grows in "
            + ElsewhereConfig.CHAMBER_BATCH_TICKS + " ticks: " + ticks);
        Block chamber = ElsewhereBlocks.CLONING_CHAMBER;
        check(!(chamber instanceof IRotate), "no shaft connects to the chamber");
        check(BlockStressValues.getImpact(chamber) == 0, "the chamber uses no stress");
    }

    private static void clearCopiesAndFill(MinecraftServer s) {
        s.overworld().getEntitiesOfClass(Mob.class, new AABB(CHAMBER).inflate(8), Cloning::isCopy)
            .forEach(Entity::discard);
        chamber(s).tank().fill(CloningChamberBlockEntity.CAPACITY_MB);
    }

    private static int ticksUntil(MinecraftServer s, CloningChamberBlockEntity.Status status) {
        int ticks = 0;
        while (chamber(s).status() != status && ticks < 400) {
            chamber(s).tick();
            ticks++;
        }
        return ticks;
    }

    private static List<String> scene() {
        List<String> commands = new ArrayList<>(List.of(
            "gamerule advance_time false", "gamerule advance_weather false", "weather clear", "time set 6000",
            "gamemode creative @a",
            "fill -14 " + Y + " -16 14 " + Y + " 16 minecraft:smooth_stone",
            "fill -14 " + Y1 + " -16 14 " + (Y + 12) + " 16 minecraft:air",
            setblock(CHAMBER, "create_elsewhere:cloning_chamber"),
            setblock(CHAMBER.above(), "create:fluid_pipe[up=true,down=true]"),
            setblock(CHAMBER.above(2), "create:fluid_pipe[up=true,down=true]"),
            "fill 8 " + Y + " 9 9 " + Y + " 11 create_elsewhere:unstable_matter",
            "summon minecraft:pig 3 " + Y1 + " 0 {NoAI:1b}",
            "summon minecraft:villager -3 " + Y1 + " 0 " + FARMER,
            "summon minecraft:villager -6 " + Y1 + " 0 " + FARMER,
            "summon minecraft:villager -9 " + Y1 + " 0 " + FARMER,
            "summon minecraft:wither 20 " + Y1 + " 0 {NoAI:1b}",
            "summon minecraft:warden -20 " + Y1 + " 0 {NoAI:1b}",
            "summon minecraft:ender_dragon 0 " + (Y + 6) + " -30 {NoAI:1b}",
            "tp @a 0 " + Y1 + " 2"));
        for (int i = 0; i <= Cloning.SAMPLES; i++)
            commands.add("summon minecraft:cow " + (-6 + (i % 13)) + " " + Y1 + " " + (PEN_Z + i / 13)
                + " {NoAI:1b}");
        return commands;
    }

    private static String setblock(BlockPos pos, String block) {
        return "setblock " + pos.getX() + " " + pos.getY() + " " + pos.getZ() + " " + block;
    }

    private static ServerPlayer player(MinecraftServer server) {
        return server.getPlayerList().getPlayers().getFirst();
    }

    private static void hold(ServerPlayer player, ItemStack stack) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
    }

    private static CloneSamples samples(ServerPlayer player) {
        return SamplingSyringeItem.samples(player.getMainHandItem());
    }

    /** What the syringe is drawn with when it holds so many samples (the glint left out). */
    private static Object syringeModel(net.minecraft.client.Minecraft mc, int samples) {
        ItemStack syringe = new ItemStack(ElsewhereItems.SAMPLING_SYRINGE);
        if (samples > 0)
            syringe.set(ElsewhereDataComponents.CLONE_SAMPLES, new CloneSamples(EntityTypes.COW, samples));
        syringe.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, false);
        TrackingItemStackRenderState state = new TrackingItemStackRenderState();
        mc.getItemModelResolver().updateForTopItem(state, syringe, ItemDisplayContext.GUI, mc.level, null, 0);
        return state.getModelIdentity();
    }

    /** The pitches of the sound {@code mob} makes by itself now and then, out of 20 times. */
    private static DoubleSummaryStatistics voice(Mob mob) {
        HeardSounds.ALL.clear();
        for (int i = 0; i < 20; i++)
            mob.playAmbientSound();
        return HeardSounds.ALL.stream().filter(heard -> heard.sound() == SoundEvents.VILLAGER_AMBIENT).mapToDouble(HeardSounds.Heard::pitch)
            .summaryStatistics();
    }

    private static Mob villagerAt(MinecraftServer s, int x) {
        return mobs(s, EntityTypes.VILLAGER, new AABB(x - 0.9, Y, -1, x + 0.9, Y + 3, 1)).getFirst();
    }

    private static CloningChamberBlockEntity clientChamber(net.minecraft.client.Minecraft mc) {
        return (CloningChamberBlockEntity) mc.level.getBlockEntity(CHAMBER);
    }

    private static boolean recipe(MinecraftServer s, String id) {
        return s.getRecipeManager().byKey(ResourceKey.create(Registries.RECIPE, Identifier.parse(id))).isPresent();
    }

    private static boolean takesSlime(MinecraftServer s, String id) {
        return s.getRecipeManager().byKey(ResourceKey.create(Registries.RECIPE, Identifier.parse(id)))
            .map(recipe -> recipe.value().placementInfo().ingredients().stream()
                .anyMatch(ingredient -> ingredient.test(new ItemStack(Items.SLIME_BALL))))
            .orElse(false);
    }

    private static CloningChamberBlockEntity chamber(MinecraftServer s) {
        return (CloningChamberBlockEntity) s.overworld().getBlockEntity(CHAMBER);
    }

    /** Stands next to the mob and sends the packet a right click on it would. */
    private static void interact(ServerPlayer player, Entity target) {
        player.teleportTo(player.level(), target.getX() + 1.2, target.getY(), target.getZ(), Set.of(), 90, 0, true);
        player.connection.handleInteract(new ServerboundInteractPacket(target.getId(), InteractionHand.MAIN_HAND,
            Vec3.ZERO, false));
    }

    private static List<Mob> mobs(MinecraftServer s, EntityType<?> type, AABB area) {
        return new ArrayList<>(s.overworld().getEntitiesOfClass(Mob.class, area, mob -> mob.getType() == type));
    }

    private static List<Mob> copies(MinecraftServer s, EntityType<?> type) {
        return s.overworld().getEntitiesOfClass(Mob.class, new AABB(CHAMBER).inflate(8),
            mob -> mob.getType() == type && Cloning.isCopy(mob) && !mob.isNoAi());
    }

    private static InteractionResult use(MinecraftServer s, BlockPos pos, ItemStack stack) {
        ServerPlayer player = player(s);
        hold(player, stack);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.NORTH, pos, false);
        return player.gameMode.useItemOn(player, s.overworld(), stack, InteractionHand.MAIN_HAND, hit);
    }

    private static int count(List<ItemStack> stacks, Item item) {
        return stacks.stream().filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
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

    private void waitUntil(ClientGameTestContext context, TestServerContext server,
        java.util.function.Function<MinecraftServer, Boolean> condition, int maxTicks, String what) {
        for (int waited = 0; waited <= maxTicks; waited += 2) {
            if (server.computeOnServer(condition::apply)) {
                check(true, what + " (" + waited + " ticks)");
                return;
            }
            context.waitTicks(2);
        }
        check(false, what + " (not within " + maxTicks + " ticks)");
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
