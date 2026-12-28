package io.github.soryyyn.elsewhere.depths.pressure.machine;

import com.zurrtum.create.AllSoundEvents;
import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.content.processing.basin.BasinBlockEntity;
import com.zurrtum.create.content.processing.basin.BasinInput;
import com.zurrtum.create.foundation.blockEntity.SmartBlockEntity;
import com.zurrtum.create.foundation.recipe.RecipeFinder;
import io.github.soryyyn.elsewhere.depths.pressure.Brought;
import io.github.soryyyn.elsewhere.depths.pressure.Held;
import io.github.soryyyn.elsewhere.depths.pressure.PressureHolder;
import io.github.soryyyn.elsewhere.fluid.ElsewhereFluids;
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
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Pulls what lies in the Basin two blocks below it apart, only with vacuum as strong as at the bottom of the void. Each stroke its hood
 * slams down on the Basin, pulls, and lets go. Once it is empty it waits, hood down, until there is enough for a stroke again. It never
 * fills by itself, pumps do that. Mined, its item keeps what it holds.
 */
public class DestabilizerBlockEntity extends SmartBlockEntity implements PressureHolder {
    public static final float SIZE = 1;
    /** Vacuum a stroke uses: a tenth of what a lung holds. */
    public static final float DRAWS = 1;
    /** Ticks the hood takes down to the Basin and back up. A stroke pulls for the rest of its recipe's time. */
    public static final int FALLS = 6, RISES = 20;
    /** Ticks between looks into the Basin. */
    private static final int LOOKS = 10;
    /** What adding tick by tick may leave out. */
    private static final float SLACK = 1E-3F;
    private static final String PRESSURE = "Pressure";
    private static final Object RECIPES = new Object();
    private final Held held = new Held();
    private final Brought brought = new Brought();
    private int wrong;
    private int progress, pulling, moving;
    private boolean pulls, lowered;
    private @Nullable DestabilizingRecipe recipe;

    public DestabilizerBlockEntity(BlockPos pos, BlockState state) {
        super(PressureMachines.DESTABILIZER_ENTITY, pos, state);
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
     * Whether it has vacuum to work with: from enough for a stroke until it is empty. A pump slower than a stroke draws would otherwise
     * hold it on the edge, stopping and starting every tick.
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
        if (!held.accepts(needs()))
            held.clear();
        wrong = brought.wrongFor(needs(), level.getGameTime());
        pulls = pulls ? !held.isEmpty() : held.amount() >= DRAWS - SLACK;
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
        if (!pulls || held.amount() < draw)
            return;
        held.take(draw);
        progress++;
        if (progress == pulling * 2 / 3)
            sound(ElsewhereSounds.CONTRAPTION_CREAK, 0.35F, 0.8F);
        if (progress < pulling)
            return;
        if (recipe.apply(new BasinInput(basin))) {
            basin.inputTank.sendDataImmediately();
            basin.notifyChangeOfContents();
            if (level instanceof ServerLevel server && recipe.makes(ElsewhereFluids.UNSTABLE_MATTER))
                ElsewhereTriggers.DESTABILIZED.triggerNear(server, Vec3.atCenterOf(worldPosition), 16);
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

    private @Nullable DestabilizingRecipe find(BasinBlockEntity basin) {
        if (!(level instanceof ServerLevel server) || !basin.canContinueProcessing())
            return null;
        BasinInput input = new BasinInput(basin);
        for (RecipeHolder<?> holder : RecipeFinder.get(RECIPES, server, holder -> holder.value().getType() == ElsewhereRecipes.DESTABILIZING))
            if (holder.value() instanceof DestabilizingRecipe found && found.matches(input, level))
                return found;
        return null;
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
    public int needs() {
        return Held.BOTTOM;
    }

    @Override
    public void brought(int strength) {
        if (level != null)
            brought.bring(strength, level.getGameTime());
    }

    /** The strength of vacuum that comes and that it can't use, 0 if none does. */
    public int wrong() {
        return wrong;
    }

    /** Its hood hangs a block below it. */
    @Override
    protected AABB createRenderBoundingBox() {
        return new AABB(worldPosition).expandTowards(0, -1, 0);
    }

    @Override
    protected void write(ValueOutput view, boolean clientPacket) {
        super.write(view, clientPacket);
        held.write(view, PRESSURE);
        view.putBoolean("Pulls", pulls);
        if (clientPacket)
            view.putInt("Wrong", wrong);
        view.putBoolean("Lowered", lowered);
        view.putInt("Moving", moving);
        view.putInt("Progress", progress);
        view.putInt("Pulling", pulling);
    }

    @Override
    protected void read(ValueInput view, boolean clientPacket) {
        super.read(view, clientPacket);
        held.read(view, PRESSURE, Held.BOTTOM, capacity());
        wrong = view.getIntOr("Wrong", 0);
        pulls = view.getBooleanOr("Pulls", false);
        lowered = view.getBooleanOr("Lowered", false);
        moving = view.getIntOr("Moving", 0);
        progress = view.getIntOr("Progress", 0);
        pulling = view.getIntOr("Pulling", 0);
    }

    @Override
    protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        held.read(components, ElsewhereDataComponents.STORED_PRESSURE, Held.BOTTOM, capacity());
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        held.write(components);
    }

    @Override
    public void removeComponentsFromTag(ValueOutput output) {
        super.removeComponentsFromTag(output);
        Held.discard(output, PRESSURE);
    }
}
