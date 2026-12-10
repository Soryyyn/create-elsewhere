package io.github.soryyyn.sticky.gametest;

import com.mojang.logging.LogUtils;
import io.github.soryyyn.sticky.charge.MiningChargeBlock;
import io.github.soryyyn.sticky.registry.StickyBlocks;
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
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

/**
 * Mining Charges: a Tunnel Charge placed by a player looking east faces east; redstone sets it off; after the fuse it
 * clears exactly 3x3x16 in front of it, each block dropping what a pickaxe mines (stone as cobblestone, ores as their
 * drops, a chest with its contents), all gathered in the tunnel. Obsidian stays, glass just outside stays, the armor
 * stand and the player beside it aren't hurt. A Layer Charge facing down clears the 9x9 layer under it and sets off
 * the Layer Charge in that layer, which clears the next one, leaving the layer under that whole. Screenshots: the
 * charge with its outline, lit, a film of the blast, the tunnel after, the layers before and after.
 */
public class MiningChargeClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int Y = 200;
    private static final int Y1 = Y + 1;
    private static final BlockPos TUNNEL = new BlockPos(2, Y1 + 2, 5);
    private static final BlockPos COAL = new BlockPos(5, Y1 + 2, 5), IRON = new BlockPos(8, Y1 + 1, 4),
        OBSIDIAN = new BlockPos(10, Y1 + 3, 6), CHEST = new BlockPos(14, Y1 + 2, 5),
        GLASS_SIDE = new BlockPos(6, Y1 + 2, 3), GLASS_END = new BlockPos(19, Y1 + 2, 5);
    private static final BlockPos LAYER = new BlockPos(6, Y1 + 3, 28), LAYER_BELOW = new BlockPos(6, Y1 + 2, 28);
    private static final int WAIT = MiningChargeBlock.FUSE + 10;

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
                "fill -6 " + (Y - 1) + " -4 30 " + Y + " 40 minecraft:smooth_stone",
                "fill -6 " + Y1 + " -4 30 " + (Y + 12) + " 40 minecraft:air", "tp @a -2 " + Y1 + " 8"))
                server.runCommand(command);
            context.waitTicks(20);
            List<String> commands = new ArrayList<>(List.of(
                // the rock the tunnel goes into, with ores, obsidian, a chest and glass in and round it
                "fill 3 " + Y1 + " 1 24 " + (Y1 + 5) + " 9 minecraft:stone",
                setblock(TUNNEL.below(), "minecraft:stone"), setblock(TUNNEL.below(2), "minecraft:stone"),
                setblock(COAL, "minecraft:coal_ore"), setblock(IRON, "minecraft:iron_ore"),
                setblock(OBSIDIAN, "minecraft:obsidian"), setblock(CHEST, "minecraft:chest[facing=west]"),
                setblock(GLASS_SIDE, "minecraft:glass"), setblock(GLASS_END, "minecraft:glass"),
                "summon minecraft:armor_stand 1.5 " + Y1 + " 7.5 {Rotation:[200f,0f]}",
                // three layers of rock, a Layer Charge on top facing down and one in the top layer
                "fill 0 " + Y1 + " 22 12 " + (Y1 + 2) + " 34 minecraft:stone",
                setblock(LAYER, "create_sticky:layer_charge[facing=down]"),
                setblock(LAYER_BELOW, "create_sticky:layer_charge[facing=down]")));
            commands.forEach(server::runCommand);
            context.waitTicks(5);

            float[] health = new float[1];
            server.runOnServer(s -> {
                ServerPlayer player = player(s);
                health[0] = player.getHealth();
                for (String recipe : List.of("crafting/tunnel_charge", "crafting/layer_charge"))
                    check(s.getRecipeManager().byKey(recipe(recipe)).isPresent(), "the recipe " + recipe + " loads");
                ((Container) s.overworld().getBlockEntity(CHEST)).setItem(0, new ItemStack(Items.DIAMOND, 5));
                // placed by a player looking east: it faces east, into the rock
                player.teleportTo(s.overworld(), -1.5, Y1, 5.5, Set.of(), -90, 20, true);
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(StickyItems.TUNNEL_CHARGE));
                player.gameMode.useItemOn(player, s.overworld(), player.getMainHandItem(), InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(TUNNEL.below()).add(0, 0.5, 0), Direction.UP, TUNNEL.below(),
                        false));
                check(s.overworld().getBlockState(TUNNEL).is(StickyBlocks.TUNNEL_CHARGE)
                    && s.overworld().getBlockState(TUNNEL).getValue(MiningChargeBlock.FACING) == Direction.EAST,
                    "placed looking east, the charge faces east: " + s.overworld().getBlockState(TUNNEL));
                player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                look(player, new Vec3(-0.5, Y1 + 0.5, 7.8), Vec3.atCenterOf(TUNNEL));
            });
            context.waitTicks(10);
            context.takeScreenshot("charge_tunnel_outline");
            server.runCommand(setblock(TUNNEL.above(), "minecraft:redstone_block"));
            context.waitTicks(2);
            server.runOnServer(s -> check(s.overworld().getBlockState(TUNNEL).getValue(MiningChargeBlock.LIT),
                "redstone lights its fuse"));
            for (int frame = 0; frame < WAIT + 10; frame++) {
                if (frame == 40)
                    context.takeScreenshot("charge_tunnel_lit");
                context.takeScreenshot(String.format("charge_film_%03d", frame));
            }
            server.runOnServer(s -> {
                ServerLevel level = s.overworld();
                check(level.getBlockState(TUNNEL).isAir(), "the charge is used up");
                int left = 0;
                for (BlockPos cell : MiningChargeBlock.Shape.TUNNEL.cells(TUNNEL, Direction.EAST))
                    if (!level.getBlockState(cell).isAir() && !cell.equals(OBSIDIAN))
                        left++;
                check(left == 0, "the whole 3x3x16 is cleared: " + left + " blocks left");
                check(level.getBlockState(OBSIDIAN).is(Blocks.OBSIDIAN), "the obsidian in it stays");
                check(level.getBlockState(GLASS_SIDE).is(Blocks.GLASS) && level.getBlockState(GLASS_END).is(Blocks.GLASS),
                    "the glass just outside the tunnel, at its side and past its end, is whole");
                check(level.getBlockState(new BlockPos(11, Y1, 5)).is(Blocks.STONE)
                    && level.getBlockState(new BlockPos(11, Y1 + 4, 5)).is(Blocks.STONE)
                    && level.getBlockState(new BlockPos(11, Y1 + 2, 7)).is(Blocks.STONE),
                    "the rock under, over and beside the tunnel is whole");
                AABB tunnel = new AABB(3, Y1, 3, 19, Y1 + 5, 8);
                check(dropped(level, tunnel, Items.COBBLESTONE) == 140, "the stone dropped as 140 cobblestone: "
                    + dropped(level, tunnel, Items.COBBLESTONE));
                check(dropped(level, tunnel, Items.COAL) == 1 && dropped(level, tunnel, Items.RAW_IRON) == 1,
                    "the ores dropped as a pickaxe mines them");
                check(dropped(level, tunnel, Items.CHEST) == 1 && dropped(level, tunnel, Items.DIAMOND) == 5,
                    "the chest dropped, with the 5 diamonds in it");
                check(level.getEntitiesOfClass(ArmorStand.class, new AABB(-2, Y1, 4, 3, Y1 + 3, 10)).size() == 1,
                    "the armor stand by the tunnel's mouth is still there");
                check(player(s).getHealth() == health[0], "the player by it isn't hurt");
            });
            // into the tunnel from its mouth, over the block the charge stood on
            server.runCommand(setblock(TUNNEL.above(), "minecraft:air"));
            server.runOnServer(s -> look(player(s), new Vec3(1.2, Y1 + 1.6, 5.5), new Vec3(18.5, Y1 + 2.3, 5.5)));
            context.waitTicks(10);
            context.takeScreenshot("charge_tunnel_after");

            // the layers: look at the top charge, set it off
            server.runOnServer(s -> look(player(s), new Vec3(6.5, Y1 + 4.4, 31.6), Vec3.atCenterOf(LAYER)));
            context.waitTicks(10);
            context.takeScreenshot("charge_layer_before");
            server.runCommand(setblock(LAYER.east(), "minecraft:redstone_block"));
            context.waitTicks(MiningChargeBlock.FUSE + MiningChargeBlock.CHAIN_FUSE + 20);
            server.runOnServer(s -> {
                ServerLevel level = s.overworld();
                int top = 0, next = 0, bottom = 0;
                for (int x = 2; x <= 10; x++)
                    for (int z = 24; z <= 32; z++) {
                        top += level.getBlockState(new BlockPos(x, Y1 + 2, z)).isAir() ? 1 : 0;
                        next += level.getBlockState(new BlockPos(x, Y1 + 1, z)).isAir() ? 1 : 0;
                        bottom += level.getBlockState(new BlockPos(x, Y1, z)).is(Blocks.STONE) ? 1 : 0;
                    }
                check(top == 81, "the Layer Charge cleared the 9x9 layer under it: " + top);
                check(next == 81, "the charge in that layer went off after it and cleared the next: " + next);
                check(bottom == 81, "the layer under those is whole: " + bottom);
                check(level.getBlockState(new BlockPos(1, Y1 + 2, 28)).is(Blocks.STONE)
                    && level.getBlockState(new BlockPos(11, Y1 + 2, 28)).is(Blocks.STONE)
                    && level.getBlockState(new BlockPos(6, Y1 + 2, 23)).is(Blocks.STONE)
                    && level.getBlockState(new BlockPos(6, Y1 + 2, 33)).is(Blocks.STONE),
                    "the rock just round the layers is whole");
                AABB pit = new AABB(0, Y1 - 1, 22, 13, Y1 + 5, 35);
                check(dropped(level, pit, Items.COBBLESTONE) == 80 + 81, "both layers dropped as cobblestone: "
                    + dropped(level, pit, Items.COBBLESTONE));
                look(player(s), new Vec3(6.5, Y1 + 7, 38.5), new Vec3(6.5, Y1 + 1, 28.5));
            });
            context.waitTicks(20);
            context.takeScreenshot("charge_layer_after");
        }
        if (!failures.isEmpty())
            throw new AssertionError("Mining Charge test failed: " + failures);
        LOGGER.info("Mining Charge test done");
    }

    private static int dropped(ServerLevel level, AABB box, Item item) {
        return level.getEntitiesOfClass(ItemEntity.class, box).stream().filter(e -> e.getItem().is(item))
            .mapToInt(e -> e.getItem().getCount()).sum();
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
