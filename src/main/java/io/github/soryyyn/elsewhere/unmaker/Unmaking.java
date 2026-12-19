package io.github.soryyyn.elsewhere.unmaker;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.JsonOps;
import com.zurrtum.create.content.kinetics.crafter.MechanicalCraftingRecipe;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.level.Level;
import org.slf4j.Logger;

/**
 * What items come apart into: what their recipe takes. Only an item that a single recipe of any kind makes, one at a time
 * and by crafting, so that nothing can be made out of nothing. What a recipe gives back, like a bucket, is not part of it.
 */
public final class Unmaking {
    /** What an item can have on it and still come apart. With anything else, like contents, it stays whole. */
    private static final Set<DataComponentType<?>> LOST = Set.of(DataComponents.DAMAGE, DataComponents.REPAIR_COST,
        DataComponents.CUSTOM_NAME, DataComponents.ENCHANTMENTS);

    /** Where the kinds of recipes have what they make. */
    private static final List<String> MAKES = List.of("result", "results", "junks", "output", "outputs");
    private static final Logger LOGGER = LogUtils.getLogger();

    private static volatile Unmaking current = new Unmaking(Map.of());
    /** Knows which items come apart, not into what. */
    private static volatile Unmaking onClient = new Unmaking(Map.of());

    private final Map<Item, List<ItemStack>> parts;

    private Unmaking(Map<Item, List<ItemStack>> parts) {
        this.parts = parts;
    }

    public static void register() {
        PayloadTypeRegistry.clientboundPlay().register(Known.TYPE, Known.CODEC);
        ServerPlayConnectionEvents.JOIN.register((connection, sender, server) -> sender.sendPacket(current.known()));
        ServerLifecycleEvents.SERVER_STARTED.register(Unmaking::load);
        ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((server, resources, success) -> load(server));
    }

    private static void load(MinecraftServer server) {
        current = of(server.getRecipeManager().getRecipes(), server.registryAccess());
        for (ServerPlayer player : server.getPlayerList().getPlayers())
            ServerPlayNetworking.send(player, current.known());
    }

    /** With the recipes of the server. */
    public static Unmaking onServer() {
        return current;
    }

    /** A client only knows {@link #canUnmake}. */
    public static Unmaking in(Level level) {
        return level.isClientSide() ? onClient : current;
    }

