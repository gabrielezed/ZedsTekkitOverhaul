package zed.tekkitoverhaul.exploration.expedition;

import java.util.WeakHashMap;
import net.minecraft.src.EntityPlayer;
import net.minecraft.src.EnumMovingObjectType;
import net.minecraft.src.ItemBoat;
import net.minecraft.src.ItemStack;
import net.minecraft.src.MathHelper;
import net.minecraft.src.Material;
import net.minecraft.src.MovingObjectPosition;
import net.minecraft.src.Vec3D;
import net.minecraft.src.World;

final class ItemExpeditionHull extends ItemBoat {
    private static final float[] LAUNCH_HEADINGS = {0, 90, -90};
    private final WeakHashMap<EntityPlayer, Integer> lastBlockedMessage = new WeakHashMap<EntityPlayer, Integer>();

    ItemExpeditionHull(int id) {
        super(id);
        setItemName("ztoExpeditionHull");
        setIconIndex(boat.getIconFromDamage(0));
    }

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
        ShipPose aim = new ShipPose(hit.blockX + .5, hit.blockY + 1.03, hit.blockZ + .5, player.rotationYaw);
        if (!findLaunchPose(world, player, boat, aim, hit.blockY)) {
            Integer previous = lastBlockedMessage.get(player);
            if (previous == null || player.ticksExisted - previous >= 40) {
                lastBlockedMessage.put(player, player.ticksExisted);
                player.addChatMessage("Not enough room to launch here. Aim farther from the dock or shore.");
            }
            return stack;
        }
        if (world.spawnEntityInWorld(boat) && !player.capabilities.isCreativeMode) --stack.stackSize;
        return stack;
    }

    private static boolean findLaunchPose(World world, EntityPlayer player, EntityExpeditionBoat boat,
                                          ShipPose aim, int waterY) {
        for (double offset = 0; offset <= 3; offset += .5) {
            double x = aim.worldX(0, offset), z = aim.worldZ(0, offset);
            int blockX = MathHelper.floor_double(x), blockZ = MathHelper.floor_double(z);
            if (!world.blockExists(blockX, waterY, blockZ)
                    || !EntityExpeditionBoat.surfaceWater(world, blockX, waterY, blockZ)) break;
            if (offset > 0 && world.rayTraceBlocks_do(Vec3D.createVector(aim.x, aim.y + .12, aim.z),
                    Vec3D.createVector(x, aim.y + .12, z), false) != null) break;
            for (float turn : LAUNCH_HEADINGS) {
                boat.setLocationAndAngles(x, aim.y, z, aim.yaw + turn, 0);
                if (boat.fits(boat.pose()) && !boat.overlapsPlayer(player)) return true;
            }
        }
        return false;
    }
}
