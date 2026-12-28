package com.gardeningplanters.blockentity;

import com.gardeningplanters.GardeningPlanters;
import com.gardeningplanters.block.BasicPlanterBlock;
import com.gardeningplanters.block.PlanterTier;
import com.gardeningplanters.config.PlanterConfig;
import com.gardeningplanters.item.PlanterUpgradeItem;
import com.gardeningplanters.menu.BasicPlanterMenu;
import com.gardeningplanters.recipe.CustomPlanterRecipes;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FlowerBlock;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.loot.LootParams.Builder;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities.Item;
import net.neoforged.neoforge.common.Tags.Blocks;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.ResourceHandlerUtil;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.energy.SimpleEnergyHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.fluid.FluidStacksResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemStacksResourceHandler;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

public class BasicPlanterBlockEntity extends BlockEntity implements MenuProvider {
   public static final int SLOT_PLANT = 0;
   public static final int SLOT_SOIL = 1;
   public static final int SLOT_TOOL = 2;
   public static final int SLOT_OUTPUT_START = 3;
   public static final int SLOT_OUTPUT_COUNT = 8;
   public static final int SLOT_UPGRADE_START = 11;
   public static final int SLOT_UPGRADE_COUNT = 4;
   public static final int TOTAL_SLOTS = 15;
   public static final int MAX_ENERGY = 150000;
   public static final int ENERGY_PER_TICK = 50;
   public static final int MAX_WATER = 4000;
   private int growthProgress = 0;
   private int maxGrowthTime = 1600;
   private int lastVisualStage = -1;
   private final ItemStacksResourceHandler inventory = new ItemStacksResourceHandler(15) {
      {
         Objects.requireNonNull(BasicPlanterBlockEntity.this);
      }

      protected void onContentsChanged(int slot, ItemStack previousContents) {
         BasicPlanterBlockEntity.this.setChanged();
         if (slot == 0 || slot == 1) {
            BasicPlanterBlockEntity.this.syncVisuals();
         }
      }

      public int getCapacity(int index, ItemResource resource) {
         if (index == 0 || index == 1 || index == 2) {
            return 1;
         } else if (index == 14) {
            return 1;
         } else {
            return index >= 11 ? 8 : super.getCapacity(index, resource);
         }
      }

      public boolean isValid(int index, ItemResource resource) {
         ItemStack s = resource.toStack();
         if (index == 0) {
            return BasicPlanterBlockEntity.isValidPlant(s);
         } else if (index == 1) {
            return BasicPlanterBlockEntity.isValidSoil(s);
         } else if (index == 2) {
            return BasicPlanterBlockEntity.isValidTool(s);
         } else if (index == 11) {
            return s.getItem() instanceof PlanterUpgradeItem u && u.getUpgradeType() == PlanterUpgradeItem.Type.SPEED;
         } else if (index == 12) {
            return s.getItem() instanceof PlanterUpgradeItem u && u.getUpgradeType() == PlanterUpgradeItem.Type.YIELD;
         } else if (index == 13) {
            return s.getItem() instanceof PlanterUpgradeItem u && u.getUpgradeType() == PlanterUpgradeItem.Type.ENERGY;
         } else {
            return index == 14 ? s.getItem() instanceof PlanterUpgradeItem u && u.getUpgradeType().isUtility() : index >= 3 && index < 11;
         }
      }
   };
   private final ResourceHandler<ItemResource> automationHandler = new ResourceHandler<ItemResource>() {
      {
         Objects.requireNonNull(BasicPlanterBlockEntity.this);
      }

      public int size() {
         return 15;
      }

      public ItemResource getResource(int i) {
         return (ItemResource)BasicPlanterBlockEntity.this.inventory.getResource(i);
      }

      public long getAmountAsLong(int i) {
         return BasicPlanterBlockEntity.this.inventory.getAmountAsLong(i);
      }

      public long getCapacityAsLong(int i, ItemResource r) {
         return BasicPlanterBlockEntity.this.inventory.getCapacityAsLong(i, r);
      }

      public boolean isValid(int i, ItemResource r) {
         return i < 3 && BasicPlanterBlockEntity.this.inventory.isValid(i, r);
      }

      public int insert(int i, ItemResource r, int a, TransactionContext tx) {
         return i < 3 ? BasicPlanterBlockEntity.this.inventory.insert(i, r, a, tx) : 0;
      }

      public int extract(int i, ItemResource r, int a, TransactionContext tx) {
         return i >= 3 && i < 11 ? BasicPlanterBlockEntity.this.inventory.extract(i, r, a, tx) : 0;
      }
   };
   private final SimpleEnergyHandler energyStorage = new SimpleEnergyHandler(150000) {
      {
         Objects.requireNonNull(BasicPlanterBlockEntity.this);
      }

      protected void onEnergyChanged(int prev) {
         BasicPlanterBlockEntity.this.setChanged();
      }
   };
   private final FluidStacksResourceHandler waterTank = new FluidStacksResourceHandler(1, 4000) {
      {
         Objects.requireNonNull(BasicPlanterBlockEntity.this);
      }

      public boolean isValid(int i, FluidResource r) {
         return r.getFluid() == Fluids.WATER;
      }

      protected void onContentsChanged(int i, FluidStack p) {
         BasicPlanterBlockEntity.this.setChanged();
      }
   };
   protected final ContainerData data = new ContainerData() {
      {
         Objects.requireNonNull(BasicPlanterBlockEntity.this);
      }

      public int get(int i) {
         return switch (i) {
            case 0 -> BasicPlanterBlockEntity.this.energyStorage.getAmountAsInt();
            case 1 -> BasicPlanterBlockEntity.this.getTier().getMaxEnergy();
            case 2 -> BasicPlanterBlockEntity.this.growthProgress;
            case 3 -> BasicPlanterBlockEntity.this.maxGrowthTime;
            case 4 -> BasicPlanterBlockEntity.this.getEffectiveEnergyPerTick();
            default -> 0;
         };
      }

      public void set(int i, int v) {
         if (i == 0) {
            BasicPlanterBlockEntity.this.energyStorage.set(v);
         } else if (i == 2) {
            BasicPlanterBlockEntity.this.growthProgress = v;
         } else if (i == 3) {
            BasicPlanterBlockEntity.this.maxGrowthTime = v;
         }
      }

      public int getCount() {
         return 5;
      }
   };

