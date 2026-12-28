package com.gardeningplanters.item;

import com.gardeningplanters.block.BasicPlanterBlock;
import com.gardeningplanters.block.PlanterTier;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.block.Block;

import java.util.function.Consumer;

public class PlanterBlockItem extends BlockItem {
    public PlanterBlockItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                Consumer<Component> tooltipAdder, TooltipFlag flag) {
        if (getBlock() instanceof BasicPlanterBlock bp) {
            PlanterTier tier = bp.getTier();
            tooltipAdder.accept(Component.translatable("tooltip.gardeningplanters.planter.speed", String.format("%.2f", tier.getSpeedMultiplier())).withStyle(ChatFormatting.AQUA));
            tooltipAdder.accept(Component.translatable("tooltip.gardeningplanters.planter.energy", String.format("%,d", tier.getMaxEnergy()), tier.getBaseEnergyPerTick()).withStyle(ChatFormatting.RED));
            if (bp.isHopping()) {
                tooltipAdder.accept(Component.translatable("tooltip.gardeningplanters.planter.hopping").withStyle(ChatFormatting.GOLD));
            }
        }
    }
}
