package zed.tekkitoverhaul.exploration.abyssal.worldgen;

import java.lang.reflect.Method;
import java.util.EnumSet;
import net.minecraft.src.Block;
import net.minecraft.src.IBlockAccess;
import net.minecraft.src.Item;
import net.minecraft.src.ItemStack;
import net.minecraft.src.TileEntity;
import net.minecraft.src.TileEntityChest;
import net.minecraft.src.World;
import zed.tekkitoverhaul.exploration.abyssal.worldgen.ObservatoryFurnishings.Cell;
import zed.tekkitoverhaul.exploration.abyssal.worldgen.ObservatoryFurnishings.Kind;

/** Pinned IC2 1.97 and BuildCraft 2.2.14 bindings for initial native block placement. */
final class ObservatoryNative {
    private static final EnumSet<Kind> REPORTED = EnumSet.noneOf(Kind.class);

    private ObservatoryNative() {}

    static boolean place(World world, Cell cell) {
        int x = cell.x, y = cell.y, z = cell.z;
        if (world.getBlockId(x, y, z) != Block.waterStill.blockID || world.getBlockMetadata(x, y, z) != 0)
            return false;
        if (cell.kind == Kind.CHEST && !chestSpace(world, cell)) return false;
        try {
            return placeNative(world, cell);
        } catch (ReflectiveOperationException failure) {
            report(cell.kind, failure);
            return false;
        } catch (LinkageError failure) {
            report(cell.kind, failure);
            return false;
        }
    }

    private static void report(Kind kind, Throwable failure) {
        if (REPORTED.add(kind)) System.err.println("[ZTO] Observatory " + kind + " binding unavailable: " + failure);
    }

    private static boolean placeNative(World world, Cell cell) throws ReflectiveOperationException {
        Block block;
        int metadata = 0;
        String tileType;
        Method facing = null;
        Method initialize = null;
        Method createPipe = null;
        ItemStack pipe = null;
        switch (cell.kind) {
            case CHEST:
                block = Block.chest;
                tileType = TileEntityChest.class.getName();
                metadata = cell.facing;
                break;
            case GENERATOR:
            case CABLE:
                boolean cable = cell.kind == Kind.CABLE;
                ItemStack nativeBlock = ic2(cable ? "insulatedCopperCableBlock" : "generator");
                block = nativeBlock == null ? null : registered(nativeBlock.itemID);
                if (block == null || !block.getClass().getName().equals(cable ? "ic2.common.BlockCable"
                        : "ic2.common.BlockGenerator")) return false;
                metadata = nativeBlock.getItemDamage();
                tileType = cable ? "ic2.common.TileEntityCable" : "ic2.common.TileEntityGenerator";
                if (!cable) facing = Class.forName(tileType).getMethod("setFacing", short.class);
                break;
            case ITEM_PIPE:
            case FLUID_PIPE:
                block = buildCraftBlock("BuildCraftTransport", "genericPipeBlock", "buildcraft.transport.BlockGenericPipe");
                pipe = buildCraftItem("BuildCraftTransport",
                        cell.kind == Kind.ITEM_PIPE ? "pipeItemsCobblestone" : "pipeLiquidsStone");
                if (block == null || pipe == null || !pipe.getItem().getClass().getName().equals("buildcraft.transport.ItemPipe"))
                    return false;
                createPipe = block.getClass().getMethod("createPipe", IBlockAccess.class, int.class, int.class,
                        int.class, int.class);
                tileType = "buildcraft.transport.TileGenericPipe";
                break;
            case ENGINE:
                block = buildCraftBlock("BuildCraftEnergy", "engineBlock", "buildcraft.energy.BlockEngine");
                if (block == null) return false;
                tileType = "buildcraft.energy.TileEngine";
                initialize = Class.forName(tileType).getMethod("initialize");
                Class.forName(tileType).getField("orientation");
                metadata = 1; // Steam Engine, with an empty inventory and zero energy.
                break;
            case TANK:
                block = buildCraftBlock("BuildCraftFactory", "tankBlock", "buildcraft.factory.BlockTank");
                tileType = "buildcraft.factory.TileTank";
                break;
            default: return false;
        }
        if (block == null || !block.hasTileEntity(metadata)) return false;
        int x = cell.x, y = cell.y, z = cell.z;
        // BuildCraft's own ItemPipe seeds PersistentWorld before the container is installed.
        if (createPipe != null && createPipe.invoke(null, world, x, y, z, pipe.itemID) == null) return false;
        if (!world.setBlockAndMetadata(x, y, z, block.blockID, metadata)) return false;
        TileEntity tile = world.getBlockTileEntity(x, y, z);
        if (tile == null || !tile.getClass().getName().equals(tileType)) return false;
        if (cell.kind == Kind.CHEST) {
            world.setBlockMetadata(x, y, z, cell.facing);
            ObservatoryLoot.fill((TileEntityChest) tile, cell);
        } else if (facing != null) {
            facing.invoke(tile, (short) cell.facing);
        } else if (initialize != null) {
            tile.getClass().getField("orientation").setInt(tile, cell.facing);
            initialize.invoke(tile);
        } else if (createPipe != null) {
            block.onBlockPlaced(world, x, y, z, cell.facing);
        }
        // Adjacent planned sources should stay still during construction. The owning tiles
        // discover their local connections on native initialization, after all cells are in place.
        world.markBlockNeedsUpdate(x, y, z);
        return true;
    }

    private static boolean chestSpace(World world, Cell cell) {
        int x = cell.x, y = cell.y, z = cell.z;
        int dx = cell.facing == 4 ? -1 : cell.facing == 5 ? 1 : 0;
        int dz = cell.facing == 2 ? -1 : cell.facing == 3 ? 1 : 0;
        return world.getBlockId(x, y + 1, z) == Block.waterStill.blockID
                && world.getBlockId(x + dx, y, z + dz) == Block.waterStill.blockID
                && world.getBlockId(x - 1, y, z) != Block.chest.blockID
                && world.getBlockId(x + 1, y, z) != Block.chest.blockID
                && world.getBlockId(x, y, z - 1) != Block.chest.blockID
                && world.getBlockId(x, y, z + 1) != Block.chest.blockID;
    }

    static ItemStack ic2(String name) {
        try {
            Object stack = Class.forName("ic2.api.Items").getMethod("getItem", String.class).invoke(null, name);
            return stack instanceof ItemStack && ((ItemStack) stack).getItem() != null ? (ItemStack) stack : null;
        } catch (ReflectiveOperationException unavailable) {
            return null;
        } catch (LinkageError unavailable) {
            return null;
        }
    }

    static ItemStack buildCraftItem(String owner, String name) {
        Object value = field(owner, name);
        if (!(value instanceof Item)) return null;
        Item item = (Item) value;
        return Item.itemsList[item.shiftedIndex] == item ? new ItemStack(item) : null;
    }

    private static Block buildCraftBlock(String owner, String name, String expected) {
        Object value = field(owner, name);
        if (!(value instanceof Block)) return null;
        Block block = (Block) value;
        return block.getClass().getName().equals(expected) && registered(block.blockID) == block ? block : null;
    }

    private static Block registered(int id) {
        return id > 0 && id < Block.blocksList.length ? Block.blocksList[id] : null;
    }

    private static Object field(String owner, String name) {
        try {
            return Class.forName(owner).getField(name).get(null);
        } catch (ReflectiveOperationException unavailable) {
            return null;
        } catch (LinkageError unavailable) {
            return null;
        }
    }
}
