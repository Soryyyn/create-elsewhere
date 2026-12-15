package io.github.soryyyn.elsewhere.ticker;

import com.zurrtum.create.content.logistics.packagerLink.LogisticallyLinkedBehaviour;
import com.zurrtum.create.content.logistics.stockTicker.StockTickerBlockEntity;
import io.github.soryyyn.elsewhere.anchor.RiftAnchorItem;
import io.github.soryyyn.elsewhere.rift.RiftDirectory;
import java.util.Comparator;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;

/** Whether a Gloam Rift can bring a player an order, and what stops it. */
public final class RiftReach {
    private RiftReach() {
    }

    /** From worst to best. */
    public enum Problem {
        NO_RIFT, NO_ANCHOR, ONLY_RECEIVES, POWERED, NO_GLOAM, NONE
    }

    /** What stops {@code rift} from sending to a player with an Anchor on its frequency. */
    public static Problem of(RiftDirectory.Entry rift) {
        if (!rift.direction().sends())
            return Problem.ONLY_RECEIVES;
        return switch (rift.status()) {
            case POWERED -> Problem.POWERED;
            case NO_GLOAM -> Problem.NO_GLOAM;
            default -> Problem.NONE;
        };
    }

    /** Through the best of the Rifts next to packagers on the network of the stock ticker at {@code pos}. */
    public static Problem forTicker(ServerPlayer player, BlockPos pos) {
        if (!(player.level().getBlockEntity(pos) instanceof StockTickerBlockEntity ticker))
            return Problem.NO_RIFT;
        LogisticallyLinkedBehaviour network = ticker.getBehaviour(LogisticallyLinkedBehaviour.TYPE);
        if (network == null || network.freqId == null)
            return Problem.NO_RIFT;
        return RiftDirectory.get(player.level().getServer()).all().stream()
            .filter(rift -> rift.networks().contains(network.freqId))
            .map(rift -> RiftAnchorItem.carries(player, rift.channel()) ? of(rift) : Problem.NO_ANCHOR)
            .max(Comparator.naturalOrder()).orElse(Problem.NO_RIFT);
    }
}
