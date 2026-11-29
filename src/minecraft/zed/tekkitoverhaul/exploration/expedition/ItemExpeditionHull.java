package zed.tekkitoverhaul.exploration.expedition;

import net.minecraft.src.EntityPlayer;
import net.minecraft.src.EnumMovingObjectType;
import net.minecraft.src.ItemBoat;
import net.minecraft.src.ItemStack;
import net.minecraft.src.Material;
import net.minecraft.src.MovingObjectPosition;
import net.minecraft.src.Vec3D;
import net.minecraft.src.World;

final class ItemExpeditionHull extends ItemBoat {
    ItemExpeditionHull(int id) {
        super(id);
        setItemName("ztoExpeditionHull");
        setIconIndex(0);
    }

    @Override public String getTextureFile() { return ExpeditionRegistry.ITEM_TEXTURE; }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        if (world.isRemote || stack.stackSize != 1 || player.ridingEntity != null) return stack;
        if (!ExpeditionRegistry.available) {
            player.addChatMessage("The Expedition Boat requires the matching ZTOAgent.");
            return stack;
        }
        Vec3D eye = player.getPosition(1F), look = player.getLook(1F);
        MovingObjectPosition hit = world.rayTraceBlocks_do(eye.addVector(0, 0, 0),
                eye.addVector(look.xCoord * 5, look.yCoord * 5, look.zCoord * 5), true);
        if (hit == null || hit.typeOfHit != EnumMovingObjectType.TILE
                || world.getBlockMaterial(hit.blockX, hit.blockY, hit.blockZ) != Material.water) return stack;
        EntityExpeditionBoat boat = new EntityExpeditionBoat(world);
        double x = hit.blockX + .5, y = hit.blockY + 1.03, z = hit.blockZ + .5;
        boat.setLocationAndAngles(x, y, z, player.rotationYaw, 0);
        if (!boat.fits(boat.pose()) || boat.overlapsPlayer(player)) {
            player.addChatMessage("Launch the Expedition Boat in clear water.");
            return stack;
        }
        if (world.spawnEntityInWorld(boat) && !player.capabilities.isCreativeMode) --stack.stackSize;
        return stack;
    }
}
