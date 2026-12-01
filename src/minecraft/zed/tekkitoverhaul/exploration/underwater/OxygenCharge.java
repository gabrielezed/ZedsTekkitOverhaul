package zed.tekkitoverhaul.exploration.underwater;

import net.minecraft.src.ItemStack;
import net.minecraft.src.NBTTagCompound;
import net.minecraft.src.NBTTagInt;

final class OxygenCharge {
    static final String KEY = "ZTO_OxygenTicks";

    private OxygenCharge() {}

    static boolean isTank(ItemStack stack) {
        return stack != null && stack.stackSize == 1 && stack.getItem() instanceof ItemOxygenTank;
    }

    static int get(ItemStack stack) {
        if (!isTank(stack) || stack.stackTagCompound == null
                || !(stack.stackTagCompound.getTag(KEY) instanceof NBTTagInt)) return 0;
        return clamp(stack.stackTagCompound.getInteger(KEY));
    }

    static void set(ItemStack stack, int ticks) {
        if (stack.stackTagCompound == null) stack.stackTagCompound = new NBTTagCompound();
        stack.stackTagCompound.setInteger(KEY, clamp(ticks));
    }

    static String display(int ticks) {
        return "Oxygen: " + ((clamp(ticks) + 19) / 20) + " / "
                + (UnderwaterBalance.OXYGEN_CAPACITY / 20) + " s";
    }

    static int overlayValue(Object item, Integer field) {
        if (!(item instanceof ItemStack) || !isTank((ItemStack) item)) return -1;
        int missing = UnderwaterBalance.OXYGEN_CAPACITY - get((ItemStack) item);
        if (field == 0) return missing == 0 ? 0 : 1;
        return field == 1 ? missing : UnderwaterBalance.OXYGEN_CAPACITY;
    }

    private static int clamp(int ticks) {
        return Math.max(0, Math.min(ticks, UnderwaterBalance.OXYGEN_CAPACITY));
    }
}
