package zed.tekkitoverhaul.exploration.abyssal.guardian;

import java.util.Random;
import net.minecraft.src.BiomeGenBase;
import net.minecraft.src.EntityLiving;
import net.minecraft.src.EntityPlayer;
import net.minecraft.src.ModLoader;
import net.minecraft.src.World;
import net.minecraft.src.Vec3D;
import zed.tekkitoverhaul.exploration.abyssal.worldgen.AbyssalWorldgen;
import zed.tekkitoverhaul.exploration.abyssal.worldgen.ObservatorySites;
import zed.tekkitoverhaul.exploration.abyssal.worldgen.ObservatorySites.Site;

/** Separates finite site slots from the occasional solitary open-water encounter. */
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
        if (site != null && site.excludesWild(x, z) && site.ready(world)) {
            EntityAbyssalCustodian.admit(world, player, site);
            materialize(world, player, site);
        }
        long tick = world.getWorldTime();
        if (tick % 100 == 0 || tick % 320 == 0) wild(world, player, x, z, site, tick);
    }

    private static void materialize(World world, EntityPlayer player, Site site) {
        long tick = world.getWorldTime();
        if (!site.canMaterialize(tick)) return;
        for (int slot = 0; slot < site.count(); slot++) {
            if (site.consumed(slot) || site.roomCleared(slot)) continue;
            int[] position = site.home(slot);
            double distance = player.getDistanceSq(position[0] + 0.5, position[1], position[2] + 0.5);
            if (distance < 8 * 8 || distance > 29 * 29) continue;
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

    private static boolean inView(EntityLiving actor, EntityPlayer player) {
        Vec3D look = player.getLook(1);
        double dx = actor.posX - player.posX, dy = actor.posY - player.posY, dz = actor.posZ - player.posZ;
        return dx * look.xCoord + dy * look.yCoord + dz * look.zCoord
                > 0.65 * Math.sqrt(dx * dx + dy * dy + dz * dz) && AquaticPursuit.visible(actor, player);
    }

    private static void wild(World world, EntityPlayer player, int x, int z, Site site, long tick) {
        int y = SwimRoute.floor(player.posY);
        if (site != null && site.excludesWild(x, y, z)) return;
        if (player.posY > 66 || !ocean(world, x, z) || world.countEntities(net.minecraft.src.IMob.class) >= 70) return;
        boolean trench = AbyssalWorldgen.isTrench(world.getBiomeGenForCoords(x, z).biomeID);
        Random random = new Random(world.getSeed() ^ (tick * 0x9E3779B97F4A7C15L)
                ^ ((long) x << 32) ^ (z & 0xffffffffL));
        boolean deepFish = trench && tick % 100 == 0 && player.isInWater() && y <= 56 && random.nextBoolean();
        boolean ordinary = tick % 320 == 0 && random.nextInt(trench ? 7 : 10) == 0;
        if (!deepFish && !ordinary) return;
        int wild = 0, fish = 0;
        for (Object entry : world.getEntitiesWithinAABB(EntityLiving.class, player.boundingBox.expand(48, 48, 48))) {
            EntityLiving actor = (EntityLiving) entry;
            if (!actor.isEntityAlive()) continue;
            if (actor instanceof EntityAbyssalGuardian && !((EntityAbyssalGuardian) actor).siteOwned()) {
                fish++;
                wild++;
            } else if (actor instanceof EntityDiverZombie || actor instanceof EntityDiverSkeleton) wild++;
        }
        if (wild >= 4) return;
        if (deepFish && fish < 2 && placeWild(world, player, new EntityAbyssalGuardian(world), x, y, z, random, true)) return;
        if (!ordinary) return;
        boolean predator = !trench && fish < 2 && random.nextInt(10) == 0;
        int pack = !predator && wild < 3 && random.nextInt(5) == 0 ? 2 : 1;
        for (int i = 0; i < pack; i++) {
            EntityLiving actor = predator ? new EntityAbyssalGuardian(world)
                    : random.nextInt(3) == 0 ? new EntityDiverSkeleton(world) : new EntityDiverZombie(world);
            placeWild(world, player, actor, x, y, z, random, false);
        }
    }

    private static boolean placeWild(World world, EntityPlayer player, EntityLiving actor,
            int x, int y, int z, Random random, boolean trenchFish) {
        boolean predator = actor instanceof EntityAbyssalGuardian;
        int radius = trenchFish ? 24 : 26;
        int near = trenchFish ? 14 : 16;
        for (int attempt = 0; attempt < (trenchFish ? 12 : 6); attempt++) {
            int xx = x + random.nextInt(2 * radius + 1) - radius, zz = z + random.nextInt(2 * radius + 1) - radius;
            if (!ocean(world, xx, zz) || trenchFish && !AbyssalWorldgen.isTrench(world.getBiomeGenForCoords(xx, zz).biomeID))
                continue;
            int yy = Math.min(predator ? 42 : 56, y - (trenchFish ? 1 : 4) + random.nextInt(13) - 6);
            if (yy < (predator ? 12 : 28)) continue;
            double distance = player.getDistanceSq(xx + 0.5, yy, zz + 0.5);
            if (distance < near * near || distance > 34 * 34) continue;
            Site site = ObservatorySites.nearby(world, xx, zz);
            if (site != null && site.excludesWild(xx, yy, zz)) continue;
            actor.setPosition(xx + 0.5, yy + 0.08, zz + 0.5);
            if (!SwimRoute.canInsert(actor) || trenchFish && inView(actor, player)) continue;
            if (predator) ((EntityAbyssalGuardian) actor).home(new int[] {xx, yy, zz}, null, -1);
            if (world.spawnEntityInWorld(actor)) return true;
        }
        return false;
    }

    private static boolean ocean(World world, int x, int z) {
        if (!world.getChunkProvider().chunkExists(x >> 4, z >> 4)) return false;
        BiomeGenBase biome = world.getBiomeGenForCoords(x, z);
        return biome == BiomeGenBase.ocean || AbyssalWorldgen.isTrench(biome.biomeID);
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
