package zed.tekkitoverhaul.exploration.abyssal.worldgen;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import net.minecraft.src.Item;
import net.minecraft.src.ItemStack;
import net.minecraft.src.StructurePieceTreasure;
import net.minecraft.src.TileEntityChest;
import net.minecraft.src.WeightedRandom;

/** Local allowlists using the same weighted entries as the 1.2.5 mineshaft. */
final class ObservatoryLoot {
    private static final class Entry extends StructurePieceTreasure {
        Entry(int item, int meta, int min, int max, int weight) { super(item, meta, min, max, weight); }
        boolean rare() { return itemWeight == 1; }
    }

    private ObservatoryLoot() {}

    static void fill(TileEntityChest chest, ObservatoryFurnishings.Cell cell) {
        if (cell.role == ObservatoryFurnishings.Role.SANCTUARY) {
            chest.setInventorySlotContents(13, new ItemStack(Item.enderPearl, 2 + (int) (cell.seed & 1)));
            return;
        }
        List<Entry> pool = new ArrayList<Entry>();
        add(pool, Item.coal, 0, 1, 4, 13);
        add(pool, Item.ingotIron, 0, 1, 3, 10);
        add(pool, Item.redstone, 0, 1, 4, 9);
        add(pool, Item.silk, 0, 1, 3, 7);
        add(pool, Item.dyePowder, 4, 1, 3, 4);
        add(pool, Item.ingotGold, 0, 1, 2, 3);
        add(pool, Item.pickaxeSteel, 0, 1, 1, 1);
        add(pool, Item.diamond, 0, 1, 1, 1);
        switch (cell.role) {
            case ARCHIVE:
                add(pool, Item.book, 0, 1, 4, 25);
                add(pool, Item.paper, 0, 2, 6, 19);
                add(pool, Item.dyePowder, 0, 1, 2, 7);
                break;
            case POWER:
            case WORKSHOP:
                add(pool, ObservatoryNative.ic2("copperIngot"), 1, 4, 14);
                add(pool, ObservatoryNative.ic2("tinIngot"), 1, 4, 12);
                add(pool, ObservatoryNative.ic2("rubber"), 1, 3, 9);
                add(pool, ObservatoryNative.ic2("refinedIronIngot"), 1, 2, 7);
                add(pool, ObservatoryNative.ic2("insulatedCopperCableItem"), 1, 3, 7);
                add(pool, ObservatoryNative.ic2("tinCableItem"), 1, 3, 3);
                add(pool, ObservatoryNative.ic2("cell"), 1, 2, 5);
                add(pool, ObservatoryNative.ic2("reBattery"), 1, 1, 2);
                add(pool, ObservatoryNative.ic2("electronicCircuit"), 1, 1, 2);
                add(pool, ObservatoryNative.ic2("advancedCircuit"), 1, 1, 1);
                break;
            case PUMP:
            case CISTERN:
                add(pool, ObservatoryNative.buildCraftItem("BuildCraftCore", "woodenGearItem"), 1, 2, 10);
                add(pool, ObservatoryNative.buildCraftItem("BuildCraftCore", "stoneGearItem"), 1, 2, 8);
                add(pool, ObservatoryNative.buildCraftItem("BuildCraftCore", "ironGearItem"), 1, 1, 4);
                add(pool, ObservatoryNative.buildCraftItem("BuildCraftCore", "goldGearItem"), 1, 1, 1);
                add(pool, ObservatoryNative.buildCraftItem("BuildCraftTransport", "pipeWaterproof"), 1, 3, 8);
                add(pool, ObservatoryNative.buildCraftItem("BuildCraftTransport", "pipeItemsCobblestone"), 1, 4, 9);
                add(pool, ObservatoryNative.buildCraftItem("BuildCraftTransport", "pipeLiquidsStone"), 1, 2, 6);
                break;
            case STORAGE:
                add(pool, Item.bread, 0, 1, 2, 6);
                add(pool, Item.paper, 0, 1, 4, 6);
                add(pool, ObservatoryNative.ic2("copperIngot"), 1, 3, 7);
                add(pool, ObservatoryNative.buildCraftItem("BuildCraftCore", "stoneGearItem"), 1, 1, 5);
                break;
            default: break;
        }
        Random random = new Random(cell.seed);
        int rolls = 2 + random.nextInt(4), used = 0;
        boolean rare = false;
        for (int i = 0; i < rolls; i++) {
            Entry entry = (Entry) WeightedRandom.getRandomItem(random, pool);
            int count = entry.minItemStack + random.nextInt(entry.maxItemStack - entry.minItemStack + 1);
            int slot;
            do {
                slot = random.nextInt(chest.getSizeInventory());
            } while ((used & 1 << slot) != 0);
            used |= 1 << slot;
            chest.setInventorySlotContents(slot, new ItemStack(entry.itemID, count, entry.itemMetadata));
            if (!rare && entry.rare()) {
                rare = true;
                Iterator<Entry> pending = pool.iterator();
                while (pending.hasNext()) if (pending.next().rare()) pending.remove();
            }
        }
    }

    private static void add(List<Entry> pool, ItemStack stack, int min, int max, int weight) {
        if (stack != null) add(pool, stack.getItem(), stack.getItemDamage(), min, max, weight);
    }

    private static void add(List<Entry> pool, Item item, int meta, int min, int max, int weight) {
        if (item == null || item == Item.enderPearl || item == Item.eyeOfEnder) return;
        int limit = new ItemStack(item, 1, meta).getMaxStackSize();
        pool.add(new Entry(item.shiftedIndex, meta, Math.min(min, limit), Math.min(max, limit), weight));
    }
}
