package com.gardeningplanters.client;

import com.gardeningplanters.GardeningPlanters;
import com.gardeningplanters.blockentity.BasicPlanterBlockEntity;
import com.gardeningplanters.blockentity.MegaPlanterBlockEntity;
import com.gardeningplanters.menu.MegaPlanterMenu;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;
import java.util.Optional;

public class MegaPlanterScreen extends AbstractContainerScreen<MegaPlanterMenu> {

    private static final ItemStack GHOST_PLANT = new ItemStack(Items.WHEAT_SEEDS);
    private static final ItemStack GHOST_SOIL = new ItemStack(Items.DIRT);
    private static final ItemStack GHOST_TOOL = new ItemStack(Items.IRON_HOE);
    private static final ItemStack GHOST_UPGRADE_SPEED = new ItemStack(GardeningPlanters.SPEED_UPGRADE.get());
    private static final ItemStack GHOST_UPGRADE_YIELD = new ItemStack(GardeningPlanters.YIELD_UPGRADE.get());
    private static final ItemStack GHOST_UPGRADE_ENERGY = new ItemStack(GardeningPlanters.ENERGY_UPGRADE.get());
    private static final ItemStack GHOST_UPGRADE_UTILITY = new ItemStack(GardeningPlanters.VOID_UPGRADE.get());

