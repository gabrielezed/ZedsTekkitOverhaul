package zed.tekkitoverhaul.exploration.expedition;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.src.Block;
import net.minecraft.src.IInventory;
import net.minecraft.src.ItemStack;
import net.minecraft.src.NBTTagCompound;
import net.minecraft.src.World;

/** Native IC2 1.97 processing with a ship-owned clock and no tile registration. */
final class OnboardIc2 {
    private static final List<Kind> KINDS = new ArrayList<Kind>();

    static void resolve(Method items) throws ReflectiveOperationException {
        List<Kind> resolved = new ArrayList<Kind>();
        String[] keys = {"electroFurnace", "macerator", "extractor", "compressor", "recycler", "canner", "electrolyzer"};
        String[] names = {"Electric Furnace", "Macerator", "Extractor", "Compressor", "Recycler", "Canning Machine", "Electrolyzer"};
        for (int i = 0; i < keys.length; i++) {
            ItemStack stack = (ItemStack) call(items, null, keys[i]);
            if (stack == null) throw new IllegalStateException("Missing IC2 1.97 " + keys[i]);
            Block block = Block.blocksList[stack.itemID];
            Method factory = block.getClass().getMethod("getBlockEntity", int.class);
            resolved.add(new Kind(stack, keys[i], names[i], block, factory));
        }
        KINDS.clear();
        KINDS.addAll(resolved);
    }

    static Kind find(int id, int meta) {
        for (Kind kind : KINDS) if (kind.id == id && kind.meta == meta) return kind;
        return null;
    }

    static final class Kind {
        final int id, meta, cost, duration;
        final String name;
        final Block block;
        final Method factory, result, canOperate, operate, mode, food;
        final Field quality, energy, neighbor, batteryEnergy, screenProgress, screenOperationLength;
        final Method canDrain, canPower, drain, power;
        final Class<?> batteryType;
        final boolean compressor, recycler, canner, electrolyzer;

        Kind(ItemStack stack, String key, String name, Block block, Method factory) throws ReflectiveOperationException {
            this.id = stack.itemID;
            this.meta = stack.getItemDamage();
            this.name = name;
            this.block = block;
            this.factory = factory;
            compressor = "compressor".equals(key);
            recycler = "recycler".equals(key);
            canner = "canner".equals(key);
            electrolyzer = "electrolyzer".equals(key);
            Object tile = create();
            Class<?> type = tile.getClass();
            Field input = electrolyzer ? null : type.getField("maxInput");
            if (input != null && input.getInt(tile) != 32) throw new IllegalStateException(name + " is not LV");
            cost = electrolyzer ? 2 : type.getField(canner ? "energyconsume" : "defaultEnergyConsume").getInt(tile);
            duration = electrolyzer ? 20000 : type.getField(canner ? "operationLength" : "defaultOperationLength").getInt(tile);
            result = canner || electrolyzer || recycler ? null : type.getMethod("getResultFor", ItemStack.class, boolean.class);
            canOperate = electrolyzer ? null : type.getMethod("canOperate");
            operate = electrolyzer ? null : canner ? type.getMethod("operate", boolean.class) : type.getMethod("operate");
            mode = canner ? type.getMethod("getMode") : null;
            food = canner ? privateMember(type.getDeclaredMethod("getFoodValue", ItemStack.class)) : null;
            quality = canner ? privateMember(type.getDeclaredField("fuelQuality")) : null;
            energy = type.getField("energy");
            screenProgress = electrolyzer ? null : type.getField("progress");
            screenOperationLength = electrolyzer || canner ? null : type.getField("operationLength");
            neighbor = electrolyzer ? type.getField("mfe") : null;
            batteryType = electrolyzer ? Class.forName("ic2.common.TileEntityElectricBatBox") : null;
            batteryEnergy = electrolyzer ? batteryType.getField("energy") : null;
            canDrain = electrolyzer ? type.getMethod("canDrain") : null;
            canPower = electrolyzer ? type.getMethod("canPower") : null;
            drain = electrolyzer ? type.getMethod("drain") : null;
            power = electrolyzer ? type.getMethod("power") : null;
        }

        IInventory create() { return (IInventory) call(factory, block, meta); }
    }

    final Kind kind;
    final IInventory inventory;
    boolean active;
    private int progress, length;
    private Object battery;

    OnboardIc2(Kind kind) {
        this.kind = kind;
        this.inventory = kind.create();
        this.length = kind.duration;
    }

    int size() { return kind.canner ? 3 : 2; }

    boolean accepts(int slot, ItemStack stack) {
        if (stack == null) return false;
        if (kind.electrolyzer) {
            return matches(stack, slot == 0 ? ExpeditionRegistry.waterCell : ExpeditionRegistry.electrolyzedCell);
        }
        if (slot == 2) return matches(stack, ExpeditionRegistry.tinCan)
                || matches(stack, ExpeditionRegistry.emptyFuelCan) || sameItem(stack, ExpeditionRegistry.jetpack)
                || sameItem(stack, ExpeditionRegistry.foamPack);
        return slot == 0;
    }

    int slot(int index) { return kind.electrolyzer || index == 0 ? index : index + 1; }

    boolean movingCharge() { return kind.electrolyzer && get(kind.energy, inventory) != 0; }

