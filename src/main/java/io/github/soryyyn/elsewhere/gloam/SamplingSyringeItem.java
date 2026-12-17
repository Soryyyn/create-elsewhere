package io.github.soryyyn.elsewhere.gloam;

import io.github.soryyyn.elsewhere.registry.ElsewhereDataComponents;
import io.github.soryyyn.elsewhere.registry.ElsewhereParticleTypes;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import org.jspecify.annotations.Nullable;

/**
 * Takes samples from mobs for cloning (see {@link Cloning}): one per mob, of one kind of mob per syringe, up to
 * {@link Cloning#SAMPLES}; its bar fills as it goes. A full one goes into a Cloning Chamber, which empties it.
 */
public class SamplingSyringeItem extends Item {
    private static final int BAR_COLOR = Cloning.GLOAM_VIOLET;

    public SamplingSyringeItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    public static @Nullable CloneSamples samples(ItemStack stack) {
        return stack.get(ElsewhereDataComponents.CLONE_SAMPLES);
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return samples(stack) != null;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        CloneSamples samples = samples(stack);
        return samples == null ? 0 : Math.round(13f * samples.count() / Cloning.SAMPLES);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return BAR_COLOR;
    }

    /** A full one glints, ready for a Cloning Chamber. */
    @Override
    public boolean isFoil(ItemStack stack) {
        CloneSamples samples = samples(stack);
        return samples != null && samples.full() || super.isFoil(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
        Consumer<Component> tooltip, TooltipFlag flag) {
        CloneSamples samples = samples(stack);
        tooltip.accept(samples == null
            ? Component.translatable(getDescriptionId() + ".empty").withStyle(ChatFormatting.GRAY)
            : Component.translatable(getDescriptionId() + ".samples", samples.type().getDescription(),
                samples.count(), Cloning.SAMPLES).withStyle(ChatFormatting.GREEN));
    }

    /**
     * Fabric's use-entity event, ahead of the mob's own interaction (a villager would open its trades). The client
     * refuses what it can tell; only the server knows which mobs were sampled already.
     */
    public static InteractionResult sample(Player player, Level level, InteractionHand hand, Entity entity,
        @Nullable EntityHitResult hit) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(stack.getItem() instanceof SamplingSyringeItem) || player.isSpectator() || !(entity instanceof Mob mob))
            return InteractionResult.PASS;
        CloneSamples held = samples(stack);
        Component name = mob.getType().getDescription();
        Component refusal = null;
        if (Cloning.unclonable(mob.getType()))
            refusal = Component.translatable("create_elsewhere.sampling.unclonable", name);
        else if (Cloning.isCopy(mob))
            refusal = Component.translatable("create_elsewhere.sampling.copy", name);
        else if (Cloning.isSampled(mob))
            refusal = Component.translatable("create_elsewhere.sampling.already", name);
        else if (held != null && held.type() != mob.getType())
            refusal = Component.translatable("create_elsewhere.sampling.other", held.type().getDescription());
        else if (held != null && held.full())
            refusal = Component.translatable("create_elsewhere.sampling.full");
        if (refusal != null) {
            if (level.isClientSide())
                player.sendOverlayMessage(refusal);
            return InteractionResult.FAIL;
        }
        if (!(level instanceof ServerLevel server))
            return InteractionResult.SUCCESS;
        Cloning.markSampled(mob);
        int count = held == null ? 1 : held.count() + 1;
        stack.set(ElsewhereDataComponents.CLONE_SAMPLES, new CloneSamples(mob.getType(), count));
        player.sendOverlayMessage(Component.translatable("create_elsewhere.sampling.sampled", name, count,
            Cloning.SAMPLES));
        server.playSound(null, mob.getX(), mob.getY(), mob.getZ(), SoundEvents.SLIME_SQUISH_SMALL,
            SoundSource.PLAYERS, 0.8f, 1.4f);
        server.sendParticles(ElsewhereParticleTypes.GLOAM_BIT, mob.getX(), mob.getY(0.5), mob.getZ(), 12, 0.2, 0.3, 0.2, 0.05);
        mob.hurtServer(server, Cloning.poke(server, player), Cloning.POKE_DAMAGE);
        return InteractionResult.SUCCESS;
    }
}
