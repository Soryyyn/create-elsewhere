package io.github.soryyyn.sticky.honey;

import com.zurrtum.create.api.registry.CreateRegistries;
import com.zurrtum.create.catnip.theme.Color;
import com.zurrtum.create.content.kinetics.fan.processing.FanProcessingType;
import io.github.soryyyn.sticky.CreateSticky;
import java.util.List;
import java.util.Map;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.HoneycombItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Bulk Waxing, a fan processing like Create's washing: an encased fan blowing through Molten Wax, still or flowing
 * (the fluid tag {@code create_sticky:fan_processing_catalysts/waxing}; the block tag of that name, empty, takes
 * blocks too), waxes what it blows on. Everything a honeycomb waxes (vanilla copper and Create's copper shingles
 * and tiles) turns into its waxed block, and string into candles. Mobs in the stream get sticky and slow.
 */
public class BulkWaxing implements FanProcessingType {
    public static final TagKey<Block> CATALYSTS = TagKey.create(Registries.BLOCK,
        CreateSticky.asResource("fan_processing_catalysts/waxing"));
    public static final TagKey<net.minecraft.world.level.material.Fluid> FLUID_CATALYSTS = TagKey.create(
        Registries.FLUID, CreateSticky.asResource("fan_processing_catalysts/waxing"));
    private static final int HONEY = 0xE8A82E;
    private static final int WAX = 0xF6CF5A;

    public static void register() {
        Registry.register(CreateRegistries.FAN_PROCESSING_TYPE, CreateSticky.asResource("waxing"), new BulkWaxing());
    }

    /** What waxing makes of an item, if anything. */
    public static @Nullable Item waxed(ItemStack stack) {
        Item extra = extras().get(stack.getItem());
        if (extra != null)
            return extra;
        if (!(stack.getItem() instanceof BlockItem blockItem))
            return null;
        Block waxed = HoneycombItem.WAXABLES.get().get(blockItem.getBlock());
        if (waxed == null || waxed.asItem() == Items.AIR)
            return null;
        return waxed.asItem();
    }

    /** Everything waxing makes, input to output, sorted by the input's id: for recipe viewers. */
    public static Map<Item, Item> recipes() {
        Map<Item, Item> recipes = new java.util.TreeMap<>(java.util.Comparator.comparing(
            item -> net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item).toString()));
        HoneycombItem.WAXABLES.get().forEach((from, to) -> {
            if (from.asItem() != Items.AIR && to.asItem() != Items.AIR)
                recipes.put(from.asItem(), to.asItem());
        });
        recipes.putAll(extras());
        return recipes;
    }

    private static Map<Item, Item> extras() {
        return Map.of(Items.STRING, Items.CANDLE);
    }

    @Override
    public boolean isValidAt(Level level, BlockPos pos) {
        return level.getFluidState(pos).is(FLUID_CATALYSTS) || level.getBlockState(pos).is(CATALYSTS);
    }

    @Override
    public int getPriority() {
        return 250;
    }

    @Override
    public boolean canProcess(ItemStack stack, Level level) {
        return waxed(stack) != null;
    }

    @Override
    public @Nullable List<ItemStack> process(ItemStack stack, Level level) {
        Item waxed = waxed(stack);
        // Create takes the results off this list one by one, so it must be mutable
        return waxed == null ? null : new java.util.ArrayList<>(List.of(new ItemStack(waxed, stack.getCount())));
    }

    @Override
    public void spawnProcessingParticles(Level level, Vec3 pos) {
        if (level.getRandom().nextInt(8) == 0)
            level.addParticle(ParticleTypes.WAX_ON, pos.x, pos.y + 0.45, pos.z, 0, 0, 0);
    }

    @Override
    public void morphAirFlow(AirFlowParticleAccess particle, RandomSource random) {
        particle.setColor(Color.mixColors(HONEY, WAX, random.nextFloat()));
        particle.setAlpha(0.6f);
        if (random.nextFloat() < 1 / 32f)
            particle.spawnExtraParticle(ParticleTypes.WAX_ON, 0.125f);
    }

    @Override
    public void affectEntity(Entity entity, Level level) {
        if (!level.isClientSide() && entity instanceof LivingEntity living)
            living.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 30, 0, false, false));
    }
}
