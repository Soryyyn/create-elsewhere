package io.github.soryyyn.elsewhere.rift;

import com.zurrtum.create.content.logistics.box.PackageItem;
import com.zurrtum.create.content.logistics.packager.PackagerBlockEntity;
import com.zurrtum.create.content.logistics.packagerLink.LogisticallyLinkedBehaviour;
import com.zurrtum.create.content.logistics.packagerLink.PackagerLinkBlockEntity;
import io.github.soryyyn.elsewhere.anchor.PlayerAddress;
import io.github.soryyyn.elsewhere.anchor.RiftAnchorItem;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * The packagers next to a Gloam Rift. A Stock Link on one makes its network's stock available to Rift Anchors, and
 * the Rift takes the packages addressed to players out of them.
 */
final class RiftPackagers {
    private static final int MAX_LINKS = 64;

    private final List<PackagerBlockEntity> packagers = new ArrayList<>();
    private List<UUID> networks = List.of();

    void find(Level level, BlockPos center) {
        Set<BlockPos> around = new LinkedHashSet<>();
        for (RiftPart part : RiftPart.values())
            for (Direction side : Direction.values())
                around.add(part.from(center).relative(side));
        packagers.clear();
        Set<UUID> found = new LinkedHashSet<>();
        for (BlockPos pos : around)
            if (level.getBlockEntity(pos) instanceof PackagerBlockEntity packager) {
                packagers.add(packager);
                for (Direction side : Direction.values())
                    if (level.getBlockEntity(pos.relative(side)) instanceof PackagerLinkBlockEntity link
                        && link.getPackager() == packager && link.behaviour != null && link.behaviour.freqId != null)
                        found.add(link.behaviour.freqId);
            }
        networks = List.copyOf(found);
    }

    List<UUID> networks() {
        return networks;
    }

    /**
     * The next package for a player, taken out of its packager, or empty. One for a player whose Anchors are all on
     * other frequencies stays: a Rift on one of those may stand at the same packager.
     */
    ItemStack takeForPlayer(MinecraftServer server, RiftChannel channel) {
        for (PackagerBlockEntity packager : packagers) {
            if (packager.isRemoved())
                continue;
            ItemStack box = packager.inventory.extract(stack -> isForPlayer(stack, server, channel));
            if (!box.isEmpty())
                return box;
        }
        return ItemStack.EMPTY;
    }

    private static boolean isForPlayer(ItemStack stack, MinecraftServer server, RiftChannel channel) {
        String name = PackageItem.isPackage(stack) ? PlayerAddress.name(PackageItem.getAddress(stack)) : null;
        if (name == null)
            return false;
        ServerPlayer player = server.getPlayerList().getPlayerByName(name);
        return player == null || !RiftAnchorItem.carriesOnlyOthers(player, channel);
    }

    /**
     * Where the blocks on the networks are: the ones there now, and those of {@code known} that don't tick. Such a
     * block is off its network, so an Anchor has to load it before it can order.
     */
    List<GlobalPos> links(ServerLevel level, Collection<GlobalPos> known) {
        if (networks.isEmpty())
            return List.of();
        Set<GlobalPos> links = new LinkedHashSet<>();
        for (UUID network : networks)
            for (LogisticallyLinkedBehaviour link : LogisticallyLinkedBehaviour.getAllPresent(network, false))
                if (link.blockEntity.getLevel() != null)
                    links.add(GlobalPos.of(link.blockEntity.getLevel().dimension(), link.getPos()));
        for (GlobalPos pos : known) {
            ServerLevel there = level.getServer().getLevel(pos.dimension());
            if (there != null && !there.shouldTickBlocksAt(pos.pos()))
                links.add(pos);
        }
        return links.stream().limit(MAX_LINKS).toList();
    }
}
