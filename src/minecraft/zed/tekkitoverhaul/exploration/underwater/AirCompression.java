package zed.tekkitoverhaul.exploration.underwater;

import net.minecraft.src.ItemStack;

/** Shared work cycle for the fixed IC2 sink and the isolated onboard compressor. */
public final class AirCompression {
    private AirCompression() {}

    public static boolean validTank(ItemStack stack) { return OxygenCharge.isTank(stack); }

    public static boolean canCharge(ItemStack tank, int availableEU, boolean intake) {
        return intake && availableEU >= UnderwaterBalance.EU_PER_CYCLE && validTank(tank)
                && OxygenCharge.get(tank) < UnderwaterBalance.OXYGEN_CAPACITY;
    }

    public static int charge(ItemStack tank) {
        OxygenCharge.set(tank, OxygenCharge.get(tank) + UnderwaterBalance.OXYGEN_PER_CYCLE);
        return UnderwaterBalance.EU_PER_CYCLE;
    }

    public static String display(ItemStack tank) { return OxygenCharge.display(OxygenCharge.get(tank)); }

    public static boolean full(ItemStack tank) { return OxygenCharge.get(tank) == UnderwaterBalance.OXYGEN_CAPACITY; }

    public static int gauge(ItemStack tank, int width) {
        return width * OxygenCharge.get(tank) / UnderwaterBalance.OXYGEN_CAPACITY;
    }
}
