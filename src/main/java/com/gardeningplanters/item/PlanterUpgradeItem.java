package com.gardeningplanters.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

import java.util.function.Consumer;

public class PlanterUpgradeItem extends Item {
    public enum Type {
        SPEED("tooltip.gardeningplanters.upgrade.speed", ChatFormatting.AQUA, 8),
        YIELD("tooltip.gardeningplanters.upgrade.yield", ChatFormatting.GOLD, 8),
        ENERGY("tooltip.gardeningplanters.upgrade.energy", ChatFormatting.GREEN, 8),
        VOID("tooltip.gardeningplanters.upgrade.void", ChatFormatting.DARK_PURPLE, 1),
        SILK("tooltip.gardeningplanters.upgrade.silk", ChatFormatting.LIGHT_PURPLE, 1);

        public final String description;
        public final ChatFormatting color;
        public final int maxStack;

        Type(String description, ChatFormatting color, int maxStack) {
            this.description = description;
            this.color = color;
            this.maxStack = maxStack;
        }

        public boolean isUtility() {
            return this == VOID || this == SILK;
        }
    }

    private final Type upgradeType;

    public PlanterUpgradeItem(Properties properties, Type upgradeType) {
        super(properties.stacksTo(upgradeType.maxStack));
        this.upgradeType = upgradeType;
    }

    public Type getUpgradeType() {
        return upgradeType;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                Consumer<Component> tooltipAdder, TooltipFlag flag) {
        tooltipAdder.accept(Component.translatable(upgradeType.description).withStyle(upgradeType.color));
        String installKey = upgradeType.maxStack == 1 ? "tooltip.gardeningplanters.upgrade.install_single" : "tooltip.gardeningplanters.upgrade.install";
        tooltipAdder.accept(Component.translatable(installKey).withStyle(ChatFormatting.GRAY));
    }
}
