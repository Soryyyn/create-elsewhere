package io.github.soryyyn.elsewhere.registry;

import com.zurrtum.create.api.behaviour.movement.MovementBehaviour;
import com.zurrtum.create.api.stress.BlockStressValues;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.lost.Domes;
import io.github.soryyyn.elsewhere.lost.ElsewhereBlock;
import io.github.soryyyn.elsewhere.lost.ElsewhereBlockEntity;
import io.github.soryyyn.elsewhere.lost.Gravity;
import io.github.soryyyn.elsewhere.lost.GravityInverterBlockEntity;
import io.github.soryyyn.elsewhere.lost.HeartBlock;
import io.github.soryyyn.elsewhere.lost.HeartBlockEntity;
import io.github.soryyyn.elsewhere.lost.Laws;
import io.github.soryyyn.elsewhere.lost.LostMachineBlock;
import io.github.soryyyn.elsewhere.lost.PhasedBlock;
import io.github.soryyyn.elsewhere.lost.PhasedBlockEntity;
import io.github.soryyyn.elsewhere.lost.PhaserBlockEntity;
import io.github.soryyyn.elsewhere.lost.Phasing;
import io.github.soryyyn.elsewhere.lost.ResonatorBlock;
import io.github.soryyyn.elsewhere.lost.ResonatorBlockEntity;
import io.github.soryyyn.elsewhere.lost.SingularityBlock;
import io.github.soryyyn.elsewhere.lost.SingularityBlockEntity;
import io.github.soryyyn.elsewhere.lost.VeinBlock;
import io.github.soryyyn.elsewhere.lost.VeinBlockEntity;
import io.github.soryyyn.elsewhere.lost.VoidDomeBlockEntity;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

/** The lost machines: one block each, and each bends one rule of the world. */
public final class LostMachines {
    /** In the order of the creative tab. */
    public static final List<Item> ITEMS = new ArrayList<>();

    public static final LostMachineBlock<VoidDomeBlockEntity> VOID_DOME = machine("void_dome", own ->
        new LostMachineBlock<>(VoidDomeBlockEntity.class, () -> LostMachines.VOID_DOME_ENTITY, false, own), metal().lightLevel(state -> 9), 8);
    public static final LostMachineBlock<GravityInverterBlockEntity> GRAVITY_INVERTER = machine("gravity_inverter", own ->
        new LostMachineBlock<>(GravityInverterBlockEntity.class, () -> LostMachines.GRAVITY_INVERTER_ENTITY, false, own), metal().lightLevel(state -> 7), 8);
    public static final LostMachineBlock<PhaserBlockEntity> PHASER = machine("phaser", own ->
        new LostMachineBlock<>(PhaserBlockEntity.class, () -> LostMachines.PHASER_ENTITY, true, own), metal().lightLevel(state -> 7), 8);
    public static final ResonatorBlock RESONATOR = machine("resonator", ResonatorBlock::new, metal().lightLevel(state -> 7), 8);
    public static final SingularityBlock SINGULARITY = machine("singularity", SingularityBlock::new, metal().lightLevel(state -> 10), 8);
    public static final HeartBlock HEART = machine("heart", HeartBlock::new, flesh(3), 0);
    public static final VeinBlock VEIN = machine("vein", VeinBlock::new, flesh(0.5F), 0);

    /** It has no item: only a Phaser makes it. */
    public static final PhasedBlock PHASED_BLOCK = ElsewhereBlocks.register("phased_block", PhasedBlock::new,
        BlockBehaviour.Properties.of().mapColor(MapColor.NONE).sound(SoundType.AMETHYST).strength(50, 3600000).lightLevel(state -> 9).noLootTable().noCollision()
            .noOcclusion().pushReaction(PushReaction.IMMOVEABLE).isValidSpawn((state, level, pos, type) -> false)
            .isRedstoneConductor((state, level, pos) -> false).isSuffocating((state, level, pos) -> false)
            .isViewBlocking((state, level, pos, box) -> false));

    public static final ElsewhereBlock ELSEWHERE = ElsewhereBlocks.register("elsewhere", ElsewhereBlock::new,
        BlockBehaviour.Properties.of().mapColor(MapColor.NONE).sound(SoundType.AMETHYST).strength(1).lightLevel(state -> 15).noOcclusion());

    public static final BlockEntityType<ElsewhereBlockEntity> ELSEWHERE_ENTITY = entity("elsewhere", ElsewhereBlockEntity::new, ELSEWHERE);
    public static final BlockEntityType<VoidDomeBlockEntity> VOID_DOME_ENTITY = entity("void_dome", VoidDomeBlockEntity::new, VOID_DOME);
    public static final BlockEntityType<GravityInverterBlockEntity> GRAVITY_INVERTER_ENTITY =
        entity("gravity_inverter", GravityInverterBlockEntity::new, GRAVITY_INVERTER);
    public static final BlockEntityType<PhaserBlockEntity> PHASER_ENTITY = entity("phaser", PhaserBlockEntity::new, PHASER);
    public static final BlockEntityType<PhasedBlockEntity> PHASED_BLOCK_ENTITY = entity("phased_block", PhasedBlockEntity::new, PHASED_BLOCK);
    public static final BlockEntityType<ResonatorBlockEntity> RESONATOR_ENTITY = entity("resonator", ResonatorBlockEntity::new, RESONATOR);
    public static final BlockEntityType<SingularityBlockEntity> SINGULARITY_ENTITY = entity("singularity", SingularityBlockEntity::new, SINGULARITY);
    public static final BlockEntityType<HeartBlockEntity> HEART_ENTITY = entity("heart", HeartBlockEntity::new, HEART);
    public static final BlockEntityType<VeinBlockEntity> VEIN_ENTITY = entity("vein", VeinBlockEntity::new, VEIN);

    private LostMachines() {
    }

    public static void register() {
        Laws.register();
        BlockStressValues.CAPACITIES.register(HEART, () -> 32);
        BlockStressValues.setGeneratorSpeed(HEART, HeartBlockEntity.SLOWEST << HeartBlockEntity.MEALS - 1, true);
        MovementBehaviour.REGISTRY.register(VOID_DOME, new Domes.Movement());
        MovementBehaviour.REGISTRY.register(GRAVITY_INVERTER, new Gravity.Movement());
        MovementBehaviour.REGISTRY.register(PHASER, new Phasing.Movement());
        MovementBehaviour.REGISTRY.register(RESONATOR, new ResonatorBlockEntity.Movement());
    }

    private static BlockBehaviour.Properties metal() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).sound(SoundType.NETHERITE_BLOCK).strength(3.5F, 1200)
            .requiresCorrectToolForDrops().noOcclusion();
    }

    private static BlockBehaviour.Properties flesh(float strength) {
        return BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_MAGENTA).sound(SoundType.SLIME_BLOCK).strength(strength).noOcclusion()
            .lightLevel(state -> 5);
    }

    private static <T extends Block> T machine(String name, Function<BlockBehaviour.Properties, T> factory, BlockBehaviour.Properties properties,
        double stress) {
        T block = ElsewhereBlocks.register(name, factory, properties);
        ITEMS.add(ElsewhereItems.registerBlock(name, block));
        if (stress > 0)
            BlockStressValues.IMPACTS.register(block, () -> stress);
        return block;
    }

    private static <T extends BlockEntity> BlockEntityType<T> entity(String name, FabricBlockEntityTypeBuilder.Factory<T> factory, Block block) {
        return Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, CreateElsewhere.asResource(name),
            FabricBlockEntityTypeBuilder.<T>create(factory, block).build());
    }
}
