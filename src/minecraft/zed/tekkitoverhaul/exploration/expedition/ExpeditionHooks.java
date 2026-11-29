package zed.tekkitoverhaul.exploration.expedition;

import java.util.List;
import java.util.WeakHashMap;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.src.AxisAlignedBB;
import net.minecraft.src.Entity;
import net.minecraft.src.ModLoader;
import net.minecraft.src.MovingObjectPosition;
import net.minecraft.src.Vec3D;
import net.minecraft.src.World;

final class ExpeditionHooks {
    private static final WeakHashMap<World, Boolean> SHIP_WORLDS = new WeakHashMap<World, Boolean>();
    private static final BiConsumer<Object[], List<?>> COLLISIONS = new BiConsumer<Object[], List<?>>() {
        @Override
        public void accept(Object[] context, List<?> out) { addCollisions(context, out); }
    };
    private static final Consumer<Float> PICK = new Consumer<Float>() {
        @Override
        public void accept(Float tick) { pick(tick); }
    };

    private ExpeditionHooks() {}

    static void noteVessel(World world) { SHIP_WORLDS.put(world, Boolean.TRUE); }

    static boolean register() {
        try {
            Class<?> agent = Class.forName("zed.tekkitoverhaul.agent.ZTOAgent", false, ClassLoader.getSystemClassLoader());
            if (!(Boolean) agent.getMethod("expeditionActive", ClassLoader.class).invoke(null, World.class.getClassLoader())) {
                return false;
            }
            agent.getMethod("registerExpedition", BiConsumer.class, Consumer.class).invoke(null, COLLISIONS, PICK);
            return true;
        } catch (ReflectiveOperationException unavailable) {
            return false;
        }
    }

    @SuppressWarnings("unchecked")
    private static void addCollisions(Object[] context, List<?> out) {
        World world = (World) context[0];
        if (!SHIP_WORLDS.containsKey(world)) return;
        AxisAlignedBB query = (AxisAlignedBB) context[2];
        for (Object value : nearby(world, query)) {
            EntityExpeditionBoat boat = (EntityExpeditionBoat) value;
            if (boat != context[1] && !boat.isDead && !boat.transporting) {
                boat.addCollisions(query, (List<AxisAlignedBB>) out);
            }
        }
    }

    private static List nearby(World world, AxisAlignedBB query) {
        // Native chunk entity queries expand by two blocks. This hull reaches beyond that from its origin.
        return world.getEntitiesWithinAABB(EntityExpeditionBoat.class, query.expand(5, 0, 5));
    }

    private static void pick(float tick) {
        Minecraft client = ModLoader.getMinecraftInstance();
        if (client == null || client.theWorld == null || !SHIP_WORLDS.containsKey(client.theWorld)
                || client.theWorld.isRemote || client.renderViewEntity == null) return;
        double reach = client.playerController.getBlockReachDistance();
        Vec3D start = client.renderViewEntity.getPosition(tick), look = client.renderViewEntity.getLook(tick);
        Vec3D end = start.addVector(look.xCoord * reach, look.yCoord * reach, look.zCoord * reach);
        MovingObjectPosition nativeHit = client.objectMouseOver;
        double limit = nativeHit == null ? reach * reach : start.squareDistanceTo(nativeHit.hitVec);
        AxisAlignedBB ray = AxisAlignedBB.getBoundingBox(Math.min(start.xCoord, end.xCoord), Math.min(start.yCoord, end.yCoord),
                Math.min(start.zCoord, end.zCoord), Math.max(start.xCoord, end.xCoord), Math.max(start.yCoord, end.yCoord),
                Math.max(start.zCoord, end.zCoord)).expand(.01, .01, .01);
        for (Object value : nearby(client.theWorld, ray)) {
            EntityExpeditionBoat boat = (EntityExpeditionBoat) value;
            if (boat.isDead) continue;
            ShipPose pose = boat.pose(tick);
            EntityExpeditionBoat.Hit hit = boat.hit(start, end, pose);
            if (hit == null || hit.distance >= limit) continue;
            limit = hit.distance;
            MovingObjectPosition selected = new MovingObjectPosition(boat);
            selected.hitVec = pose.world(hit.point);
            selected.subHit = hit.index;
            client.objectMouseOver = selected;
        }
    }
}
