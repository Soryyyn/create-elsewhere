package io.github.soryyyn.elsewhere.unstablematter;

import com.zurrtum.create.api.registry.CreateRegistries;
import com.zurrtum.create.catnip.theme.Color;
import com.zurrtum.create.content.kinetics.fan.processing.FanProcessingType;
import com.zurrtum.create.foundation.recipe.RecipeApplier;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.ElsewhereConfig;
import io.github.soryyyn.elsewhere.registry.ElsewhereParticleTypes;
import io.github.soryyyn.elsewhere.registry.ElsewhereRecipes;
import java.util.List;
import java.util.Optional;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ConversionParams;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Silverfish;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Bulk Destabilizing, a fan processing like Create's haunting: an Encased Fan that blows through Unstable Matter turns items into
 * their End version ({@link DestabilizingRecipe}). What lies loose falls upward for a while once it has changed. Mobs and players
 * drift up in the stream, and silverfish become endermites.
 */
public final class Destabilizing implements FanProcessingType {
    public static final Destabilizing TYPE = new Destabilizing();
    private static final TagKey<Fluid> FLUIDS = TagKey.create(Registries.FLUID, CreateElsewhere.asResource("fan_processing_catalysts/destabilizing"));
    private static final TagKey<Block> BLOCKS = TagKey.create(Registries.BLOCK, CreateElsewhere.asResource("fan_processing_catalysts/destabilizing"));
    /** The game time until which a changed item falls upward. Sent to clients, which move items themselves too. */
    private static final AttachmentType<Long> RISES_UNTIL = AttachmentRegistry.create(CreateElsewhere.asResource("rises_until"),
        builder -> builder.syncWith(ByteBufCodecs.VAR_LONG, AttachmentSyncPredicate.all()));
    /** How many ticks a silverfish has been in the stream. */
    private static final AttachmentType<Integer> CHANGES = AttachmentRegistry.create(CreateElsewhere.asResource("destabilizing"));
    /** A drift is given anew before it is over, not every tick: each time is a packet to its player. */
    private static final int DRIFTS = 10, DRIFT_ENDS = 4;

    private Destabilizing() {
    }

    public static void register() {
        Registry.register(CreateRegistries.FAN_PROCESSING_TYPE, CreateElsewhere.asResource("destabilizing"), TYPE);
    }

    /** {@code item} has just changed. */
    public static void rise(ItemEntity item) {
        item.setAttached(RISES_UNTIL, item.level().getGameTime() + ElsewhereConfig.DESTABILIZED_RISE_TICKS);
    }

    public static boolean rises(ItemEntity item) {
        Long until = item.getAttached(RISES_UNTIL);
        return until != null && item.level().getGameTime() < until;
    }

    @Override
    public boolean isValidAt(Level level, BlockPos pos) {
        return level.getFluidState(pos).is(FLUIDS) || level.getBlockState(pos).is(BLOCKS);
    }

    @Override
    public int getPriority() {
        return 350;
    }

    @Override
    public boolean canProcess(ItemStack stack, Level level) {
        return recipe(new SingleRecipeInput(stack), level).isPresent();
    }

    @Override
    public @Nullable List<ItemStack> process(ItemStack stack, Level level) {
        SingleRecipeInput input = new SingleRecipeInput(stack);
        return recipe(input, level).map(recipe -> RecipeApplier.applyRecipeOn(level.getRandom(), stack.getCount(), input, recipe.value())).orElse(null);
    }

    private static Optional<RecipeHolder<DestabilizingRecipe>> recipe(SingleRecipeInput input, Level level) {
        return level instanceof ServerLevel server ? server.recipeAccess().getRecipeFor(ElsewhereRecipes.DESTABILIZING, input, level) : Optional.empty();
    }

    @Override
    public void spawnProcessingParticles(Level level, Vec3 pos) {
        RandomSource random = level.getRandom();
        if (random.nextInt(8) == 0)
            level.addParticle(ElsewhereParticleTypes.UNSTABLE_MATTER_RISE, pos.x + (random.nextDouble() - 0.5) * 0.4, pos.y + 0.3,
                pos.z + (random.nextDouble() - 0.5) * 0.4, 0, 0.02, 0);
    }

    @Override
    public void morphAirFlow(AirFlowParticleAccess particle, RandomSource random) {
        particle.setColor(Color.mixColors(Cloning.UNSTABLE_MATTER_PALETTE[0], Cloning.UNSTABLE_MATTER_PALETTE[3], random.nextFloat()));
        particle.setAlpha(1);
        if (random.nextFloat() < 1 / 32F)
            particle.spawnExtraParticle(ElsewhereParticleTypes.UNSTABLE_MATTER_BIT, 0.125F);
    }

    @Override
    public void affectEntity(Entity entity, Level level) {
        if (!(level instanceof ServerLevel server) || !(entity instanceof LivingEntity living))
            return;
        MobEffectInstance drift = living.getEffect(MobEffects.LEVITATION);
        if (drift == null || drift.endsWithin(DRIFT_ENDS))
            living.addEffect(new MobEffectInstance(MobEffects.LEVITATION, DRIFTS, 0, false, false, false));
        if (living instanceof Silverfish silverfish)
            change(silverfish, server);
    }

    private static void change(Silverfish silverfish, ServerLevel level) {
        int ticks = silverfish.getAttachedOrElse(CHANGES, 0) + 1;
        silverfish.setAttached(CHANGES, ticks);
        if (ticks < ElsewhereConfig.SILVERFISH_CHANGE_TICKS)
            return;
        silverfish.convertTo(EntityTypes.ENDERMITE, ConversionParams.single(silverfish, false, false), endermite -> {
        });
        level.sendParticles(ElsewhereParticleTypes.UNSTABLE_MATTER_BIT, silverfish.getX(), silverfish.getY(0.5), silverfish.getZ(), 12, 0.2, 0.1, 0.2, 0.05);
        level.playSound(null, silverfish.blockPosition(), SoundEvents.ENDERMITE_AMBIENT, silverfish.getSoundSource(), 1, 0.7F);
    }
}
