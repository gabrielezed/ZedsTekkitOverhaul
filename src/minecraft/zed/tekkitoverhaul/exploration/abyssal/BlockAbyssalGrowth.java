package zed.tekkitoverhaul.exploration.abyssal;

import java.util.Random;
import net.minecraft.src.AxisAlignedBB;
import net.minecraft.src.Block;
import net.minecraft.src.EntityPlayer;
import net.minecraft.src.Material;
import net.minecraft.src.World;

/** Solid structural growth and cutout fronds in the ordinary Forge block pass. */
final class BlockAbyssalGrowth extends Block {
    static final int SUBMERGED = 8;
    private final boolean canopy, vent;

    BlockAbyssalGrowth(int id, int texture, String key, boolean canopy, boolean vent) {
        super(id, texture, canopy ? Material.water : Material.rock);
        this.canopy = canopy;
        this.vent = vent;
        setBlockName("zto." + key);
        setHardness(canopy ? 0.2F : 1.5F);
        setResistance(canopy ? 0.4F : 6.0F);
        setStepSound(canopy ? soundGrassFootstep : soundStoneFootstep);
        setLightOpacity(canopy ? 1 : 255);
    }

    @Override public boolean isOpaqueCube() { return blockMaterial != null && blockMaterial != Material.water; }
    @Override public boolean renderAsNormalBlock() { return !canopy; }
    @Override public int getRenderType() { return canopy ? 1 : 0; }
    @Override public String getTextureFile() { return BlockAbyssalMaterial.TEXTURE; }

    @Override public int getBlockTextureFromSide(int side) {
        if (blockIndexInTexture == 25 && side < 2) return 26;
        if (blockIndexInTexture == 28 && side == 1) return 29;
        return blockIndexInTexture;
    }

    @Override public AxisAlignedBB getCollisionBoundingBoxFromPool(World world, int x, int y, int z) {
        return canopy ? null : super.getCollisionBoundingBoxFromPool(world, x, y, z);
    }

    @Override public boolean canPlaceBlockAt(World world, int x, int y, int z) {
        if (canopy) return source(world, x, y, z) && wet(world, x, y + 1, z);
        return source(world, x, y, z) || super.canPlaceBlockAt(world, x, y, z);
    }

    @Override public void onBlockPlaced(World world, int x, int y, int z, int side) {
        if (canopy || wet(world, x, y + 1, z)) {
            world.setBlockMetadataWithNotify(x, y, z, SUBMERGED);
        }
    }

    @Override public boolean removeBlockByPlayer(World world, EntityPlayer player, int x, int y, int z) {
        if (world.getBlockMetadata(x, y, z) == SUBMERGED && touchingWater(world, x, y, z))
            return world.setBlockWithNotify(x, y, z, Block.waterStill.blockID);
        return super.removeBlockByPlayer(world, player, x, y, z);
    }

    private static boolean touchingWater(World world, int x, int y, int z) {
        return wet(world, x, y + 1, z) || wet(world, x, y - 1, z)
                || wet(world, x - 1, y, z) || wet(world, x + 1, y, z)
                || wet(world, x, y, z - 1) || wet(world, x, y, z + 1);
    }

    private static boolean wet(World world, int x, int y, int z) {
        return world.blockExists(x, y, z) && world.getBlockMaterial(x, y, z) == Material.water;
    }

    private static boolean source(World world, int x, int y, int z) {
        if (!world.blockExists(x, y, z)) return false;
        int id = world.getBlockId(x, y, z);
        return (id == Block.waterStill.blockID || id == Block.waterMoving.blockID)
                && world.getBlockMetadata(x, y, z) == 0;
    }

    @Override public void randomDisplayTick(World world, int x, int y, int z, Random random) {
        if (!vent || random.nextInt(7) != 0 || !wet(world, x, y + 1, z)) return;
        world.spawnParticle("bubble", x + 0.35 + random.nextFloat() * 0.3, y + 1.12, z + 0.5, 0, 0.075, 0);
        if (random.nextInt(3) == 0) world.spawnParticle("suspended", x + 0.6, y + 1.55, z + 0.4, 0, 0, 0);
        if (random.nextInt(44) == 0)
            world.playSoundEffect(x + 0.5, y + 1, z + 0.5, "liquid.water", 0.27F, 0.52F);
    }
}
