package io.github.soryyyn.elsewhere.depths.pressure.intake;

import com.zurrtum.create.content.contraptions.AbstractContraptionEntity;
import com.zurrtum.create.content.logistics.box.PackageEntity;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalBlockTags;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalEntityTypeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.monster.Shulker;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.VehicleEntity;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

/** How hard an Intake has to pull to move something. */
public enum Weight {
    /** Items and experience. */
    ITEMS(1),
    /** Leaves, packages and small animals. */
    SMALL(4),
    /** Big animals and monsters. */
    BIG(6),
    /** Players, golems, minecarts and boats, sand and gravel. */
    HEAVY(8);

    /** What an Intake may fall short by: goggles show it as that atm already. */
    private static final float SHORT = 0.05F;
    /** How much room a creature takes up at most to be small, and to be no more than big, in blocks. */
    private static final double SMALL_BULK = 0.35, BIG_BULK = 2;
    /** Without the minus. */
    public final int atm;

    Weight(int atm) {
        this.atm = atm;
    }

    public boolean moves(float pulls) {
        return pulls >= atm - SHORT;
    }

    /** The heaviest that moves at so many atm, none if nothing does. */
    public static @Nullable Weight heaviest(float pulls) {
        Weight heaviest = null;
        for (Weight weight : values())
            if (weight.moves(pulls))
                heaviest = weight;
        return heaviest;
    }

    /** None for what never moves. What a player rides weighs as much as they do, and a contraption holds on to its cart. */
    static @Nullable Weight of(Entity entity) {
        if (entity.isSpectator() || entity.isPassenger() || entity.is(ConventionalEntityTypeTags.BOSSES)
            || entity.getFirstPassenger() instanceof AbstractContraptionEntity)
            return null;
        if (entity.getFirstPassenger() instanceof Player)
            return HEAVY;
        return switch (entity) {
            case ItemEntity _, ExperienceOrb _ -> ITEMS;
            case PackageEntity _ -> SMALL;
            case Player player -> player.getAbilities().flying ? null : HEAVY;
            case ArmorStand _, Shulker _ -> null;
            case Mob mob when mob.isNoAi() || mob.isLeashed() || mob instanceof TamableAnimal pet && pet.isInSittingPose() -> null;
            case LivingEntity living -> of(living.getBoundingBox());
            case FallingBlockEntity block -> block.blockData != null ? null : block.getBlockState().is(BlockTags.LEAVES) ? SMALL : HEAVY;
            case VehicleEntity _, PrimedTnt _ -> HEAVY;
            default -> null;
        };
    }

    private static Weight of(AABB box) {
        double bulk = box.getXsize() * box.getYsize() * box.getZsize();
        return bulk < SMALL_BULK ? SMALL : bulk < BIG_BULK ? BIG : HEAVY;
    }

    /** None for what can't be torn loose: that is any block but leaves that grew, sand and gravel. */
    static @Nullable Weight of(BlockState state) {
        if (state.is(BlockTags.LEAVES))
            return state.getValueOrElse(LeavesBlock.PERSISTENT, false) ? null : SMALL;
        return !state.hasBlockEntity() && (state.is(BlockTags.SAND) || state.is(ConventionalBlockTags.GRAVELS)) ? HEAVY : null;
    }
}
