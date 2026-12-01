package zed.tekkitoverhaul.exploration.expedition;

import net.minecraft.src.Block;
import net.minecraft.src.Item;
import net.minecraft.src.ItemStack;
import zed.tekkitoverhaul.distillation.DistillateType;
import zed.tekkitoverhaul.distillation.DistillationRegistry;
import zed.tekkitoverhaul.exploration.underwater.AirCompression;

enum DeckModule {
    ENGINE("Inboard Diesel Engine", DeckGrid.index(0, 0, -3), 2, .82),
    HELM("Helm", DeckGrid.index(0, 0, 3), 0, 1.1),
    ALTERNATOR("Alternator", DeckGrid.index(1, 0, -3), 0, .64),
    BATBOX("BatBox", DeckGrid.index(1, 0, -2), 1, 1),
    COMPRESSOR("Air Compressor", DeckGrid.index(1, 0, -1), 1, 1),
    IC2("LV machine", DeckGrid.index(1, 0, -1), 0, 1),
    CHEST("Chest", -1, 27, .875);

    final String label;
    final int mount, slots;
    final double height;

    DeckModule(String label, int mount, int slots, double height) {
        this.label = label;
        this.mount = mount;
        this.slots = slots;
        this.height = height;
    }

    static DeckModule atMount(int index) {
        for (DeckModule type : values()) if (type.mount == index && index >= 0) return type;
        return null;
    }

    static DeckModule of(int id, int meta) {
        ItemStack batBox = ExpeditionRegistry.batBox;
        if (batBox != null && id == batBox.itemID && meta == batBox.getItemDamage()) return BATBOX;
        if (OnboardIc2.find(id, meta) != null) return IC2;
        if (meta != 0) return null;
        if (id == ExpeditionRegistry.engine.shiftedIndex) return ENGINE;
        if (id == ExpeditionRegistry.helm.shiftedIndex) return HELM;
        if (id == ExpeditionRegistry.alternator.shiftedIndex) return ALTERNATOR;
        if (id == ExpeditionRegistry.compressorId) return COMPRESSOR;
        return id == Block.chest.blockID ? CHEST : null;
    }

    static boolean isDiesel(ItemStack stack) {
        return stack != null && stack.stackSize > 0 && stack.getItemDamage() == 0 && !stack.hasTagCompound()
                && stack.getItem() == DistillationRegistry.bucketFor(DistillateType.DIESEL.id);
    }

    static boolean emptyBucket(ItemStack stack) {
        return stack != null && stack.stackSize > 0 && stack.getItem() == Item.bucketEmpty
                && stack.getItemDamage() == 0 && !stack.hasTagCompound();
    }

    boolean valid(int slot, ItemStack stack) {
        switch (this) {
            case ENGINE: return slot == 0 && (isDiesel(stack) || emptyBucket(stack));
            case BATBOX: return ElectricCharging.accepts(stack);
            case COMPRESSOR: return AirCompression.validTank(stack);
            case CHEST: return stack != null;
            default: return false;
        }
    }

    boolean validSaved(int slot, ItemStack stack) {
        if (this == ENGINE && slot == 1) return isDiesel(stack) || emptyBucket(stack);
        return valid(slot, stack);
    }
}
