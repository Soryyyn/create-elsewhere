package io.github.soryyyn.elsewhere.depths.pressure.voidport;

import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.content.logistics.box.PackageItem;
import com.zurrtum.create.foundation.blockEntity.SmartBlockEntity;
import io.github.soryyyn.elsewhere.depths.pressure.Brought;
import io.github.soryyyn.elsewhere.depths.pressure.Held;
import io.github.soryyyn.elsewhere.depths.pressure.PressureHolder;
import io.github.soryyyn.elsewhere.depths.pressure.voidport.VoidportBelt.Coming;
import io.github.soryyyn.elsewhere.registry.ElsewhereDataComponents;
import io.github.soryyyn.elsewhere.registry.ElsewhereItems;
import io.github.soryyyn.elsewhere.registry.ElsewhereSounds;
import io.github.soryyyn.elsewhere.registry.ElsewhereTriggers;
import io.github.soryyyn.elsewhere.registry.PressureMachines;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

/**
 * A tunnel over a belt that takes a package apart and puts it together again in another one, wherever that is. A package goes to the
 * tunnel whose name its address matches; every other one rides through. Both ends need vacuum as strong as at the bottom of the void, and the one that gets it a piece of
 * Stabilized Matter. The other end is spoken for before the package is taken off the belt, so it waits in front as long as it can't go.
 * One that has lost its other end waits in the middle. It is set aside when another package comes out here: two tunnels that each hold a
 * package for the other would wait for ever.
 */
public class VoidportBlockEntity extends SmartBlockEntity implements PressureHolder {
    public static final float SIZE = 1;
    /** Vacuum each end uses for a package: a tenth of what a lung holds. */
    public static final float DRAWS = 1;
    /** Letters of a name, as many as a Frogport's has. */
    public static final int LONGEST = 25;
    /** Ticks without a sign of the other end after which it is taken to be gone: a chunk can stay loaded and stop. */
    private static final int SILENT = 2;
    /** Ticks a client's clock may be off by before it is put right: a jump would show. */
    private static final int OFF_BY = 4;
    /** What drawing tick by tick may leave out. */
    private static final float SLACK = 1E-3F;
    private static final String PRESSURE = "Pressure";
    private final Held held = new Held();
    private final Brought brought = new Brought();
    private int wrong;
    private final Matter matter = new Matter();
    private String name = "";
    private @Nullable Act act;
    private int tick;
    /** The package between two belts, and one that waited in the middle and has made room for that. */
    private ItemStack inside = ItemStack.EMPTY, aside = ItemStack.EMPTY;
    /** The game time at which it last got a package. */
    private long got;
    /** Where the package goes that it stops, whether that has to wait, and whether another end is about to send something here. */
    private String stopped = "";
    private boolean waits, expects;
    /** The other end while it sends, and while it gets something. Not saved: after a load a package that is not through yet starts again. */
    private @Nullable VoidportBlockEntity to, from;
    /** Whether a package that waits is in the tunnel and not in front, and whether one was just put down, or put down to wait. */
    private boolean blocked, changed, putDown, putBack;
    private long ticked = Long.MIN_VALUE / 2;
    private int shown = -1;

    public VoidportBlockEntity(BlockPos pos, BlockState state) {
        super(PressureMachines.VOIDPORT_ENTITY, pos, state);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour<?>> behaviours) {
    }

    public WorldlyContainer matter() {
        return matter;
    }

    /** The pieces of Stabilized Matter in it. */
    public int pieces() {
        return matter.getItem(0).getCount();
    }

    public String name() {
        return name;
    }

    /** What it is doing, if anything, and at which tick of it. */
    public @Nullable Act act() {
        return act;
    }

    public int tick(Act of) {
        return act == of ? tick : 0;
    }

    /** The package in it that is on no belt. */
    public ItemStack inside() {
        return inside;
    }

    /** Whether a package can't go yet. Where it goes: {@link #stopped()}. */
    public boolean waits() {
        return waits;
    }

    public String stopped() {
        return stopped;
    }

    public @Nullable VoidportBelt belt() {
        return level == null ? null : VoidportBelt.under(level, worldPosition, getBlockState().getValue(VoidportBlock.AXIS));
    }

