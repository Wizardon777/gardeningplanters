package com.gardeningplanters.blockentity;

import com.gardeningplanters.GardeningPlanters;
import com.gardeningplanters.block.MegaPlanterBlock;
import com.gardeningplanters.block.MegaPlanterGlassBlock;
import com.gardeningplanters.config.PlanterConfig;
import com.gardeningplanters.item.PlanterUpgradeItem;
import com.gardeningplanters.menu.MegaPlanterMenu;
import com.gardeningplanters.recipe.CustomPlanterRecipes;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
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
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.StainedGlassBlock;
import net.minecraft.world.level.block.TintedGlassBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.loot.LootParams.Builder;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities.Item;
import net.neoforged.neoforge.common.Tags.Blocks;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.ResourceHandlerUtil;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.energy.SimpleEnergyHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemStacksResourceHandler;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import org.jetbrains.annotations.Nullable;

public class MegaPlanterBlockEntity extends BlockEntity implements MenuProvider {
   public static final int SEED_SLOTS = 27;
   public static final int SLOT_SOIL = 27;
   public static final int SLOT_TOOL = 28;
   public static final int SLOT_UPGRADE_START = 29;
   public static final int SLOT_UPGRADE_COUNT = 3;
   public static final int SLOT_OUTPUT_START = 32;
   public static final int SLOT_OUTPUT_COUNT = 18;
   public static final int SLOT_UTILITY_UPGRADE = 50;
   public static final int TOTAL_SLOTS = 51;
   public static final int MEGA_MAX_ENERGY = 10000000;
   private final int[] seedProgress = new int[27];
   private int maxGrowthTime = 160;
   private boolean formed = false;
   @Nullable
   private BlockPos controllerPos = null;
   @Nullable
   private BlockPos outputHatchPos = null;
   @Nullable
   private BlockPos powerHatchPos = null;
   @Nullable
   private BlockPos minCornerPos = null;
   private int lastVisualHash = 0;
   private final ItemStacksResourceHandler inventory = new ItemStacksResourceHandler(51) {
      {
         Objects.requireNonNull(MegaPlanterBlockEntity.this);
      }

      protected void onContentsChanged(int slot, ItemStack previousContents) {
         MegaPlanterBlockEntity.this.setChanged();
         if (slot <= 27) {
            MegaPlanterBlockEntity.this.syncVisuals();
         }
      }

      public int getCapacity(int index, ItemResource resource) {
         if (index <= 28) {
            return 1;
         } else if (index == 50) {
            return 1;
         } else {
            return index >= 29 && index < 32 ? 8 : super.getCapacity(index, resource);
         }
      }

      public boolean isValid(int index, ItemResource resource) {
         ItemStack s = resource.toStack();
         if (index < 27) {
            return BasicPlanterBlockEntity.isValidPlant(s);
         } else if (index == 27) {
            return BasicPlanterBlockEntity.isValidSoil(s);
         } else if (index == 28) {
            return BasicPlanterBlockEntity.isValidTool(s);
         } else if (index == 29) {
            return s.getItem() instanceof PlanterUpgradeItem u && u.getUpgradeType() == PlanterUpgradeItem.Type.SPEED;
         } else if (index == 30) {
            return s.getItem() instanceof PlanterUpgradeItem u && u.getUpgradeType() == PlanterUpgradeItem.Type.YIELD;
         } else if (index == 31) {
            return s.getItem() instanceof PlanterUpgradeItem u && u.getUpgradeType() == PlanterUpgradeItem.Type.ENERGY;
         } else {
            return index == 50 ? s.getItem() instanceof PlanterUpgradeItem u && u.getUpgradeType().isUtility() : index >= 32 && index < 50;
         }
      }
   };
   private final ResourceHandler<ItemResource> outputAutomationHandler = new ResourceHandler<ItemResource>() {
      {
         Objects.requireNonNull(MegaPlanterBlockEntity.this);
      }

      public int size() {
         return 51;
      }

      public ItemResource getResource(int i) {
         return (ItemResource)MegaPlanterBlockEntity.this.inventory.getResource(i);
      }

      public long getAmountAsLong(int i) {
         return MegaPlanterBlockEntity.this.inventory.getAmountAsLong(i);
      }

      public long getCapacityAsLong(int i, ItemResource r) {
         return MegaPlanterBlockEntity.this.inventory.getCapacityAsLong(i, r);
      }

      public boolean isValid(int i, ItemResource r) {
         return false;
      }

      public int insert(int i, ItemResource r, int a, TransactionContext tx) {
         return 0;
      }

      public int extract(int i, ItemResource r, int a, TransactionContext tx) {
         return i >= 32 && i < 51 ? MegaPlanterBlockEntity.this.inventory.extract(i, r, a, tx) : 0;
      }
   };
   private final SimpleEnergyHandler energyStorage = new SimpleEnergyHandler(1000000000) {
      {
         Objects.requireNonNull(MegaPlanterBlockEntity.this);
      }

      public int getCapacityAsInt() {
         return MegaPlanterBlockEntity.getConfiguredMaxEnergy();
      }

      public long getCapacityAsLong() {
         return MegaPlanterBlockEntity.getConfiguredMaxEnergy();
      }

      public int insert(int amount, TransactionContext tx) {
         int max = MegaPlanterBlockEntity.getConfiguredMaxEnergy();
         int current = this.getAmountAsInt();
         return current < max && amount > 0 ? super.insert(Math.min(amount, max - current), tx) : 0;
      }

      protected void onEnergyChanged(int prev) {
         MegaPlanterBlockEntity.this.setChanged();
      }
   };
   protected final ContainerData data = new ContainerData() {
      {
         Objects.requireNonNull(MegaPlanterBlockEntity.this);
      }

      public int get(int i) {
         if (i == 0) {
            return MegaPlanterBlockEntity.this.energyStorage.getAmountAsInt();
         } else if (i == 1) {
            return MegaPlanterBlockEntity.getConfiguredMaxEnergy();
         } else if (i == 2) {
            return MegaPlanterBlockEntity.this.maxGrowthTime;
         } else if (i == 3) {
            return MegaPlanterBlockEntity.this.getEffectiveEnergyPerTick();
         } else {
            return i >= 4 && i < 31 ? MegaPlanterBlockEntity.this.seedProgress[i - 4] : 0;
         }
      }

      public void set(int i, int v) {
         if (i == 0) {
            MegaPlanterBlockEntity.this.energyStorage.set(v);
         } else if (i == 2) {
            MegaPlanterBlockEntity.this.maxGrowthTime = v;
         } else if (i >= 4 && i < 31) {
            MegaPlanterBlockEntity.this.seedProgress[i - 4] = v;
         }
      }

      public int getCount() {
         return 31;
      }
   };

