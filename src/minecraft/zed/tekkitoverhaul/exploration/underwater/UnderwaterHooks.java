package zed.tekkitoverhaul.exploration.underwater;

import java.util.function.BiConsumer;
import java.util.function.Predicate;
import java.util.function.ToIntBiFunction;
import net.minecraft.client.Minecraft;
import net.minecraft.src.AxisAlignedBB;
import net.minecraft.src.EntityPlayer;
import net.minecraft.src.Item;
import net.minecraft.src.ItemStack;
import net.minecraft.src.ModLoader;
import net.minecraft.src.MathHelper;
import net.minecraft.src.World;
import zed.tekkitoverhaul.exploration.abyssal.MarineType;

final class UnderwaterHooks {
    private static final ToIntBiFunction<Object, Integer> OXYGEN_OVERLAY = new ToIntBiFunction<Object, Integer>() {
        @Override
        public int applyAsInt(Object item, Integer field) { return OxygenCharge.overlayValue(item, field); }
    };
    private static final ToIntBiFunction<Object, Integer> BREATH = new ToIntBiFunction<Object, Integer>() {
        @Override
        public int applyAsInt(Object entity, Integer air) { return holdAir(entity, air); }
    };
    private static final Predicate<Object> SWIM = new Predicate<Object>() {
        @Override
        public boolean test(Object entity) {
            if (!(entity instanceof EntityPlayer)) return false;
            EntityPlayer player = (EntityPlayer) entity;
            return !player.worldObj.isRemote && wears(player, 0, UnderwaterRegistry.flippers);
        }
    };
    private static final Predicate<Object> FOG = new Predicate<Object>() {
        @Override
        public boolean test(Object camera) {
            Minecraft client = ModLoader.getMinecraftInstance();
            return client.thePlayer != null && camera == client.thePlayer
                    && wears(client.thePlayer, 3, UnderwaterRegistry.mask);
        }
    };
    private static final Predicate<Object> ENTANGLED = new Predicate<Object>() {
        @Override
        public boolean test(Object entity) {
            if (!(entity instanceof EntityPlayer) || MarineType.TANGLEWEED.block() == null) return false;
            EntityPlayer player = (EntityPlayer) entity;
            World world = player.worldObj;
            AxisAlignedBB box = player.boundingBox;
            int x0 = MathHelper.floor_double(box.minX + 0.001), x1 = MathHelper.floor_double(box.maxX - 0.001);
            int y0 = MathHelper.floor_double(box.minY + 0.001), y1 = MathHelper.floor_double(box.maxY - 0.001);
            int z0 = MathHelper.floor_double(box.minZ + 0.001), z1 = MathHelper.floor_double(box.maxZ - 0.001);
            if (!world.checkChunksExist(x0, y0, z0, x1, y1, z1)) return false;
            int weed = MarineType.TANGLEWEED.block().blockID;
            for (int x = x0; x <= x1; x++) for (int y = y0; y <= y1; y++) for (int z = z0; z <= z1; z++) {
                if (world.getBlockId(x, y, z) == weed) return true;
            }
            return false;
        }
    };

    private UnderwaterHooks() {}

    static void register() {
        try {
            Class<?> agent = Class.forName("zed.tekkitoverhaul.agent.ZTOAgent", false, ClassLoader.getSystemClassLoader());
            agent.getMethod("registerUnderwater", ToIntBiFunction.class, Predicate.class, Predicate.class, float.class, float.class)
                    .invoke(null, BREATH, SWIM, FOG, UnderwaterBalance.SWIM_THRUST, UnderwaterBalance.FOG_DISTANCE);
            agent.getMethod("registerMaskLightmap", BiConsumer.class).invoke(null, MaskLightmap.CALLBACK);
            agent.getMethod("registerSwimEntanglement", Predicate.class).invoke(null, ENTANGLED);
            agent.getMethod("registerOxygenOverlay", ToIntBiFunction.class).invoke(null, OXYGEN_OVERLAY);
        } catch (ReflectiveOperationException unavailable) {
            ModLoader.getLogger().warning("[ZTO] Underwater equipment effects require the matching ZTOAgent: " + unavailable);
        }
    }

    static boolean wears(EntityPlayer player, int slot, Item item) {
        ItemStack stack = player.inventory.armorItemInSlot(slot);
        return stack != null && stack.getItem() == item;
    }

    // Called only inside the native water-air depletion branch, after its Respiration calculation.
    static int holdAir(Object entity, int air) {
        if (!(entity instanceof EntityPlayer)) return -1;
        EntityPlayer player = (EntityPlayer) entity;
        if (player.worldObj.isRemote || player.capabilities.disableDamage || player.capabilities.isCreativeMode) return -1;
        ItemStack tank = player.inventory.armorItemInSlot(2);
        int charge = OxygenCharge.get(tank);
        if (charge == 0) return -1;
        OxygenCharge.set(tank, charge - 1);
        return Math.max(0, air);
    }
}
