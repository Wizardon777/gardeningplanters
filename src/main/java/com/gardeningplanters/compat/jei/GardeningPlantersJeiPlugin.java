package com.gardeningplanters.compat.jei;

import com.gardeningplanters.GardeningPlanters;
import com.gardeningplanters.blockentity.BasicPlanterBlockEntity;
import com.gardeningplanters.blockentity.ModdedPlantSupport;
import com.gardeningplanters.compat.jei.MegaPlanterStructureCategory.MegaStructureRecipe;
import com.gardeningplanters.compat.jei.PlanterRecipeCategory.OutputEntry;
import com.gardeningplanters.compat.jei.PlanterRecipeCategory.PlanterRecipe;
import com.gardeningplanters.recipe.CustomPlanterRecipes;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.registration.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.neoforged.neoforge.common.Tags;
import java.util.*;

@JeiPlugin
public class GardeningPlantersJeiPlugin implements IModPlugin {
    @Override public Identifier getPluginUid() { return Identifier.fromNamespaceAndPath(GardeningPlanters.MODID, "jei_plugin"); }

    @Override
    public void registerCategories(IRecipeCategoryRegistration reg) {
        reg.addRecipeCategories(new PlanterRecipeCategory(reg.getJeiHelpers().getGuiHelper()), new MegaPlanterStructureCategory(reg.getJeiHelpers().getGuiHelper()));
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration reg) {
        for (var sup : List.of(GardeningPlanters.BASIC_PLANTER_ITEM, GardeningPlanters.HARDENED_PLANTER_ITEM, GardeningPlanters.REINFORCED_PLANTER_ITEM, GardeningPlanters.RESONANT_PLANTER_ITEM, GardeningPlanters.HOPPING_BASIC_PLANTER_ITEM, GardeningPlanters.HOPPING_HARDENED_PLANTER_ITEM, GardeningPlanters.HOPPING_REINFORCED_PLANTER_ITEM, GardeningPlanters.HOPPING_RESONANT_PLANTER_ITEM, GardeningPlanters.MEGA_PLANTER_BASE_ITEM, GardeningPlanters.SILK_UPGRADE))
            reg.addCraftingStation(PlanterRecipeCategory.TYPE, new ItemStack(sup.get()));
        for (var sup : List.of(GardeningPlanters.MEGA_PLANTER_BASE_ITEM, GardeningPlanters.PLANTER_OUTPUT_HATCH_ITEM, GardeningPlanters.PLANTER_POWER_HATCH_ITEM))
            reg.addCraftingStation(MegaPlanterStructureCategory.TYPE, new ItemStack(sup.get()));
    }