    /** What packages are addressed to that come out here. None: it only sends. */
    public void setName(String to) {
        String cut = to.strip();
        cut = cut.substring(0, Math.min(cut.length(), LONGEST));
        if (cut.equals(name) || !(level instanceof ServerLevel server))
            return;
        name = cut;
        VoidportNames.of(server).name(here(server), name);
        sync();
    }

    private GlobalPos here(ServerLevel level) {
        return GlobalPos.of(level.dimension(), worldPosition);
    }

    @Override
    public void initialize() {
        super.initialize();
        if (level instanceof ServerLevel server)
            VoidportNames.of(server).name(here(server), name);
    }

    @Override
    public void tick() {
        super.tick();
        if (level instanceof ServerLevel server)
            work(server);
        else if (act != null && (tick != act.out || inside.isEmpty()))
            tick++;
    }

    private void work(ServerLevel server) {
        ticked = server.getGameTime();
        // the belt tells the clients a tick after it is handed the package: until then they still see it here
        changed |= putDown;
        putDown = putBack = false;
        if (from != null && !from.sendsTo(this))
            from = null;
        if (act != null)
            step();
        else if (from != null || !inside.isEmpty()) {
            VoidportBelt belt = belt();
            if ((!inside.isEmpty() || from.tick(Act.SENDS) >= Act.GETS.falls) && (belt == null || belt.clear(waiting())))
                begin(Act.GETS, Act.GETS.falls);
        } else if (!aside.isEmpty() && putBack(aside))
            aside = ItemStack.EMPTY;
        // what was put back is on the belt only a tick later: forgotten now, it would ride on instead of being caught again
        if (!putBack)
            look(server);
        if (expects != (from != null)) {
            expects = from != null;
            changed = true;
        }
        if (act != null)
            setChanged();
        if (!held.accepts(needs()))
            held.clear();
        wrong = brought.wrongFor(needs(), ticked);
        int shows = Math.round(amount() * 10) * 100 + wrong;
        if (changed || shows != shown && ticked % 10 == 0) {
            shown = shows;
            sync();
        }
    }

    private void sync() {
        changed = false;
        setChanged();
        sendData();
    }

    /** Finds the package that comes next and wants to go, and another end for it, and starts once it stands in the middle. */
    private void look(ServerLevel server) {
        VoidportBelt belt = belt();
        Coming next = belt == null || belt.way() == 0 ? null : belt.nearest(box -> goes(server, box));
        String address = next == null ? "" : next.address();
        boolean idle = act == null && from == null && inside.isEmpty() && aside.isEmpty(), another = !address.equals(stopped);
        if (idle)
            if (next == null || !hasVacuum())
                to = null;
            else if (another || !joined())
                to = find(server, address);
        boolean wait = next != null && !(idle && joined());
        blocked = next != null && next.off() > VoidportBelt.MOUTH + 0.02F;
        if (another || wait != waits) {
            stopped = address;
            waits = wait;
            changed = true;
        }
        if (idle && next != null && !waits && next.off() > -0.02F) {
            belt.sync();
            begin(Act.SENDS, Act.STARTS);
        }
    }

    /** Whether a package goes to another tunnel. The one it is addressed to lets it ride through. */
    private boolean goes(ServerLevel server, ItemStack box) {
        List<GlobalPos> there = VoidportNames.of(server).called(PackageItem.getAddress(box));
        return !there.isEmpty() && !there.contains(here(server));
    }

    /** Of all that could take it now, the one that has waited longest. It is spoken for from then on. */
    private @Nullable VoidportBlockEntity find(ServerLevel server, String address) {
        VoidportNames names = VoidportNames.of(server);
        VoidportBlockEntity found = null;
        for (GlobalPos at : names.called(address)) {
            ServerLevel there = server.getServer().getLevel(at.dimension());
            if (there == null) {
                names.forget(at);
                continue;
            }
            if (!there.isLoaded(at.pos()))
                continue;
            if (!(there.getBlockEntity(at.pos()) instanceof VoidportBlockEntity other))
                names.forget(at);
            else if (other != this && other.takes(server.getGameTime()) && (found == null || other.got < found.got))
                found = other;
        }
        if (found != null)
            found.from = this;
        return found;
    }

