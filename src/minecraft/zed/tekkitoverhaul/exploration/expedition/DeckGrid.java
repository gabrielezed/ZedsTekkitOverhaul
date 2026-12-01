package zed.tekkitoverhaul.exploration.expedition;

import net.minecraft.src.AxisAlignedBB;
import net.minecraft.src.Block;
import net.minecraft.src.ItemBlock;
import net.minecraft.src.IInventory;
import net.minecraft.src.ItemStack;
import net.minecraft.src.InventoryBasic;
import net.minecraft.src.MathHelper;
import net.minecraft.src.NBTTagCompound;
import net.minecraft.src.NBTTagInt;
import net.minecraft.src.NBTTagList;
import net.minecraft.src.NBTTagByte;
import net.minecraft.src.NBTTagShort;

/** The deck has one owner. Cells never enter the world's chunk block array. */
final class DeckGrid {
    static final int SIZE = 63;
    static final int LEGACY_VERSION = 1, LV_VERSION = 2;
    private static final int[] HORIZONTAL = {2, 5, 3, 4};
    final Cell[] cells = new Cell[SIZE];

    static int index(int x, int y, int z) {
        return x < -1 || x > 1 || y < 0 || y > 2 || z < -3 || z > 3
                ? -1 : (y * 7 + z + 3) * 3 + x + 1;
    }

    static int x(int index) { return index % 3 - 1; }
    static int y(int index) { return index / 21; }
    static int z(int index) { return index / 3 % 7 - 3; }

    static AxisAlignedBB box(int index) {
        int x = x(index), y = y(index), z = z(index);
        return AxisAlignedBB.getBoundingBox(x - .5, y, z - .5, x + .5, y + 1, z + .5);
    }

    AxisAlignedBB shape(int index) {
        AxisAlignedBB box = box(index);
        Cell cell = cells[index];
        if (cell != null && cell.module != null) box.maxY = box.minY + cell.module.height;
        if (cell != null && cell.module == DeckModule.CHEST) return box.contract(.0625, 0, .0625);
        return box;
    }

    static boolean supported(int id, int meta) {
        if (id < 1 || id >= Block.blocksList.length || Block.blocksList[id] == null
                || meta < 0 || meta > 15 || Block.blocksList[id].hasTileEntity(meta)) return false;
        switch (id) {
            case 1: case 4: case 20: case 41: case 42: case 45: case 48: case 49: case 57:
            case 80: case 87: case 89: case 112: case 121:
                return meta == 0;
            case 5: case 24: case 98:
                return meta <= 3;
            case 17: case 35:
                return true;
            case 91:
                return meta <= 3;
            default:
                return false;
        }
    }

    static Cell fromStack(ItemStack stack) {
        if (stack == null || stack.stackSize <= 0 || stack.hasTagCompound()) return null;
        DeckModule module = DeckModule.of(stack.itemID, stack.getItemDamage());
        if (module == null && (!(stack.getItem() instanceof ItemBlock) || !supported(stack.itemID, stack.getItemDamage()))) {
            return null;
        }
        return new Cell(stack.itemID, stack.getItemDamage(), module);
    }

    static boolean validPosition(Cell cell, int index) {
        if (cell.module != null && cell.module.mount >= 0) return index == cell.module.mount;
        return atUnreservedCell(index);
    }

    private static boolean atUnreservedCell(int index) {
        if (DeckModule.atMount(index) != null) return false;
        // Keep access above the forward control and stern mounts.
        return DeckModule.atMount(index % 21) == null;
    }