   public PlanterTier getTier() {
      return this.getBlockState().getBlock() instanceof BasicPlanterBlock b ? b.getTier() : PlanterTier.BASIC;
   }

   public BasicPlanterBlockEntity(BlockPos pos, BlockState state) {
      super((BlockEntityType)GardeningPlanters.BASIC_PLANTER_BE.get(), pos, state);
   }

   public static void serverTick(Level level, BlockPos pos, BlockState state, BasicPlanterBlockEntity be) {
      if (level instanceof ServerLevel sl) {
         if (state.getBlock() instanceof BasicPlanterBlock b && b.isHopping() && sl.getGameTime() % 20L == 0L) {
            be.pushOutputsDown(sl, pos);
         }

         ItemStack plant = be.inventory.size() > 0 && be.inventory.getAmountAsInt(0) > 0
            ? ((ItemResource)be.inventory.getResource(0)).toStack(1)
            : ItemStack.EMPTY;
         ItemStack soil = be.inventory.size() > 1 && be.inventory.getAmountAsInt(1) > 0
            ? ((ItemResource)be.inventory.getResource(1)).toStack(1)
            : ItemStack.EMPTY;
         ItemStack tool = be.inventory.getAmountAsInt(2) > 0 ? ((ItemResource)be.inventory.getResource(2)).toStack(1) : ItemStack.EMPTY;
         if (!plant.isEmpty() && !soil.isEmpty() && isCompatibleSoil(plant, soil)) {
            double speedMult = be.getTier().getSpeedMultiplier() * (1.0 + 0.2 * be.countUpgrades(PlanterUpgradeItem.Type.SPEED));
            int baseTicks = CustomPlanterRecipes.findMatch(plant, soil)
               .filter(r -> r.growthTicks() > 0)
               .map(CustomPlanterRecipes.PlanterJsonRecipe::growthTicks)
               .orElse((Integer)PlanterConfig.BASE_GROWTH_TICKS.get());
            be.maxGrowthTime = Math.max(20, (int)Math.round(baseTicks / speedMult));
            int ept = be.getEffectiveEnergyPerTick();
            if (be.energyStorage.getAmountAsInt() >= ept) {
               Transaction tx = Transaction.openRoot();

               try {
                  if (be.energyStorage.extract(ept, tx) == ept) {
                     tx.commit();
                     be.growthProgress++;
                  }
               } catch (Throwable var16) {
                  if (tx != null) {
                     try {
                        tx.close();
                     } catch (Throwable var15) {
                        var16.addSuppressed(var15);
                     }
                  }

                  throw var16;
               }

               if (tx != null) {
                  tx.close();
               }

               int stage = Math.min(3, (int)(be.getGrowthRatio() * 4.0F));
               if (stage != be.lastVisualStage) {
                  be.lastVisualStage = stage;
                  be.syncVisuals();
               }

               if (be.growthProgress >= be.maxGrowthTime) {
                  if (!tool.isEmpty() && isValidToolForPlant(tool, plant, soil)) {
                     List<ItemStack> drops = be.generateDrops(sl, plant, soil, tool);
                     if (be.tryInsertAll(drops)) {
                        if (be.countUpgrades(PlanterUpgradeItem.Type.SILK) != 0 && sl.getServer() != null) {
                           var adv = sl.getServer().getAdvancements().get(net.minecraft.resources.Identifier.fromNamespaceAndPath("gardeningplanters", "silk_harvested"));
                           if (adv != null) for (var sp : sl.players()) if (256.0 >= sp.blockPosition().distSqr(pos)) sp.getAdvancements().award(adv, "harvest");
                        }
                        be.growthProgress = 0;
                        be.lastVisualStage = 0;
                        if ((Boolean)PlanterConfig.DAMAGE_TOOLS.get() && tool.isDamageableItem()) {
                           tool.hurtAndBreak(1, sl, null, item -> be.inventory.set(2, ItemResource.EMPTY, 0));
                           if (!tool.isEmpty()) {
                              be.inventory.set(2, ItemResource.of(tool), 1);
                           }
                        }

                        be.syncVisuals();
                     } else {
                        be.growthProgress = be.maxGrowthTime;
                     }
                  } else {
                     be.growthProgress = be.maxGrowthTime;
                  }
               }
            }
         } else {
            if (be.growthProgress != 0) {
               be.growthProgress = 0;
               be.syncVisuals();
            }
         }
      }
   }

