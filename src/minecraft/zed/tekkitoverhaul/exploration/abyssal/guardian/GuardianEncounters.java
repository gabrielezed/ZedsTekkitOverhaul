package zed.tekkitoverhaul.exploration.abyssal.guardian;

import net.minecraft.src.EntityLiving;
import net.minecraft.src.EntityPlayer;
import net.minecraft.src.ModLoader;
import net.minecraft.src.World;
import net.minecraft.src.Vec3D;
import zed.tekkitoverhaul.exploration.abyssal.worldgen.ObservatorySites;
import zed.tekkitoverhaul.exploration.abyssal.worldgen.ObservatorySites.Site;

/** Separates finite site slots from bounded open-water encounters. */
public final class GuardianEncounters {
    private static final int[][] ALTERNATIVES = {{0,0,0}, {1,0,0}, {-1,0,0}, {0,1,0}, {0,0,1}, {0,0,-1}};

    private GuardianEncounters() {}

    public static void register() {
        register(EntityAbyssalGuardian.class, EntityAbyssalGuardian.NAME, "Abyssal Fangfish");
        register(EntityDiverZombie.class, EntityDiverZombie.NAME, "Diver Zombie");
        register(EntityDiverSkeleton.class, EntityDiverSkeleton.NAME, "Diver Skeleton");
        register(EntityAbyssalEnderkin.class, EntityAbyssalEnderkin.NAME, "Abyssal Enderkin");
        register(EntityAbyssalCustodian.class, EntityAbyssalCustodian.NAME, "Abyssal Custodian");
        ModLoader.registerEntityID(DiverArrow.class, "ZTO.DiverArrow", ModLoader.getUniqueEntityId());
    }

    private static void register(Class<? extends EntityLiving> type, String id, String name) {
        ModLoader.registerEntityID(type, id, ModLoader.getUniqueEntityId());
        ModLoader.addLocalization("entity." + id + ".name", name);
    }

    public static void tick(World world, EntityPlayer player) {
        if (!ObservatorySites.supported(world) || player == null || player.worldObj != world
                || !player.isEntityAlive() || player.capabilities.disableDamage || world.difficultySetting == 0
                || world.getWorldTime() % 20 != 0) return;
        int x = SwimRoute.floor(player.posX), z = SwimRoute.floor(player.posZ);
        Site site = ObservatorySites.nearby(world, x, z);
        if (site != null && site.excludesWild(x, z)) {
            boolean ready = site.ready(world);
            if (ready) EntityAbyssalCustodian.admit(world, player, site);
            if (ready || site.usesLocalPatrols()) materialize(world, player, site);
        }
        long tick = world.getWorldTime();
        if (tick % 100 == 0 || tick % 120 == 0 || tick % 320 == 0) WildAquaticEncounters.tick(world, player, x, z, site, tick);
    }

    private static void materialize(World world, EntityPlayer player, Site site) {
        long tick = world.getWorldTime();
        if (!site.canMaterialize(tick)) return;
        for (int slot = 0; slot < site.count(); slot++) {
            if (site.consumed(slot) || site.roomCleared(slot)) continue;
            int[] position = site.home(slot);
            double distance = player.getDistanceSq(position[0] + 0.5, position[1], position[2] + 0.5);
            if (distance < 8 * 8 || distance > 29 * 29) continue;
            if (site.usesLocalPatrols() && !site.patrolReady(world, slot)) continue;
            EntityLiving actor;
            if (site.revision() == 1) {
                EntityAbyssalGuardian legacy = new EntityAbyssalGuardian(world);
                legacy.home(position, site, slot);
                actor = legacy;
            } else {
                EntityAbyssalEnderkin minion = new EntityAbyssalEnderkin(world);
                minion.home(position, site, slot);
                actor = minion;
            }
            for (int[] offset : ALTERNATIVES) {
                if (site.usesLocalPatrols() && !site.patrolPosition(slot, position[0] + offset[0],
                        position[1] + offset[1], position[2] + offset[2])) continue;
                actor.setPosition(position[0] + 0.5 + offset[0], position[1] + 0.08 + offset[1],
                        position[2] + 0.5 + offset[2]);
                if (!SwimRoute.canInsert(actor) || inView(actor, player)) continue;
                if (site.reserve(slot)) {
                    site.materialized(tick);
                    if (!world.spawnEntityInWorld(actor)) site.finish(slot, false);
                }
                return;
            }
        }
    }

    static boolean inView(EntityLiving actor, EntityPlayer player) {
        Vec3D look = player.getLook(1);
        double dx = actor.posX - player.posX, dy = actor.posY - player.posY, dz = actor.posZ - player.posZ;
        return dx * look.xCoord + dy * look.yCoord + dz * look.zCoord
                > 0.65 * Math.sqrt(dx * dx + dy * dy + dz * dz) && AquaticPursuit.visible(actor, player);
    }

    static int casters(EntityPlayer player, boolean casting) {
        int count = 0;
        for (Object entry : player.worldObj.getEntitiesWithinAABB(EntityAbyssalEnderkin.class,
                player.boundingBox.expand(32, 32, 32))) {
            EntityAbyssalEnderkin actor = (EntityAbyssalEnderkin) entry;
            if (actor.engages(player) && (!casting || actor.casting() > 0)) count++;
        }
        return count;
    }

    static boolean mayEngage(EntityAbyssalEnderkin actor, EntityPlayer player) {
        int limit = custodianPressure(player) > 0 ? 2 : 3;
        for (Object entry : player.worldObj.getEntitiesWithinAABB(EntityAbyssalEnderkin.class,
                player.boundingBox.expand(32, 32, 32))) {
            EntityAbyssalEnderkin ally = (EntityAbyssalEnderkin) entry;
            if (ally != actor && ally.engages(player) && (!actor.engages(player) || ally.entityId < actor.entityId)
                    && --limit == 0) return false;
        }
        return true;
    }

    static int castLimit(EntityPlayer player) { return custodianPressure(player) == 2 ? 1 : 2; }

    private static int custodianPressure(EntityPlayer player) {
        int pressure = 0;
        for (Object entry : player.worldObj.getEntitiesWithinAABB(EntityAbyssalCustodian.class,
                player.boundingBox.expand(19, 19, 19))) {
            pressure = Math.max(pressure, ((EntityAbyssalCustodian) entry).combatPressure(player));
        }
        return pressure;
    }

    static int engagements(EntityPlayer player) {
        int count = 0;
        for (Object entry : player.worldObj.getEntitiesWithinAABB(EntityAbyssalGuardian.class,
                player.boundingBox.expand(33, 33, 33))) {
            if (((EntityAbyssalGuardian) entry).engages(player)) count++;
        }
        return count;
    }
}
