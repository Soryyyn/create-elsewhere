package io.github.soryyyn.elsewhere.depths.pressure.intake;

import com.zurrtum.create.content.logistics.box.PackageEntity;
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
import net.minecraft.world.entity.monster.Shulker;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

/** How strong the vacuum of an Intake has to be to move something. */
public enum Weight {
    /** Items and experience. */
    ITEMS(1),
    /** Leaves, packages and small animals. */
    SMALL(4),
    /** All other creatures. */
    BIG(6),
    PLAYER(9);

    /** How much room a creature takes up at most to be small, in blocks. */
    private static final double SMALL_BULK = 0.35;
    public final int strength;

    Weight(int strength) {
        this.strength = strength;
    }

    public boolean moves(float pulls) {
        return pulls >= strength;
    }

    /** The heaviest that moves at that strength, none if nothing does. */
    public static @Nullable Weight heaviest(float pulls) {
        Weight heaviest = null;
        for (Weight weight : values())
            if (weight.moves(pulls))
                heaviest = weight;
        return heaviest;
    }

    /** None for what never moves. A creature a player rides weighs as much as they do. */
    static @Nullable Weight of(Entity entity) {
        if (entity.isSpectator() || entity.isPassenger() || entity.is(ConventionalEntityTypeTags.BOSSES))
            return null;
        return switch (entity) {
            case ItemEntity _, ExperienceOrb _ -> ITEMS;
            case PackageEntity _ -> SMALL;
            case Player player -> player.getAbilities().flying ? null : PLAYER;
            case ArmorStand _, Shulker _ -> null;
            case Mob mob when mob.isNoAi() || mob.isLeashed() || mob instanceof TamableAnimal pet && pet.isInSittingPose() -> null;
            case LivingEntity living -> living.getFirstPassenger() instanceof Player ? PLAYER : of(living.getBoundingBox());
            case FallingBlockEntity block -> block.blockData == null && block.getBlockState().is(BlockTags.LEAVES) ? SMALL : null;
            default -> null;
        };
    }

    private static Weight of(AABB box) {
        double bulk = box.getXsize() * box.getYsize() * box.getZsize();
        return bulk < SMALL_BULK ? SMALL : BIG;
    }

    /** Whether a block can be torn loose: only leaves that grew can. They weigh as much as what is small. */
    static boolean isLoose(BlockState state) {
        return state.is(BlockTags.LEAVES) && !state.getValueOrElse(LeavesBlock.PERSISTENT, false);
    }
}
