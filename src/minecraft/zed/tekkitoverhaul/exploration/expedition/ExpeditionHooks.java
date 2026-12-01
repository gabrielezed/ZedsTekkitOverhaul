package zed.tekkitoverhaul.exploration.expedition;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.src.AxisAlignedBB;
import net.minecraft.src.Entity;
import net.minecraft.src.EntityPlayer;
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
    private static final ThreadLocal<TransportFrame> TRANSPORT = new ThreadLocal<TransportFrame>();
    private static final BiConsumer<Object, Boolean> ENTITY_UPDATES = new BiConsumer<Object, Boolean>() {
        @Override
        public void accept(Object world, Boolean begin) { entityUpdates((World) world, begin); }
    };

    private ExpeditionHooks() {}

    static void noteVessel(World world) { SHIP_WORLDS.put(world, Boolean.TRUE); }

    static boolean register() {
        try {
            Class<?> agent = Class.forName("zed.tekkitoverhaul.agent.ZTOAgent", false, ClassLoader.getSystemClassLoader());
            if (!(Boolean) agent.getMethod("expeditionActive", ClassLoader.class).invoke(null, World.class.getClassLoader())) {
                return false;
            }
            agent.getMethod("registerExpedition", BiConsumer.class, Consumer.class, BiConsumer.class)
                    .invoke(null, COLLISIONS, PICK, ENTITY_UPDATES);
            return true;
        } catch (ReflectiveOperationException unavailable) {
            return false;
        }
    }

    static void beforeCarry(EntityPlayer player) {
        TransportFrame frame = TRANSPORT.get();
        if (frame != null && frame.world == player.worldObj && !frame.starts.containsKey(player)) {
            frame.starts.put(player, new PlayerStart(player));
        }
    }

    private static void entityUpdates(World world, boolean begin) {
        if (begin) {
            if (!world.isRemote && SHIP_WORLDS.containsKey(world)) TRANSPORT.set(new TransportFrame(world));
            else TRANSPORT.remove();
            return;
        }
        TransportFrame frame = TRANSPORT.get();
        TRANSPORT.remove();
        if (frame == null || frame.world != world) return;
        for (Map.Entry<EntityPlayer, PlayerStart> carried : frame.starts.entrySet()) {
            EntityPlayer player = carried.getKey();
            PlayerStart start = carried.getValue();
            // When the boat moved first, the player's tick captured a position already on the moved deck.
            if (player.ticksExisted == start.tick || player.isDead || player.worldObj != world) continue;
            player.prevPosX = player.lastTickPosX = start.x;
            player.prevPosY = player.lastTickPosY = start.y;
            player.prevPosZ = player.lastTickPosZ = start.z;
        }
    }

    private static final class TransportFrame {
        final World world;
        final Map<EntityPlayer, PlayerStart> starts = new IdentityHashMap<EntityPlayer, PlayerStart>();

        TransportFrame(World world) { this.world = world; }
    }

    private static final class PlayerStart {
        final int tick;
        final double x, y, z;

        PlayerStart(EntityPlayer player) {
            tick = player.ticksExisted;
            x = player.posX;
            y = player.posY;
            z = player.posZ;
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