    void read(NBTTagCompound tag) {
        java.util.Arrays.fill(cells, null);
        if (!(tag.getTag("Deck") instanceof NBTTagList)) return;
        NBTTagList records = tag.getTagList("Deck");
        for (int entry = 0; entry < Math.min(records.tagCount(), SIZE); entry++) {
            if (!(records.tagAt(entry) instanceof NBTTagCompound)) break;
            NBTTagCompound record = (NBTTagCompound) records.tagAt(entry);
            int i = integer(record, "Cell", -1), id = integer(record, "Block", -1), meta = integer(record, "Meta", -1);
            if (i < 0 || i >= SIZE || cells[i] != null) continue;
            DeckModule module = DeckModule.of(id, meta);
            if (module == null && !supported(id, meta)) continue;
            Cell cell = new Cell(id, meta, module);
            if (!validPosition(cell, i)) continue;
            int legacyFront = module == DeckModule.CHEST ? HORIZONTAL[(integer(record, "Facing", 0) + 2) & 3]
                    : id == Block.pumpkinLantern.blockID ? HORIZONTAL[(meta + 2) & 3] : 3;
            int front = integer(record, "Front", legacyFront);
            cell.front = front >= 2 && front <= 5 ? front : legacyFront;
            cells[i] = cell;
            if (cell.inventory != null && record.getTag("Cargo") instanceof NBTTagList) {
                cell.readInventory(record.getTagList("Cargo"));
            }
            if (cell.machine != null && record.getTag("Machine") instanceof NBTTagCompound)
                cell.machine.read(record.getCompoundTag("Machine"));
        }
    }

    static int integer(NBTTagCompound tag, String name, int fallback) {
        return tag.getTag(name) instanceof NBTTagInt ? tag.getInteger(name) : fallback;
    }

    static boolean flag(NBTTagCompound tag, String name) {
        return tag.getTag(name) instanceof NBTTagByte && tag.getBoolean(name);
    }

    static boolean hasUnavailableMachine(NBTTagCompound tag) {
        if (!(tag.getTag("Deck") instanceof NBTTagList)) return true;
        NBTTagList deck = tag.getTagList("Deck");
        for (int i = 0; i < Math.min(SIZE, deck.tagCount()); i++) {
            if (!(deck.tagAt(i) instanceof NBTTagCompound)) continue;
            NBTTagCompound record = (NBTTagCompound) deck.tagAt(i);
            if (record.hasKey("Machine") && OnboardIc2.find(integer(record, "Block", -1), integer(record, "Meta", -1)) == null)
                return true;
        }
        return false;
    }

    void write(NBTTagCompound tag) {
        NBTTagList records = new NBTTagList();
        int version = LEGACY_VERSION;
        for (int i = 0; i < SIZE; i++) {
            Cell cell = cells[i];
            if (cell == null) continue;
            NBTTagCompound record = new NBTTagCompound();
            record.setInteger("Cell", i);
            record.setInteger("Block", cell.id);
            record.setInteger("Meta", cell.meta);
            if (cell.hasFront()) record.setInteger("Front", cell.front);
            if (cell.module == DeckModule.CHEST) record.setInteger("Facing", cell.turnsFromSouth());
            if (cell.inventory != null) record.setTag("Cargo", cell.writeInventory());
            if (cell.machine != null) {
                version = LV_VERSION;
                NBTTagCompound state = new NBTTagCompound();
                cell.machine.write(state);
                record.setCompoundTag("Machine", state);
            }
            records.appendTag(record);
        }
        tag.setInteger("DeckVersion", version);
        tag.setTag("Deck", records);
    }

    static final class Cell {
        final int id, meta;
        final DeckModule module;
        final IInventory inventory;
        final OnboardIc2 machine;
        int front = 3;
        boolean open;
        float lid, previousLid;

        Cell(int id, int meta, final DeckModule module) {
            this.id = id;
            this.meta = meta;
            this.module = module;
            machine = module == DeckModule.IC2 ? new OnboardIc2(OnboardIc2.find(id, meta)) : null;
            inventory = machine != null ? machine.inventory
                    : module == null || module.slots == 0 ? null : new InventoryBasic(module.label, module.slots) {
                @Override public int getInventoryStackLimit() { return module == DeckModule.CHEST ? 64 : 1; }
            };
        }