    /** Whether it can get a package right now. */
    private boolean takes(long now) {
        if (act != null || from != null || to != null || !inside.isEmpty() || !aside.isEmpty() || pieces() == 0 || !live(now) || !hasVacuum())
            return false;
        VoidportBelt belt = belt();
        return belt != null && belt.way() != 0 && !belt.stuck(waiting());
    }

    /** Where the package goes that waits in the middle, if one does. */
    private String waiting() {
        return blocked ? stopped : "";
    }

    /** Puts a package on the belt again that still has to go. */
    private boolean putBack(ItemStack box) {
        VoidportBelt belt = belt();
        if (belt == null || !belt.put(box))
            return false;
        stopped = PackageItem.getAddress(box);
        putDown = putBack = true;
        return true;
    }

    private boolean live(long now) {
        return !isRemoved() && now - ticked <= SILENT;
    }

    private boolean sendsTo(VoidportBlockEntity other) {
        return to == other && live(other.ticked);
    }

    /** Whether the other end still stands ready for what this one sends. */
    private boolean joined() {
        return to != null && to.from == this && to.live(ticked);
    }

    private void begin(Act now, int at) {
        act = now;
        tick = at;
        changed = true;
    }

    /** One tick of what it does. */
    private void step() {
        if (act == Act.SENDS && tick < act.sucked && !joined() || act == Act.GETS && tick < act.opens && inside.isEmpty() && from == null) {
            giveUp();
            return;
        }
        if (act == Act.GETS && tick >= act.shut && tick <= act.out && blocked && aside.isEmpty()) {
            VoidportBelt belt = belt();
            aside = belt == null ? ItemStack.EMPTY : belt.take(stopped);
        }
        if (tick == act.out && !inside.isEmpty()) {
            VoidportBelt belt = belt();
            if (act == Act.SENDS ? !putBack(inside) : belt == null || !belt.put(inside))
                return;
            inside = ItemStack.EMPTY;
            putDown = true;
            if (act == Act.GETS && level instanceof ServerLevel server)
                ElsewhereTriggers.PACKAGE_ARRIVED.triggerNear(server, Vec3.atCenterOf(worldPosition), 16);
        }
        tick++;
        if (tick > act.shut && tick <= act.sucked)
            held.take(Math.min(DRAWS / Act.PULLS, held.amount()));
        if (act == Act.SENDS && tick == act.shut - 1) {
            VoidportBelt belt = belt();
            inside = belt == null ? ItemStack.EMPTY : belt.take(stopped);
            changed = true;
            if (inside.isEmpty()) {
                giveUp();
                return;
            }
        }
        if (act == Act.SENDS && tick == act.sucked)
            handOver();
        if (tick == act.shut) {
            sound(ElsewhereSounds.VOIDPORT_SHUT, 0.35F);
            // these are cut to PULLS: the big creak falls on the first knock, the pull and the build end at sucked
            sound(ElsewhereSounds.VOIDPORT_STRAIN, 0.2F);
            if (act == Act.SENDS)
                sound(ElsewhereSounds.VOIDPORT_PULL, 0.4F);
            else
                sound(ElsewhereSounds.VOIDPORT_BUILD, 0.6F);
        } else if (tick == act.sucked)
            sound(ElsewhereSounds.VOIDPORT_THUMP, act == Act.SENDS ? 0.45F : 0.27F);
        else if (tick == act.opens)
            opens();
        if (tick >= act.ends)
            done();
    }

    private void handOver() {
        to.inside = inside;
        to.matter.removeItem(0, 1);
        to.got = ticked;
        to.from = null;
        to.sync();
        inside = ItemStack.EMPTY;
        to = null;
        changed = true;
    }

    /** The other end is gone, or the package is: its doors open again, and what it holds goes back on the belt. */
    private void giveUp() {
        to = null;
        if (tick < act.falls) {
            done();
            return;
        }
        tick = act.opens;
        changed = true;
        opens();
    }

    private void done() {
        act = null;
        tick = 0;
        changed = true;
    }

    private void opens() {
        sound(ElsewhereSounds.VOIDPORT_OPEN, 0.4F);
    }