    public MegaPlanterScreen(MegaPlanterMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title, 256, 212);
        this.inventoryLabelX = 54;
        this.inventoryLabelY = 119;
    }

    private static void drawVanillaGuiFrame(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        g.fill(x + 2, y + 2, x + w - 2, y + h - 2, 0xFFC6C6C6);
        g.fill(x + 2, y, x + w - 3, y + 1, 0xFF000000);
        g.fill(x + 3, y + h - 1, x + w - 2, y + h, 0xFF000000);
        g.fill(x, y + 2, x + 1, y + h - 3, 0xFF000000);
        g.fill(x + w - 1, y + 3, x + w, y + h - 2, 0xFF000000);
        g.fill(x + 2, y + 1, x + w - 3, y + 3, 0xFFFFFFFF);
        g.fill(x + 1, y + 2, x + 3, y + h - 3, 0xFFFFFFFF);
        g.fill(x + 3, y + h - 3, x + w - 2, y + h - 1, 0xFF555555);
        g.fill(x + w - 3, y + 3, x + w - 1, y + h - 2, 0xFF555555);
    }

    private static void drawVanillaSlot(GuiGraphicsExtractor g, int x, int y, int w, int h, int bg) {
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, bg);
        g.fill(x, y, x + w - 1, y + 1, 0xFF373737);
        g.fill(x, y + 1, x + 1, y + h - 1, 0xFF373737);
        g.fill(x + 1, y + h - 1, x + w, y + h, 0xFFFFFFFF);
        g.fill(x + w - 1, y + 1, x + w, y + h - 1, 0xFFFFFFFF);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(g, mouseX, mouseY, partialTick);
        int x = (this.width - this.imageWidth) / 2, y = (this.height - this.imageHeight) / 2;
        drawVanillaGuiFrame(g, x, y, imageWidth, imageHeight);

        for (int i = 0; i < this.menu.slots.size(); i++) {
            Slot slot = this.menu.slots.get(i);
            int sx = x + slot.x, sy = y + slot.y;
            ItemStack sl=menu.getSlot(27).getItem(),tl=menu.getSlot(28).getItem();int cs=slot.getContainerSlot();boolean warn=false;
if(i<51){if(cs==27&&!sl.isEmpty()){for(int k=0;k<27;k++)if(menu.getSlot(k).hasItem()&&!BasicPlanterBlockEntity.isCompatibleSoil(menu.getSlot(k).getItem(),sl))warn=true;}
else if(cs==28&&!tl.isEmpty()){for(int k=0;k<27;k++)if(menu.getSlot(k).hasItem()&&!BasicPlanterBlockEntity.isValidToolForPlant(tl,menu.getSlot(k).getItem(),sl))warn=true;}
else if(cs>=0&&cs<27&&slot.hasItem()){ItemStack pl=slot.getItem();warn=(!sl.isEmpty()&&!BasicPlanterBlockEntity.isCompatibleSoil(pl,sl))||(!tl.isEmpty()&&!BasicPlanterBlockEntity.isValidToolForPlant(tl,pl,sl));}}
drawVanillaSlot(g, sx - 1, sy - 1, 18, 18, warn ? 0xFFA82828 : 0xFF8B8B8B);
if(warn){g.fill(sx+11,sy,sx+16,sy+7,0xFFCC1818);g.fill(sx+13,sy+1,sx+14,sy+4,-1);g.fill(sx+13,sy+5,sx+14,sy+6,-1);}
            ItemStack ghost = i < MegaPlanterBlockEntity.TOTAL_SLOTS ? getGhostItem(slot.getContainerSlot()) : ItemStack.EMPTY;
            if (!slot.hasItem() && !ghost.isEmpty()) {
                g.item(ghost, sx, sy);
                g.fill(sx, sy, sx + 16, sy + 16, 0xA88B8B8B);
            }
            if (i < MegaPlanterBlockEntity.SEED_SLOTS && slot.hasItem()) {
                int prog = menu.getSeedProgress(i);
                int bar = Math.min(16, Math.max(0, (int) ((prog / (float) menu.getMaxProgress()) * 16)));
                if (bar > 0) g.fill(sx, sy + 15, sx + bar, sy + 16, 0xFF3EBF49);
            }
        }

        drawVanillaSlot(g, x + 8, y + 17, 14, 98, 0xFF262626);
        int fp = Math.min(96, Math.max(0, (int) ((menu.getEnergy() / (float) menu.getMaxEnergy()) * 96)));
        if (fp > 0) {
            g.fill(x + 9, y + 114 - fp, x + 21, y + 114, 0xFFA31616);
            g.fill(x + 9, y + 114 - fp, x + 12, y + 114, 0xFFC92424);
        }
    }

    private ItemStack getGhostItem(int slotIndex) {
        if (slotIndex >= 0 && slotIndex < MegaPlanterBlockEntity.SEED_SLOTS) return GHOST_PLANT;
        if (slotIndex == MegaPlanterBlockEntity.SLOT_SOIL) return GHOST_SOIL;
        if (slotIndex == MegaPlanterBlockEntity.SLOT_TOOL) return GHOST_TOOL;
        if (slotIndex == MegaPlanterBlockEntity.SLOT_UPGRADE_START) return GHOST_UPGRADE_SPEED;
        if (slotIndex == MegaPlanterBlockEntity.SLOT_UPGRADE_START + 1) return GHOST_UPGRADE_YIELD;
        if (slotIndex == MegaPlanterBlockEntity.SLOT_UPGRADE_START + 2) return GHOST_UPGRADE_ENERGY;
        if (slotIndex == MegaPlanterBlockEntity.SLOT_UTILITY_UPGRADE) return GHOST_UPGRADE_UTILITY;
        return ItemStack.EMPTY;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        this.extractTooltip(graphics, mouseX, mouseY);
if(this.hoveredSlot!=null&&this.hoveredSlot.hasItem()&&this.hoveredSlot.index<51){int cs=this.hoveredSlot.getContainerSlot();ItemStack sl=menu.getSlot(27).getItem(),tl=menu.getSlot(28).getItem();
if(cs==27&&!sl.isEmpty()){for(int k=0;k<27;k++)if(menu.getSlot(k).hasItem()&&!BasicPlanterBlockEntity.isCompatibleSoil(menu.getSlot(k).getItem(),sl)){graphics.setTooltipForNextFrame(this.font,List.of(Component.translatable("gui.gardeningplanters.incompatible_soil").withStyle(ChatFormatting.RED,ChatFormatting.BOLD),Component.translatable("gui.gardeningplanters.incompatible_soil.detail",menu.getSlot(k).getItem().getHoverName()).withStyle(ChatFormatting.RED)),Optional.empty(),mouseX,mouseY);break;}}
else if(cs==28&&!tl.isEmpty()){for(int k=0;k<27;k++)if(menu.getSlot(k).hasItem()&&!BasicPlanterBlockEntity.isValidToolForPlant(tl,menu.getSlot(k).getItem(),sl)){graphics.setTooltipForNextFrame(this.font,List.of(Component.translatable("gui.gardeningplanters.incompatible_tool").withStyle(ChatFormatting.RED,ChatFormatting.BOLD),Component.translatable("gui.gardeningplanters.incompatible_tool.detail",menu.getSlot(k).getItem().getHoverName()).withStyle(ChatFormatting.RED)),Optional.empty(),mouseX,mouseY);break;}}
else if(cs>=0&&cs<27){ItemStack pl=this.hoveredSlot.getItem();if(!sl.isEmpty()&&!BasicPlanterBlockEntity.isCompatibleSoil(pl,sl))graphics.setTooltipForNextFrame(this.font,List.of(Component.translatable("gui.gardeningplanters.incompatible_soil").withStyle(ChatFormatting.RED,ChatFormatting.BOLD),Component.translatable("gui.gardeningplanters.incompatible_soil.detail",pl.getHoverName()).withStyle(ChatFormatting.RED)),Optional.empty(),mouseX,mouseY);else if(!tl.isEmpty()&&!BasicPlanterBlockEntity.isValidToolForPlant(tl,pl,sl))graphics.setTooltipForNextFrame(this.font,List.of(Component.translatable("gui.gardeningplanters.incompatible_tool").withStyle(ChatFormatting.RED,ChatFormatting.BOLD),Component.translatable("gui.gardeningplanters.incompatible_tool.detail",pl.getHoverName()).withStyle(ChatFormatting.RED)),Optional.empty(),mouseX,mouseY);}}

        if (isHovering(8, 17, 14, 98, mouseX, mouseY)) {
            graphics.setTooltipForNextFrame(this.font,
                    List.of(
                            Component.translatable("gui.gardeningplanters.energy", String.format("%,d", menu.getEnergy()), String.format("%,d", menu.getMaxEnergy())),
                            Component.translatable("gui.gardeningplanters.mega_energy_usage", menu.getEnergyPerTick()).withStyle(ChatFormatting.RED)
                    ), Optional.empty(), mouseX, mouseY);
        }
    }
}
