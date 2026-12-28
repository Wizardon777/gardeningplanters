package com.gardeningplanters.blockentity;

import com.gardeningplanters.config.PlanterConfig;
import net.minecraft.core.registries.*;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.*;
import java.lang.reflect.Method;
import java.util.*;

public final class ModdedPlantSupport {
    public static final TagKey<Item> C_SEEDS = iTag("seeds"), C_CROPS = iTag("crops"), C_SAPLINGS = iTag("saplings"),
            C_MUSHROOMS = iTag("mushrooms"), C_FLOWERS = iTag("flowers"), C_BERRIES = iTag("berries"),
            C_HOE = iTag("tools/hoe"), C_AXE = iTag("tools/axe"), C_PICKAXE = iTag("tools/pickaxe"), C_SHOVEL = iTag("tools/shovel"), C_SHEARS = iTag("tools/shears");
    public static final TagKey<Block> C_SOILS = bTag("soils"), C_FARMLANDS = bTag("farmlands"),
            MUSHROOM_GROW = TagKey.create(Registries.BLOCK, Identifier.withDefaultNamespace("mushroom_grow_block"));

    private static TagKey<Item> iTag(String p) { return TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("c", p)); }
    private static TagKey<Block> bTag(String p) { return TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath("c", p)); }

    private record MaCropInfo(Item essence, int tierVal, Block crux) {}
    private static Map<Item, MaCropInfo> maCrops;
    private static Set<Item> disabledSeeds = Set.of();
    private static Map<Block, Integer> maFarmlandTiers;
    private static Set<Item> gourdCatalystSeeds;
    private static Map<Item, Block> gourdOreBlocks;

    private static Map<Item, MaCropInfo> getMaCrops() {
        if (maCrops != null) return maCrops;
        Map<Item, MaCropInfo> map = new HashMap<>();
        Set<Item> disabled = new HashSet<>();
        try {
            Map<Block, Integer> flMap = new HashMap<>();
            Class<?> api = Class.forName("com.blakebr0.mysticalagriculture.api.MysticalAgricultureAPI");
            Object reg = api.getMethod("getCropRegistry").invoke(null);
            Method mGetVal = null, mGetFl = null;
            for (Object c : (List<?>) reg.getClass().getMethod("getCrops").invoke(reg)) {
                Item seed = (Item) c.getClass().getMethod("getSeedsItem").invoke(c);
                boolean enabled = true;
                try { enabled = (boolean) c.getClass().getMethod("isEnabled").invoke(c); } catch (Throwable ignored2) {}
                if (!enabled) { if (seed != null && seed != Items.AIR) disabled.add(seed); continue; }
                Item essence = (Item) c.getClass().getMethod("getEssenceItem").invoke(c);
                Object tier = c.getClass().getMethod("getTier").invoke(c);
                Block crux = (Block) c.getClass().getMethod("getCruxBlock").invoke(c);
                int tVal = 1;
                if (tier != null) {
                    if (mGetVal == null) mGetVal = tier.getClass().getMethod("getValue");
                    if (mGetFl == null) mGetFl = tier.getClass().getMethod("getFarmlandBlock");
                    tVal = (int) mGetVal.invoke(tier);
                    Block fl = (Block) mGetFl.invoke(tier);
                    if (fl != null && fl != Blocks.AIR) flMap.put(fl, tVal);
                }
                if (seed != null && seed != Items.AIR) map.put(seed, new MaCropInfo(essence, tVal, crux));
            }
            for (Block b : BuiltInRegistries.BLOCK) {
                Identifier bid = BuiltInRegistries.BLOCK.getKey(b);
                if ((bid.getNamespace().equals("mysticalagriculture") || bid.getNamespace().equals("mysticalagradditions")) && bid.getPath().endsWith("_farmland"))
                    flMap.putIfAbsent(b, 6);
            }
            maFarmlandTiers = flMap;
            disabledSeeds = disabled;
        } catch (Throwable ignored) {}
        return maCrops = map;
    }

    private static void initGourdanium() {
        if (gourdCatalystSeeds != null) return;
        Set<Item> cat = new HashSet<>();
        Map<Item, Block> ores = new HashMap<>();
        try {
            Class<?> cls = Class.forName("com.gourdanium.core.OreCropType");
            Object[] vals = (Object[]) cls.getMethod("values").invoke(null);
            Method mId = cls.getMethod("getId");
            Method mCat = cls.getMethod("requiresGrowthCatalyst");
            Method mOre = cls.getMethod("getOreBlock");
            for (Object v : vals) {
                String id = (String) mId.invoke(v);
                Item seed = getItem("gourdanium:" + id + "_pumpkin_seeds");
                if (seed != Items.AIR) {
                    if ((boolean) mCat.invoke(v)) cat.add(seed);
                    Block ore = (Block) mOre.invoke(v);
                    if (ore != null && ore != Blocks.AIR) ores.put(seed, ore);
                }
            }
        } catch (Throwable ignored) {}
        gourdCatalystSeeds = cat;
        gourdOreBlocks = ores;
    }

    public static void loadFromModFiles() { maCrops = null; gourdCatalystSeeds = null; getMaCrops(); initGourdanium(); }

    public static boolean isModdedPlant(ItemStack s) {
        if (s.isEmpty()) return false;
        if (getMaCrops().containsKey(s.getItem())) return true;
        if (disabledSeeds.contains(s.getItem())) return false;
        String p = BuiltInRegistries.ITEM.getKey(s.getItem()).getPath();
        if (p.endsWith("_seeds") || p.endsWith("_seed")) return true;
        if (s.is(C_SEEDS) || s.is(C_CROPS) || s.is(C_SAPLINGS) || s.is(C_MUSHROOMS) || s.is(C_FLOWERS) || s.is(C_BERRIES)) return true;
        if (s.getItem() instanceof BlockItem bi) {
            Block b = bi.getBlock();
            if (b instanceof GrassBlock || b instanceof NyliumBlock || b.defaultBlockState().canOcclude()) return false;
            String bp = BuiltInRegistries.BLOCK.getKey(b).getPath();
            return b instanceof BushBlock || b instanceof StemBlock || b instanceof MushroomBlock || b instanceof VineBlock
                    || bp.contains("fungus") || bp.contains("sapling") || bp.contains("crop") || b instanceof BonemealableBlock;
        }
        return false;
    }

    public static boolean isModdedSoil(ItemStack s) {
        String p = BuiltInRegistries.ITEM.getKey(s.getItem()).getPath();
        if (p.equals("growth_catalyst") || p.endsWith("_farmland") || p.endsWith("_soil") || p.endsWith("_crux")) return true;
        if (!(s.getItem() instanceof BlockItem bi)) return false;
        BlockState st = bi.getBlock().defaultBlockState();
        return st.is(BlockTags.DIRT) || st.is(BlockTags.SAND) || st.is(BlockTags.NYLIUM) || st.is(MUSHROOM_GROW) || st.is(C_SOILS) || st.is(C_FARMLANDS);
    }

    public static boolean isCompatibleSoil(ItemStack plant, ItemStack soil) {
        initGourdanium();
        if (gourdCatalystSeeds.contains(plant.getItem()))
            return BuiltInRegistries.ITEM.getKey(soil.getItem()).toString().equals("gourdanium:growth_catalyst");
        MaCropInfo ma = getMaCrops().get(plant.getItem());
        if (ma != null) {
            if (!(soil.getItem() instanceof BlockItem sbi)) return false;
            Block sb = sbi.getBlock();
            if (ma.crux() != null) return sb == ma.crux();
            Integer flVal = maFarmlandTiers != null ? maFarmlandTiers.get(sb) : null;
            if (flVal != null) return flVal >= ma.tierVal();
            return ma.tierVal() <= 1 && (sb.defaultBlockState().is(BlockTags.DIRT) || sb.defaultBlockState().is(C_FARMLANDS));
        }
        String sp = BuiltInRegistries.ITEM.getKey(soil.getItem()).getPath();
        if (sp.equals("growth_catalyst") || sp.endsWith("_farmland") || sp.endsWith("_soil")) return true;
        if (!(soil.getItem() instanceof BlockItem sbi)) return false;
        BlockState st = sbi.getBlock().defaultBlockState();
        if (plant.getItem() instanceof BlockItem pbi) {
            Block pb = pbi.getBlock();
            if (BuiltInRegistries.BLOCK.getKey(pb).getPath().contains("fungus")) return st.is(BlockTags.NYLIUM) || soil.is(Items.NETHERRACK);
            if (pb instanceof MushroomBlock || plant.is(C_MUSHROOMS)) return st.is(MUSHROOM_GROW) || st.is(BlockTags.DIRT) || st.is(C_SOILS);
        }
        return st.is(BlockTags.DIRT) || st.is(C_SOILS) || st.is(C_FARMLANDS);
    }

    public static boolean isValidTool(ItemStack tool, ItemStack plant) {
        ItemStack crop = resolveSeedCrop(plant);
        if (!crop.isEmpty() && crop.getItem() instanceof BlockItem cbi) {
            BlockState cs = cbi.getBlock().defaultBlockState();
            if (cs.is(BlockTags.MINEABLE_WITH_PICKAXE)) return (tool.is(ItemTags.PICKAXES) || tool.is(C_PICKAXE)) && tool.isCorrectToolForDrops(cs);
            if (cs.is(BlockTags.MINEABLE_WITH_AXE)) return (tool.is(ItemTags.AXES) || tool.is(C_AXE)) && tool.isCorrectToolForDrops(cs);
            if (cs.is(BlockTags.MINEABLE_WITH_SHOVEL)) return (tool.is(ItemTags.SHOVELS) || tool.is(C_SHOVEL)) && tool.isCorrectToolForDrops(cs);
        }
        if (plant.is(C_SAPLINGS) || (plant.getItem() instanceof BlockItem bi && (bi.getBlock() instanceof SaplingBlock || BuiltInRegistries.BLOCK.getKey(bi.getBlock()).getPath().contains("fungus"))))
            return tool.is(ItemTags.AXES) || tool.is(C_AXE);
        return tool.is(ItemTags.HOES) || tool.is(C_HOE) || tool.is(C_SHEARS);
    }

    public static List<ItemStack> resolveToolsForJei(ItemStack plant, List<ItemStack> hoes, List<ItemStack> axes) {
        ItemStack crop = resolveSeedCrop(plant);
        if (!crop.isEmpty() && crop.getItem() instanceof BlockItem cbi) {
            BlockState cs = cbi.getBlock().defaultBlockState();
            if (cs.is(BlockTags.MINEABLE_WITH_PICKAXE)) {
                List<ItemStack> picks = BuiltInRegistries.ITEM.stream().map(ItemStack::new).filter(t -> (t.is(ItemTags.PICKAXES) || t.is(C_PICKAXE)) && t.isCorrectToolForDrops(cs)).toList();
                return picks.isEmpty() ? List.of(new ItemStack(Items.NETHERITE_PICKAXE)) : picks;
            }
        }
        if (plant.is(C_SAPLINGS) || (plant.getItem() instanceof BlockItem bi && (bi.getBlock() instanceof SaplingBlock || BuiltInRegistries.BLOCK.getKey(bi.getBlock()).getPath().contains("fungus")))) return axes;
        return hoes;
    }

    public static boolean isGourdOreBlock(Block b) {
        initGourdanium();
        if (gourdOreBlocks.containsValue(b)) return true;
        Identifier id = BuiltInRegistries.BLOCK.getKey(b);
        return id.getNamespace().equals("gourdanium") && id.getPath().endsWith("_pumpkin");
    }

    public static ItemStack resolveSeedCrop(ItemStack plant) {
        initGourdanium();
        Block gourdOre = gourdOreBlocks.get(plant.getItem());
        if (gourdOre != null && gourdOre.asItem() != Items.AIR) return new ItemStack(gourdOre.asItem());
        MaCropInfo ma = getMaCrops().get(plant.getItem());
        if (ma != null && ma.essence() != null && ma.essence() != Items.AIR) return new ItemStack(ma.essence());
        Identifier id = BuiltInRegistries.ITEM.getKey(plant.getItem());
        String ns = id.getNamespace(), p = id.getPath();
        if (!p.endsWith("_seeds") && !p.endsWith("_seed")) return ItemStack.EMPTY;
        String base = p.endsWith("_seeds") ? p.substring(0, p.length() - 6) : p.substring(0, p.length() - 5);
        if (base.endsWith("_pumpkin")) {
            String mat = base.substring(0, base.length() - 8);
            if (mat.equals("netherite")) return new ItemStack(Items.ANCIENT_DEBRIS);
            if (mat.equals("quartz")) return new ItemStack(Items.NETHER_QUARTZ_ORE);
            for (String cand : new String[]{ns + ":" + mat + "_ore", "minecraft:" + mat + "_ore", "minecraft:" + mat + "_block", "minecraft:" + mat}) {
                Item it = getItem(cand); if (it != Items.AIR) return new ItemStack(it);
            }
            for (String prefix : new String[]{"ores/", "raw_materials/", "gems/", "ingots/"}) {
                var tag = BuiltInRegistries.ITEM.get(iTag(prefix + mat));
                if (tag.isPresent() && tag.get().size() > 0) return new ItemStack(tag.get().get(0).value());
            }
            Item mask = getItem(ns + ":" + mat + "_pumpkin_mask"); if (mask != Items.AIR) return new ItemStack(mask);
            Item block = getItem(ns + ":" + base); if (block != Items.AIR) return new ItemStack(block);
        }
        for (String cand : new String[]{ns + ":" + base + "_essence", ns + ":" + base, ns + ":" + base + "_fruit", ns + ":" + base + "_berry"}) {
            Item it = getItem(cand); if (it != Items.AIR && it != plant.getItem()) return new ItemStack(it);
        }
        return ItemStack.EMPTY;
    }

    private static Item getItem(String fullId) {
        Identifier id = Identifier.tryParse(fullId);
        return id != null && BuiltInRegistries.ITEM.containsKey(id) ? BuiltInRegistries.ITEM.getValue(id) : Items.AIR;
    }

    public static List<ItemStack> rollExternalDrops(ItemStack plant, RandomSource rand) {
        ItemStack crop = resolveSeedCrop(plant);
        if (crop.isEmpty()) return List.of();
        List<ItemStack> out = new ArrayList<>();
        out.add(crop);
        if (rand.nextDouble() < PlanterConfig.MODDED_SEED_DROP_CHANCE.get()) out.add(plant.copyWithCount(1));
        return out;
    }

    public static BlockState resolveSoilRenderState(ItemStack soilStack) {
        if (soilStack.isEmpty()) return null;
        if (soilStack.is(Items.WATER_BUCKET)) return Blocks.BLUE_STAINED_GLASS.defaultBlockState();
        if (soilStack.getItem() instanceof BlockItem bi) {
            return bi.getBlock() == Blocks.DIRT ? Blocks.FARMLAND.defaultBlockState() : bi.getBlock().defaultBlockState();
        }
        Identifier id = BuiltInRegistries.ITEM.getKey(soilStack.getItem());
        if (BuiltInRegistries.BLOCK.containsKey(id)) {
            return BuiltInRegistries.BLOCK.getValue(id).defaultBlockState();
        }
        return null;
    }

    public static BlockState resolvePlantRenderState(ItemStack plantStack, float growthRatio) {
        if (plantStack.isEmpty()) return null;
        if (plantStack.getItem() instanceof BlockItem bi) {
            return getAgedState(bi.getBlock(), growthRatio);
        }
        initGourdanium();
        Identifier id = BuiltInRegistries.ITEM.getKey(plantStack.getItem());
        String ns = id.getNamespace(), p = id.getPath();
        String base = p.endsWith("_seeds") ? p.substring(0, p.length() - 6)
                : (p.endsWith("_seed") ? p.substring(0, p.length() - 5) : p);

        // Check if Gourdanium or similar mod registers a pumpkin/crop block directly under <ns>:<base> or <ns>:<base>_crop
        for (String cand : new String[]{ns + ":" + base, ns + ":" + base + "_crop", ns + ":" + base + "_plant"}) {
            Identifier cid = Identifier.tryParse(cand);
            if (cid != null && BuiltInRegistries.BLOCK.containsKey(cid)) {
                Block b = BuiltInRegistries.BLOCK.getValue(cid);
                if (b != Blocks.AIR) return getAgedState(b, growthRatio);
            }
        }

        // For Gourdanium pumpkin seeds: render pumpkin stem early on, then the target ore/pumpkin block as it matures!
        Block gourdOre = gourdOreBlocks != null ? gourdOreBlocks.get(plantStack.getItem()) : null;
        if (gourdOre != null && gourdOre != Blocks.AIR) {
            if (growthRatio < 0.5f) {
                int stemAge = Math.min(7, Math.round((growthRatio / 0.5f) * 7));
                return Blocks.PUMPKIN_STEM.defaultBlockState().setValue(StemBlock.AGE, stemAge);
            }
            return gourdOre.defaultBlockState();
        }

        // Fallback: check if resolveSeedCrop yields a BlockItem (e.g., ore block, fruit block, etc.)
        ItemStack cropStack = resolveSeedCrop(plantStack);
        if (!cropStack.isEmpty() && cropStack.getItem() instanceof BlockItem cbi) {
            return getAgedState(cbi.getBlock(), growthRatio);
        }
        return null;
    }

    private static BlockState getAgedState(Block block, float growthRatio) {
        if (block instanceof CropBlock crop) {
            int age = Math.min(crop.getMaxAge(), Math.round(growthRatio * crop.getMaxAge()));
            return crop.getStateForAge(age);
        }
        if (block == Blocks.KELP) return Blocks.KELP_PLANT.defaultBlockState();
        if (block == Blocks.COCOA) return Blocks.COCOA.defaultBlockState().setValue(CocoaBlock.AGE, 2);
        if (block == Blocks.CAVE_VINES) return Blocks.CAVE_VINES.defaultBlockState().setValue(CaveVines.BERRIES, true);
        BlockState st = block.defaultBlockState();
        for (Property<?> prop : st.getProperties()) {
            if (prop instanceof IntegerProperty ip && prop.getName().equals("age")) {
                int min = ip.getPossibleValues().stream().mapToInt(Integer::intValue).min().orElse(0);
                int max = ip.getPossibleValues().stream().mapToInt(Integer::intValue).max().orElse(0);
                int age = min + Math.round(growthRatio * (max - min));
                return st.setValue(ip, Math.max(min, Math.min(max, age)));
            }
        }
        return st;
    }

    public static BlockState getMatureState(Block block) {
        BlockState st = block.defaultBlockState();
        if (block instanceof CropBlock crop) return crop.getStateForAge(crop.getMaxAge());
        for (Property<?> p : st.getProperties()) if (p instanceof IntegerProperty ip && p.getName().equals("age"))
            return st.setValue(ip, ip.getPossibleValues().stream().mapToInt(Integer::intValue).max().orElse(0));
        return st;
    }

    public static Block resolveLeaves(Block sapling) {
        if (sapling == Blocks.OAK_SAPLING) return Blocks.OAK_LEAVES;
        if (sapling == Blocks.SPRUCE_SAPLING) return Blocks.SPRUCE_LEAVES;
        if (sapling == Blocks.BIRCH_SAPLING) return Blocks.BIRCH_LEAVES;
        if (sapling == Blocks.JUNGLE_SAPLING) return Blocks.JUNGLE_LEAVES;
        if (sapling == Blocks.ACACIA_SAPLING) return Blocks.ACACIA_LEAVES;
        if (sapling == Blocks.DARK_OAK_SAPLING) return Blocks.DARK_OAK_LEAVES;
        if (sapling == Blocks.MANGROVE_PROPAGULE) return Blocks.MANGROVE_LEAVES;
        if (sapling == Blocks.CHERRY_SAPLING) return Blocks.CHERRY_LEAVES;
        if (sapling == Blocks.PALE_OAK_SAPLING) return Blocks.PALE_OAK_LEAVES;
        if (sapling == Blocks.AZALEA) return Blocks.AZALEA_LEAVES;
        if (sapling == Blocks.FLOWERING_AZALEA) return Blocks.FLOWERING_AZALEA_LEAVES;
        Identifier id = BuiltInRegistries.BLOCK.getKey(sapling);
        String p = id.getPath();
        if (p.endsWith("_sapling")) {
            String base = p.substring(0, p.length() - "_sapling".length());
            Block b = BuiltInRegistries.BLOCK.getValue(Identifier.fromNamespaceAndPath(id.getNamespace(), base + "_leaves"));
            if (b != null && b != Blocks.AIR) return b;
        }
        return Blocks.OAK_LEAVES;
    }

    public static Block resolveLog(Block sapling) {
        Identifier id = BuiltInRegistries.BLOCK.getKey(sapling);
        for (String suf : new String[]{"_sapling", "_propagule", "_fungus"}) if (id.getPath().endsWith(suf)) {
            String base = id.getPath().substring(0, id.getPath().length() - suf.length());
            for (String rep : new String[]{"_log", "_stem"}) {
                Identifier cand = Identifier.fromNamespaceAndPath(id.getNamespace(), base + rep);
                if (BuiltInRegistries.BLOCK.containsKey(cand)) return BuiltInRegistries.BLOCK.getValue(cand);
            }
        }
        return Blocks.OAK_LOG;
    }
}
