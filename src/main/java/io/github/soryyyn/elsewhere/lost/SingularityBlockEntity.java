package io.github.soryyyn.elsewhere.lost;

import io.github.soryyyn.elsewhere.registry.LostMachines;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A small black hole in four claws. Items near it fall into an orbit and then into it, where nine of a kind are crushed to
 * one, if they can be crafted to it. Turned backwards it gives everything back. If it stops while something is in it, it
 * bursts.
 */
public class SingularityBlockEntity extends LostMachineBlockEntity {
    private static final int SLOTS = 18, CRUSHED = 9, CRUSH_TICKS = 10, GIVE_TICKS = 6, HOLDS_TICKS = 10;
    private static final double MIDDLE = 0.2, HORIZON = 1.05;
    private final SimpleContainer swallowed = new SimpleContainer(SLOTS) {
        @Override
        public void setChanged() {
            super.setChanged();
            SingularityBlockEntity.this.setChanged();
        }
    };
    private final Map<Item, ItemStack> crushedTo = new HashMap<>();
    private float fullness;
    private boolean held;
    private int stoodStill;

    public SingularityBlockEntity(BlockPos pos, BlockState state) {
        super(LostMachines.SINGULARITY_ENTITY, pos, state);
    }

    public SimpleContainer swallowed() {
        return swallowed;
    }

    /** 0 to 1: the hole grows with it. */
    public float fullness() {
        return fullness;
    }

    public double reach() {
        return 4 + rpm() / 32;
    }

    private Vec3 middle() {
        return Vec3.atCenterOf(worldPosition).add(new Vec3(facing().step()).scale(MIDDLE));
    }

    @Override
    public void tick() {
        super.tick();
        if (getSpeed() > 0)
            pull();
        if (!(level instanceof ServerLevel server))
            return;
        long time = level.getGameTime() + worldPosition.asLong();
        if (time % CRUSH_TICKS == 0) {
            crush(server);
            float now = (float) swallowed.getItems().stream().filter(stack -> !stack.isEmpty()).count() / SLOTS;
            if (now != fullness) {
                fullness = now;
                sendData();
            }
        }
        if (getSpeed() < 0 && time % GIVE_TICKS == 0)
            giveBack(server);
        holdOn(server);
    }

    /** A shaft stands still for a moment whenever something is added to it, so it only bursts a little later. */
    private void holdOn(ServerLevel server) {
        stoodStill = getSpeed() == 0 ? stoodStill + 1 : 0;
        if (getSpeed() != 0)
            held = getSpeed() > 0;
        if (!held || stoodStill < HOLDS_TICKS)
            return;
        held = false;
        if (!swallowed.isEmpty())
            burst(server);
    }

