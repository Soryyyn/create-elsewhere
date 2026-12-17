package io.github.soryyyn.elsewhere.gullet;

import com.zurrtum.create.content.logistics.box.PackageItem;
import com.zurrtum.create.content.logistics.packager.PackagerBlockEntity;
import com.zurrtum.create.content.logistics.packagerLink.PackagerLinkBlockEntity;
import io.github.soryyyn.elsewhere.gullet.GloamGulletBlockEntity.Reach;
import io.github.soryyyn.elsewhere.tether.PlayerAddress;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * The packagers next to a Gloam Gullet. A Stock Link on one makes its network's stock available to Gloam Tethers, and
 * the Gullet takes the packages addressed to players out of them.
 */
final class GulletPackagers {
    private final List<PackagerBlockEntity> packagers = new ArrayList<>();
    private List<UUID> networks = List.of();

    void find(Level level, BlockPos center) {
        Set<BlockPos> around = new LinkedHashSet<>();
        for (GulletPart part : GulletPart.values())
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
     * The next package for a player, taken out of its packager for {@code gullet}, or empty. One that another Gullet at
     * the same packager can do more with stays for that one. Without a link a Gullet reaches no player and takes none.
     */
    ItemStack takeForPlayer(ServerLevel level, GloamGulletBlockEntity gullet) {
        if (gullet.channel().isEmpty())
            return ItemStack.EMPTY;
        for (PackagerBlockEntity packager : packagers) {
            if (packager.isRemoved())
                continue;
            ItemStack box = packager.inventory.extract(stack -> isFor(gullet, stack, level, packager.getBlockPos()));
            if (!box.isEmpty())
                return box;
        }
        return ItemStack.EMPTY;
    }

    private static boolean isFor(GloamGulletBlockEntity gullet, ItemStack stack, ServerLevel level, BlockPos packager) {
        String name = PackageItem.isPackage(stack) ? PlayerAddress.name(PackageItem.getAddress(stack)) : null;
        if (name == null)
            return false;
        Reach reach = gullet.reach(level.getServer(), stack, name);
        for (Direction side : Direction.values()) {
            GloamGulletBlockEntity other = GloamGulletBlockEntity.at(level, packager.relative(side));
            if (other != null && other.reach(level.getServer(), stack, name).compareTo(reach) > 0)
                return false;
        }
        return true;
    }
}