   public static int getConfiguredMaxEnergy() {
      return (Integer)PlanterConfig.MEGA_MAX_ENERGY.get();
   }

   public static int getConfiguredCropCapacity() {
      return Math.max(1, Math.min(27, (Integer)PlanterConfig.MEGA_CROP_CAPACITY.get()));
   }

   public MegaPlanterBlockEntity(BlockPos pos, BlockState state) {
      super((BlockEntityType)GardeningPlanters.MEGA_PLANTER_BE.get(), pos, state);
   }

   public boolean isFormed() {
      return this.formed;
   }

   public boolean isController() {
      return this.formed && this.worldPosition.equals(this.controllerPos);
   }

   @Nullable
   public BlockPos getControllerPos() {
      return this.controllerPos;
   }

   @Nullable
   public BlockPos getMinCornerPos() {
      return this.minCornerPos;
   }

   public static void serverTick(Level level, BlockPos pos, BlockState state, MegaPlanterBlockEntity be) {
      if (level instanceof ServerLevel sl) {
         if (sl.getGameTime() % 20L == 0L) {
            be.findOrValidateController();
         }

         if (be.isController()) {
            if (sl.getGameTime() % 20L == 0L && be.outputHatchPos != null) {
               be.pushOutputsFromHatch(sl, be.outputHatchPos);
            }

            ItemStack soil = be.inventory.getAmountAsInt(27) > 0 ? ((ItemResource)be.inventory.getResource(27)).toStack(1) : ItemStack.EMPTY;
            ItemStack tool = be.inventory.getAmountAsInt(28) > 0 ? ((ItemResource)be.inventory.getResource(28)).toStack(1) : ItemStack.EMPTY;
            double speedMult = (Double)PlanterConfig.MEGA_SPEED_MULT.get() * (1.0 + 0.2 * be.countUpgrades(PlanterUpgradeItem.Type.SPEED));
            int defaultTicks = (Integer)PlanterConfig.BASE_GROWTH_TICKS.get();
            be.maxGrowthTime = Math.max(10, (int)Math.round(defaultTicks / speedMult));
            if (soil.isEmpty()) {
               boolean changed = false;

               for (int i = 0; i < 27; i++) {
                  if (be.seedProgress[i] != 0) {
                     be.seedProgress[i] = 0;
                     changed = true;
                  }
               }

               if (changed) {
                  be.syncVisuals();
               }
            } else {
               int maxEnergy = getConfiguredMaxEnergy();
               if (be.energyStorage.getAmountAsInt() > maxEnergy) {
                  be.energyStorage.set(maxEnergy);
               }

               int eptPerSeed = be.getEffectiveEnergyPerTick();
               int cropCap = getConfiguredCropCapacity();
               int growingCount = 0;
               boolean visualDirty = false;

               for (int ix = 0; ix < 27; ix++) {
                  ItemStack plant = be.inventory.getAmountAsInt(ix) > 0 ? ((ItemResource)be.inventory.getResource(ix)).toStack(1) : ItemStack.EMPTY;
                  if (!plant.isEmpty() && BasicPlanterBlockEntity.isCompatibleSoil(plant, soil) && growingCount < cropCap) {
                     growingCount++;
                     int customTicks = CustomPlanterRecipes.findMatch(plant, soil)
                        .filter(r -> r.growthTicks() > 0)
                        .map(CustomPlanterRecipes.PlanterJsonRecipe::growthTicks)
                        .orElse(defaultTicks);
                     int slotMaxTicks = Math.max(10, (int)Math.round(customTicks / speedMult));
                     if (ix == 0) {
                        be.maxGrowthTime = slotMaxTicks;
                     }

                     if (be.seedProgress[ix] < slotMaxTicks && be.energyStorage.getAmountAsInt() >= eptPerSeed) {
                        Transaction tx = Transaction.openRoot();

                        try {
                           if (be.energyStorage.extract(eptPerSeed, tx) == eptPerSeed) {
                              tx.commit();
                              be.seedProgress[ix]++;
                              if (be.minCornerPos != null && sl.getGameTime() % 10L == 0L && sl.getRandom().nextFloat() < 0.18F) {
                                 int col = ix % 9;
                                 int row = ix / 9;
                                 double px = be.minCornerPos.getX() + 0.25 + (col + 0.5) * 0.2777777777777778;
                                 double pz = be.minCornerPos.getZ() + 0.25 + (row + 0.5) * 0.8333333333333334;
                                 sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, px, be.minCornerPos.getY() + 1.35, pz, 1, 0.08, 0.08, 0.08, 0.0);
                              }
                           }
                        } catch (Throwable var27) {
                           if (tx != null) {
                              try {
                                 tx.close();
                              } catch (Throwable var26) {
                                 var27.addSuppressed(var26);
                              }
                           }

                           throw var27;
                        }

                        if (tx != null) {
                           tx.close();
                        }
                     }

                     if (be.seedProgress[ix] >= slotMaxTicks && !tool.isEmpty() && BasicPlanterBlockEntity.isValidToolForPlant(tool, plant, soil)) {
                        List<ItemStack> drops = be.generateDrops(sl, plant, soil, tool);
                        if (be.tryInsertAll(drops)) {
                           be.seedProgress[ix] = 0;
                           visualDirty = true;
                           grantAdvancementToNearby(sl, pos, "mega_planter_powered", "powered");
                           if (be.countUpgrades(PlanterUpgradeItem.Type.SILK) != 0) grantAdvancementToNearby(sl, pos, "silk_harvested", "harvest");
                           int planted = 0;
                           for (int s = 0; 27 > s; s++) if (be.inventory.getAmountAsInt(s) != 0) planted++;
                           if (planted >= 27) grantAdvancementToNearby(sl, pos, "mega_planter_full", "full");
                           if (be.minCornerPos != null) {
                              int col = ix % 9;
                              int row = ix / 9;
                              double px = be.minCornerPos.getX() + 0.25 + (col + 0.5) * 0.2777777777777778;
                              double pz = be.minCornerPos.getZ() + 0.25 + (row + 0.5) * 0.8333333333333334;
                              sl.sendParticles(ParticleTypes.END_ROD, px, be.minCornerPos.getY() + 1.45, pz, 2, 0.06, 0.08, 0.06, 0.01);
                           }

                           if ((Boolean)PlanterConfig.DAMAGE_TOOLS.get() && tool.isDamageableItem()) {
                              tool.hurtAndBreak(1, sl, null, item -> be.inventory.set(28, ItemResource.EMPTY, 0));
                              if (!tool.isEmpty()) {
                                 be.inventory.set(28, ItemResource.of(tool), 1);
                              }
                           }
                        }
                     }
                  } else if (be.seedProgress[ix] != 0) {
                     be.seedProgress[ix] = 0;
                     visualDirty = true;
                  }
               }

               int visualHash = be.computeVisualHash();
               if (visualDirty || visualHash != be.lastVisualHash) {
                  be.lastVisualHash = visualHash;
                  be.syncVisuals();
               }
            }
         }
      }
   }

   private static void grantAdvancementToNearby(ServerLevel sl, BlockPos center, String path, String criterion) {
      AdvancementHolder holder = sl.getServer().getAdvancements().get(Identifier.fromNamespaceAndPath("gardeningplanters", path));
      if (holder != null) {
         for (ServerPlayer sp : sl.getEntitiesOfClass(ServerPlayer.class, new AABB(center).inflate(16.0))) {
            sp.getAdvancements().award(holder, criterion);
         }
      }
   }

   @Nullable
   public MegaPlanterBlockEntity findOrValidateController() {
      if (this.level == null) {
         return null;
      } else {
         for (int minX = this.worldPosition.getX() - 2; minX <= this.worldPosition.getX(); minX++) {
            for (int minZ = this.worldPosition.getZ() - 2; minZ <= this.worldPosition.getZ(); minZ++) {
               MegaPlanterBlockEntity ctrl = this.tryFormAt(new BlockPos(minX, this.worldPosition.getY(), minZ));
               if (ctrl != null) {
                  return ctrl;
               }
            }
         }

         if (this.formed) {
            this.formed = false;
            this.controllerPos = null;
            this.outputHatchPos = null;
            this.powerHatchPos = null;
            this.minCornerPos = null;
            this.syncVisuals();
         }

         return null;
      }
   }

   @Nullable
   private MegaPlanterBlockEntity tryFormAt(BlockPos minCorner) {
      if (this.level == null) {
         return null;
      } else {
         int baseCount = 0;
         BlockPos foundOut = null;
         BlockPos foundPow = null;
         BlockPos centerPos = minCorner.offset(1, 0, 1);

         for (int dx = 0; dx < 3; dx++) {
            for (int dz = 0; dz < 3; dz++) {
               BlockPos p = minCorner.offset(dx, 0, dz);
               if (!(this.level.getBlockState(p).getBlock() instanceof MegaPlanterBlock mpb)) {
                  return null;
               }

               switch (mpb.getRole()) {
                  case BASE:
                     baseCount++;
                     break;
                  case OUTPUT_HATCH:
                     if (foundOut != null) {
                        return null;
                     }

                     foundOut = p;
                     break;
                  case POWER_HATCH:
                     if (foundPow != null) {
                        return null;
                     }

                     foundPow = p;
               }
            }
         }

         if (baseCount == 7 && foundOut != null && foundPow != null) {
            for (int dx = 0; dx < 3; dx++) {
               for (int dz = 0; dz < 3; dz++) {
                  if (!isGlassBlock(this.level.getBlockState(minCorner.offset(dx, 1, dz)))) {
                     return null;
                  }
               }
            }

            BlockPos chosenController = this.level.getBlockState(centerPos).getBlock() instanceof MegaPlanterBlock c
                  && c.getRole() == MegaPlanterBlock.PartRole.BASE
               ? centerPos
               : null;
            if (chosenController == null) {
               label137:
               for (int dx = 0; dx < 3; dx++) {
                  for (int dzx = 0; dzx < 3; dzx++) {
                     BlockPos p = minCorner.offset(dx, 0, dzx);
                     if (this.level.getBlockState(p).getBlock() instanceof MegaPlanterBlock cx && cx.getRole() == MegaPlanterBlock.PartRole.BASE) {
                        chosenController = p;
                        break label137;
                     }
                  }
               }
            }

            if (chosenController == null) {
               return null;
            } else {
               MegaPlanterBlockEntity controllerBe = null;

               for (int dx = 0; dx < 3; dx++) {
                  for (int dzxx = 0; dzxx < 3; dzxx++) {
                     BlockPos p = minCorner.offset(dx, 0, dzxx);
                     if (this.level.getBlockEntity(p) instanceof MegaPlanterBlockEntity part) {
                        boolean wasFormed = part.formed;
                        part.formed = true;
                        part.controllerPos = chosenController;
                        part.outputHatchPos = foundOut;
                        part.powerHatchPos = foundPow;
                        part.minCornerPos = minCorner;
                        if (!wasFormed) {
                           part.setFormedState(p, true);
                           BlockPos gp = minCorner.offset(dx, 1, dzxx);
                           if (!this.level.isClientSide()) {
                              BlockState desired = (BlockState)((BlockState)((BlockState)((BlockState)((Block)GardeningPlanters.MEGA_PLANTER_GLASS.get())
                                          .defaultBlockState()
                                          .setValue(MegaPlanterGlassBlock.NORTH, dzxx != 0))
                                       .setValue(MegaPlanterGlassBlock.SOUTH, dzxx != 2))
                                    .setValue(MegaPlanterGlassBlock.WEST, dx != 0))
                                 .setValue(MegaPlanterGlassBlock.EAST, dx != 2);
                              if (!this.level.getBlockState(gp).equals(desired)) {
                                 this.level.setBlock(gp, desired, 3);
                              }
                           }

                           part.syncVisuals();
                        }

                        if (p.equals(chosenController)) {
                           controllerBe = part;
                        }
                     }
                  }
               }

               if (controllerBe != null && this.level instanceof ServerLevel sl) {
                  grantAdvancementToNearby(sl, chosenController, "mega_planter_formed", "formed");
               }

               return controllerBe;
            }
         } else {
            return null;
         }
      }
   }

   private static boolean isGlassBlock(BlockState state) {
      Block b = state.getBlock();
      return b instanceof MegaPlanterGlassBlock
         || state.is(Blocks.GLASS_BLOCKS)
         || b == net.minecraft.world.level.block.Blocks.GLASS
         || b instanceof StainedGlassBlock
         || b instanceof TintedGlassBlock;
   }

   private void pushOutputsFromHatch(ServerLevel level, BlockPos hatchPos) {
      for (Direction dir : Direction.values()) {
         ResourceHandler<ItemResource> target = (ResourceHandler<ItemResource>)level.getCapability(Item.BLOCK, hatchPos.relative(dir), dir.getOpposite());
         if (target != null) {
            for (int i = 32; i < 50; i++) {
               if (this.inventory.getAmountAsInt(i) > 0) {
                  ResourceHandlerUtil.move(this.outputAutomationHandler, target, r -> true, 64, null);
               }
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
                     int fortune = EnchantmentHelper.getItemEnchantmentLevel(
                        level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.FORTUNE), toolStack
                     );
                     drops.add(new ItemStack(ModdedPlantSupport.resolveLog(b), 4 + level.getRandom().nextInt(3) + yieldBonus + fortune));
                     if (level.getRandom().nextFloat() < 0.35F) {
                        drops.add(new ItemStack(b, 1));
                     }

                     if (level.getRandom().nextFloat() < 0.2F) {
                        drops.add(new ItemStack(Items.STICK, 1 + level.getRandom().nextInt(2)));
                     }

                     return drops;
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

   private boolean tryInsertAll(List<ItemStack> drops) {
      if (this.countUpgrades(PlanterUpgradeItem.Type.VOID) == 0) {
         for (ItemStack drop : drops) {
            if (!drop.isEmpty()) {
               int rem = drop.getCount();
               ItemResource res = ItemResource.of(drop);

               for (int i = 32; i < 50 && rem > 0; i++) {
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

               for (int ix = 32; ix < 50 && rem > 0; ix++) {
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

   public int getEffectiveEnergyPerTick() {
      double mult = 1.0 + 0.25 * (this.countUpgrades(PlanterUpgradeItem.Type.SPEED) + this.countUpgrades(PlanterUpgradeItem.Type.YIELD));
      double red = Math.pow(0.85, this.countUpgrades(PlanterUpgradeItem.Type.ENERGY));
      return Math.max(1, (int)Math.round(((Integer)PlanterConfig.MEGA_RF_PER_TICK.get()).intValue() * mult * red));
   }

   public int countUpgrades(PlanterUpgradeItem.Type type) {
      int c = 0;
      if (this.inventory.getAmountAsInt(SLOT_UTILITY_UPGRADE) > 0
         && ((ItemResource)this.inventory.getResource(SLOT_UTILITY_UPGRADE)).getItem() instanceof PlanterUpgradeItem u4
         && u4.getUpgradeType() == type) {
         c += this.inventory.getAmountAsInt(SLOT_UTILITY_UPGRADE);
      }

      for (int i = 29; i < 32; i++) {
         if (this.inventory.getAmountAsInt(i) > 0
            && ((ItemResource)this.inventory.getResource(i)).getItem() instanceof PlanterUpgradeItem u
            && u.getUpgradeType() == type) {
            c += this.inventory.getAmountAsInt(i);
         }
      }

      return c;
   }

   @Nullable
   public EnergyHandler getEnergyCapability(@Nullable Direction side) {
      if (!(this.getBlockState().getBlock() instanceof MegaPlanterBlock mpb && mpb.getRole() == MegaPlanterBlock.PartRole.POWER_HATCH)) {
         return null;
      } else {
         return this.controllerPos != null
               && this.level != null
               && this.level.getBlockEntity(this.controllerPos) instanceof MegaPlanterBlockEntity ctrl
               && ctrl.isFormed()
            ? ctrl.energyStorage
            : null;
      }
   }

   @Nullable
   public ResourceHandler<ItemResource> getItemCapability(@Nullable Direction side) {
      if (!(this.getBlockState().getBlock() instanceof MegaPlanterBlock mpb && mpb.getRole() == MegaPlanterBlock.PartRole.OUTPUT_HATCH)) {
         return null;
      } else {
         return this.controllerPos != null
               && this.level != null
               && this.level.getBlockEntity(this.controllerPos) instanceof MegaPlanterBlockEntity ctrl
               && ctrl.isFormed()
            ? ctrl.outputAutomationHandler
            : null;
      }
   }

   public ItemStacksResourceHandler getInventory() {
      return this.inventory;
   }

   public EnergyHandler getEnergyStorage() {
      return this.energyStorage;
   }

   public ContainerData getContainerData() {
      return this.data;
   }

   public ItemStack getDisplaySoil() {
      return this.inventory.size() > 27 && this.inventory.getAmountAsInt(27) > 0 ? ((ItemResource)this.inventory.getResource(27)).toStack(1) : ItemStack.EMPTY;
   }

   public ItemStack getDisplaySeed(int slot) {
      return slot >= 0 && slot < 27 && this.inventory.getAmountAsInt(slot) > 0 ? ((ItemResource)this.inventory.getResource(slot)).toStack(1) : ItemStack.EMPTY;
   }

   public float getSeedGrowthRatio(int slot) {
      return slot >= 0 && slot < 27 && this.maxGrowthTime > 0 ? Math.min(1.0F, (float)this.seedProgress[slot] / this.maxGrowthTime) : 0.0F;
   }

   private int computeVisualHash() {
      int h = this.formed ? 1 : 0;

      for (int i = 0; i < 27; i++) {
         h = 31 * h + Math.min(3, (int)(this.getSeedGrowthRatio(i) * 4.0F));
      }

      return h;
   }

   private void setFormedState(BlockPos p, boolean value) {
      if (this.level != null && !this.level.isClientSide()) {
         BlockState st = this.level.getBlockState(p);
         if (st.getBlock() instanceof MegaPlanterBlock && (Boolean)st.getValue(MegaPlanterBlock.FORMED) != value) {
            this.level.setBlock(p, (BlockState)st.setValue(MegaPlanterBlock.FORMED, value), 3);
         }
      }
   }

   public void syncVisuals() {
      this.setChanged();
      if (this.level != null && !this.level.isClientSide()) {
         this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 3);
      }
   }

   protected void saveAdditional(ValueOutput out) {
      super.saveAdditional(out);
      out.putBoolean("Formed", this.formed);
      if (this.controllerPos != null) {
         out.putLong("CtrlPos", this.controllerPos.asLong());
      }

      if (this.outputHatchPos != null) {
         out.putLong("OutPos", this.outputHatchPos.asLong());
      }

      if (this.powerHatchPos != null) {
         out.putLong("PowPos", this.powerHatchPos.asLong());
      }

      if (this.minCornerPos != null) {
         out.putLong("MinPos", this.minCornerPos.asLong());
      }

      out.putInt("MaxTime", this.maxGrowthTime);
      out.putIntArray("SeedProg", this.seedProgress);
      this.inventory.serialize(out.child("Inv"));
      this.energyStorage.serialize(out.child("Energy"));
   }

   protected void loadAdditional(ValueInput in) {
      super.loadAdditional(in);
      this.formed = in.getBooleanOr("Formed", false);
      long cp = in.getLongOr("CtrlPos", Long.MIN_VALUE);
      this.controllerPos = cp != Long.MIN_VALUE ? BlockPos.of(cp) : null;
      long op = in.getLongOr("OutPos", Long.MIN_VALUE);
      this.outputHatchPos = op != Long.MIN_VALUE ? BlockPos.of(op) : null;
      long pp = in.getLongOr("PowPos", Long.MIN_VALUE);
      this.powerHatchPos = pp != Long.MIN_VALUE ? BlockPos.of(pp) : null;
      long mp = in.getLongOr("MinPos", Long.MIN_VALUE);
      this.minCornerPos = mp != Long.MIN_VALUE ? BlockPos.of(mp) : null;
      this.maxGrowthTime = in.getIntOr("MaxTime", 160);
      in.getIntArray("SeedProg").ifPresent(arr -> System.arraycopy(arr, 0, this.seedProgress, 0, Math.min(arr.length, 27)));
      in.child("Inv").ifPresent(invIn -> {
         ItemStacksResourceHandler tmp = new ItemStacksResourceHandler(51);
         tmp.deserialize(invIn);

         for (int i = 0; i < Math.min(tmp.size(), 51); i++) {
            this.inventory.set(i, (ItemResource)tmp.getResource(i), tmp.getAmountAsInt(i));
         }
      });
      in.child("Energy").ifPresent(this.energyStorage::deserialize);
   }

   public CompoundTag getUpdateTag(Provider p) {
      return this.saveWithoutMetadata(p);
   }

   public Packet<ClientGamePacketListener> getUpdatePacket() {
      return ClientboundBlockEntityDataPacket.create(this);
   }

   public void preRemoveSideEffects(BlockPos pos, BlockState state) {
      if (this.level != null) {
         for (int i = 0; i < 51; i++) {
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
      return Component.translatable("block.gardeningplanters.mega_planter_base");
   }

   public AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
      return new MegaPlanterMenu(id, inv, this, this.data);
   }
}