    /** Tells clients what comes apart, so that a click does the same on both sides. */
    public record Known(List<Item> items) implements CustomPacketPayload {
        public static final Type<Known> TYPE = new Type<>(CreateElsewhere.asResource("unmaking"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Known> CODEC = ByteBufCodecs.registry(Registries.ITEM)
            .apply(ByteBufCodecs.list()).map(Known::new, Known::items);

        @Override
        public Type<Known> type() {
            return TYPE;
        }

        public void learn() {
            onClient = new Unmaking(items.stream().collect(Collectors.toMap(Function.identity(), item -> List.of())));
        }
    }

    private Known known() {
        return new Known(List.copyOf(parts.keySet()));
    }

    public static Unmaking of(Collection<RecipeHolder<?>> recipes, HolderLookup.Provider registries) {
        RegistryOps<JsonElement> ops = registries.createSerializationContext(JsonOps.INSTANCE);
        Map<Item, Integer> recipesFor = new HashMap<>();
        Map<Item, List<ItemStack>> parts = new HashMap<>();
        for (RecipeHolder<?> holder : recipes) {
            List<Result> results = results(holder, ops);
            results.forEach(result -> recipesFor.merge(result.item(), 1, Integer::sum));
            List<ItemStack> takes = takes(holder.value());
            if (results.size() == 1 && results.getFirst().isOnePlain() && !takes.isEmpty())
                parts.put(results.getFirst().item(), takes);
        }
        parts.keySet().removeIf(item -> recipesFor.get(item) > 1);
        return new Unmaking(parts);
    }

    private record Result(Item item, boolean isOnePlain) {
        static Result of(ItemStack stack) {
            return new Result(stack.getItem(), stack.getCount() == 1 && stack.getComponentsPatch().isEmpty());
        }
    }

    private static List<Result> results(RecipeHolder<?> holder, RegistryOps<JsonElement> ops) {
        Recipe<?> recipe = holder.value();
        // a client gets shaped recipes without their pattern and can't write them out
        if (recipe.getSerializer() == ShapedRecipe.SERIALIZER)
            return List.of(Result.of(((ShapedRecipe) recipe).assemble(CraftingInput.EMPTY)));
        if (recipe instanceof MechanicalCraftingRecipe mechanical)
            return List.of(Result.of(mechanical.result().create()));
        // written out, the results of every kind of recipe look alike, also those of other mods
        List<Result> results = new ArrayList<>();
        if (Recipe.DIRECT_CODEC.encodeStart(ops, recipe).result().orElse(null) instanceof JsonObject written)
            for (String field : MAKES)
                collect(written.get(field), results);
        else
            LOGGER.warn("Can't tell what this recipe makes, so an Unmaker may take that apart: {}", holder.id().identifier());
        return results;
    }

    private static void collect(JsonElement written, List<Result> into) {
        if (written == null)
            return;
        if (written.isJsonArray())
            written.getAsJsonArray().forEach(each -> collect(each, into));
        else if (written.isJsonPrimitive())
            add(written.getAsString(), true, into);
        else if (written instanceof JsonObject stack && stack.has("id"))
            add(stack.get("id").getAsString(), !stack.has("components")
                && (!stack.has("count") || stack.get("count").getAsInt() == 1), into);
    }

    private static void add(String id, boolean isOnePlain, List<Result> into) {
        Optional.ofNullable(Identifier.tryParse(id)).flatMap(BuiltInRegistries.ITEM::getOptional)
            .ifPresent(item -> into.add(new Result(item, isOnePlain)));
    }

    /** What it takes, if it is plain crafting; of what an ingredient allows, the first. */
    private static List<ItemStack> takes(Recipe<?> recipe) {
        List<Ingredient> ingredients;
        if (recipe instanceof MechanicalCraftingRecipe mechanical)
            ingredients = mechanical.raw().ingredients().stream().flatMap(Optional::stream).toList();
        else if (recipe.getSerializer() == ShapedRecipe.SERIALIZER || recipe.getSerializer() == ShapelessRecipe.SERIALIZER) {
            PlacementInfo placement = recipe.placementInfo();
            ingredients = placement.slotsToIngredientIndex().intStream().filter(index -> index != PlacementInfo.EMPTY_SLOT)
                .mapToObj(placement.ingredients()::get).toList();
        } else
            return List.of();
        // one that asks for more than the item, like a potion, would come back plain
        if (ingredients.stream().anyMatch(Ingredient::requiresTesting))
            return List.of();
        Map<Integer, ItemStack> takes = new TreeMap<>();
        for (Ingredient ingredient : ingredients) {
            Optional<Holder<Item>> first = ingredient.items().findFirst();
            if (first.isPresent() && first.get().value().getCraftingRemainder() == null)
                takes.merge(BuiltInRegistries.ITEM.getId(first.get().value()), new ItemStack(first.get()),
                    (stack, one) -> stack.copyWithCount(stack.getCount() + 1));
        }
        return List.copyOf(takes.values());
    }

    public boolean canUnmake(ItemStack stack) {
        return parts.containsKey(stack.getItem()) && stack.getComponentsPatch().forget(LOST::contains).isEmpty();
    }

    /** Every item it knows, and what each comes apart into. */
    public Map<Item, List<ItemStack>> all() {
        return parts;
    }

    /** What an undamaged one comes apart into. */
    public List<ItemStack> partsOf(Item item) {
        return parts.getOrDefault(item, List.of());
    }

    /** What is left of this one: a damaged item has lost each of its parts with the chance of its damage. */
    public List<ItemStack> unmake(ItemStack stack, RandomSource random) {
        float whole = stack.isDamageableItem() ? 1 - (float) stack.getDamageValue() / stack.getMaxDamage() : 1;
        List<ItemStack> left = new ArrayList<>();
        for (ItemStack part : partsOf(stack.getItem())) {
            int count = 0;
            for (int i = 0; i < part.getCount(); i++)
                if (whole >= 1 || random.nextFloat() < whole)
                    count++;
            for (int rest = count; rest > 0; rest -= part.getMaxStackSize())
                left.add(part.copyWithCount(Math.min(rest, part.getMaxStackSize())));
        }
        return left;
    }
}
