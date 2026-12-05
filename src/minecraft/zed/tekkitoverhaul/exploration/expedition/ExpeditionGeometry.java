package zed.tekkitoverhaul.exploration.expedition;

import java.util.List;
import java.util.WeakHashMap;
import net.minecraft.src.AxisAlignedBB;
import net.minecraft.src.Vec3D;
import net.minecraft.src.World;

/** Loaded-vessel queries at the native simulation pose. */
public final class ExpeditionGeometry {
    private static final WeakHashMap<World, Boolean> SHIP_WORLDS = new WeakHashMap<World, Boolean>();

    private ExpeditionGeometry() {}

    static void noteVessel(World world) { SHIP_WORLDS.put(world, Boolean.TRUE); }

    static boolean hasVessel(World world) { return SHIP_WORLDS.containsKey(world); }

    static List nearby(World world, AxisAlignedBB query) {
        // Native chunk entity queries expand by two blocks. This hull reaches beyond that from its origin.
        return world.getEntitiesWithinAABB(EntityExpeditionBoat.class, query.expand(5, 0, 5));
    }

    /** Vertical cover sampled at the caller's own native exposure height. */
    public static boolean overheadCover(World world, double x, double y, double z) {
        return blocksRay(world, x, y, z, x, y + 3, z);
    }

    /** Tests loaded vessel geometry at its simulation pose. Native block queries remain separate. */
    public static boolean blocksRay(World world, double x, double y, double z,
                                    double endX, double endY, double endZ) {
        if (!hasVessel(world)) return false;
        Vec3D start = Vec3D.createVector(x, y, z), end = Vec3D.createVector(endX, endY, endZ);
        AxisAlignedBB ray = AxisAlignedBB.getBoundingBox(Math.min(x, endX), Math.min(y, endY), Math.min(z, endZ),
                Math.max(x, endX), Math.max(y, endY), Math.max(z, endZ)).expand(.01, .01, .01);
        for (Object value : nearby(world, ray)) {
            EntityExpeditionBoat boat = (EntityExpeditionBoat) value;
            if (!boat.isDead && boat.hit(start, end, boat.pose()) != null) return true;
        }
        return false;
    }
}
