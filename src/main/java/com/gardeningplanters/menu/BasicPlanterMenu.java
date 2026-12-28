package com.gardeningplanters.menu;

import com.gardeningplanters.GardeningPlanters;
import com.gardeningplanters.block.BasicPlanterBlock;
import com.gardeningplanters.blockentity.BasicPlanterBlockEntity;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.transfer.item.ItemStacksResourceHandler;
import net.neoforged.neoforge.transfer.item.ResourceHandlerSlot;

public class BasicPlanterMenu extends AbstractContainerMenu {
    private final BasicPlanterBlockEntity blockEntity;
    private final ContainerData data;

    public BasicPlanterMenu(int containerId, Inventory playerInventory, FriendlyByteBuf extraData) {
        this(containerId, playerInventory, playerInventory.player.level().getBlockEntity(extraData.readBlockPos()), new SimpleContainerData(5));
    }

    public BasicPlanterMenu(int containerId, Inventory playerInventory, BlockEntity entity, ContainerData data) {
        super(GardeningPlanters.BASIC_PLANTER_MENU.get(), containerId);
        this.blockEntity = (BasicPlanterBlockEntity) entity;
        this.data = data;

        ItemStacksResourceHandler handler = this.blockEntity.getInventory();

        // Slot 0: Plant | Slot 1: Soil | Slot 2: Tool
        this.addSlot(new ResourceHandlerSlot(handler, handler::set, BasicPlanterBlockEntity.SLOT_PLANT, 29, 18));
        this.addSlot(new ResourceHandlerSlot(handler, handler::set, BasicPlanterBlockEntity.SLOT_SOIL, 29, 36));
        this.addSlot(new ResourceHandlerSlot(handler, handler::set, BasicPlanterBlockEntity.SLOT_TOOL, 29, 54));

        // Slots 3..10: 2x4 Output Grid
        for (int row = 0; row < 2; row++) {
            for (int col = 0; col < 4; col++) {
                int index = BasicPlanterBlockEntity.SLOT_OUTPUT_START + row * 4 + col;
                this.addSlot(new ResourceHandlerSlot(handler, handler::set, index, 78 + col * 18, 27 + row * 18) {
                    @Override public boolean mayPlace(ItemStack stack) { return false; }
                });
            }
        }

        // Slots 11..13: 3x Upgrade Slots
        for (int i = 0; i < BasicPlanterBlockEntity.SLOT_UPGRADE_COUNT; i++) {
            this.addSlot(new ResourceHandlerSlot(handler, handler::set, BasicPlanterBlockEntity.SLOT_UPGRADE_START + i, 78 + i * 18, 67));
        }

        // Player Inventory & Hotbar
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, 102 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(playerInventory, col, 8 + col * 18, 160));
        }

        addDataSlots(data);
    }

    public int getEnergy() { return data.get(0); }
    public int getMaxEnergy() { return Math.max(1, data.get(1)); }
    public int getProgress() { return data.get(2); }
    public int getMaxProgress() { return data.get(3); }
    public int getEnergyPerTick() { return data.get(4); }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack itemstack = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (slot != null && slot.hasItem()) {
            ItemStack rawStack = slot.getItem();
            itemstack = rawStack.copy();
            int machineSlots = BasicPlanterBlockEntity.TOTAL_SLOTS;

            if (index < machineSlots) {
                if (!this.moveItemStackTo(rawStack, machineSlots, this.slots.size(), true)) return ItemStack.EMPTY;
            } else {
                if (BasicPlanterBlockEntity.isValidPlant(rawStack)) {
                    if (!this.moveItemStackTo(rawStack, 0, 1, false)) return ItemStack.EMPTY;
                } else if (BasicPlanterBlockEntity.isValidSoil(rawStack)) {
                    if (!this.moveItemStackTo(rawStack, 1, 2, false)) return ItemStack.EMPTY;
                } else if (BasicPlanterBlockEntity.isValidTool(rawStack)) {
                    if (!this.moveItemStackTo(rawStack, 2, 3, false)) return ItemStack.EMPTY;
                } else {
                    if (!this.moveItemStackTo(rawStack, 11, 15, false)) return ItemStack.EMPTY;
                }
            }

            if (rawStack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
            else slot.setChanged();
        }
        return itemstack;
    }

    @Override
    public boolean stillValid(Player player) {
        return blockEntity.getLevel() != null
                && blockEntity.getLevel().getBlockState(blockEntity.getBlockPos()).getBlock() instanceof BasicPlanterBlock
                && player.distanceToSqr(blockEntity.getBlockPos().getX() + 0.5, blockEntity.getBlockPos().getY() + 0.5, blockEntity.getBlockPos().getZ() + 0.5) <= 64.0;
    }
}