    void updateScreenState(int available) {
        if (kind.electrolyzer) return;
        put(kind.energy, inventory, Math.min(available, kind.cost * kind.duration));
        put(kind.screenProgress, inventory, progress);
        if (kind.screenOperationLength != null) put(kind.screenOperationLength, inventory, length);
    }

    int update(int available, World world) {
        active = false;
        if (kind.electrolyzer) return electrolyze(available);
        ItemStack input = inventory.getStackInSlot(0), output = inventory.getStackInSlot(2);
        if (!canOperate(input, output)) {
            if (!kind.canner || (Integer) call(kind.mode, inventory) != 2) {
                progress = 0;
                if (kind.canner) put(kind.quality, inventory, 0);
            }
            return available;
        }
        int mode = kind.canner ? (Integer) call(kind.mode, inventory) : 0;
        length = mode == 1 ? 50 * (Integer) call(kind.food, inventory, input) : mode == 3 ? 50 : kind.duration;
        if (available < kind.cost) return available;
        active = true;
        progress++;
        if (kind.canner && mode == 2 && progress % 100 == 0 && progress < length) {
            call(kind.operate, inventory, true);
        } else if (progress >= length) {
            if (kind.compressor) compress(input, output);
            else if (kind.canner) {
                call(kind.operate, inventory, false);
                put(kind.quality, inventory, 0);
            } else {
                // Recycler uses World.rand only. No installed machine is ever registered in that world.
                if (kind.recycler) ((net.minecraft.src.TileEntity) inventory).worldObj = world;
                try {
                    call(kind.operate, inventory);
                } finally {
                    if (kind.recycler) ((net.minecraft.src.TileEntity) inventory).worldObj = null;
                }
            }
            progress = 0;
        }
        return available - kind.cost;
    }

    private boolean canOperate(ItemStack input, ItemStack output) {
        if (!kind.compressor) return (Boolean) call(kind.canOperate, inventory);
        if (input == null) return false;
        ItemStack result = (ItemStack) call(kind.result, inventory, input, false);
        return result != null && (output == null || output.isItemEqual(result)
                && ItemStack.func_46154_a(result, output) && result.stackSize + output.stackSize <= output.getMaxStackSize());
    }

    private void compress(ItemStack input, ItemStack output) {
        // The fixed compressor's operate() also searches adjacent world pumps. Its recipe resolver is independent.
        boolean container = input.getItem().hasContainerItem();
        ItemStack result = ((ItemStack) call(kind.result, inventory, input, !container)).copy();
        if (container) {
            inventory.setInventorySlotContents(0, new ItemStack(input.getItem().getContainerItem()));
        } else if (input.stackSize <= 0) inventory.setInventorySlotContents(0, null);
        if (output == null) inventory.setInventorySlotContents(2, result);
        else output.stackSize += result.stackSize;
    }

    private int electrolyze(int available) {
        if (battery == null) {
            try {
                battery = kind.batteryType.newInstance();
                kind.neighbor.set(inventory, battery);
            } catch (ReflectiveOperationException failure) {
                throw new IllegalStateException("Cannot connect IC2 electrolyzer", failure);
            }
        }
        put(kind.batteryEnergy, battery, available);
        if (available >= 28000 && (Boolean) call(kind.canDrain, inventory)) {
            call(kind.drain, inventory);
            active = true;
        } else if (available <= 12000 && (get(kind.energy, inventory) > 0 || (Boolean) call(kind.canPower, inventory))) {
            call(kind.power, inventory);
            active = true;
        }
        return get(kind.batteryEnergy, battery);
    }

    void read(NBTTagCompound tag) {
        progress = Math.max(0, Math.min(kind.duration - 1, DeckGrid.integer(tag, "Work", 0)));
        if (kind.canner) put(kind.quality, inventory, Math.max(0, Math.min(25000, DeckGrid.integer(tag, "Quality", 0))));
        if (kind.electrolyzer) put(kind.energy, inventory, Math.max(0, Math.min(19999, DeckGrid.integer(tag, "CellEU", 0))));
    }

    void write(NBTTagCompound tag) {
        tag.setInteger("Work", progress);
        if (kind.canner) tag.setInteger("Quality", get(kind.quality, inventory));
        if (kind.electrolyzer) tag.setInteger("CellEU", get(kind.energy, inventory));
    }

    private static boolean sameItem(ItemStack stack, ItemStack template) {
        return template != null && stack.itemID == template.itemID;
    }

    private static boolean matches(ItemStack stack, ItemStack template) {
        return template != null && stack.isItemEqual(template);
    }

    private static <T extends java.lang.reflect.AccessibleObject> T privateMember(T field) {
        field.setAccessible(true);
        return field;
    }

    private static Object call(Method method, Object target, Object... args) {
        try {
            return method.invoke(target, args);
        } catch (InvocationTargetException failure) {
            throw new IllegalStateException("IC2 operation failed: " + method.getName(), failure.getCause());
        } catch (ReflectiveOperationException failure) {
            throw new IllegalStateException("IC2 operation unavailable: " + method.getName(), failure);
        }
    }

    private static int get(Field field, Object target) {
        try {
            return ((Number) field.get(target)).intValue();
        } catch (IllegalAccessException failure) {
            throw new IllegalStateException(failure);
        }
    }

    private static void put(Field field, Object target, int value) {
        try {
            if (field.getType() == short.class) field.setShort(target, (short) value);
            else field.setInt(target, value);
        } catch (IllegalAccessException failure) {
            throw new IllegalStateException(failure);
        }
    }
}