   private static List<ItemStack> generateSilkDrops(ItemStack plantStack, ItemStack soilStack, int yb) {
        var custom = CustomPlanterRecipes.findMatch(plantStack, soilStack);
        if (custom.isPresent()) {
            List<ItemStack> raw = new ArrayList<>();
            for (var entry : custom.get().outputs()) {
                ItemStack st = entry.stack().copy();
                st.setCount(Math.max(1, st.getCount() + yb));
                raw.add(st);
            }
            return raw;
        }
      if (plantStack.is(Items.MELON_SEEDS) || plantStack.is(Items.MELON)) {
         return List.of(new ItemStack(Items.MELON, 1 + yb));
      } else if (!plantStack.is(Items.PUMPKIN_SEEDS) && !plantStack.is(Items.PUMPKIN)) {
         ItemStack ext = ModdedPlantSupport.resolveSeedCrop(plantStack);
         if (!ext.isEmpty()) {
            ItemStack c = ext.copy();
            c.setCount(Math.max(1, c.getCount() + yb));
            return List.of(c);
         } else {
            if (plantStack.getItem() instanceof BlockItem bi) {
               Block b = bi.getBlock();
               if (b instanceof SaplingBlock || b.defaultBlockState().is(BlockTags.SAPLINGS) || plantStack.is(ModdedPlantSupport.C_SAPLINGS)) {
                  return List.of(
                     new ItemStack(ModdedPlantSupport.resolveLog(b), 4 + yb), new ItemStack(ModdedPlantSupport.resolveLeaves(b), 6 + yb), new ItemStack(b, 1)
                  );
               }

               if (b.asItem() != Items.AIR) {
                  return List.of(new ItemStack(b.asItem(), 2 + yb));
               }
            }

            return List.of(new ItemStack(plantStack.getItem(), 2 + yb));
         }
      } else {
         return List.of(new ItemStack(Items.PUMPKIN, 1 + yb));
      }
   }

