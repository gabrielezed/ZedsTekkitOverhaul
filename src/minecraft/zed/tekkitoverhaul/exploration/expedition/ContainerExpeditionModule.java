package zed.tekkitoverhaul.exploration.expedition;

import net.minecraft.src.Container;
import net.minecraft.src.EntityPlayer;
import net.minecraft.src.InventoryPlayer;
import net.minecraft.src.ItemStack;
import net.minecraft.src.Slot;

final class ContainerExpeditionModule extends Container {
    static final int ENGINE_INPUT_X = 8, ENGINE_RETURN_X = 31, ENGINE_BUCKET_Y = 30;
    private final EntityPlayer player;
    private final EntityExpeditionBoat boat;
    private final int index;
    private final DeckGrid.Cell cell;

    ContainerExpeditionModule(EntityPlayer player, EntityExpeditionBoat boat, int index, DeckGrid.Cell cell) {
        this(player, boat, index, cell, null);
    }

    ContainerExpeditionModule(EntityPlayer player, EntityExpeditionBoat boat, int index, DeckGrid.Cell cell, Container nativeLayout) {
        this.player = player;
        this.boat = boat;
        this.index = index;
        this.cell = cell;
        if (cell.module == DeckModule.CHEST) {
            cell.open = true;
            boat.chestSound(index, true);
        }
        for (int i = 0; i < cell.size(); i++) {
            final int slot = i;
            boolean chest = cell.module == DeckModule.CHEST;
            boolean compressor = cell.module == DeckModule.COMPRESSOR;
            int x = chest ? 8 + i % 9 * 18 : compressor ? 16 : cell.module == DeckModule.ENGINE
                    ? (i == 0 ? ENGINE_INPUT_X : ENGINE_RETURN_X) : 8;
            int y = chest ? 18 + i / 9 * 18 : compressor ? 26 : cell.module == DeckModule.ENGINE
                    ? ENGINE_BUCKET_Y : 25;
            if (nativeLayout != null) {
                Slot nativeSlot = nativeLayout.getSlot(cell.slot(i));
                x = nativeSlot.xDisplayPosition;
                y = nativeSlot.yDisplayPosition;
            }
            addSlot(new Slot(cell.inventory, cell.slot(i), x, y) {
                @Override public boolean isItemValid(ItemStack stack) {
                    return canInteractWith(ContainerExpeditionModule.this.player)
                            && ContainerExpeditionModule.this.cell.accepts(slot, stack);
                }
            });
        }
        if (nativeLayout != null) {
            for (int i = nativeLayout.inventorySlots.size() - 36; i < nativeLayout.inventorySlots.size(); i++) {
                addSlot(nativeLayout.getSlot(i));
            }
            return;
        }
        InventoryPlayer inventory = player.inventory;
        int top = playerInventoryTop(cell.module);
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, 9 + row * 9 + col, 8 + col * 18, top + row * 18));
        }
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 8 + col * 18, top + 58));
    }

    static int playerInventoryTop(DeckModule type) {
        return type == DeckModule.ENGINE ? 126 : type == DeckModule.BATBOX ? 97 : 87;
    }

    int boatEnergy() { return boat.machinery.energy; }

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
        int cargo = cell.size();
        if (index < cargo) {
            if (!mergeItemStack(stack, cargo, inventorySlots.size(), true)) return null;
        } else if (cell.module == DeckModule.CHEST) {
            if (!mergeItemStack(stack, 0, cargo, false)) return null;
        } else if (cell.machine != null) {
            // Dedicated Canner accessories take priority over the general input slot.
            boolean moved = false;
            for (int target = cargo - 1; target >= 0; target--) {
                if (getSlot(target).isItemValid(stack) && mergeItemStack(stack, target, target + 1, false)) {
                    moved = true;
                    break;
                }
            }
            if (!moved) return null;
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
