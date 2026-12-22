package io.github.soryyyn.elsewhere.depths.pressure.machine;

import com.zurrtum.create.AllSoundEvents;
import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.content.processing.basin.BasinBlockEntity;
import com.zurrtum.create.content.processing.basin.BasinInput;
import com.zurrtum.create.foundation.blockEntity.SmartBlockEntity;
import com.zurrtum.create.foundation.recipe.RecipeFinder;
import io.github.soryyyn.elsewhere.depths.pressure.Pressure;
import io.github.soryyyn.elsewhere.depths.pressure.PressureHolder;
import io.github.soryyyn.elsewhere.registry.ElsewhereDataComponents;
import io.github.soryyyn.elsewhere.registry.ElsewhereRecipes;
import io.github.soryyyn.elsewhere.registry.ElsewhereSounds;
import io.github.soryyyn.elsewhere.registry.ElsewhereTriggers;
import io.github.soryyyn.elsewhere.registry.PressureMachines;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Pulls what lies in the Basin two blocks below it apart, only at -10 atm. Each stroke its hood slams down on the Basin,
 * pulls, which draws a lung's 1 atm, and lets go. Once its gauge shows less than -10 it waits, hood down, until it is back
 * at a full -10. It never fills by itself; pumps keep it at -10. Mined, its item keeps its pressure.
 */
public class DecompressorBlockEntity extends SmartBlockEntity implements PressureHolder {
    public static final float SIZE = 1;
    /** Pressure a stroke draws: what a lung at -1 atm holds. */
    public static final float DRAWS = 1;
    /** Ticks the hood takes down to the Basin and back up. A stroke pulls for the rest of its recipe's time. */
    public static final int FALLS = 6, RISES = 20;
    /** Ticks between looks into the Basin. */
    private static final int LOOKS = 10;
    private static final String PRESSURE = "Pressure";
    private static final Object RECIPES = new Object();
    private float pressure;
    private int progress, pulling, moving;
    private boolean pulls, lowered;
    private @Nullable DecompressingRecipe recipe;

    public DecompressorBlockEntity(BlockPos pos, BlockState state) {
        super(PressureMachines.DECOMPRESSOR_ENTITY, pos, state);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour<?>> behaviours) {
    }

    public @Nullable BasinBlockEntity basin() {
        return level != null && level.getBlockEntity(worldPosition.below(2)) instanceof BasinBlockEntity basin ? basin : null;
    }

    /** Whether its hood is down on the Basin, or on its way there. */
    public boolean lowered() {
        return lowered;
    }

    /**
     * Whether it pulls hard enough: from a full -10 atm until its gauge falls below -10, then not before it is full again. A
     * pump slower than a stroke draws would otherwise hold it on the edge, stopping and starting every tick.
     */
    public boolean pulls() {
        return pulls;
    }

    /** Whether it is pulling something apart right now. */
    public boolean working() {
        return lowered && pulls && moving == 0;
    }

    /** How far what is under the hood is pulled apart, from 0 to 1. */
    public float progress() {
        return pulling == 0 ? 0 : Math.min(1, progress / (float) pulling);
    }

    @Override
    public void tick() {
        super.tick();
        if (level == null)
            return;
        boolean arrives = moving > 0 && --moving == 0;
        if (level.isClientSide()) {
            if (working())
                progress = Math.min(pulling, progress + 1);
            return;
        }
        if (arrives && lowered) {
            sound(SoundEvents.ANVIL_LAND, 0.25F, 0.55F);
            sound(ElsewhereSounds.VOID_LUNG_HISS, 0.4F, 0.6F);
        }
        if (lowered && moving == 0)
            pull();
        else if (!lowered && moving == 0 && pulls && (arrives || level.getGameTime() % LOOKS == 0))
            lower();
        boolean pulled = pulls;
        pulls = pulls ? PressureHolder.needle(atm()) == (int) Pressure.DEEPEST : reaches(Pressure.DEEPEST);
        setChanged();
        if (pulls != pulled || level.getGameTime() % 10 == 0)
            sendData();
    }

