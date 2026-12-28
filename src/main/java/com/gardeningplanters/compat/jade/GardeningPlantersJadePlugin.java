package com.gardeningplanters.compat.jade;

import com.gardeningplanters.GardeningPlanters;
import com.gardeningplanters.block.BasicPlanterBlock;
import com.gardeningplanters.block.MegaPlanterBlock;
import com.gardeningplanters.block.MegaPlanterGlassBlock;
import com.gardeningplanters.blockentity.BasicPlanterBlockEntity;
import com.gardeningplanters.blockentity.MegaPlanterBlockEntity;
import com.gardeningplanters.item.PlanterUpgradeItem;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.item.ItemStack;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.IServerDataProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.JadeIds;
import snownee.jade.api.ui.Element;
import snownee.jade.api.ui.JadeUI;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaCommonRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;
import snownee.jade.api.config.IPluginConfig;

@WailaPlugin
public class GardeningPlantersJadePlugin implements IWailaPlugin {

    public static final Identifier PLANTER_OVERLAY_UID =
            Identifier.fromNamespaceAndPath(GardeningPlanters.MODID, "planter_overlay");
    public static final Identifier MEGA_PLANTER_OVERLAY_UID =
            Identifier.fromNamespaceAndPath(GardeningPlanters.MODID, "mega_planter_overlay");

    @Override
    public void register(IWailaCommonRegistration registration) {
        registration.registerBlockDataProvider(PlanterDataProvider.INSTANCE, BasicPlanterBlockEntity.class);
        registration.registerBlockDataProvider(MegaPlanterDataProvider.INSTANCE, MegaPlanterBlockEntity.class);
        registration.registerBlockDataProvider(MegaPlanterDataProvider.INSTANCE, MegaPlanterGlassBlock.class);
    }

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerBlockComponent(PlanterComponentProvider.INSTANCE, BasicPlanterBlock.class);
        registration.registerBlockComponent(MegaPlanterComponentProvider.INSTANCE, MegaPlanterBlock.class);
        registration.registerBlockComponent(MegaPlanterComponentProvider.INSTANCE, MegaPlanterGlassBlock.class);
        registration.registerBlockIcon(MegaPlanterComponentProvider.INSTANCE, MegaPlanterBlock.class);
        registration.registerBlockIcon(MegaPlanterComponentProvider.INSTANCE, MegaPlanterGlassBlock.class);

        registration.addRayTraceCallback((hitResult, accessor, originalAccessor) -> {
            if (accessor instanceof BlockAccessor ba) {
                MegaPlanterBlockEntity part = ba.getBlockEntity() instanceof MegaPlanterBlockEntity be ? be
                        : (ba.getLevel().getBlockEntity(ba.getPosition().below()) instanceof MegaPlanterBlockEntity b ? b : null);
                if (part != null && part.isFormed()) {
                    BlockPos ctrlPos = part.getControllerPos() != null ? part.getControllerPos() : part.getBlockPos();
                    if (ba.getLevel().getBlockEntity(ctrlPos) instanceof MegaPlanterBlockEntity ctrl) {
                        BlockHitResult origHit = ba.getHitResult();
                        BlockHitResult ctrlHit = new BlockHitResult(origHit.getLocation(), origHit.getDirection(), ctrlPos, origHit.isInside());
                        return registration.blockAccessor()
                                .from(ba)
                                .hit(ctrlHit)
                                .blockState(ctrl.getBlockState())
                                .blockEntity(ctrl)
                                .serversideRep(new ItemStack(GardeningPlanters.MEGA_PLANTER_BASE_ITEM.get()))
                                .build();
                    }
                }
            }
            return accessor;
        });

