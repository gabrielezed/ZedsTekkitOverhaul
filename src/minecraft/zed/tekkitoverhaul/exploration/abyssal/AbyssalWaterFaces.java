package zed.tekkitoverhaul.exploration.abyssal;

import java.util.function.BiPredicate;
import net.minecraft.src.Block;
import net.minecraft.src.IBlockAccess;
import net.minecraft.src.Facing;
import net.minecraft.src.Material;

/** Masks legacy water quads at flooded Abyssal masonry and furnishing joins. */
public final class AbyssalWaterFaces {
    private static final BiPredicate<Object, int[]> OPEN_FACE = new BiPredicate<Object, int[]>() {
        @Override public boolean test(Object access, int[] xyz) {
            return allowsFace((IBlockAccess) access, xyz[0], xyz[1], xyz[2], xyz[3]);
        }
    };

    private AbyssalWaterFaces() {}

    public static void register() {
        try {
            Class<?> agent = Class.forName("zed.tekkitoverhaul.agent.ZTOAgent", false, ClassLoader.getSystemClassLoader());
            agent.getMethod("registerWaterFaces", Object.class, Object.class, BiPredicate.class)
                    .invoke(null, Block.waterStill, Block.waterMoving, OPEN_FACE);
        } catch (ReflectiveOperationException unavailable) {
            System.err.println("[ZTO] Abyssal water face culling requires the matching agent.");
        }
    }

    public static boolean allowsFace(IBlockAccess access, int x, int y, int z, int side) {
        int nx = x + Facing.offsetsXForSide[side];
        int ny = y + Facing.offsetsYForSide[side];
        int nz = z + Facing.offsetsZForSide[side];
        Block neighbor = block(access, nx, ny, nz);
        if (side == 1 && (solidMasonry(neighbor)
                || neighbor instanceof BlockAbyssalGrowth && neighbor.isOpaqueCube())) return false;
        if (partial(neighbor)) {
            return allowsPartialFace(access, x, y, z, nx, ny, nz, side, neighbor)
                    && !floodedAlcove(access, x, y, z, nx, ny, nz, side);
        }
        return !furnishing(neighbor, side)
                || !(floodedFurnishingJoin(access, x, y, z, nx, ny, nz, side)
                        || floodedAlcove(access, x, y, z, nx, ny, nz, side))
                || !touchesMasonry(access, nx, ny, nz, side ^ 1);
    }

    private static boolean allowsPartialFace(IBlockAccess access, int x, int y, int z,
            int nx, int ny, int nz, int side, Block neighbor) {
        if (side >= 2) {
            boolean floodedOverNeighbor = wet(access, nx, ny + 1, nz);
            boolean alongside = wetAlongside(access, nx, ny, nz, side ^ 1);
            if (wet(access, x, y + 1, z)) {
                // A full column on an inset base can displace the water above the base.
                boolean wrapsColumn = neighbor == AbyssalRegistry.MaterialType.PEDESTAL.block()
                        && solidMasonry(block(access, nx, ny + 1, nz))
                        && wetAlongside(access, nx, ny + 1, nz, side ^ 1);
                return !(floodedOverNeighbor || alongside || wrapsColumn);
            }
            // Keep an exposed shallow pool's side. A ceiling can also enclose the uppermost source.
            return !(alongside && wet(access, x, y - 1, z) && (floodedOverNeighbor
                    || solidMasonry(block(access, x, y + 1, z))));
        }
        // The volume above a low block is visually continuous only if the nearby cells are flooded.
        if (wet(access, nx, ny + (side == 1 ? 1 : -1), nz)) return false;
        if (side == 0) {
            // Water can cover the width of a slab landing while the slab layer itself is dry.
            if (!wet(access, x, y + 1, z)) {
                // A water layer between stacked shelves continues into the adjacent flooded aisle.
                if (!partial(block(access, x, y + 1, z))) return true;
                for (int edge = 2; edge < 6; edge++) {
                    int wx = x + Facing.offsetsXForSide[edge], wz = z + Facing.offsetsZForSide[edge];
                    if (wet(access, wx, y, wz) && wet(access, wx, y + 1, wz)) return false;
                }
                return true;
            }
            if (wetAlongside(access, x, y, z, -1)) return false;
        }
        return !wetAlongside(access, nx, ny, nz, -1);
    }

