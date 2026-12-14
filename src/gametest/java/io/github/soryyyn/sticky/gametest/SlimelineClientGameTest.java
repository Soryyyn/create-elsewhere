package io.github.soryyyn.sticky.gametest;

import com.mojang.logging.LogUtils;
import com.zurrtum.create.AllBlockTags;
import com.zurrtum.create.content.kinetics.base.KineticBlockEntity;
import com.zurrtum.create.content.kinetics.motor.CreativeMotorBlockEntity;
import io.github.soryyyn.sticky.StickyConfig;
import io.github.soryyyn.sticky.registry.StickyBlocks;
import io.github.soryyyn.sticky.registry.StickyDataComponents;
import io.github.soryyyn.sticky.registry.StickyItems;
import io.github.soryyyn.sticky.slimeline.OozeEngineBlockEntity;
import io.github.soryyyn.sticky.slimeline.SlimeAccumulatorBlockEntity;
import io.github.soryyyn.sticky.slimeline.SlimeNetwork;
import io.github.soryyyn.sticky.slimeline.SlimelinePylonBlockEntity;
import io.github.soryyyn.sticky.slimeline.SqueezerBlockEntity;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

/**
 * The Slimeline: a Slimeline item hangs hoses between pylons (one item per 4 blocks, 32 blocks at most, the same two
 * again takes it down and gives the items back); a Squeezer on the first pylon fills the empty hoses with the
 * Mysterious Ooze piped into it, then presses its rotation down the 60 blocks of line to an Ooze Engine, which turns a
 * drill with what arrives (1% lost per 64 blocks); an accumulator touching the middle pylon joins the line, charges,
 * and keeps the drill turning once the motor stops; cutting a hose stops it; a broken pylon drops its hoses' items.
 * Screenshots: slimeline (the line from the side, sagging between the pylons, with the accumulator).
 */
