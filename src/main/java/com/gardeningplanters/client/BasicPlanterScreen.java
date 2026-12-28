package com.gardeningplanters.client;

import com.gardeningplanters.blockentity.BasicPlanterBlockEntity;
import com.gardeningplanters.menu.BasicPlanterMenu;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import com.gardeningplanters.GardeningPlanters;
import net.minecraft.world.item.Items;

import java.util.List;
import java.util.Optional;

public class BasicPlanterScreen extends AbstractContainerScreen<BasicPlanterMenu> {

    private static final ItemStack GHOST_PLANT = new ItemStack(Items.WHEAT_SEEDS);
    private static final ItemStack GHOST_SOIL = new ItemStack(Items.DIRT);
    private static final ItemStack GHOST_TOOL = new ItemStack(Items.IRON_HOE);
    private static final ItemStack GHOST_UPGRADE_SPEED = new ItemStack(GardeningPlanters.SPEED_UPGRADE.get());
    private static final ItemStack GHOST_UPGRADE_YIELD = new ItemStack(GardeningPlanters.YIELD_UPGRADE.get());
    private static final ItemStack GHOST_UPGRADE_ENERGY = new ItemStack(GardeningPlanters.ENERGY_UPGRADE.get());
    private static final ItemStack GHOST_UPGRADE_UTILITY = new ItemStack(GardeningPlanters.VOID_UPGRADE.get());