    private void pull() {
        Vec3 middle = middle();
        double reach = reach();
        for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, AABB.ofSize(middle, reach * 2, reach * 2, reach * 2))) {
            Vec3 in = middle.subtract(item.position().add(0, item.getBbHeight() / 2, 0));
            double distance = in.length();
            if (distance > reach)
                continue;
            if (distance < HORIZON) {
                if (level instanceof ServerLevel server)
                    swallow(server, item);
                continue;
            }
            item.setDeltaMovement(item.getDeltaMovement().lerp(spiral(in, distance), Math.min(1, 0.15 + 1.5 / distance)).add(0, item.getGravity(), 0));
            item.resetFallDistance();
        }
    }

    /** The way to the next point of a spiral that flattens into the plane of the disc and gets faster towards the middle. */
    private Vec3 spiral(Vec3 in, double distance) {
        Vec3 axis = new Vec3(facing().step()), high = axis.scale(in.dot(axis)), flat = in.subtract(high);
        double turn = (0.14 + 0.4 / distance) / Math.max(1, flat.length()), closer = (0.03 + 0.03 * rpm() / 64) / distance;
        Vec3 turned = flat.scale(Math.cos(turn)).add(axis.cross(flat).scale(Math.sin(turn)));
        return flat.subtract(turned.scale(1 - closer)).add(high.scale(0.1));
    }

    private void swallow(ServerLevel server, ItemEntity item) {
        ItemStack left = swallowed.addItem(item.getItem().copy());
        if (left.getCount() == item.getItem().getCount())
            return;
        server.sendParticles(ParticleTypes.REVERSE_PORTAL, item.getX(), item.getY(), item.getZ(), 6, 0.1, 0.1, 0.1, 0.02);
        server.playSound(null, worldPosition, SoundEvents.ILLUSIONER_CAST_SPELL, SoundSource.BLOCKS, 0.25f, 0.5f + server.getRandom().nextFloat() * 0.2f);
        if (left.isEmpty())
            item.discard();
        else
            item.setItem(left);
    }

    /** One kind at a time. */
    private void crush(ServerLevel server) {
        for (ItemStack stack : swallowed.getItems()) {
            if (stack.isEmpty() || !stack.getComponentsPatch().isEmpty() || swallowed.countItem(stack.getItem()) < CRUSHED)
                continue;
            ItemStack to = crushedTo.computeIfAbsent(stack.getItem(), item -> recipe(server, item));
            if (to.isEmpty())
                continue;
            swallowed.removeItemType(stack.getItem(), CRUSHED);
            drop(server, swallowed.addItem(to.copy()), Vec3.ZERO);
            return;
        }
    }

    private static ItemStack recipe(ServerLevel server, Item item) {
        CraftingInput nine = CraftingInput.of(3, 3, Collections.nCopies(CRUSHED, new ItemStack(item)));
        return server.recipeAccess().getRecipeFor(RecipeType.CRAFTING, nine, server).map(recipe -> recipe.value().assemble(nine))
            .orElse(ItemStack.EMPTY);
    }

    private void giveBack(ServerLevel server) {
        for (int i = 0; i < SLOTS; i++)
            if (!swallowed.getItem(i).isEmpty()) {
                drop(server, swallowed.removeItemNoUpdate(i), new Vec3(facing().step()).scale(0.35));
                return;
            }
    }

    private void drop(ServerLevel server, ItemStack stack, Vec3 speed) {
        if (stack.isEmpty())
            return;
        Vec3 at = Vec3.atCenterOf(worldPosition).add(new Vec3(facing().step()).scale(0.8));
        ItemEntity item = new ItemEntity(server, at.x, at.y, at.z, stack);
        item.setDeltaMovement(speed);
        item.setDefaultPickUpDelay();
        server.addFreshEntity(item);
    }

    @Override
    public void onSpeedChanged(float previousSpeed) {
        super.onSpeedChanged(previousSpeed);
        crushedTo.clear();
    }

    private void burst(ServerLevel server) {
        Vec3 middle = middle();
        for (ItemStack stack : swallowed.removeAllItems())
            drop(server, stack, new Vec3(server.getRandom().nextGaussian(), Math.abs(server.getRandom().nextGaussian()) + 0.3,
                server.getRandom().nextGaussian()).scale(0.3));
        for (Entity entity : server.getEntities(null, AABB.ofSize(middle, 10, 10, 10))) {
            Vec3 away = entity.position().subtract(middle);
            if (entity instanceof ItemEntity || away.length() > 5 || away.length() < 0.01)
                continue;
            entity.push(away.normalize().scale(1.4 - away.length() * 0.2));
            entity.syncVelocity = true;
        }
        server.sendParticles(ParticleTypes.REVERSE_PORTAL, middle.x, middle.y, middle.z, 120, 0.3, 0.3, 0.3, 0.6);
        server.sendParticles(ParticleTypes.EXPLOSION, middle.x, middle.y, middle.z, 3, 0.4, 0.4, 0.4, 0);
        server.playSound(null, worldPosition, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, 1.2f, 0.5f);
    }

    @Override
    public void destroy() {
        super.destroy();
        if (level instanceof ServerLevel server)
            for (ItemStack stack : swallowed.removeAllItems())
                drop(server, stack, Vec3.ZERO);
    }

    @Override
    protected void write(ValueOutput view, boolean clientPacket) {
        super.write(view, clientPacket);
        view.putFloat("Fullness", fullness);
        view.putBoolean("Held", held);
        if (!clientPacket)
            ContainerHelper.saveAllItems(view.child("Swallowed"), swallowed.getItems());
    }

    @Override
    protected void read(ValueInput view, boolean clientPacket) {
        super.read(view, clientPacket);
        fullness = view.getFloatOr("Fullness", 0);
        held = view.getBooleanOr("Held", false);
        if (!clientPacket)
            view.child("Swallowed").ifPresent(items -> ContainerHelper.loadAllItems(items, swallowed.getItems()));
    }
}