        registration.addTooltipCollectedCallback((tooltip, accessor) -> {
            if (accessor instanceof BlockAccessor ba && ba.getBlockEntity() instanceof MegaPlanterBlockEntity ctrl && ctrl.isFormed()) {
                tooltip.getTooltip().replace(JadeIds.CORE_OBJECT_NAME, Component.translatable("jade.gardeningplanters.mega_title").withStyle(ChatFormatting.WHITE));
                tooltip.getTooltip().remove(JadeIds.UNIVERSAL_ENERGY_STORAGE);
                tooltip.getTooltip().remove(JadeIds.UNIVERSAL_ITEM_STORAGE);
            }
        });
    }

    public enum PlanterDataProvider implements IServerDataProvider<BlockAccessor> {
        INSTANCE;

        @Override
        public Identifier getUid() { return PLANTER_OVERLAY_UID; }

        @Override
        public void appendServerData(CompoundTag tag, BlockAccessor accessor) {
            if (!(accessor.getBlockEntity() instanceof BasicPlanterBlockEntity planter)) return;

            tag.putInt("rf", planter.getEnergyStorage().getAmountAsInt());
            tag.putInt("maxRf", planter.getTier().getMaxEnergy());
            tag.putInt("rate", planter.getEffectiveEnergyPerTick());
            tag.putInt("prog", planter.getContainerData().get(2));
            tag.putInt("maxProg", planter.getContainerData().get(3));

            var inv = planter.getInventory();
            ItemStack plant = inv.getAmountAsInt(BasicPlanterBlockEntity.SLOT_PLANT) > 0
                    ? inv.getResource(BasicPlanterBlockEntity.SLOT_PLANT).toStack(1) : ItemStack.EMPTY;
            ItemStack soil = inv.getAmountAsInt(BasicPlanterBlockEntity.SLOT_SOIL) > 0
                    ? inv.getResource(BasicPlanterBlockEntity.SLOT_SOIL).toStack(1) : ItemStack.EMPTY;
            ItemStack tool = inv.getAmountAsInt(BasicPlanterBlockEntity.SLOT_TOOL) > 0
                    ? inv.getResource(BasicPlanterBlockEntity.SLOT_TOOL).toStack(1) : ItemStack.EMPTY;

            tag.putString("plant", plant.isEmpty() ? "" : plant.getHoverName().getString());
            tag.putString("soil", soil.isEmpty() ? "" : soil.getHoverName().getString());
            tag.putString("tool", tool.isEmpty() ? "" : tool.getHoverName().getString());

            tag.putInt("uSpeed", planter.countUpgrades(PlanterUpgradeItem.Type.SPEED));
            tag.putInt("uYield", planter.countUpgrades(PlanterUpgradeItem.Type.YIELD));
            tag.putInt("uEnergy", planter.countUpgrades(PlanterUpgradeItem.Type.ENERGY));
        }
    }

    public enum PlanterComponentProvider implements IBlockComponentProvider {
        INSTANCE;

        @Override
        public Identifier getUid() { return PLANTER_OVERLAY_UID; }

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            CompoundTag tag = accessor.getServerData();
            int maxRf = tag.getIntOr("maxRf", 0);
            if (maxRf <= 0) return;

            int rf = tag.getIntOr("rf", 0);
            int rate = tag.getIntOr("rate", 0);
            int prog = tag.getIntOr("prog", 0);
            int maxProg = tag.getIntOr("maxProg", 1600);
            String plant = tag.getStringOr("plant", "");
            String soil = tag.getStringOr("soil", "");
            String tool = tag.getStringOr("tool", "");

            tooltip.add(Component.translatable("jade.gardeningplanters.energy", String.format("%,d", rf), String.format("%,d", maxRf), rate)
                    .withStyle(ChatFormatting.RED));

            if (!plant.isEmpty()) {
                tooltip.add(soil.isEmpty() ? Component.translatable("jade.gardeningplanters.crop", plant) : Component.translatable("jade.gardeningplanters.crop_soil", plant, soil)
                        .withStyle(ChatFormatting.GREEN));
            } else {
                tooltip.add(Component.translatable("jade.gardeningplanters.crop_empty").withStyle(ChatFormatting.GRAY));
            }

            if (tool.isEmpty()) {
                tooltip.add(Component.translatable("jade.gardeningplanters.missing_tool").withStyle(ChatFormatting.YELLOW));
            }

            if (prog > 0 && maxProg > 0) {
                int pct = Math.min(100, (prog * 100) / maxProg);
                tooltip.add(Component.translatable("jade.gardeningplanters.growth", pct).withStyle(ChatFormatting.AQUA));
            } else if (!plant.isEmpty() && !soil.isEmpty() && !tool.isEmpty() && rf < rate) {
                tooltip.add(Component.translatable("jade.gardeningplanters.no_power").withStyle(ChatFormatting.RED));
            }

            int uSpeed = tag.getIntOr("uSpeed", 0);
            int uYield = tag.getIntOr("uYield", 0);
            int uEnergy = tag.getIntOr("uEnergy", 0);
            if (uSpeed > 0 || uYield > 0 || uEnergy > 0) {
                tooltip.add(Component.translatable("jade.gardeningplanters.upgrades", uSpeed, uYield, uEnergy)
                        .withStyle(ChatFormatting.LIGHT_PURPLE));
            }
        }
    }

    public enum MegaPlanterDataProvider implements IServerDataProvider<BlockAccessor> {
        INSTANCE;

        @Override
        public Identifier getUid() { return MEGA_PLANTER_OVERLAY_UID; }

        @Override
        public void appendServerData(CompoundTag tag, BlockAccessor accessor) {
            MegaPlanterBlockEntity part = accessor.getBlockEntity() instanceof MegaPlanterBlockEntity be ? be
                    : (accessor.getLevel().getBlockEntity(accessor.getPosition().below()) instanceof MegaPlanterBlockEntity b ? b : null);
            if (part == null) return;

            MegaPlanterBlockEntity ctrl = part.findOrValidateController();
            if (ctrl == null || !ctrl.isFormed()) {
                tag.putBoolean("formed", false);
                return;
            }

            tag.putBoolean("formed", true);
            tag.putInt("rf", ctrl.getEnergyStorage().getAmountAsInt());
            tag.putInt("maxRf", MegaPlanterBlockEntity.getConfiguredMaxEnergy());
            tag.putInt("rate", ctrl.getEffectiveEnergyPerTick());

            var inv = ctrl.getInventory();
            ItemStack soil = inv.getAmountAsInt(MegaPlanterBlockEntity.SLOT_SOIL) > 0 ? inv.getResource(MegaPlanterBlockEntity.SLOT_SOIL).toStack(1) : ItemStack.EMPTY;
            ItemStack tool = inv.getAmountAsInt(MegaPlanterBlockEntity.SLOT_TOOL) > 0 ? inv.getResource(MegaPlanterBlockEntity.SLOT_TOOL).toStack(1) : ItemStack.EMPTY;

            int activeSeeds = 0;
            float totalRatio = 0f;
            for (int i = 0; i < MegaPlanterBlockEntity.getConfiguredCropCapacity(); i++) {
                if (inv.getAmountAsInt(i) > 0) { activeSeeds++; totalRatio += ctrl.getSeedGrowthRatio(i); }
            }

            tag.putInt("activeSeeds", activeSeeds);
            tag.putInt("avgPct", activeSeeds > 0 ? Math.min(100, Math.round((totalRatio / activeSeeds) * 100f)) : 0);
            tag.putString("soil", soil.isEmpty() ? "" : soil.getHoverName().getString());
            tag.putString("tool", tool.isEmpty() ? "" : tool.getHoverName().getString());
            tag.putInt("uSpeed", ctrl.countUpgrades(PlanterUpgradeItem.Type.SPEED));
            tag.putInt("uYield", ctrl.countUpgrades(PlanterUpgradeItem.Type.YIELD));
            tag.putInt("uEnergy", ctrl.countUpgrades(PlanterUpgradeItem.Type.ENERGY));
        }
    }

    public enum MegaPlanterComponentProvider implements IBlockComponentProvider {
        INSTANCE;

        @Override
        public Identifier getUid() { return MEGA_PLANTER_OVERLAY_UID; }

        @Override
        public Element getIcon(BlockAccessor accessor, IPluginConfig config, Element currentIcon) {
            if (accessor.getServerData().getBooleanOr("formed", false)) {
                return JadeUI.item(new ItemStack(GardeningPlanters.MEGA_PLANTER_BASE_ITEM.get()));
            }
            return currentIcon;
        }

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            CompoundTag tag = accessor.getServerData();
            if (!tag.getBooleanOr("formed", false)) {
                tooltip.add(Component.translatable("jade.gardeningplanters.mega_unformed").withStyle(ChatFormatting.RED));
                return;
            }

            tooltip.replace(JadeIds.CORE_OBJECT_NAME, Component.translatable("jade.gardeningplanters.mega_title").withStyle(ChatFormatting.WHITE));
            tooltip.remove(JadeIds.UNIVERSAL_ENERGY_STORAGE);
            tooltip.remove(JadeIds.UNIVERSAL_ITEM_STORAGE);

            int rf = tag.getIntOr("rf", 0);
            int maxRf = tag.getIntOr("maxRf", MegaPlanterBlockEntity.getConfiguredMaxEnergy());
            int rate = tag.getIntOr("rate", 0);
            int activeSeeds = tag.getIntOr("activeSeeds", 0);
            int avgPct = tag.getIntOr("avgPct", 0);
            String soil = tag.getStringOr("soil", "");
            String tool = tag.getStringOr("tool", "");

            tooltip.add(Component.translatable("jade.gardeningplanters.mega_formed").withStyle(ChatFormatting.AQUA));
            tooltip.add(Component.translatable("jade.gardeningplanters.energy", String.format("%,d", rf), String.format("%,d", maxRf), rate).withStyle(ChatFormatting.RED));

            if (activeSeeds > 0) {
                tooltip.add((soil.isEmpty()
                        ? Component.translatable("jade.gardeningplanters.mega_crops", activeSeeds, MegaPlanterBlockEntity.getConfiguredCropCapacity())
                        : Component.translatable("jade.gardeningplanters.mega_crops_soil", activeSeeds, MegaPlanterBlockEntity.getConfiguredCropCapacity(), soil)).withStyle(ChatFormatting.GREEN));
                tooltip.add(Component.translatable("jade.gardeningplanters.mega_avg_growth", avgPct).withStyle(ChatFormatting.AQUA));
            } else {
                tooltip.add(Component.translatable("jade.gardeningplanters.crop_empty").withStyle(ChatFormatting.GRAY));
            }

            if (tool.isEmpty()) tooltip.add(Component.translatable("jade.gardeningplanters.missing_tool").withStyle(ChatFormatting.YELLOW));

            int uSpeed = tag.getIntOr("uSpeed", 0), uYield = tag.getIntOr("uYield", 0), uEnergy = tag.getIntOr("uEnergy", 0);
            if (uSpeed > 0 || uYield > 0 || uEnergy > 0) {
                tooltip.add(Component.translatable("jade.gardeningplanters.upgrades", uSpeed, uYield, uEnergy).withStyle(ChatFormatting.LIGHT_PURPLE));
            }
        }
    }
}
