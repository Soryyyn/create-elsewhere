package io.github.soryyyn.elsewhere.ticker;

import com.zurrtum.create.content.logistics.packagerLink.LogisticallyLinkedBehaviour;
import com.zurrtum.create.content.logistics.stockTicker.StockTickerBlockEntity;
import io.github.soryyyn.elsewhere.tether.GloamTetherItem;
import io.github.soryyyn.elsewhere.gullet.GulletDirectory;
import java.util.Comparator;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/** Whether a Gloam Gullet can bring a player an order, and what stops it. */
public final class GulletReach {
    private GulletReach() {
    }

    /** From worst to best. */
    public enum Problem {
        NO_GULLET, NO_TETHER, ONLY_RECEIVES, NOT_LOADED, POWERED, NO_GLOAM, NONE
    }

    /** What stops {@code gullet} from sending to a player with a Tether linked to it. */
    public static Problem of(MinecraftServer server, GulletDirectory.Entry gullet) {
        if (!gullet.direction().sends())
            return Problem.ONLY_RECEIVES;
        if (!gullet.isLoaded(server))
            return Problem.NOT_LOADED;
        return switch (gullet.status()) {
            case POWERED -> Problem.POWERED;
            case NO_GLOAM -> Problem.NO_GLOAM;
            default -> Problem.NONE;
        };
    }

    /** Through the best of the Gullets next to packagers on the network of the stock ticker at {@code pos}. */
    public static Problem forTicker(ServerPlayer player, BlockPos pos) {
        if (!(player.level().getBlockEntity(pos) instanceof StockTickerBlockEntity ticker))
            return Problem.NO_GULLET;
        LogisticallyLinkedBehaviour network = ticker.getBehaviour(LogisticallyLinkedBehaviour.TYPE);
        if (network == null || network.freqId == null)
            return Problem.NO_GULLET;
        MinecraftServer server = player.level().getServer();
        return GulletDirectory.get(server).all().stream()
            .filter(gullet -> gullet.networks().contains(network.freqId))
            .map(gullet -> GloamTetherItem.carries(player, gullet.channel()) ? of(server, gullet) : Problem.NO_TETHER)
            .max(Comparator.naturalOrder()).orElse(Problem.NO_GULLET);
    }
}
