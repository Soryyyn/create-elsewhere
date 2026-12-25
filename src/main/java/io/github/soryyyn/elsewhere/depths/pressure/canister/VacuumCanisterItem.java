package io.github.soryyyn.elsewhere.depths.pressure.canister;

import io.github.soryyyn.elsewhere.depths.pressure.Held;
import io.github.soryyyn.elsewhere.depths.pressure.Pressure;
import io.github.soryyyn.elsewhere.depths.pressure.PressureHolder;
import io.github.soryyyn.elsewhere.registry.ElsewhereDataComponents;
import io.github.soryyyn.elsewhere.registry.ElsewhereSounds;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.util.Prediction;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;

/**
 * A bucket for vacuum. On a tank, a machine or a standing canister it empties into that, and fills from it when it is empty or its holder
 * sneaks, by the rule of every pump: only where it pulls harder than what is there. On anything else it is set down.
 */
public class VacuumCanisterItem extends BlockItem {
    /** It holds as much as so many Void Lungs. */
    public static final int SIZE = 4;
    public static final float CAPACITY = SIZE * Pressure.DEEPEST;
    /** Less than this is what rounding leaves over: a canister with that is empty. */
    private static final float DREGS = 1E-3F;
    private static final int BAR = 13, BAR_COLOR = 0xA9C4DE;

    public VacuumCanisterItem(Block block, Properties properties) {
        super(block, properties);
    }

    static boolean holds(Held held) {
        return held.total() > DREGS;
    }

    /** How full it is, from 0 to 1. */
    public static float full(ItemStack canister) {
        return Mth.clamp(canister.getOrDefault(ElsewhereDataComponents.STORED_PRESSURE, 0F) / CAPACITY, 0, 1);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        PressureHolder there = PressureHolder.at(context.getLevel(), context.getClickedPos());
        if (there == null || there.size() == 0)
            return super.useOn(context);
        if (!(context.getLevel() instanceof ServerLevel level))
            return InteractionResult.SUCCESS;
        ItemStack inHand = context.getItemInHand(), canister = inHand.getCount() > 1 ? inHand.copyWithCount(1) : inHand;
        Carried carried = new Carried(canister);
        boolean fills = context.isSecondaryUseActive() || !holds(carried.held()) || !there.takes();
        if ((fills ? pour(there, carried) : pour(carried, there)) <= DREGS)
            return InteractionResult.CONSUME;
        Player player = context.getPlayer();
        if (canister != inHand) {
            inHand.shrink(1);
            if (player != null)
                player.getInventory().placeItemBackInInventory(canister, Prediction.SERVER_ONLY);
            else
                Block.popResource(level, context.getClickedPos().relative(context.getClickedFace()), canister);
        }
        Vec3 at = context.getClickLocation();
        level.playSound(null, at.x, at.y, at.z, fills ? ElsewhereSounds.VACUUM_CANISTER_FILL : ElsewhereSounds.VACUUM_CANISTER_EMPTY, SoundSource.BLOCKS, 0.7F, 1);
        level.sendParticles(ParticleTypes.WHITE_SMOKE, at.x, at.y, at.z, 5, 0.06, 0.06, 0.06, 0.02);
        return InteractionResult.SUCCESS;
    }

    /** Lets as much go from one into the other as pulls harder than what is there, the weakest first, and says how much. */
    private static float pour(PressureHolder from, PressureHolder into) {
        float poured = 0;
        for (int strength : from.held().strengths()) {
            float goes = into.fill(strength, from.drain(strength, Float.MAX_VALUE, true), true);
            poured += into.fill(strength, from.drain(strength, goes, false), false);
        }
        return poured;
    }

    @Override
    public boolean isBarVisible(ItemStack canister) {
        return full(canister) > 0;
    }

    @Override
    public int getBarWidth(ItemStack canister) {
        return Math.max(1, Math.round(BAR * full(canister)));
    }

    @Override
    public int getBarColor(ItemStack canister) {
        return BAR_COLOR;
    }

    /** What one canister holds as an item. Whatever goes in or out is on the item at once. */
    static class Carried implements PressureHolder {
        final ItemStack canister;
        private final Held held = new Held();

        Carried(ItemStack canister) {
            this.canister = canister;
            held.read(canister, ElsewhereDataComponents.STORED_PRESSURE, Held.BOTTOM);
        }

        @Override
        public Held held() {
            return held;
        }

        @Override
        public float size() {
            return SIZE;
        }

        @Override
        public void setChanged() {
            if (holds(held)) {
                DataComponentMap.Builder holds = DataComponentMap.builder();
                held.write(holds, ElsewhereDataComponents.STORED_PRESSURE);
                canister.applyComponents(holds.set(DataComponents.MAX_STACK_SIZE, 1).build());
                return;
            }
            canister.remove(ElsewhereDataComponents.STORED_PRESSURE);
            canister.remove(ElsewhereDataComponents.PRESSURE_FROM);
            canister.set(DataComponents.MAX_STACK_SIZE, canister.getItem().getDefaultMaxStackSize());
        }
    }
}
