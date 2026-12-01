package zed.tekkitoverhaul.exploration.expedition;

import net.minecraft.src.Block;
import net.minecraft.src.EntityList;
import net.minecraft.src.Item;
import net.minecraft.src.ItemStack;
import net.minecraft.src.ModLoader;
import zed.tekkitoverhaul.config.ZtoConfig;

public final class ExpeditionRegistry {
    static Item hull;
    static Item engine, helm, alternator, belt;
    static ItemStack batBox, wrench;
    static ItemStack waterCell, electrolyzedCell, tinCan, emptyFuelCan, jetpack, foamPack;
    static int compressorId;
    static boolean available;

    private ExpeditionRegistry() {}

    public static void register(ZtoConfig config) {
        int[] ids = {config.expeditionHull, config.expeditionEngine, config.expeditionHelm,
                config.expeditionAlternator, config.expeditionBelt};
        java.util.HashSet<Integer> used = new java.util.HashSet<Integer>();
        for (int id : ids) {
            int stackId = id + 256;
            if (!used.add(stackId) || Item.itemsList[stackId] != null
                    || stackId < Block.blocksList.length && Block.blocksList[stackId] != null) {
                throw new IllegalStateException("Expedition Boat item ID collision: " + stackId);
            }
        }
        if (EntityList.getStringFromID(config.expeditionEntity) != null) {
            throw new IllegalStateException("Expedition Boat entity ID collision: " + config.expeditionEntity);
        }
        ModLoader.registerEntityID(EntityExpeditionBoat.class, "ZTO.ExpeditionBoat", config.expeditionEntity);
        hull = new ItemExpeditionHull(config.expeditionHull);
        engine = component(config.expeditionEngine, "ztoExpeditionEngine", "Inboard Diesel Engine", Item.minecartPowered);
        helm = component(config.expeditionHelm, "ztoExpeditionHelm", "Helm", Item.sign);
        alternator = component(config.expeditionAlternator, "ztoExpeditionAlternator", "Alternator", Item.compass);
        belt = component(config.expeditionBelt, "ztoExpeditionBelt", "Drive Belt", Item.leather);
        compressorId = config.airCompressor;
        ModLoader.addName(hull, "Expedition Boat");
        ModLoader.addRecipe(new ItemStack(hull), "P P", "LBL", "BBB",
                'P', Block.planks, 'L', Block.wood, 'B', Item.boat);
        ModLoader.addRecipe(new ItemStack(helm), " S ", "SIS", "PPP",
                'S', Item.stick, 'I', Item.ingotIron, 'P', Block.planks);
        registerIndustrialRecipes();
        available = ExpeditionHooks.register();
    }

    private static Item component(int id, String key, String name, Item fallback) {
        Item item = new Item(id) {}.setItemName(key).setIconIndex(fallback.getIconFromDamage(0));
        ModLoader.addName(item, name);
        return item;
    }

    private static void registerIndustrialRecipes() {
        try {
            java.lang.reflect.Method get = Class.forName("ic2.api.Items").getMethod("getItem", String.class);
            batBox = ingredient(get, "batBox");
            wrench = ingredient(get, "wrench");
            waterCell = ingredient(get, "waterCell");
            electrolyzedCell = ingredient(get, "electrolyzedWaterCell");
            tinCan = ingredient(get, "tinCan");
            emptyFuelCan = ingredient(get, "fuelCan");
            jetpack = ingredient(get, "jetpack");
            foamPack = ingredient(get, "cfPack");
            OnboardIc2.resolve(get);
            ElectricCharging.resolve();
            ItemStack iron = ingredient(get, "refinedIronIngot");
            ItemStack cable = ingredient(get, "insulatedCopperCableItem");
            ItemStack circuit = ingredient(get, "electronicCircuit");
            ItemStack rubber = ingredient(get, "rubber");
            Item gear = (Item) Class.forName("BuildCraftCore").getField("ironGearItem").get(null);
            Block combustion = (Block) Class.forName("BuildCraftEnergy").getField("engineBlock").get(null);
            Block tank = (Block) Class.forName("BuildCraftFactory").getField("tankBlock").get(null);
            if (gear == null || combustion == null || tank == null) throw new IllegalStateException("Missing BuildCraft components");
            ModLoader.addRecipe(new ItemStack(engine), "RGR", "PEP", "RTR", 'R', iron,
                    'G', gear, 'P', Block.pistonBase, 'E', new ItemStack(combustion, 1, 2), 'T', tank);
            ModLoader.addRecipe(new ItemStack(alternator), "RWR", "WCW", "RGR",
                    'R', iron, 'W', cable, 'C', circuit, 'G', gear);
            ModLoader.addRecipe(new ItemStack(belt), "RSR", "R R", " S ", 'R', rubber, 'S', Item.silk);
        } catch (ReflectiveOperationException failure) {
            ModLoader.getLogger().warning("[ZTO] Expedition Boat industrial recipes need the pinned mod components: " + failure);
        }
    }

    private static ItemStack ingredient(java.lang.reflect.Method get, String name) throws ReflectiveOperationException {
        ItemStack stack = (ItemStack) get.invoke(null, name);
        if (stack == null || stack.getItem() == null) throw new IllegalStateException("Missing IC2 " + name);
        return stack.copy();
    }
}