   private List<ItemStack> convertOreDropsWithPickaxe(ServerLevel level, List<ItemStack> rawDrops, ItemStack toolStack) {
      if (!toolStack.isEmpty() && toolStack.is(ItemTags.PICKAXES)) {
         List<ItemStack> out = new ArrayList<>();

         for (ItemStack stack : rawDrops) {
            if (!stack.isEmpty() && stack.getItem() instanceof BlockItem bi) {
               BlockState state = bi.getBlock().defaultBlockState();
               var bid = BuiltInRegistries.BLOCK.getKey(bi.getBlock());
               String path = bid.getPath();
               if (bid.getNamespace().equals("gourdanium") && path.endsWith("_ore")) {
                  var el = BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.fromNamespaceAndPath("gourdanium", path.substring(0, path.length() - 4) + "_element"));
                  if (el != Items.AIR) {
                     int fortune = EnchantmentHelper.getItemEnchantmentLevel(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.FORTUNE), toolStack);
                     int total = 0;
                     for (int n = 0; stack.getCount() > n; n++) total += 1 + (fortune > 0 ? level.getRandom().nextInt(fortune + 1) : 0);
                     out.add(new ItemStack(el, total));
                     continue;
                  }
               }
               boolean isOre = state.is(Blocks.ORES) || path.endsWith("_ore") || path.startsWith("ore_") || ModdedPlantSupport.isGourdOreBlock(bi.getBlock());
               if (isOre && (!state.requiresCorrectToolForDrops() || toolStack.isCorrectToolForDrops(state))) {
                  Builder lp = new Builder(level)
                     .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(this.worldPosition))
                     .withParameter(LootContextParams.TOOL, toolStack);

                  for (int n = 0; n < stack.getCount(); n++) {
                     List<ItemStack> mined = state.getDrops(lp);
                     if (mined.isEmpty()) {
                        out.add(stack.copyWithCount(1));
                     } else {
                        out.addAll(mined);
                     }
                  }
                  continue;
               }
            }