    private void lower() {
        BasinBlockEntity basin = basin();
        recipe = basin == null ? null : find(basin);
        if (recipe == null)
            return;
        lowered = true;
        moving = FALLS;
        progress = 0;
        pulling = Math.max(1, recipe.time() - FALLS - RISES);
        sendData();
    }

    private void pull() {
        BasinBlockEntity basin = basin();
        if (recipe == null && basin != null)
            recipe = find(basin);
        if (basin == null || recipe == null || level.getGameTime() % LOOKS == 0 && !recipe.matches(new BasinInput(basin), level)) {
            rise();
            return;
        }
        float draw = DRAWS / pulling;
        if (!pulls || pressure < draw)
            return;
        pressure -= draw;
        progress++;
        if (progress == pulling * 2 / 3)
            sound(ElsewhereSounds.CONTRAPTION_CREAK, 0.35F, 0.8F);
        if (progress < pulling)
            return;
        if (recipe.apply(new BasinInput(basin))) {
            basin.inputTank.sendDataImmediately();
            basin.notifyChangeOfContents();
            if (level instanceof ServerLevel server)
                ElsewhereTriggers.DECOMPRESSED.triggerNear(server, Vec3.atCenterOf(worldPosition), 16);
        }
        rise();
    }

    private void rise() {
        lowered = false;
        moving = RISES;
        progress = 0;
        recipe = null;
        AllSoundEvents.STEAM.play(level, null, worldPosition.below(), 0.7F, 0.55F);
        sound(SoundEvents.PISTON_EXTEND, 0.3F, 0.6F);
        sendData();
    }

    private void sound(SoundEvent sound, float volume, float pitch) {
        level.playSound(null, worldPosition.below(), sound, SoundSource.BLOCKS, volume, pitch);
    }

    private @Nullable DecompressingRecipe find(BasinBlockEntity basin) {
        if (!(level instanceof ServerLevel server) || !basin.canContinueProcessing())
            return null;
        BasinInput input = new BasinInput(basin);
        for (RecipeHolder<?> holder : RecipeFinder.get(RECIPES, server, holder -> holder.value().getType() == ElsewhereRecipes.DECOMPRESSING))
            if (holder.value() instanceof DecompressingRecipe found && found.matches(input, level))
                return found;
        return null;
    }

    @Override
    public float pressure() {
        return pressure;
    }

    @Override
    public float size() {
        return SIZE;
    }

    @Override
    public float fill(float most, boolean simulate) {
        float taken = Mth.clamp(most, 0, capacity() - pressure);
        if (!simulate && taken > 0) {
            pressure += taken;
            setChanged();
        }
        return taken;
    }

    @Override
    public float drain(float most, boolean simulate) {
        float given = Mth.clamp(most, 0, pressure);
        if (!simulate && given > 0) {
            pressure -= given;
            setChanged();
        }
        return given;
    }

    /** Its hood hangs a block below it. */
    @Override
    protected AABB createRenderBoundingBox() {
        return new AABB(worldPosition).expandTowards(0, -1, 0);
    }

    @Override
    protected void write(ValueOutput view, boolean clientPacket) {
        super.write(view, clientPacket);
        view.putFloat(PRESSURE, pressure);
        view.putBoolean("Pulls", pulls);
        view.putBoolean("Lowered", lowered);
        view.putInt("Moving", moving);
        view.putInt("Progress", progress);
        view.putInt("Pulling", pulling);
    }

    @Override
    protected void read(ValueInput view, boolean clientPacket) {
        super.read(view, clientPacket);
        pressure = view.getFloatOr(PRESSURE, 0);
        pulls = view.getBooleanOr("Pulls", false);
        lowered = view.getBooleanOr("Lowered", false);
        moving = view.getIntOr("Moving", 0);
        progress = view.getIntOr("Progress", 0);
        pulling = view.getIntOr("Pulling", 0);
    }

    @Override
    protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        pressure = components.getOrDefault(ElsewhereDataComponents.STORED_PRESSURE, 0F);
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        if (pressure > 0)
            components.set(ElsewhereDataComponents.STORED_PRESSURE, pressure);
    }

    @Override
    public void removeComponentsFromTag(ValueOutput output) {
        super.removeComponentsFromTag(output);
        output.discard(PRESSURE);
    }
}
