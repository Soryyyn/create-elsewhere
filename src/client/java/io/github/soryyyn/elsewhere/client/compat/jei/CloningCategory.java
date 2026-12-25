package io.github.soryyyn.elsewhere.client.compat.jei;

import com.zurrtum.create.client.compat.jei.CreateCategory;
import com.zurrtum.create.client.compat.jei.renderer.TwoIconRenderer;
import com.zurrtum.create.client.foundation.gui.AllGuiTextures;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.client.gui.MachinePicture;
import io.github.soryyyn.elsewhere.client.gui.MachinePicture.Machine;
import io.github.soryyyn.elsewhere.fluid.ElsewhereFluids;
import io.github.soryyyn.elsewhere.unstablematter.CloneSamples;
import io.github.soryyyn.elsewhere.unstablematter.Cloning;
import io.github.soryyyn.elsewhere.unstablematter.CloningChamberBlockEntity;
import io.github.soryyyn.elsewhere.registry.ElsewhereDataComponents;
import io.github.soryyyn.elsewhere.registry.ElsewhereItems;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.types.IRecipeType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.Level;
import org.joml.Matrix3x2f;
import org.joml.Vector2f;
import org.jspecify.annotations.Nullable;

/**
 * The Cloning Chamber, one page a mob: a Sampling Syringe full of its samples and Unstable Matter go in, and its Unstable Matter
 * copy comes out (drawn, turning after the mouse). Looking up a spawn egg's recipes finds its page.
 */
public class CloningCategory extends CreateCategory<CloningCategory.Clone> {
    public static final IRecipeType<Clone> TYPE = IRecipeType.create(CreateElsewhere.asResource("cloning"),
        Clone.class);
    /** Unstable Matter a copy takes, in droplets (81 a millibucket). */
    private static final long COST = 81L * CloningChamberBlockEntity.COST_MB;
    /** Where the copy is drawn, and the most it is scaled up. */
    private static final int MOB_X0 = 112, MOB_Y0 = 0, MOB_X1 = 172, MOB_Y1 = 50, MOB_SIZE = 30;
    private static final int CHAMBER_X = 77, CHAMBER_Y = 11;
    private static final int TEXT = 0xFF5A5A5A;

    /** Copies to draw, made once a mob and kept while the same world is open. */
    private static final Map<EntityType<?>, @Nullable LivingEntity> COPIES = new HashMap<>();
    private static @Nullable Level copiesLevel;
    /** Ids for the drawn copies (rendering asks for one): below any the world hands out. */
    private static int nextId = -1_000_000;

    /** One mob that can be cloned. */
    public record Clone(EntityType<?> type) {
    }

    /** Every mob with a spawn egg that isn't kept from cloning (the bosses). */
    public static List<Clone> recipes() {
        return BuiltInRegistries.ENTITY_TYPE.stream()
            .filter(type -> SpawnEggItem.byId(type).isPresent() && !Cloning.unclonable(type)).map(Clone::new).toList();
    }

    @Override
    public IRecipeType<Clone> getRecipeType() {
        return TYPE;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("create_elsewhere.recipe.cloning");
    }

    @Override
    public IDrawable getIcon() {
        return new TwoIconRenderer(ElsewhereItems.CLONING_CHAMBER, ElsewhereItems.SAMPLING_SYRINGE);
    }

    @Override
    public int getHeight() {
        return 72;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, Clone clone, IFocusGroup focuses) {
        ItemStack syringe = new ItemStack(ElsewhereItems.SAMPLING_SYRINGE);
        syringe.set(ElsewhereDataComponents.CLONE_SAMPLES, new CloneSamples(clone.type(), Cloning.SAMPLES));
        builder.addInputSlot(9, 9).setBackground(SLOT, -1, -1).add(syringe);
        builder.addInputSlot(9, 31).setBackground(SLOT, -1, -1).setFluidRenderer(COST, false, 16, 16)
            .add(ElsewhereFluids.UNSTABLE_MATTER, COST);
        // a spawn egg's recipes lead here: this is how to get more of that mob
        SpawnEggItem.byId(clone.type())
            .ifPresent(egg -> builder.addInvisibleIngredients(RecipeIngredientRole.OUTPUT).add(egg.value()));
    }

    @Override
    public void draw(Clone clone, IRecipeSlotsView slots, GuiGraphicsExtractor graphics, double mouseX,
        double mouseY) {
        AllGuiTextures.JEI_ARROW.render(graphics, 32, 24);
        AllGuiTextures.JEI_SHADOW.render(graphics, MOB_X0 + 4, MOB_Y1 - 12);
        AllGuiTextures.JEI_SHADOW.render(graphics, CHAMBER_X - 11, MOB_Y1 - 12);
        graphics.guiRenderState.addPicturesInPictureState(new MachinePicture(new Matrix3x2f(graphics.pose()), Machine.CLONING_CHAMBER, CHAMBER_X, CHAMBER_Y));
        Font font = Minecraft.getInstance().font;
        Component name = clone.type().getDescription();
        graphics.text(font, name, (MOB_X0 + MOB_X1 - font.width(name)) / 2, MOB_Y1 + 3, TEXT, false);
        Component copies = Component.translatable("create_elsewhere.recipe.cloning.copies",
            CloningChamberBlockEntity.MIN_BATCH, CloningChamberBlockEntity.MAX_BATCH,
            CloningChamberBlockEntity.COST_MB);
        graphics.text(font, copies, (getWidth() - font.width(copies)) / 2, getHeight() - 9, TEXT, false);

        LivingEntity copy = copy(clone.type());
        if (copy == null)
            return;
        // the entity is drawn on the screen, not where the page has moved the pose to
        Matrix3x2f pose = graphics.pose();
        Vector2f from = pose.transformPosition(new Vector2f(MOB_X0, MOB_Y0));
        Vector2f to = pose.transformPosition(new Vector2f(MOB_X1, MOB_Y1));
        Vector2f mouse = pose.transformPosition(new Vector2f((float) mouseX, (float) mouseY));
        int size = (int) Mth.clamp(42 / Math.max(copy.getBbHeight(), copy.getBbWidth()), 6, MOB_SIZE);
        InventoryScreen.extractEntityInInventoryFollowsMouse(graphics, (int) from.x, (int) from.y, (int) to.x,
            (int) to.y, size, 0.0625f, mouse.x, mouse.y, copy);
    }

    /** For the game tests: why {@code type}'s copy can't be drawn, or null if it can. */
    public static @Nullable String drawProblem(EntityType<?> type) {
        LivingEntity copy = copy(type);
        if (copy == null)
            return "not made";
        try {
            Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(copy).createRenderState(copy, 1);
            return null;
        } catch (RuntimeException e) {
            return e.toString();
        }
    }

    /** The mob as an unstable copy, to draw; null if it can't be made here. */
    private static @Nullable LivingEntity copy(EntityType<?> type) {
        Level level = Minecraft.getInstance().level;
        if (level == null)
            return null;
        if (level != copiesLevel) {
            COPIES.clear();
            copiesLevel = level;
        }
        return COPIES.computeIfAbsent(type, key -> {
            try {
                if (key.create(level, EntitySpawnReason.LOAD) instanceof LivingEntity living) {
                    living.setId(nextId--);
                    Cloning.markCopy(living);
                    return living;
                }
            } catch (RuntimeException e) {
                CreateElsewhere.LOGGER.warn("Can't draw {} for its cloning page", key, e);
            }
            return null;
        });
    }
}
