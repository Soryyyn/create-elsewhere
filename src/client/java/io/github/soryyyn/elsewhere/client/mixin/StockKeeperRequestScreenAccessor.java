package io.github.soryyyn.elsewhere.client.mixin;

import com.zurrtum.create.client.content.logistics.stockTicker.StockKeeperRequestScreen;
import com.zurrtum.create.content.logistics.stockTicker.StockTickerBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(StockKeeperRequestScreen.class)
public interface StockKeeperRequestScreenAccessor {
    @Accessor("blockEntity")
    StockTickerBlockEntity elsewhere$blockEntity();
}