            out.add(stack);
         }

         return out;
      } else {
         return rawDrops;
      }
   }

   private List<ItemStack> generateDrops(ServerLevel level, ItemStack plantStack, ItemStack soilStack, ItemStack toolStack) {
      int yieldBonus = this.countUpgrades(PlanterUpgradeItem.Type.YIELD);
      if (this.countUpgrades(PlanterUpgradeItem.Type.SILK) > 0) {
         return generateSilkDrops(plantStack, soilStack, yieldBonus);
      } else {
         Optional<CustomPlanterRecipes.PlanterJsonRecipe> custom = CustomPlanterRecipes.findMatch(plantStack, soilStack);
         if (custom.isPresent()) {
            return this.convertOreDropsWithPickaxe(level, CustomPlanterRecipes.rollOutputs(custom.get(), level.getRandom(), yieldBonus), toolStack);
         } else {
            List<ItemStack> ext = ModdedPlantSupport.rollExternalDrops(plantStack, level.getRandom());
            if (!ext.isEmpty()) {
               if (yieldBonus > 0) {
                  ext.get(0).grow(yieldBonus);
               }

               return this.convertOreDropsWithPickaxe(level, ext, toolStack);
            } else {
               List<ItemStack> drops = new ArrayList<>();
               if (plantStack.is(Items.SUGAR_CANE) || plantStack.is(Items.BAMBOO) || plantStack.is(Items.CACTUS) || plantStack.is(Items.KELP)) {
                  drops.add(new ItemStack(plantStack.getItem(), 2 + yieldBonus));
               } else if (plantStack.is(Items.SWEET_BERRIES) || plantStack.is(Items.GLOW_BERRIES)) {
                  drops.add(new ItemStack(plantStack.getItem(), 2 + level.getRandom().nextInt(2) + yieldBonus));
               } else if (plantStack.is(Items.MELON)) {
                  drops.add(new ItemStack(Items.MELON_SLICE, 3 + level.getRandom().nextInt(5) + yieldBonus));
               } else if (plantStack.is(Items.PUMPKIN)) {
                  drops.add(new ItemStack(Items.PUMPKIN, 1 + yieldBonus));
               } else if (plantStack.is(Items.CHORUS_FLOWER)) {
                  drops.add(new ItemStack(Items.CHORUS_FRUIT, 2 + yieldBonus));
                  if (level.getRandom().nextFloat() < 0.25F) {
                     drops.add(new ItemStack(Items.CHORUS_FLOWER));
                  }
               } else if (plantStack.getItem() instanceof BlockItem bi) {
                  Block b = bi.getBlock();
                  if (b instanceof SaplingBlock || b.defaultBlockState().is(BlockTags.SAPLINGS) || plantStack.is(ModdedPlantSupport.C_SAPLINGS)) {
                     return this.generateSaplingDrops(level, b, toolStack);
                  }

                  BlockState mature = ModdedPlantSupport.getMatureState(b);
                  Builder lp = new Builder(level)
                     .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(this.worldPosition))
                     .withParameter(LootContextParams.TOOL, toolStack);
                  drops.addAll(mature.getDrops(lp));
                  if (drops.isEmpty()) {
                     drops.add(new ItemStack(plantStack.getItem(), 1));
                  }

                  if (yieldBonus > 0) {
                     drops.get(0).grow(yieldBonus);
                  }
               } else {
                  drops.add(new ItemStack(plantStack.getItem(), 1 + yieldBonus));
               }

               return this.convertOreDropsWithPickaxe(level, drops, toolStack);
            }
         }
      }
   }

   private List<ItemStack> generateSaplingDrops(ServerLevel level, Block sapling, ItemStack tool) {
      int yb = this.countUpgrades(PlanterUpgradeItem.Type.YIELD);
      int fortune = EnchantmentHelper.getItemEnchantmentLevel(
         level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.FORTUNE), tool
      );
      List<ItemStack> out = new ArrayList<>();
      out.add(new ItemStack(ModdedPlantSupport.resolveLog(sapling), 4 + level.getRandom().nextInt(3) + yb + fortune));
      if (level.getRandom().nextFloat() < 0.35F) {
         out.add(new ItemStack(sapling, 1));
      }

      if (level.getRandom().nextFloat() < 0.2F) {
         out.add(new ItemStack(Items.STICK, 1 + level.getRandom().nextInt(2)));
      }

      return out;
   }

   private boolean tryInsertAll(List<ItemStack> drops) {
      if (this.countUpgrades(PlanterUpgradeItem.Type.VOID) == 0) {
         for (ItemStack drop : drops) {
            if (!drop.isEmpty()) {
               int rem = drop.getCount();
               ItemResource res = ItemResource.of(drop);

               for (int i = 3; i < 11 && rem > 0; i++) {
                  ItemResource ex = (ItemResource)this.inventory.getResource(i);
                  int amt = this.inventory.getAmountAsInt(i);
                  if (ex.isEmpty()) {
                     rem -= Math.min(rem, drop.getMaxStackSize());
                  } else if (ex.equals(res) && amt < drop.getMaxStackSize()) {
                     rem -= Math.min(rem, drop.getMaxStackSize() - amt);
                  }
               }

               if (rem > 0) {
                  return false;
               }
            }
         }
      }

      Transaction tx = Transaction.openRoot();

      try {
         for (ItemStack dropx : drops) {
            if (!dropx.isEmpty()) {
               int rem = dropx.getCount();
               ItemResource res = ItemResource.of(dropx);

               for (int ix = 3; ix < 11 && rem > 0; ix++) {
                  rem -= this.inventory.insert(ix, res, rem, tx);
               }
            }
         }

         tx.commit();
      } catch (Throwable var10) {
         if (tx != null) {
            try {
               tx.close();
            } catch (Throwable var9) {
               var10.addSuppressed(var9);
            }
         }

         throw var10;
      }

      if (tx != null) {
         tx.close();
      }

      return true;
   }

   private void pushOutputsDown(ServerLevel level, BlockPos pos) {
      ResourceHandler<ItemResource> target = (ResourceHandler<ItemResource>)level.getCapability(Item.BLOCK, pos.below(), Direction.UP);
      if (target != null) {
         for (int i = 3; i < 11; i++) {
            if (this.inventory.getAmountAsInt(i) > 0) {
               ResourceHandlerUtil.move(this.automationHandler, target, r -> true, 64, null);
            }
         }
      }
   }

   public boolean fillWaterBucket() {
      Transaction tx = Transaction.openRoot();

      boolean var2;
      label40: {
         try {
            if (this.waterTank.insert(0, FluidResource.of(Fluids.WATER), 1000, tx) == 1000) {
               tx.commit();
               var2 = true;
               break label40;
            }
         } catch (Throwable var5) {
            if (tx != null) {
               try {
                  tx.close();
               } catch (Throwable var4) {
                  var5.addSuppressed(var4);
               }
            }

            throw var5;
         }

         if (tx != null) {
            tx.close();
         }

         return false;
      }

      if (tx != null) {
         tx.close();
      }

      return var2;
   }

   public static boolean isValidToolForPlant(ItemStack tool, ItemStack plant) {
      return isValidToolForPlant(tool, plant, ItemStack.EMPTY);
   }

   public static boolean isValidToolForPlant(ItemStack tool, ItemStack plant, ItemStack soil) {
      Optional<CustomPlanterRecipes.PlanterJsonRecipe> custom = CustomPlanterRecipes.findMatch(plant, soil);
      return custom.isPresent() ? custom.get().toolMatcher().test(tool) : isValidTool(tool) && ModdedPlantSupport.isValidTool(tool, plant);
   }

   public int getEffectiveEnergyPerTick() {
      double mult = 1.0 + 0.25 * (this.countUpgrades(PlanterUpgradeItem.Type.SPEED) + this.countUpgrades(PlanterUpgradeItem.Type.YIELD));
      double red = Math.pow(0.85, this.countUpgrades(PlanterUpgradeItem.Type.ENERGY));
      return Math.max(1, (int)Math.round(this.getTier().getBaseEnergyPerTick() * mult * red));
   }

   public int countUpgrades(PlanterUpgradeItem.Type type) {
      int c = 0;

      for (int i = 11; i < 15; i++) {
         if (this.inventory.getAmountAsInt(i) > 0
            && ((ItemResource)this.inventory.getResource(i)).getItem() instanceof PlanterUpgradeItem u
            && u.getUpgradeType() == type) {
            c += this.inventory.getAmountAsInt(i);
         }
      }

      return c;
   }

   public static boolean isValidPlant(ItemStack stack) {
      if (stack.is(ItemTags.VILLAGER_PLANTABLE_SEEDS) || stack.is(ItemTags.SAPLINGS) || stack.is(ItemTags.FLOWERS)) {
         return true;
      } else if (!stack.is(Items.NETHER_WART)
         && !stack.is(Items.SWEET_BERRIES)
         && !stack.is(Items.GLOW_BERRIES)
         && !stack.is(Items.SUGAR_CANE)
         && !stack.is(Items.BAMBOO)
         && !stack.is(Items.CACTUS)
         && !stack.is(Items.KELP)
         && !stack.is(Items.SEA_PICKLE)
         && !stack.is(Items.CRIMSON_FUNGUS)
         && !stack.is(Items.WARPED_FUNGUS)
         && !stack.is(Items.COCOA_BEANS)
         && !stack.is(Items.CHORUS_FLOWER)
         && !stack.is(Items.WEEPING_VINES)
         && !stack.is(Items.TWISTING_VINES)
         && !stack.is(Items.RED_MUSHROOM)
         && !stack.is(Items.BROWN_MUSHROOM)
         && !stack.is(Items.MELON)
         && !stack.is(Items.PUMPKIN)) {
         if (stack.getItem() instanceof BlockItem bi) {
            Block b = bi.getBlock();
            return b instanceof CropBlock || b instanceof SaplingBlock || b instanceof FlowerBlock || ModdedPlantSupport.isModdedPlant(stack);
         } else {
            return CustomPlanterRecipes.isCustomPlant(stack) || ModdedPlantSupport.isModdedPlant(stack);
         }
      } else {
         return true;
      }
   }

   public static boolean isValidSoil(ItemStack stack) {
      return !stack.is(Items.WATER_BUCKET)
            && !stack.is(Items.SAND)
            && !stack.is(Items.RED_SAND)
            && !stack.is(Items.SOUL_SAND)
            && !stack.is(Items.SOUL_SOIL)
            && !stack.is(Items.NETHERRACK)
            && !stack.is(Items.CRIMSON_NYLIUM)
            && !stack.is(Items.WARPED_NYLIUM)
            && !stack.is(Items.GRASS_BLOCK)
            && !stack.is(Items.MOSS_BLOCK)
            && !stack.is(Items.GRAVEL)
            && !stack.is(Items.JUNGLE_LOG)
            && !stack.is(Items.END_STONE)
            && !stack.is(Items.MYCELIUM)
         ? CustomPlanterRecipes.isCustomSoil(stack) || stack.getItem() instanceof BlockItem && ModdedPlantSupport.isModdedSoil(stack)
         : true;
   }

   public static boolean isCompatibleSoil(ItemStack plant, ItemStack soil) {
      if (plant.isEmpty() || soil.isEmpty()) {
         return false;
      } else if (CustomPlanterRecipes.findMatch(plant, soil).isPresent()) {
         return true;
      } else if (plant.is(Items.KELP) || plant.is(Items.SEA_PICKLE)) {
         return soil.is(Items.WATER_BUCKET);
      } else if (plant.is(Items.NETHER_WART)) {
         return soil.is(Items.SOUL_SAND) || soil.is(Items.SOUL_SOIL) || soil.is(Items.NETHERRACK);
      } else if (plant.is(Items.CRIMSON_FUNGUS) || plant.is(Items.WARPED_FUNGUS) || plant.is(Items.WEEPING_VINES) || plant.is(Items.TWISTING_VINES)) {
         return soil.is(Items.CRIMSON_NYLIUM) || soil.is(Items.WARPED_NYLIUM) || soil.is(Items.NETHERRACK);
      } else if (plant.is(Items.COCOA_BEANS)) {
         return soil.is(Items.JUNGLE_LOG);
      } else if (plant.is(Items.CHORUS_FLOWER)) {
         return soil.is(Items.END_STONE);
      } else if (plant.is(Items.RED_MUSHROOM) || plant.is(Items.BROWN_MUSHROOM)) {
         return soil.is(Items.MYCELIUM) || soil.is(Items.PODZOL) || soil.is(Items.DIRT) || soil.is(Items.MOSS_BLOCK);
      } else if (plant.is(Items.CACTUS)) {
         return soil.is(Items.SAND) || soil.is(Items.RED_SAND);
      } else if (!plant.is(Items.SUGAR_CANE) && !plant.is(Items.BAMBOO)) {
         return plant.is(ItemTags.FLOWERS) || plant.getItem() instanceof BlockItem bi && bi.getBlock() instanceof FlowerBlock
            ? soil.is(Items.GRASS_BLOCK) || soil.is(Items.MOSS_BLOCK)
            : ModdedPlantSupport.isCompatibleSoil(plant, soil);
      } else {
         return soil.is(Items.SAND)
            || soil.is(Items.RED_SAND)
            || soil.is(Items.GRASS_BLOCK)
            || soil.is(Items.MOSS_BLOCK)
            || soil.getItem() instanceof BlockItem bi && bi.getBlock().defaultBlockState().is(BlockTags.DIRT);
      }
   }

   public static boolean isValidTool(ItemStack stack) {
      return CustomPlanterRecipes.isCustomTool(stack)
         ? true
         : stack.is(ItemTags.HOES)
            || stack.is(ItemTags.AXES)
            || stack.is(ItemTags.PICKAXES)
            || stack.is(ItemTags.SHOVELS)
            || stack.is(ModdedPlantSupport.C_HOE)
            || stack.is(ModdedPlantSupport.C_AXE)
            || stack.is(ModdedPlantSupport.C_PICKAXE)
            || stack.is(ModdedPlantSupport.C_SHOVEL)
            || stack.is(ModdedPlantSupport.C_SHEARS);
   }

   public ItemStacksResourceHandler getInventory() {
      return this.inventory;
   }

   public ResourceHandler<ItemResource> getAutomationItemHandler() {
      return this.automationHandler;
   }

   public EnergyHandler getEnergyStorage() {
      return this.energyStorage;
   }

   public ResourceHandler<FluidResource> getFluidHandler() {
      return this.waterTank;
   }

   public ContainerData getContainerData() {
      return this.data;
   }

   protected void saveAdditional(ValueOutput out) {
      super.saveAdditional(out);
      out.putInt("Progress", this.growthProgress);
      out.putInt("MaxTime", this.maxGrowthTime);
      this.inventory.serialize(out.child("Inv"));
      this.energyStorage.serialize(out.child("Energy"));
      this.waterTank.serialize(out.child("Water"));
   }

   protected void loadAdditional(ValueInput in) {
      super.loadAdditional(in);
      this.growthProgress = in.getIntOr("Progress", 0);
      this.maxGrowthTime = in.getIntOr("MaxTime", 1600);
      in.child("Inv").ifPresent(invIn -> {
         ItemStacksResourceHandler tmp = new ItemStacksResourceHandler(15);
         tmp.deserialize(invIn);

         for (int i = 0; i < Math.min(tmp.size(), 15); i++) {
            this.inventory.set(i, (ItemResource)tmp.getResource(i), tmp.getAmountAsInt(i));
         }
      });
      in.child("Energy").ifPresent(this.energyStorage::deserialize);
      in.child("Water").ifPresent(this.waterTank::deserialize);
   }

   public ItemStack getDisplayPlant() {
      return this.inventory.size() > 0 && this.inventory.getAmountAsInt(0) > 0 ? ((ItemResource)this.inventory.getResource(0)).toStack(1) : ItemStack.EMPTY;
   }

   public ItemStack getDisplaySoil() {
      return this.inventory.size() > 1 && this.inventory.getAmountAsInt(1) > 0 ? ((ItemResource)this.inventory.getResource(1)).toStack(1) : ItemStack.EMPTY;
   }

   public float getGrowthRatio() {
      return this.maxGrowthTime <= 0 ? 0.0F : Math.min(1.0F, (float)this.growthProgress / this.maxGrowthTime);
   }

   public void syncVisuals() {
      this.setChanged();
      if (this.level != null && !this.level.isClientSide()) {
         this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 3);
      }
   }

   public CompoundTag getUpdateTag(Provider p) {
      return this.saveWithoutMetadata(p);
   }

   public Packet<ClientGamePacketListener> getUpdatePacket() {
      return ClientboundBlockEntityDataPacket.create(this);
   }

   public void preRemoveSideEffects(BlockPos pos, BlockState state) {
      if (this.level != null) {
         for (int i = 0; i < 15; i++) {
            if (this.inventory.getAmountAsInt(i) > 0) {
               Containers.dropItemStack(
                  this.level, pos.getX(), pos.getY(), pos.getZ(), ((ItemResource)this.inventory.getResource(i)).toStack(this.inventory.getAmountAsInt(i))
               );
            }
         }
      }

      super.preRemoveSideEffects(pos, state);
   }

   public Component getDisplayName() {
      return this.getBlockState().getBlock().getName();
   }

   public AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
      return new BasicPlanterMenu(id, inv, this, this.data);
   }
}