public class SlimelineClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int Y = 200;
    private static final int Y1 = Y + 1;
    /** The pylons stand on posts this high, so the hoses hang free. */
    private static final int POST = 3;
    private static final BlockPos A = new BlockPos(0, Y1 + POST, 0);
    private static final BlockPos B = new BlockPos(30, Y1 + POST, 0);
    private static final BlockPos C = new BlockPos(60, Y1 + POST, 0);
    private static final BlockPos SQUEEZER = A.north();
    private static final BlockPos MOTOR = SQUEEZER.north();
    private static final BlockPos ENGINE = C.east();
    private static final BlockPos DRILL = ENGINE.east();
    private static final BlockPos ACCUMULATOR = B.south();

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

            // hanging the hoses, in survival
            server.runOnServer(s -> {
                ServerPlayer player = player(s);
                player.setGameMode(GameType.SURVIVAL);
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(StickyItems.SLIMELINE, 16));
                use(s, A);
                use(s, C);
                check(slimelines(player) == 16 && pylon(s, A).hoses().isEmpty()
                    && player.getMainHandItem().has(StickyDataComponents.SLIMELINE_START),
                    "60 blocks is too far for one hose: nothing hung, nothing taken, it still holds A");
                use(s, A);
                check(!player.getMainHandItem().has(StickyDataComponents.SLIMELINE_START),
                    "used on the same pylon again, it lets go of it");
                use(s, A);
                use(s, B);
                int cost = SlimelinePylonBlockEntity.cost(30);
                check(pylon(s, A).hose(B.subtract(A)) != null && pylon(s, B).hose(A.subtract(B)) != null
                    && slimelines(player) == 16 - cost, "A to B hangs a 30 block hose for " + cost + " Slimelines: "
                    + slimelines(player) + " left");
                use(s, B);
                use(s, C);
                check(pylon(s, C).hose(B.subtract(C)) != null && slimelines(player) == 16 - 2 * cost,
                    "B to C hangs another");
            });

            // empty hoses carry nothing
            server.runOnServer(s -> {
                motor(s).generatedSpeed.setValue(256);
                engine(s).generatedSpeed.setValue(256);
            });
            context.waitTicks(20);
            check(server.computeOnServer(s -> drill(s).getSpeed() == 0 && !squeezer(s).pressing()
                && engine(s).getGeneratedSpeed() == 0),
                "empty hoses carry nothing: the drill and the Engine stand, the Squeezer has nothing to press into");

            // ooze piped into the Squeezer fills them, one after the other
            int poured = server.computeOnServer(s -> squeezer(s).tank().fill(1000));
            int needed = 2 * (int) Math.ceil(30.0 * StickyConfig.SLIMELINE_MB_PER_BLOCK);
            waitUntil(context, server, s -> squeezer(s).filling() && pylon(s, A).hose(B.subtract(A)).ooze() > 0
                && squeezer(s).calculateStressApplied() > 0, 40, "with ooze in it, the Squeezer fills the first hose"
                + " (and takes load doing it)");
            waitUntil(context, server, s -> pylon(s, A).hose(B.subtract(A)).full()
                && pylon(s, B).hose(A.subtract(B)).full(), 200, "the first hose fills, both ends know it");
            poured += server.computeOnServer(s -> squeezer(s).tank().fill(1000));
            waitUntil(context, server, s -> pylon(s, B).hose(C.subtract(B)).full(), 200, "then the second");
            int left = server.computeOnServer(s -> squeezer(s).tank().millibuckets());
            check(poured - left == needed, "it took 25 mB a block: " + (poured - left) + " of " + poured + " mB");

            // full, the line carries: the engine turns the drill with what arrives after 60 blocks
            context.waitTicks(20);
            double expected = StickyConfig.SQUEEZER_IMPACT * 256 * SlimeNetwork.keep(60);
            check(server.computeOnServer(s -> Math.abs(drill(s).getSpeed()) == 256 && squeezer(s).pressing()
                    && !squeezer(s).filling()),
                "the line carries: the Ooze Engine 60 blocks away turns the drill at 256 RPM");
            check(server.computeOnServer(s -> Math.abs(engine(s).givenSu() - expected) < 1),
                "it gives what arrives: " + Math.round(expected) + " SU of 2048, "
                    + server.computeOnServer(s -> Math.round(engine(s).givenSu())));
            context.waitTicks(15);
            List<String> goggles = context.computeOnClient(mc -> gogglesOn(mc, B));
            check(goggles.stream().anyMatch(line -> line.contains("60 blocks over 3 pylons"))
                && goggles.stream().anyMatch(line -> line.contains("In: 2,048 SU")), "pylon goggles: " + goggles);

            // an accumulator touching the middle pylon joins the line and keeps it going without the motor
            server.runCommand(setblock(ACCUMULATOR, "create_sticky:slime_accumulator"));
            context.waitTicks(10);
            waitUntil(context, server, s -> accumulator(s).lastInput() > 0, 40, "the accumulator by B charges: "
                + server.computeOnServer(s -> accumulator(s).lastInput()));
            check(server.computeOnServer(s -> Math.abs(accumulator(s).lastInput()
                - StickyConfig.SQUEEZER_IMPACT * 256 * SlimeNetwork.keep(30)) < 1),
                "what arrives after 30 blocks goes into it");
            // a frozen level still ends its ticks, but nothing turns: nothing goes in
            server.runCommand("tick freeze");
            context.waitTicks(2);
            double frozen = server.computeOnServer(s -> accumulator(s).charge());
            context.waitTicks(10);
            check(server.computeOnServer(s -> accumulator(s).charge()) == frozen,
                "under /tick freeze the charge stays: " + frozen + " -> " + server.computeOnServer(s -> accumulator(s).charge()));
            server.runCommand("tick unfreeze");
            server.runOnServer(s -> {
                SlimeAccumulatorBlockEntity accumulator = accumulator(s);
                accumulator.charge(accumulator.capacity() / 2);
                s.overworld().removeBlock(MOTOR, false);
            });
            context.waitTicks(20);
            double before = server.computeOnServer(s -> accumulator(s).charge());
            context.waitTicks(20);
            check(server.computeOnServer(s -> Math.abs(drill(s).getSpeed()) == 256
                && accumulator(s).charge() < before && accumulator(s).lastInput() == 0),
                "without the motor the drill turns on from the charge 30 blocks away");

            // the line from the side, for the screenshot
            server.runOnServer(s -> look(player(s), new Vec3(30, Y1 + 5, 30), new Vec3(30, Y1 + POST, 0)));
            context.waitTicks(30);
            context.takeScreenshot("slimeline");
            // close to the hose from B to C while it carries: it drips
            server.runOnServer(s -> look(player(s), new Vec3(45, Y1 + POST - 1.2, 3.5), new Vec3(45, Y1 + POST - 0.4, 0)));
            context.waitTicks(30);
            context.takeScreenshot("slimeline_close");
            // a drop lives under a second: look for one over 5 seconds
            context.runOnClient(mc -> mc.particleEngine.clearParticles());
            int dripping = 0;
            for (int tick = 0; tick < 100 && dripping == 0; tick++) {
                context.waitTicks(1);
                dripping = context.computeOnClient(SlimelineClientGameTest::particles);
            }
            check(dripping > 0, "a hose that carries drips");

            // cutting a hose stops it; the items come back
            server.runOnServer(s -> {
                ServerPlayer player = player(s);
                player.setGameMode(GameType.SURVIVAL);
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(StickyItems.SLIMELINE, 1));
                use(s, B);
                use(s, C);
                check(pylon(s, B).hose(C.subtract(B)) == null && pylon(s, C).hoses().isEmpty()
                    && slimelines(player) == 1 + SlimelinePylonBlockEntity.cost(30),
                    "using it on B and C again takes that hose down and gives its Slimelines back");
            });
            context.waitTicks(10);
            check(server.computeOnServer(s -> drill(s).getSpeed() == 0), "cut off, the drill stops");
            context.waitTicks(25);
            context.runOnClient(mc -> mc.particleEngine.clearParticles());
            int idle = 0;
            for (int tick = 0; tick < 100 && idle == 0; tick++) {
                context.waitTicks(1);
                idle = context.computeOnClient(SlimelineClientGameTest::particles);
            }
            check(idle == 0, "with nothing going along it, the hose left does not drip");

            // a broken pylon drops its hoses' Slimelines, and the Squeezer on it
            server.runOnServer(s -> s.overworld().removeBlock(A, false));
            context.waitTicks(5);
            check(server.computeOnServer(s -> {
                int dropped = s.overworld().getEntitiesOfClass(ItemEntity.class, new AABB(A).inflate(2)).stream()
                    .filter(item -> item.getItem().is(StickyItems.SLIMELINE)).mapToInt(item -> item.getItem().getCount())
                    .sum();
                return dropped == SlimelinePylonBlockEntity.cost(30) && pylon(s, B).hose(A.subtract(B)) == null
                    && !s.overworld().getBlockState(SQUEEZER).is(StickyBlocks.SQUEEZER);
            }), "a broken pylon drops its hose's Slimelines, B forgets the hose, the Squeezer drops off");
            // C, with nothing on it any more, still learns that
            server.runOnServer(s -> s.overworld().removeBlock(ENGINE, false));
            context.waitTicks(25);
            check(server.computeOnServer(s -> pylon(s, C).report().engines() == 0 && pylon(s, C).report().pylons() == 1),
                "a pylon with nothing on its line reports that: " + server.computeOnServer(s -> pylon(s, C).report()));
            check(server.computeOnServer(s -> s.overworld().getBlockState(B).is(AllBlockTags.NON_MOVABLE)),
                "contraptions leave pylons where they are (their hoses would stay behind)");

            check(server.computeOnServer(s -> recipe(s, "create_sticky:slimeline_pylon")
                && recipe(s, "create_sticky:slimeline")), "the recipes are there");
        }
        if (!failures.isEmpty())
            throw new AssertionError("Slimeline test failed: " + failures);
        LOGGER.info("Slimeline test passed");
    }

    private static List<String> scene() {
        return List.of(
            "gamerule advance_time false", "gamerule advance_weather false", "weather clear", "time set 6000",
            "gamemode creative @a",
            "fill -6 " + Y + " -8 70 " + Y + " 8 minecraft:smooth_stone",
            "fill -6 " + Y1 + " -8 70 " + (Y + 12) + " 8 minecraft:air",
            post(MOTOR.getX(), MOTOR.getZ(), A.getX(), A.getZ()),
            post(B.getX(), B.getZ(), ACCUMULATOR.getX(), ACCUMULATOR.getZ()),
            post(C.getX(), C.getZ(), DRILL.getX(), DRILL.getZ()),
            setblock(A, "create_sticky:slimeline_pylon"),
            setblock(B, "create_sticky:slimeline_pylon"),
            setblock(C, "create_sticky:slimeline_pylon"),
            setblock(SQUEEZER, "create_sticky:squeezer[facing=north]"),
            setblock(MOTOR, "create:creative_motor[facing=south]"),
            setblock(ENGINE, "create_sticky:ooze_engine[facing=east]"),
            setblock(DRILL, "create:mechanical_drill[facing=east]"),
            "tp @a 30 " + (Y1 + POST + 1) + " 6");
    }

    /** Andesite casing from the floor up to just under the pylons, from one corner to the other. */
    private static String post(int x0, int z0, int x1, int z1) {
        return "fill " + x0 + " " + Y1 + " " + z0 + " " + x1 + " " + (Y + POST) + " " + z1 + " create:andesite_casing";
    }

    private static String setblock(BlockPos pos, String block) {
        return "setblock " + pos.getX() + " " + pos.getY() + " " + pos.getZ() + " " + block;
    }

    /** Uses the held item on the top of the block at {@code pos}, as a right click does. */
    private static void use(MinecraftServer s, BlockPos pos) {
        ServerPlayer player = player(s);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
        player.gameMode.useItemOn(player, s.overworld(), player.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
    }

    private static int slimelines(ServerPlayer player) {
        int count = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++)
            if (player.getInventory().getItem(i).is(StickyItems.SLIMELINE))
                count += player.getInventory().getItem(i).getCount();
        return count;
    }

    /** How many particles the client shows (all kinds: the test scene makes no others). */
    private static int particles(Minecraft mc) {
        String count = mc.particleEngine.countParticles();
        return Integer.parseInt(count.substring(count.lastIndexOf(' ') + 1));
    }

    private static SlimelinePylonBlockEntity pylon(MinecraftServer s, BlockPos pos) {
        return (SlimelinePylonBlockEntity) s.overworld().getBlockEntity(pos);
    }

    private static SqueezerBlockEntity squeezer(MinecraftServer s) {
        return (SqueezerBlockEntity) s.overworld().getBlockEntity(SQUEEZER);
    }

    private static OozeEngineBlockEntity engine(MinecraftServer s) {
        return (OozeEngineBlockEntity) s.overworld().getBlockEntity(ENGINE);
    }

    private static CreativeMotorBlockEntity motor(MinecraftServer s) {
        return (CreativeMotorBlockEntity) s.overworld().getBlockEntity(MOTOR);
    }

    private static KineticBlockEntity drill(MinecraftServer s) {
        return (KineticBlockEntity) s.overworld().getBlockEntity(DRILL);
    }

    private static SlimeAccumulatorBlockEntity accumulator(MinecraftServer s) {
        return ((SlimeAccumulatorBlockEntity) s.overworld().getBlockEntity(ACCUMULATOR)).controllerAccumulator();
    }

    private static ServerPlayer player(MinecraftServer server) {
        return server.getPlayerList().getPlayers().getFirst();
    }

    private static boolean recipe(MinecraftServer s, String id) {
        return s.getRecipeManager().byKey(ResourceKey.create(Registries.RECIPE, Identifier.parse(id))).isPresent();
    }

    private static List<String> gogglesOn(Minecraft mc, BlockPos pos) {
        List<Component> lines = new ArrayList<>();
        if (com.zurrtum.create.api.behaviour.BlockEntityBehaviour.get(mc.level, pos,
            com.zurrtum.create.client.foundation.blockEntity.behaviour.tooltip.TooltipBehaviour.TYPE)
            instanceof com.zurrtum.create.client.api.goggles.IHaveGoggleInformation info)
            info.addToGoggleTooltip(lines, false);
        return lines.stream().map(Component::getString).toList();
    }

    private static void look(ServerPlayer player, Vec3 feet, Vec3 target) {
        Vec3 eye = feet.add(0, player.getEyeHeight(), 0);
        Vec3 d = target.subtract(eye);
        float yaw = (float) (Mth.atan2(-d.x, d.z) * Mth.RAD_TO_DEG);
        float pitch = (float) (-Mth.atan2(d.y, d.horizontalDistance()) * Mth.RAD_TO_DEG);
        player.setGameMode(GameType.CREATIVE);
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
