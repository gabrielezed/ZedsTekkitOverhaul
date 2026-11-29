package zed.tekkitoverhaul.exploration.expedition;

import net.minecraft.src.Container;
import net.minecraft.src.EntityPlayer;
import net.minecraft.src.InventoryPlayer;
import net.minecraft.src.ItemStack;
import net.minecraft.src.Slot;

final class ContainerExpeditionModule extends Container {
    private final EntityPlayer player;
    private final EntityExpeditionBoat boat;
    private final int index;
    private final DeckGrid.Cell cell;

    ContainerExpeditionModule(EntityPlayer player, EntityExpeditionBoat boat, int index, DeckGrid.Cell cell) {
        this.player = player;
        this.boat = boat;
        this.index = index;
        this.cell = cell;
        if (cell.module == DeckModule.CHEST) {
            cell.open = true;
            boat.chestSound(index, true);
        }
        for (int i = 0; i < cell.module.slots; i++) {
            final int slot = i;
            boolean chest = cell.module == DeckModule.CHEST;
            boolean compressor = cell.module == DeckModule.COMPRESSOR;
            addSlot(new Slot(cell.inventory, i, chest ? 8 + i % 9 * 18 : compressor ? 16 : 8 + i * 36,
                    chest ? 18 + i / 9 * 18 : compressor ? 26 : 25) {
                @Override public boolean isItemValid(ItemStack stack) {
                    return canInteractWith(ContainerExpeditionModule.this.player)
                            && ContainerExpeditionModule.this.cell.module.valid(slot, stack);
                }
            });
        }
        InventoryPlayer inventory = player.inventory;
        int top = playerInventoryTop(cell.module);
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, 9 + row * 9 + col, 8 + col * 18, top + row * 18));
        }
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 8 + col * 18, top + 58));
    }

    static int playerInventoryTop(DeckModule type) {
        return type == DeckModule.ENGINE ? 145 : type == DeckModule.BATBOX ? 97 : 87;
    }

    @Override
    public boolean canInteractWith(EntityPlayer user) {
        return player == user && boat.canUse(user, index, cell);
    }

    @Override
    public void onCraftGuiClosed(EntityPlayer user) {
        super.onCraftGuiClosed(user);
        if (cell.module == DeckModule.CHEST && cell.open) {
            cell.open = false;
            boat.chestSound(index, false);
        }
    }

    @Override
    public ItemStack slotClick(int slot, int button, boolean shift, EntityPlayer user) {
        return canInteractWith(user) && slot < inventorySlots.size() ? super.slotClick(slot, button, shift, user) : null;
    }

    @Override
    public ItemStack transferStackInSlot(int index) {
        if (!canInteractWith(player) || index < 0 || index >= inventorySlots.size()) return null;
        Slot slot = getSlot(index);
        ItemStack stack = slot.getStack();
        if (stack == null) return null;
        ItemStack copy = stack.copy();
        int cargo = cell.module.slots;
        if (index < cargo) {
            if (!mergeItemStack(stack, cargo, inventorySlots.size(), true)) return null;
        } else if (cell.module == DeckModule.CHEST) {
            if (!mergeItemStack(stack, 0, cargo, false)) return null;
        } else {
            Slot input = getSlot(0);
            if (input.getHasStack() || !input.isItemValid(stack)) return null;
            input.putStack(slot.decrStackSize(1));
        }
        if (stack.stackSize == 0) slot.putStack(null);
        else slot.onSlotChanged();
        slot.onPickupFromSlot(copy);
        return copy;
    }
}
