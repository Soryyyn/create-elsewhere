package io.github.soryyyn.elsewhere.registry;

import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.depths.pressure.machine.BellJarBlock;
import io.github.soryyyn.elsewhere.depths.pressure.machine.BellJarBlockEntity;
import io.github.soryyyn.elsewhere.depths.pressure.machine.CrystallizationChamberBlock;
import io.github.soryyyn.elsewhere.depths.pressure.machine.CrystallizationChamberBlockEntity;
import io.github.soryyyn.elsewhere.depths.pressure.machine.CondenserBlock;
import io.github.soryyyn.elsewhere.depths.pressure.machine.CondenserBlockEntity;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

/** The machines that make negative pressure and spend it: the Condenser, the Crystallization Chamber and the Bell Jar. */
public final class PressureMachines {
    /** In the order of the creative tab. */
    public static final List<ItemLike> ITEMS = new ArrayList<>();

    public static final CondenserBlock CONDENSER = block("condenser", CondenserBlock::new, iron().noOcclusion());
    public static final CrystallizationChamberBlock CRYSTALLIZATION_CHAMBER = block("crystallization_chamber", CrystallizationChamberBlock::new,
        iron().noOcclusion().isViewBlocking((state, level, pos, box) -> false).isSuffocating((state, level, pos) -> false)
            .isRedstoneConductor((state, level, pos) -> false));
    public static final BellJarBlock BELL_JAR = block("bell_jar", BellJarBlock::new,
        iron().noOcclusion().isViewBlocking((state, level, pos, box) -> false).isSuffocating((state, level, pos) -> false)
            .isRedstoneConductor((state, level, pos) -> false));

    public static final BlockEntityType<CondenserBlockEntity> CONDENSER_ENTITY =
        entity("condenser", CondenserBlockEntity::new, CONDENSER);
    public static final BlockEntityType<CrystallizationChamberBlockEntity> CRYSTALLIZATION_CHAMBER_ENTITY =
        entity("crystallization_chamber", CrystallizationChamberBlockEntity::new, CRYSTALLIZATION_CHAMBER);
    public static final BlockEntityType<BellJarBlockEntity> BELL_JAR_ENTITY = entity("bell_jar", BellJarBlockEntity::new, BELL_JAR);

    private PressureMachines() {
    }

    public static void register() {
    }

    private static BlockBehaviour.Properties iron() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).sound(SoundType.NETHERITE_BLOCK).requiresCorrectToolForDrops()
            .strength(3, 6);
    }

    private static <T extends Block> T block(String name, Function<BlockBehaviour.Properties, T> factory, BlockBehaviour.Properties properties) {
        T block = ElsewhereBlocks.register(name, factory, properties);
        ITEMS.add(ElsewhereItems.registerBlock(name, block));
        return block;
    }

    private static <T extends BlockEntity> BlockEntityType<T> entity(String name, FabricBlockEntityTypeBuilder.Factory<T> factory, Block block) {
        return Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, CreateElsewhere.asResource(name),
            FabricBlockEntityTypeBuilder.<T>create(factory, block).build());
    }
}