    public BasicPlanterScreen(BasicPlanterMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title, 176, 184);
        this.inventoryLabelY = this.imageHeight - 94;
    }

    private static void drawVanillaGuiFrame(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        g.fill(x + 2, y + 2, x + w - 2, y + h - 2, 0xFFC6C6C6);
        g.fill(x + 2, y, x + w - 3, y + 1, 0xFF000000);
        g.fill(x + 3, y + h - 1, x + w - 2, y + h, 0xFF000000);
        g.fill(x, y + 2, x + 1, y + h - 3, 0xFF000000);
        g.fill(x + w - 1, y + 3, x + w, y + h - 2, 0xFF000000);
        g.fill(x + 1, y + 1, x + 2, y + 2, 0xFF000000);
        g.fill(x + w - 3, y + 1, x + w - 2, y + 2, 0xFF000000);
        g.fill(x + w - 2, y + 2, x + w - 1, y + 3, 0xFF000000);
        g.fill(x + 1, y + h - 3, x + 2, y + h - 2, 0xFF000000);
        g.fill(x + 2, y + h - 2, x + 3, y + h - 1, 0xFF000000);
        g.fill(x + w - 2, y + h - 2, x + w - 1, y + h - 1, 0xFF000000);
        g.fill(x + 2, y + 1, x + w - 3, y + 3, 0xFFFFFFFF);
        g.fill(x + 1, y + 2, x + 3, y + h - 3, 0xFFFFFFFF);
        g.fill(x + 3, y + h - 3, x + w - 2, y + h - 1, 0xFF555555);
        g.fill(x + w - 3, y + 3, x + w - 1, y + h - 2, 0xFF555555);
        g.fill(x + w - 3, y + 2, x + w - 2, y + 3, 0xFFC6C6C6);
        g.fill(x + 2, y + h - 3, x + 3, y + h - 2, 0xFFC6C6C6);
    }

    private static void drawVanillaSlot(GuiGraphicsExtractor g, int x, int y, int w, int h, int bg) {
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, bg);
        g.fill(x, y, x + w - 1, y + 1, 0xFF373737);
        g.fill(x, y + 1, x + 1, y + h - 1, 0xFF373737);
        g.fill(x + 1, y + h - 1, x + w, y + h, 0xFFFFFFFF);
        g.fill(x + w - 1, y + 1, x + w, y + h - 1, 0xFFFFFFFF);
        g.fill(x + w - 1, y, x + w, y + 1, 0xFF8B8B8B);
        g.fill(x, y + h - 1, x + 1, y + h, 0xFF8B8B8B);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(g, mouseX, mouseY, partialTick);
        int x = (this.width - this.imageWidth) / 2, y = (this.height - this.imageHeight) / 2;
        drawVanillaGuiFrame(g, x, y, imageWidth, imageHeight);
        for (int i = 0; i < this.menu.slots.size(); i++) {
            Slot slot = this.menu.slots.get(i);
            int sx = x + slot.x, sy = y + slot.y;
            ItemStack pl=menu.getSlot(0).getItem(),sl=menu.getSlot(1).getItem(),tl=menu.getSlot(2).getItem();
boolean warn=(i==1&&!pl.isEmpty()&&!sl.isEmpty()&&!BasicPlanterBlockEntity.isCompatibleSoil(pl,sl))||(i==2&&!pl.isEmpty()&&!tl.isEmpty()&&!BasicPlanterBlockEntity.isValidToolForPlant(tl,pl,sl));
drawVanillaSlot(g, sx - 1, sy - 1, 18, 18, warn ? 0xFFA82828 : 0xFF8B8B8B);
if(warn){g.fill(sx+11,sy,sx+16,sy+7,0xFFCC1818);g.fill(sx+13,sy+1,sx+14,sy+4,-1);g.fill(sx+13,sy+5,sx+14,sy+6,-1);}
            if (!slot.hasItem() && !getGhostItem(i).isEmpty()) {
                g.item(getGhostItem(i), sx, sy);
                g.fill(sx, sy, sx + 16, sy + 16, 0xA88B8B8B);
            }
        }
        drawVanillaSlot(g, x + 7, y + 17, 14, 54, 0xFF262626);
        int fp = Math.min(52, Math.max(0, (int) ((menu.getEnergy() / (float) menu.getMaxEnergy()) * 52)));
        if (fp > 0) {
            g.fill(x + 8, y + 70 - fp, x + 20, y + 70, 0xFFA31616);
            g.fill(x + 8, y + 70 - fp, x + 11, y + 70, 0xFFC92424);
            g.fill(x + 18, y + 70 - fp, x + 20, y + 70, 0xFF7A0D0D);
        }
        for (int i = 1; i < 8; i++) {
            int ny = y + 18 + (i * 52) / 8;
            int nw = (i % 2 == 0) ? 5 : 3;
            g.fill(x + 8, ny, x + 8 + nw, ny + 1, 0xAA141414);
        }
        int fw = Math.min(20, Math.max(0, (int) ((menu.getProgress() / (float) Math.max(1, menu.getMaxProgress())) * 20)));
        g.fill(x + 52, y + 43, x + 65, y + 47, 0xFF8B8B8B);
        for (int i = 0; i < 6; i++) g.fill(x + 65 + i, y + 39 + i, x + 66 + i, y + 51 - i, 0xFF8B8B8B);
        if (fw > 0) {
            g.enableScissor(x + 52, y + 39, x + 52 + fw, y + 51);
            g.fill(x + 52, y + 43, x + 65, y + 47, 0xFF3EBF49);
            for (int i = 0; i < 6; i++) g.fill(x + 65 + i, y + 39 + i, x + 66 + i, y + 51 - i, 0xFF3EBF49);
            g.disableScissor();
        }
    }

    private ItemStack getGhostItem(int slotIndex) {
        if (slotIndex == BasicPlanterBlockEntity.SLOT_PLANT) return GHOST_PLANT;
        if (slotIndex == BasicPlanterBlockEntity.SLOT_SOIL) return GHOST_SOIL;
        if (slotIndex == BasicPlanterBlockEntity.SLOT_TOOL) return GHOST_TOOL;
        if (slotIndex == BasicPlanterBlockEntity.SLOT_UPGRADE_START) return GHOST_UPGRADE_SPEED;
        if (slotIndex == BasicPlanterBlockEntity.SLOT_UPGRADE_START + 1) return GHOST_UPGRADE_YIELD;
        if (slotIndex == BasicPlanterBlockEntity.SLOT_UPGRADE_START + 2) return GHOST_UPGRADE_ENERGY;
        if (slotIndex == BasicPlanterBlockEntity.SLOT_UPGRADE_START + 3) return GHOST_UPGRADE_UTILITY;
        return ItemStack.EMPTY;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        this.extractTooltip(graphics, mouseX, mouseY);
if(this.hoveredSlot!=null&&this.hoveredSlot.hasItem()){ItemStack pl=menu.getSlot(0).getItem(),sl=menu.getSlot(1).getItem(),tl=menu.getSlot(2).getItem();
if(this.hoveredSlot.index==1&&!pl.isEmpty()&&!sl.isEmpty()&&!BasicPlanterBlockEntity.isCompatibleSoil(pl,sl))graphics.setTooltipForNextFrame(this.font,List.of(Component.translatable("gui.gardeningplanters.incompatible_soil").withStyle(ChatFormatting.RED,ChatFormatting.BOLD),Component.translatable("gui.gardeningplanters.incompatible_soil.detail",pl.getHoverName()).withStyle(ChatFormatting.RED)),Optional.empty(),mouseX,mouseY);
if(this.hoveredSlot.index==2&&!pl.isEmpty()&&!tl.isEmpty()&&!BasicPlanterBlockEntity.isValidToolForPlant(tl,pl,sl))graphics.setTooltipForNextFrame(this.font,List.of(Component.translatable("gui.gardeningplanters.incompatible_tool").withStyle(ChatFormatting.RED,ChatFormatting.BOLD),Component.translatable("gui.gardeningplanters.incompatible_tool.detail",pl.getHoverName()).withStyle(ChatFormatting.RED)),Optional.empty(),mouseX,mouseY);}

        if (isHovering(7, 17, 14, 54, mouseX, mouseY)) {
            graphics.setTooltipForNextFrame(this.font,
                    List.of(
                            Component.translatable("gui.gardeningplanters.energy", String.format("%,d", menu.getEnergy()), String.format("%,d", menu.getMaxEnergy())),
                            Component.translatable("gui.gardeningplanters.energy_usage", menu.getEnergyPerTick()).withStyle(ChatFormatting.RED)
                    ), Optional.empty(), mouseX, mouseY);
        }

        if (isHovering(52, 39, 20, 12, mouseX, mouseY)) {
            int pct = (int) ((menu.getProgress() / (float) Math.max(1, menu.getMaxProgress())) * 100);
            ItemStack plant = menu.getSlot(BasicPlanterBlockEntity.SLOT_PLANT).getItem();
            ItemStack soil = menu.getSlot(BasicPlanterBlockEntity.SLOT_SOIL).getItem();
            if (!plant.isEmpty() && !soil.isEmpty() && !BasicPlanterBlockEntity.isCompatibleSoil(plant, soil)) {
                graphics.setTooltipForNextFrame(this.font,
                        List.of(Component.translatable("gui.gardeningplanters.incompatible_soil").withStyle(ChatFormatting.RED)),
                        Optional.empty(), mouseX, mouseY);
            } else {
                graphics.setTooltipForNextFrame(this.font,
                        List.of(Component.translatable("gui.gardeningplanters.growth", pct)), Optional.empty(), mouseX, mouseY);
            }
        }

        // Empty-slot tooltips
        if (this.hoveredSlot != null && !this.hoveredSlot.hasItem()) {
            List<Component> hint = getEmptySlotTooltip(this.hoveredSlot.index);
            if (!hint.isEmpty()) {
                graphics.setTooltipForNextFrame(this.font, hint, Optional.empty(), mouseX, mouseY);
            }
        }
    }

    private List<Component> getEmptySlotTooltip(int index) {
        if (index == BasicPlanterBlockEntity.SLOT_PLANT) {
            return List.of(
                    Component.translatable("gui.gardeningplanters.slot.plant").withStyle(ChatFormatting.GREEN),
                    Component.translatable("gui.gardeningplanters.slot.plant.desc").withStyle(ChatFormatting.GRAY)
            );
        }
        if (index == BasicPlanterBlockEntity.SLOT_SOIL) {
            return List.of(
                    Component.translatable("gui.gardeningplanters.slot.soil").withStyle(ChatFormatting.GOLD),
                    Component.translatable("gui.gardeningplanters.slot.soil.desc").withStyle(ChatFormatting.GRAY)
            );
        }
        if (index == BasicPlanterBlockEntity.SLOT_TOOL) {
            return List.of(
                    Component.translatable("gui.gardeningplanters.slot.tool").withStyle(ChatFormatting.AQUA),
                    Component.translatable("gui.gardeningplanters.slot.tool.desc").withStyle(ChatFormatting.GRAY)
            );
        }
        if (index >= BasicPlanterBlockEntity.SLOT_OUTPUT_START
                && index < BasicPlanterBlockEntity.SLOT_OUTPUT_START + BasicPlanterBlockEntity.SLOT_OUTPUT_COUNT) {
            return List.of(
                    Component.translatable("gui.gardeningplanters.slot.output").withStyle(ChatFormatting.YELLOW),
                    Component.translatable("gui.gardeningplanters.slot.output.desc").withStyle(ChatFormatting.GRAY)
            );
        }
        if (index == BasicPlanterBlockEntity.SLOT_UPGRADE_START) {
            return List.of(Component.translatable("gui.gardeningplanters.slot.upgrade.speed").withStyle(ChatFormatting.AQUA),
                    Component.translatable("gui.gardeningplanters.slot.upgrade.speed.desc").withStyle(ChatFormatting.GRAY));
        }
        if (index == BasicPlanterBlockEntity.SLOT_UPGRADE_START + 1) {
            return List.of(Component.translatable("gui.gardeningplanters.slot.upgrade.yield").withStyle(ChatFormatting.GOLD),
                    Component.translatable("gui.gardeningplanters.slot.upgrade.yield.desc").withStyle(ChatFormatting.GRAY));
        }
        if (index == BasicPlanterBlockEntity.SLOT_UPGRADE_START + 2) {
            return List.of(Component.translatable("gui.gardeningplanters.slot.upgrade.energy").withStyle(ChatFormatting.GREEN),
                    Component.translatable("gui.gardeningplanters.slot.upgrade.energy.desc").withStyle(ChatFormatting.GRAY));
        }
        if (index == BasicPlanterBlockEntity.SLOT_UPGRADE_START + 3) {
            return List.of(Component.translatable("gui.gardeningplanters.slot.upgrade.utility").withStyle(ChatFormatting.LIGHT_PURPLE),
                    Component.translatable("gui.gardeningplanters.slot.upgrade.utility.desc").withStyle(ChatFormatting.GRAY));
        }
        return List.of();
    }
}