    private static ItemStack previewOreDrop(ItemStack stack) {
        if (stack.getItem() instanceof BlockItem bi) {
            Block b = bi.getBlock();
            Identifier id = BuiltInRegistries.BLOCK.getKey(b);
            String p = id.getPath();
            if (id.getNamespace().equals("gourdanium") && p.endsWith("_ore")) {
                Item el = BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath("gourdanium", p.substring(0, p.length() - 4) + "_element"));
                if (el != Items.AIR) return new ItemStack(el);
            }
            if (b.defaultBlockState().is(Tags.Blocks.ORES) || b.defaultBlockState().is(BlockTags.COAL_ORES) || p.endsWith("_ore") || p.equals("ancient_debris")) {
                if (p.contains("coal")) return new ItemStack(Items.COAL);
                if (p.contains("copper")) return new ItemStack(Items.RAW_COPPER, 2);
                if (p.contains("iron")) return new ItemStack(Items.RAW_IRON);
                if (p.contains("gold")) return new ItemStack(Items.RAW_GOLD);
                if (p.contains("redstone")) return new ItemStack(Items.REDSTONE, 4);
                if (p.contains("lapis")) return new ItemStack(Items.LAPIS_LAZULI, 4);
                if (p.contains("diamond")) return new ItemStack(Items.DIAMOND);
                if (p.contains("emerald")) return new ItemStack(Items.EMERALD);
                if (p.contains("quartz")) return new ItemStack(Items.QUARTZ);
                if (p.equals("ancient_debris")) return new ItemStack(Items.NETHERITE_SCRAP);
            }
        }
        return stack;
    }

    private static float seedReturnChance(ItemStack st) {
        Identifier id = BuiltInRegistries.ITEM.getKey(st.getItem());
        String ns = id.getNamespace();
        if (ns.equals("gourdanium")) {
            String p = id.getPath();
            if (p.startsWith("air_") || p.startsWith("chaos_") || p.startsWith("dark_") || p.startsWith("death_") || p.startsWith("earth_") || p.startsWith("fire_") || p.startsWith("life_") || p.startsWith("light_") || p.startsWith("water_")) return 0.25f;
            return 0.35f;
        }
        if (ns.equals("mysticalagriculture") || ns.equals("mysticalagradditions")) return 0.20f;
        return 0.50f;
    }

    @Override
    public void registerRecipes(IRecipeRegistration reg) {
        ModdedPlantSupport.loadFromModFiles();
        var visibleItems = reg.getIngredientManager().getAllIngredients(VanillaTypes.ITEM_STACK);
        List<ItemStack> allSoils = visibleItems.stream().filter(BasicPlanterBlockEntity::isValidSoil).toList();
        List<ItemStack> hoes = BuiltInRegistries.ITEM.stream().map(ItemStack::new).filter(s -> s.is(ItemTags.HOES) || s.is(ModdedPlantSupport.C_HOE)).toList();
        List<ItemStack> axes = BuiltInRegistries.ITEM.stream().map(ItemStack::new).filter(s -> s.is(ItemTags.AXES) || s.is(ModdedPlantSupport.C_AXE)).toList();
        if (hoes.isEmpty()) hoes = List.of(new ItemStack(Items.IRON_HOE));
        if (axes.isEmpty()) axes = List.of(new ItemStack(Items.IRON_AXE));

        List<PlanterRecipe> list = new ArrayList<>();
        for (var cr : CustomPlanterRecipes.getRecipes()) {
            List<OutputEntry> silk = cr.outputs().stream().map(o -> new OutputEntry(o.stack().copy(), 1.0f)).toList();
            List<OutputEntry> norm = cr.outputs().stream().map(o -> new OutputEntry(previewOreDrop(o.stack().copy()), o.chance())).toList();
            boolean hasSilkDiff = false;
            for (int i = 0; cr.outputs().size() > i; i++) if (!ItemStack.isSameItem(norm.get(i).stack(), silk.get(i).stack())) hasSilkDiff = true;
            for (ItemStack pl : cr.plantDisplay()) list.add(new PlanterRecipe(pl, cr.soilDisplay(), cr.toolDisplay(), norm, hasSilkDiff ? silk : List.of()));
        }
        for (ItemStack raw : visibleItems) {
            ItemStack st = raw.copyWithCount(1);
            Item item = st.getItem();
            if (!BasicPlanterBlockEntity.isValidPlant(st)) continue;
            List<ItemStack> soils = allSoils.stream().filter(s -> BasicPlanterBlockEntity.isCompatibleSoil(st, s)).toList();
            if (soils.isEmpty()) continue;

            if (st.is(Items.WHEAT_SEEDS)) list.add(new PlanterRecipe(st, soils, hoes, List.of(new OutputEntry(new ItemStack(Items.WHEAT)), new OutputEntry(st.copy(), 0.50f))));
            else if (st.is(Items.BEETROOT_SEEDS)) list.add(new PlanterRecipe(st, soils, hoes, List.of(new OutputEntry(new ItemStack(Items.BEETROOT)), new OutputEntry(st.copy(), 0.50f))));
            else if (st.is(Items.MELON_SEEDS) || st.is(Items.MELON)) list.add(new PlanterRecipe(st, soils, hoes, List.of(new OutputEntry(new ItemStack(Items.MELON_SLICE, 4))), List.of(new OutputEntry(new ItemStack(Items.MELON)))));
            else if (st.is(Items.PUMPKIN_SEEDS) || st.is(Items.PUMPKIN)) list.add(new PlanterRecipe(st, soils, hoes, List.of(new OutputEntry(new ItemStack(Items.PUMPKIN)))));
            else if (st.is(Items.TORCHFLOWER_SEEDS)) list.add(new PlanterRecipe(st, soils, hoes, List.of(new OutputEntry(new ItemStack(Items.TORCHFLOWER)))));
            else if (st.is(Items.PITCHER_POD)) list.add(new PlanterRecipe(st, soils, hoes, List.of(new OutputEntry(new ItemStack(Items.PITCHER_PLANT)))));
            else if (st.is(Items.CHORUS_FLOWER)) list.add(new PlanterRecipe(st, soils, hoes, List.of(new OutputEntry(new ItemStack(Items.CHORUS_FRUIT, 2)), new OutputEntry(st.copy(), 0.25f))));
            else if (st.is(Items.KELP)) list.add(new PlanterRecipe(st, soils, hoes, List.of(new OutputEntry(new ItemStack(Items.KELP, 2)))));
            else if (st.is(Items.SEA_PICKLE)) list.add(new PlanterRecipe(st, soils, hoes, List.of(new OutputEntry(new ItemStack(Items.SEA_PICKLE, 2)))));
            else if (st.is(ItemTags.SAPLINGS) || st.is(ModdedPlantSupport.C_SAPLINGS) || (item instanceof BlockItem bi && bi.getBlock() instanceof SaplingBlock)) {
                Block b = item instanceof BlockItem bi ? bi.getBlock() : null;
                ItemStack log = new ItemStack(b != null ? ModdedPlantSupport.resolveLog(b) : Items.OAK_LOG, 4);
                ItemStack leaves = new ItemStack(b != null ? ModdedPlantSupport.resolveLeaves(b) : Items.OAK_LEAVES, 6);
                list.add(new PlanterRecipe(st, soils, axes, List.of(new OutputEntry(log.copy()), new OutputEntry(st.copy(), 0.50f), new OutputEntry(new ItemStack(Items.STICK), 0.50f)), List.of(new OutputEntry(log), new OutputEntry(leaves))));
            } else if (st.is(ItemTags.FLOWERS) || (item instanceof BlockItem bi && bi.getBlock() instanceof FlowerBlock)) {
                list.add(new PlanterRecipe(st, soils, hoes, List.of(new OutputEntry(st.copyWithCount(2)))));
            } else {
                ItemStack crop = ModdedPlantSupport.resolveSeedCrop(st);
                List<ItemStack> tools = ModdedPlantSupport.resolveToolsForJei(st, hoes, axes);
                if (!crop.isEmpty()) {
                    ItemStack norm = previewOreDrop(crop);
                    float sc = seedReturnChance(st);
                    list.add(new PlanterRecipe(st, soils, tools, List.of(new OutputEntry(norm), new OutputEntry(st.copy(), sc)), ItemStack.isSameItem(norm, crop) ? List.of() : List.of(new OutputEntry(crop))));
                } else list.add(new PlanterRecipe(st, soils, tools, List.of(new OutputEntry(st.copyWithCount(2)))));
            }
        }
        reg.addRecipes(PlanterRecipeCategory.TYPE, list);
reg.addRecipes(MegaPlanterStructureCategory.TYPE, List.of(new MegaStructureRecipe(new ItemStack(GardeningPlanters.MEGA_PLANTER_BASE_ITEM.get()), new ItemStack(GardeningPlanters.PLANTER_OUTPUT_HATCH_ITEM.get()), new ItemStack(GardeningPlanters.PLANTER_POWER_HATCH_ITEM.get()), new ItemStack(Items.GLASS))));
reg.addIngredientInfo(List.of(new ItemStack(GardeningPlanters.SILK_UPGRADE.get())), VanillaTypes.ITEM_STACK, Component.translatable("jei.gardeningplanters.info.silk_upgrade"));
reg.addIngredientInfo(List.of(new ItemStack(GardeningPlanters.VOID_UPGRADE.get())), VanillaTypes.ITEM_STACK, Component.translatable("jei.gardeningplanters.info.void_upgrade"));
reg.addIngredientInfo(List.of(new ItemStack(GardeningPlanters.SPEED_UPGRADE.get())), VanillaTypes.ITEM_STACK, Component.translatable("jei.gardeningplanters.info.speed_upgrade"));
reg.addIngredientInfo(List.of(new ItemStack(GardeningPlanters.YIELD_UPGRADE.get())), VanillaTypes.ITEM_STACK, Component.translatable("jei.gardeningplanters.info.yield_upgrade"));
reg.addIngredientInfo(List.of(new ItemStack(GardeningPlanters.ENERGY_UPGRADE.get())), VanillaTypes.ITEM_STACK, Component.translatable("jei.gardeningplanters.info.energy_upgrade"));
reg.addIngredientInfo(List.of(new ItemStack(GardeningPlanters.MEGA_PLANTER_BASE_ITEM.get()), new ItemStack(GardeningPlanters.PLANTER_POWER_HATCH_ITEM.get()), new ItemStack(GardeningPlanters.PLANTER_OUTPUT_HATCH_ITEM.get())), VanillaTypes.ITEM_STACK, Component.translatable("jei.gardeningplanters.info.mega_planter"));
}
}