        ItemStack drop() {
            return new ItemStack(id, 1, id == Block.wood.blockID ? meta & 3
                    : id == Block.pumpkinLantern.blockID ? 0 : meta);
        }

        boolean hasFront() {
            return module == DeckModule.CHEST || module == DeckModule.BATBOX || module == DeckModule.COMPRESSOR
                    || module == DeckModule.IC2 || id == Block.pumpkinLantern.blockID;
        }

        void facePlacer(float localYaw) {
            if (hasFront()) front = HORIZONTAL[MathHelper.floor_double(localYaw / 90D + .5D) & 3];
        }

        int turnsFromSouth() {
            for (int turns = 0; turns < HORIZONTAL.length; turns++) {
                if (HORIZONTAL[(turns + 2) & 3] == front) return turns;
            }
            return 0;
        }

        int textureSide(int side) {
            if (side < 2 || module != DeckModule.BATBOX && module != DeckModule.IC2) return side;
            // IC2 1.97's inventory textures use south as the front.
            for (int local = 0; local < HORIZONTAL.length; local++) {
                if (HORIZONTAL[local] == side) return HORIZONTAL[(local - turnsFromSouth()) & 3];
            }
            return side;
        }

        int textureMeta() {
            if (module == DeckModule.COMPRESSOR) return front;
            if (id == Block.pumpkinLantern.blockID) return turnsFromSouth();
            return meta;
        }

        int size() { return machine == null ? module.slots : machine.size(); }
        int slot(int index) { return machine == null ? index : machine.slot(index); }
        boolean accepts(int index, ItemStack stack) {
            return machine == null ? module.valid(index, stack) : machine.accepts(index, stack);
        }

        boolean empty() {
            if (inventory != null) {
                for (int i = 0; i < size(); i++) if (inventory.getStackInSlot(slot(i)) != null) return false;
            }
            return machine == null || !machine.movingCharge();
        }

        void tickLid() {
            previousLid = lid;
            lid = Math.max(0, Math.min(1, lid + (open ? .1F : -.1F)));
        }

        private NBTTagList writeInventory() {
            NBTTagList records = new NBTTagList();
            for (int slot = 0; slot < size(); slot++) {
                ItemStack stack = inventory.getStackInSlot(slot(slot));
                if (stack == null || stack.stackSize <= 0) continue;
                NBTTagCompound record = new NBTTagCompound();
                record.setInteger("Slot", slot);
                record.setCompoundTag("Stack", stack.writeToNBT(new NBTTagCompound()));
                records.appendTag(record);
            }
            return records;
        }

        private void readInventory(NBTTagList records) {
            for (int i = 0; i < Math.min(records.tagCount(), size()); i++) {
                if (!(records.tagAt(i) instanceof NBTTagCompound)) break;
                NBTTagCompound record = (NBTTagCompound) records.tagAt(i);
                int slot = integer(record, "Slot", -1);
                if (slot < 0 || slot >= size() || inventory.getStackInSlot(slot(slot)) != null) continue;
                if (!(record.getTag("Stack") instanceof NBTTagCompound)) continue;
                NBTTagCompound item = record.getCompoundTag("Stack");
                if (!(item.getTag("id") instanceof NBTTagShort) || !(item.getTag("Damage") instanceof NBTTagShort)
                        || !(item.getTag("Count") instanceof NBTTagByte)
                        || item.hasKey("tag") && !(item.getTag("tag") instanceof NBTTagCompound)) continue;
                ItemStack stack = ItemStack.loadItemStackFromNBT(item);
                if (stack == null || stack.itemID < 0 || stack.itemID >= net.minecraft.src.Item.itemsList.length
                        || stack.stackSize <= 0 || stack.getItem() == null
                        || machine == null && !module.validSaved(slot, stack)) continue;
                stack.stackSize = Math.min(stack.stackSize, Math.min(inventory.getInventoryStackLimit(), stack.getMaxStackSize()));
                inventory.setInventorySlotContents(slot(slot), stack);
            }
        }
    }
}
