package com.gardeningplanters.menu;

import com.gardeningplanters.GardeningPlanters;
import com.gardeningplanters.block.MegaPlanterBlock;
import com.gardeningplanters.blockentity.BasicPlanterBlockEntity;
import com.gardeningplanters.blockentity.MegaPlanterBlockEntity;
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

public class MegaPlanterMenu extends AbstractContainerMenu {
    private final MegaPlanterBlockEntity blockEntity;
    private final ContainerData data;

    public MegaPlanterMenu(int containerId, Inventory playerInventory, FriendlyByteBuf extraData) {
        this(containerId, playerInventory, playerInventory.player.level().getBlockEntity(extraData.readBlockPos()), new SimpleContainerData(4 + MegaPlanterBlockEntity.SEED_SLOTS));
    }

    public MegaPlanterMenu(int containerId, Inventory playerInventory, BlockEntity entity, ContainerData data) {
        super(GardeningPlanters.MEGA_PLANTER_MENU.get(), containerId);
        this.blockEntity = (MegaPlanterBlockEntity) entity;
        this.data = data;

        ItemStacksResourceHandler handler = this.blockEntity.getInventory();

        // Slots 0..26: 3x9 Seed Grid (shifted right to x=54..198)
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                int idx = row * 9 + col;
                this.addSlot(new ResourceHandlerSlot(handler, handler::set, idx, 54 + col * 18, 18 + row * 18));
            }
        }

        // Slot 27: Soil | Slot 28: Tool (placed on the left of the seed grid at x=30)
        this.addSlot(new ResourceHandlerSlot(handler, handler::set, MegaPlanterBlockEntity.SLOT_SOIL, 30, 18));
        this.addSlot(new ResourceHandlerSlot(handler, handler::set, MegaPlanterBlockEntity.SLOT_TOOL, 30, 36));

        // Slots 29..31 + Utility Upgrade: 4 Upgrade Slots (on the right at x=224)
        for (int i = 0; i < 3; i++) {
            this.addSlot(new ResourceHandlerSlot(handler, handler::set, MegaPlanterBlockEntity.SLOT_UPGRADE_START + i, 224, 18 + i * 18));
        }
        this.addSlot(new ResourceHandlerSlot(handler, handler::set, MegaPlanterBlockEntity.SLOT_UTILITY_UPGRADE, 224, 72));

        // Slots 32..49: 2x9 Output Buffer Grid
        for (int row = 0; row < 2; row++) {
            for (int col = 0; col < 9; col++) {
                int idx = MegaPlanterBlockEntity.SLOT_OUTPUT_START + row * 9 + col;
                this.addSlot(new ResourceHandlerSlot(handler, handler::set, idx, 54 + col * 18, 82 + row * 18) {
                    @Override public boolean mayPlace(ItemStack stack) { return false; }
                });
            }
        }

        // Player Inventory & Hotbar
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(playerInventory, col + row * 9 + 9, 54 + col * 18, 130 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(playerInventory, col, 54 + col * 18, 188));
        }

        addDataSlots(data);
    }

    public int getEnergy() { return data.get(0); }
    public int getMaxEnergy() { return Math.max(1, data.get(1)); }
    public int getMaxProgress() { return Math.max(1, data.get(2)); }
    public int getEnergyPerTick() { return data.get(3); }
    public int getSeedProgress(int slot) { return (slot >= 0 && slot < MegaPlanterBlockEntity.SEED_SLOTS) ? data.get(4 + slot) : 0; }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack itemstack = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (slot != null && slot.hasItem()) {
            ItemStack rawStack = slot.getItem();
            itemstack = rawStack.copy();
            int machineSlots = MegaPlanterBlockEntity.TOTAL_SLOTS;

            if (index < machineSlots) {
                if (!this.moveItemStackTo(rawStack, machineSlots, this.slots.size(), true)) return ItemStack.EMPTY;
            } else {
                if (BasicPlanterBlockEntity.isValidPlant(rawStack)) {
                    if (!this.moveItemStackTo(rawStack, 0, MegaPlanterBlockEntity.SEED_SLOTS, false)) return ItemStack.EMPTY;
                } else if (BasicPlanterBlockEntity.isValidSoil(rawStack)) {
                    if (!this.moveItemStackTo(rawStack, MegaPlanterBlockEntity.SLOT_SOIL, MegaPlanterBlockEntity.SLOT_SOIL + 1, false)) return ItemStack.EMPTY;
                } else if (BasicPlanterBlockEntity.isValidTool(rawStack)) {
                    if (!this.moveItemStackTo(rawStack, MegaPlanterBlockEntity.SLOT_TOOL, MegaPlanterBlockEntity.SLOT_TOOL + 1, false)) return ItemStack.EMPTY;
                } else {
                    if (!this.moveItemStackTo(rawStack, MegaPlanterBlockEntity.SLOT_UPGRADE_START, MegaPlanterBlockEntity.SLOT_OUTPUT_START, false)) return ItemStack.EMPTY;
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
                && blockEntity.getLevel().getBlockState(blockEntity.getBlockPos()).getBlock() instanceof MegaPlanterBlock
                && blockEntity.isFormed()
                && player.distanceToSqr(blockEntity.getBlockPos().getX() + 0.5, blockEntity.getBlockPos().getY() + 0.5, blockEntity.getBlockPos().getZ() + 0.5) <= 100.0;
    }
}