    private static boolean furnishing(Block block, int side) {
        if (block == null) return false;
        if (block == Block.chest || block == Block.fenceIron || block == Block.thinGlass) return true;
        if (side == 1 && (block == Block.bookShelf || block == Block.workbench || block == Block.planks
                || block == Block.cobblestoneMossy)) return true;
        String type = block.getClass().getName();
        return type.equals("ic2.common.BlockCable")
                || side == 1 && type.equals("ic2.common.BlockGenerator")
                || type.equals("buildcraft.transport.BlockGenericPipe")
                || type.equals("buildcraft.energy.BlockEngine")
                || type.equals("buildcraft.factory.BlockTank");
    }

    private static boolean floodedFurnishingJoin(IBlockAccess access, int x, int y, int z,
            int nx, int ny, int nz, int side) {
        boolean covered = true;
        if (side >= 2) {
            // Keep the side of a surface source and the contact on a pane with air behind it.
            Block overhead = block(access, x, y + 1, z);
            covered = wet(access, x, y + 1, z) || solidMasonry(overhead);
            if (!covered && !partial(overhead)) return false;
            if (access.getBlockId(2 * nx - x, ny, 2 * nz - z) == 0) return false;
        }
        // The two water cells on a perpendicular edge connect the source to water past the furnishing.
        for (int edge = 0; edge < 6; edge++) {
            if ((edge >> 1) == (side >> 1)) continue;
            int dx = Facing.offsetsXForSide[edge], dy = Facing.offsetsYForSide[edge], dz = Facing.offsetsZForSide[edge];
            if (wet(access, x + dx, y + dy, z + dz) && wet(access, nx + dx, ny + dy, nz + dz)
                    // A low grate can cover the source while the water continues above its exposed edge.
                    && (covered || wet(access, x + dx, y + 1, z + dz))) {
                return true;
            }
        }
        return false;
    }

    /** Mixed pillar, grate and furnishing corners can cover the direct route around a face. */
    private static boolean floodedAlcove(IBlockAccess access, int x, int y, int z,
            int nx, int ny, int nz, int side) {
        boolean reachesFloodedWater = false;
        for (int face = 0; face < 6; face++) {
            int dx = Facing.offsetsXForSide[face], dy = Facing.offsetsYForSide[face], dz = Facing.offsetsZForSide[face];
            if (face != side) {
                Block sourceEdge = block(access, x + dx, y + dy, z + dz);
                if (!boundsWater(sourceEdge)) return false;
                if (sourceEdge.blockMaterial == Material.water
                        && boundsWater(block(access, x + dx, y + dy + 1, z + dz))) reachesFloodedWater = true;
            }
            if (face != (side ^ 1) && !boundsWater(block(access, nx + dx, ny + dy, nz + dz))) return false;
            // Dry shoulders beside the cap leave a real water edge around a column or grate.
            if (side >= 2 && face >= 2 && (face >> 1) != (side >> 1)
                    && !boundsWater(block(access, nx + dx, ny + 1, nz + dz))) return false;
        }
        return reachesFloodedWater;
    }

    private static boolean boundsWater(Block block) {
        return block != null && (block.blockMaterial == Material.water || block.isOpaqueCube()
                || partial(block) || furnishing(block, 1));
    }

    private static boolean touchesMasonry(IBlockAccess access, int x, int y, int z, int sourceFace) {
        // Limit the native furnishing exception to pieces touching Abyssal architecture.
        for (int face = 0; face < 6; face++) {
            if (face == sourceFace) continue;
            Block support = block(access, x + Facing.offsetsXForSide[face], y + Facing.offsetsYForSide[face],
                    z + Facing.offsetsZForSide[face]);
            if (solidMasonry(support) || partial(support)) return true;
        }
        return false;
    }

    private static boolean partial(Block block) {
        return block instanceof AbyssalArchitecture.Partial || block instanceof AbyssalArchitecture.Stairs;
    }

    private static Block block(IBlockAccess access, int x, int y, int z) {
        return Block.blocksList[access.getBlockId(x, y, z)];
    }

    private static boolean wetAlongside(IBlockAccess access, int x, int y, int z, int exclude) {
        for (int side = 2; side < 6; side++) {
            if (side != exclude && wet(access, x + Facing.offsetsXForSide[side], y, z + Facing.offsetsZForSide[side]))
                return true;
        }
        return false;
    }

    private static boolean solidMasonry(Block block) {
        return block instanceof BlockAbyssalMaterial && block.isOpaqueCube() && block.blockMaterial == Material.rock;
    }

    private static boolean wet(IBlockAccess access, int x, int y, int z) {
        return access.getBlockMaterial(x, y, z) == Material.water;
    }
}
