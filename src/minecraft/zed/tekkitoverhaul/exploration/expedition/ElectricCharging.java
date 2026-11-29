package zed.tekkitoverhaul.exploration.expedition;

import java.lang.reflect.Method;
import net.minecraft.src.ItemStack;

/** Resolves the exact IC2 1.97 item adapter against MCP or the reobfuscated runtime stack class. */
final class ElectricCharging {
    private static Method charge;
    private static Method tier;
    private static Class<?> electricItem;

    static void resolve() throws ReflectiveOperationException {
        electricItem = Class.forName("ic2.api.IElectricItem");
        tier = electricItem.getMethod("getTier");
        charge = Class.forName("ic2.api.ElectricItem").getMethod("charge",
                ItemStack.class, int.class, int.class, boolean.class, boolean.class);
    }

    static boolean accepts(ItemStack stack) {
        if (charge == null || stack == null || !electricItem.isInstance(stack.getItem())) return false;
        try {
            return (Integer) tier.invoke(stack.getItem()) <= 1;
        } catch (ReflectiveOperationException failure) {
            throw new IllegalStateException("Cannot query IC2 charge tier", failure);
        }
    }

    static int charge(ItemStack stack, int budget) {
        if (budget <= 0 || stack == null || stack.stackSize != 1 || !accepts(stack)) return 0;
        try {
            return (Integer) charge.invoke(null, stack, budget, 1, false, false);
        } catch (ReflectiveOperationException failure) {
            throw new IllegalStateException("Cannot charge an IC2 item", failure);
        }
    }
}
