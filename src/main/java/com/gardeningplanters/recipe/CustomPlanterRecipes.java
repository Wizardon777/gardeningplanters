package com.gardeningplanters.recipe;

import com.gardeningplanters.GardeningPlanters;
import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.tags.TagKey;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.RandomSource;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.event.AddServerReloadListenersEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;

public final class CustomPlanterRecipes {
    public record ChanceOutput(ItemStack stack, float chance) {}
    public record PlanterJsonRecipe(
            Identifier id,
            Predicate<ItemStack> plantMatcher, List<ItemStack> plantDisplay,
            Predicate<ItemStack> soilMatcher, List<ItemStack> soilDisplay,
            Predicate<ItemStack> toolMatcher, List<ItemStack> toolDisplay,
            int growthTicks,
            List<ChanceOutput> outputs
    ) {}

    private static volatile List<PlanterJsonRecipe> RECIPES = List.of();

    public static List<PlanterJsonRecipe> getRecipes() { return RECIPES; }

    public static void onAddReloadListeners(AddServerReloadListenersEvent event) {
        event.addListener(Identifier.fromNamespaceAndPath(GardeningPlanters.MODID, "planter_recipes"),
                new SimpleJsonResourceReloadListener<>(ExtraCodecs.JSON, FileToIdConverter.json("planter_recipes")) {
                    @Override
                    protected void apply(Map<Identifier, JsonElement> objects, ResourceManager manager, ProfilerFiller profiler) {
                        List<PlanterJsonRecipe> loaded = new ArrayList<>();
                        for (var entry : objects.entrySet()) {
                            try {
                                parse(entry.getKey(), entry.getValue().getAsJsonObject()).ifPresent(loaded::add);
                            } catch (Exception ignored) {}
                        }
                        RECIPES = List.copyOf(loaded);
                    }
                });
    }

    private static Optional<PlanterJsonRecipe> parse(Identifier id, JsonObject obj) {
        if (!obj.has("plant") || !obj.has("soil") || !obj.has("outputs")) return Optional.empty();
        var plant = parseMatcher(obj.get("plant").getAsString());
        var soil = parseMatcher(obj.get("soil").getAsString());
        if (plant.display.isEmpty() || soil.display.isEmpty()) return Optional.empty();

        MatcherPair tool = obj.has("tool")
                ? parseMatcher(obj.get("tool").getAsString())
                : new MatcherPair(s -> true, List.of(new ItemStack(Items.IRON_HOE), new ItemStack(Items.IRON_AXE), new ItemStack(Items.IRON_PICKAXE)));

        int ticks = obj.has("growth_ticks") ? Math.max(20, obj.get("growth_ticks").getAsInt()) : -1;
        List<ChanceOutput> outs = new ArrayList<>();
        JsonArray arr = obj.getAsJsonArray("outputs");
        for (JsonElement el : arr) {
            JsonObject o = el.getAsJsonObject();
            Item item = BuiltInRegistries.ITEM.getValue(Identifier.parse(o.get("item").getAsString()));
            if (item == Items.AIR) continue;
            int count = o.has("count") ? Math.max(1, o.get("count").getAsInt()) : 1;
            float chance = o.has("chance") ? o.get("chance").getAsFloat() : 1.0f;
            outs.add(new ChanceOutput(new ItemStack(item, count), chance));
        }
        if (outs.isEmpty()) return Optional.empty();
        return Optional.of(new PlanterJsonRecipe(id, plant.pred, plant.display, soil.pred, soil.display, tool.pred, tool.display, ticks, outs));
    }

    private record MatcherPair(Predicate<ItemStack> pred, List<ItemStack> display) {}

    private static MatcherPair parseMatcher(String spec) {
        if (spec.startsWith("#")) {
            TagKey<Item> tag = TagKey.create(Registries.ITEM, Identifier.parse(spec.substring(1)));
            List<ItemStack> items = new ArrayList<>();
            for (Item it : BuiltInRegistries.ITEM) {
                ItemStack st = new ItemStack(it);
                if (st.is(tag)) items.add(st);
            }
            return new MatcherPair(s -> s.is(tag), items);
        }
        Item item = BuiltInRegistries.ITEM.getValue(Identifier.parse(spec));
        if (item == Items.AIR) return new MatcherPair(s -> false, List.of());
        return new MatcherPair(s -> s.is(item), List.of(new ItemStack(item)));
    }

    public static Optional<PlanterJsonRecipe> findMatch(ItemStack plant, ItemStack soil) {
        for (PlanterJsonRecipe r : RECIPES) {
            if (r.plantMatcher().test(plant) && r.soilMatcher().test(soil)) return Optional.of(r);
        }
        return Optional.empty();
    }

    public static boolean isCustomPlant(ItemStack plant) {
        for (PlanterJsonRecipe r : RECIPES) if (r.plantMatcher().test(plant)) return true;
        return false;
    }

    public static boolean isCustomSoil(ItemStack soil) {
        for (PlanterJsonRecipe r : RECIPES) if (r.soilMatcher().test(soil)) return true;
        return false;
    }

    public static boolean isCustomTool(ItemStack tool) {
        for (PlanterJsonRecipe r : RECIPES) if (r.toolMatcher().test(tool)) return true;
        return false;
    }

    public static List<ItemStack> rollOutputs(PlanterJsonRecipe r, RandomSource rand, int yieldBonus) {
        List<ItemStack> out = new ArrayList<>();
        for (ChanceOutput co : r.outputs()) {
            if (co.chance() >= 1.0f || rand.nextFloat() < co.chance()) {
                ItemStack copy = co.stack().copy();
                if (out.isEmpty() && yieldBonus > 0) copy.grow(yieldBonus);
                out.add(copy);
            }
        }
        return out;
    }
}