    private void sound(SoundEvent sound, float volume) {
        level.playSound(null, worldPosition, sound, SoundSource.BLOCKS, volume, 0.97F + level.getRandom().nextFloat() * 0.06F);
    }

    /** Whether something on the belt has to stop: in front of the doors, or else in the middle between them. */
    boolean stops(ItemStack stack, boolean inFront) {
        boolean sent = !stopped.isEmpty() && PackageItem.isPackage(stack) && stopped.equals(PackageItem.getAddress(stack));
        return inFront ? sent && waits || expects || !inside.isEmpty() || !aside.isEmpty() || act != null && tick < act.lets : sent;
    }

    /** Puts in as many pieces as fit and says how many that were. */
    int load(ItemStack stack) {
        return stack.getCount() - matter.addItem(stack.copy()).getCount();
    }

    /** Takes all pieces out, but not while one of them is spoken for. */
    ItemStack unload() {
        return act == null && !expects ? matter.removeItemNoUpdate(0) : ItemStack.EMPTY;
    }

    @Override
    public void destroy() {
        super.destroy();
        if (!(level instanceof ServerLevel server))
            return;
        VoidportNames.of(server).forget(here(server));
        Containers.dropContents(level, worldPosition, matter);
        for (ItemStack box : List.of(inside, aside))
            Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), box);
        inside = aside = ItemStack.EMPTY;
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

    /** Whether it holds enough for a package. */
    public boolean hasVacuum() {
        return held.amount() >= DRAWS - SLACK;
    }

    /** The strength of vacuum that comes and that it can't use, 0 if none does. */
    public int wrong() {
        return wrong;
    }

    @Override
    public boolean opensAt(Direction side) {
        return side == Direction.UP;
    }

    /** Its walls reach down round the belt. */
    @Override
    protected AABB createRenderBoundingBox() {
        return new AABB(worldPosition).expandTowards(0, -1, 0);
    }

    @Override
    protected void write(ValueOutput view, boolean clientPacket) {
        super.write(view, clientPacket);
        held.write(view, PRESSURE);
        view.putString("Name", name);
        view.storeNullable("Act", Act.CODEC, act);
        view.putInt("Tick", tick);
        view.store("Inside", ItemStack.OPTIONAL_CODEC, inside);
        view.store("Aside", ItemStack.OPTIONAL_CODEC, aside);
        view.store("Matter", ItemStack.OPTIONAL_CODEC, matter.getItem(0));
        view.putLong("Got", got);
        if (!clientPacket)
            return;
        view.putString("Stopped", stopped);
        view.putBoolean("Waits", waits);
        view.putBoolean("Expects", expects);
        view.putInt("Wrong", wrong);
    }

    @Override
    protected void read(ValueInput view, boolean clientPacket) {
        super.read(view, clientPacket);
        held.read(view, PRESSURE, Held.BOTTOM, capacity());
        wrong = view.getIntOr("Wrong", 0);
        name = view.getStringOr("Name", "");
        Act before = act;
        act = view.read("Act", Act.CODEC).orElse(null);
        int now = view.getIntOr("Tick", 0);
        if (!clientPacket || act != before || Math.abs(now - tick) > OFF_BY)
            tick = now;
        inside = view.read("Inside", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
        aside = view.read("Aside", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
        matter.getItems().set(0, view.read("Matter", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY));
        got = view.getLongOr("Got", 0);
        stopped = view.getStringOr("Stopped", "");
        waits = view.getBooleanOr("Waits", false);
        expects = view.getBooleanOr("Expects", false);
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

    /** The Stabilized Matter in it. Belts, chutes and arms put it in, only a hand takes it out. */
    private class Matter extends SimpleContainer implements WorldlyContainer {
        private static final int[] SLOTS = {0};

        Matter() {
            super(1);
        }

        @Override
        public boolean canPlaceItem(int slot, ItemStack stack) {
            return stack.is(ElsewhereItems.STABILIZED_MATTER);
        }

        @Override
        public int[] getSlotsForFace(Direction side) {
            return SLOTS;
        }

        @Override
        public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
            return canPlaceItem(slot, stack);
        }

        @Override
        public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
            return false;
        }

        @Override
        public void setChanged() {
            super.setChanged();
            changed = true;
            VoidportBlockEntity.this.setChanged();
        }
    }
}
