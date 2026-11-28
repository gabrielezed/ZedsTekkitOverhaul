package zed.tekkitoverhaul.exploration.abyssal.guardian;

import java.util.Map;
import java.util.Random;
import java.util.WeakHashMap;
import net.minecraft.src.BiomeGenBase;
import net.minecraft.src.EntityLiving;
import net.minecraft.src.EntityPlayer;
import net.minecraft.src.IMob;
import net.minecraft.src.Material;
import net.minecraft.src.World;
import zed.tekkitoverhaul.exploration.abyssal.worldgen.AbyssalWorldgen;
import zed.tekkitoverhaul.exploration.abyssal.worldgen.ObservatorySites;
import zed.tekkitoverhaul.exploration.abyssal.worldgen.ObservatorySites.Site;

/** Natural admissions only. Observatory slot actors have their own ledger. */
public final class WildAquaticEncounters {
    private static final int MIN_TRENCH_Y = 12;
    private static final int HOSTILE_LIMIT = 70;
    private static final int[][] SIDES = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
    private static final boolean DEV = Boolean.getBoolean("zto.dev");
    private static final Map<World, Census> DIAGNOSTICS = new WeakHashMap<World, Census>();

    private enum Species {
        FANGFISH(2), ZOMBIE(3), SKELETON(2);

        final int limit;
        Species(int limit) { this.limit = limit; }

        EntityLiving create(World world) {
            switch (this) {
                case FANGFISH: return new EntityAbyssalGuardian(world);
                case ZOMBIE: return new EntityDiverZombie(world);
                default: return new EntityDiverSkeleton(world);
            }
        }
    }

    private enum Event {
        FISH_EVALUATION, UNDEAD_EVALUATION, OCEAN_EVALUATION, TICKET, NATIVE_CAP, LOCAL_CAP,
        HABITAT, DEPTH, UNLOADED, WATER, CLEARANCE, OBSERVATORY, DISTANCE, VISIBLE, INSERTION,
        FANGFISH, ZOMBIE, SKELETON
    }

    private static final class Census {
        private final int[] counts = new int[Event.values().length];

        int count(Event event) { return counts[event.ordinal()]; }

        static void add(Census census, Event event) {
            if (census != null && census.counts[event.ordinal()] < Integer.MAX_VALUE)
                census.counts[event.ordinal()]++;
        }
    }

    private WildAquaticEncounters() {}

    private static Census census(World world) {
        if (!DEV) return null;
        Census census = DIAGNOSTICS.get(world);
        if (census == null) {
            census = new Census();
            DIAGNOSTICS.put(world, census);
        }
        return census;
    }

    public static String[] diagnostics(World world) {
        Census c = DIAGNOSTICS.get(world);
        if (c == null) return new String[] {"No wild aquatic evaluations in this session"};
        return new String[] {
            "Evaluations: fish " + c.count(Event.FISH_EVALUATION) + " / diver " + c.count(Event.UNDEAD_EVALUATION)
                    + " / ocean " + c.count(Event.OCEAN_EVALUATION) + " | Tickets " + c.count(Event.TICKET),
            "Spawned: fish " + c.count(Event.FANGFISH) + " / zombie " + c.count(Event.ZOMBIE)
                    + " / skeleton " + c.count(Event.SKELETON),
            "Caps: native " + c.count(Event.NATIVE_CAP) + " / local " + c.count(Event.LOCAL_CAP),
            "Habitat " + c.count(Event.HABITAT) + " / depth " + c.count(Event.DEPTH)
                    + " / unloaded " + c.count(Event.UNLOADED) + " / water " + c.count(Event.WATER),
            "Clearance " + c.count(Event.CLEARANCE) + " / ruin " + c.count(Event.OBSERVATORY)
                    + " / distance " + c.count(Event.DISTANCE),
            "Visible " + c.count(Event.VISIBLE) + " / native insertion " + c.count(Event.INSERTION)
        };
    }

    static void tick(World world, EntityPlayer player, int x, int z, Site site, long tick) {
        if (player.posY > 66 || !world.getChunkProvider().chunkExists(x >> 4, z >> 4)) return;
        BiomeGenBase biome = world.getBiomeGenForCoords(x, z);
        boolean trench = AbyssalWorldgen.isTrench(biome.biomeID);
        if (!trench && biome != BiomeGenBase.ocean) return;
        Census census = census(world);
        int y = SwimRoute.floor(player.posY);
        long seed = world.getSeed() ^ tick * 0x9E3779B97F4A7C15L ^ ((long) x << 32) ^ (z & 0xffffffffL);
        Random fish = new Random(seed);
        Random undead = new Random(seed ^ 0xAAC51BE83043B5BDL);
        boolean fishTicket = false, undeadTicket = false;
        if (trench && tick % 100 == 0) {
            Census.add(census, Event.FISH_EVALUATION);
            fishTicket = y <= 56 && player.isInWater() && fish.nextBoolean();
        }
        if (trench && tick % 120 == 0) {
            Census.add(census, Event.UNDEAD_EVALUATION);
            undeadTicket = y <= 60 && player.isInWater() && undead.nextInt(3) == 0;
        } else if (!trench && tick % 320 == 0) {
            Census.add(census, Event.OCEAN_EVALUATION);
            undeadTicket = undead.nextInt(10) == 0;
        }
        if (!fishTicket && !undeadTicket) return;
        if (fishTicket) Census.add(census, Event.TICKET);
        if (undeadTicket) Census.add(census, Event.TICKET);
        if (site != null && site.excludesWild(x, y, z)) {
            Census.add(census, Event.OBSERVATORY);
            return;
        }
        int hostile = world.countEntities(IMob.class);
        if (hostile >= HOSTILE_LIMIT) {
            Census.add(census, Event.NATIVE_CAP);
            return;
        }
        int[] local = new int[3];
        for (Object entry : world.getEntitiesWithinAABB(EntityLiving.class, player.boundingBox.expand(48, 48, 48))) {
            EntityLiving actor = (EntityLiving) entry;
            if (!actor.isEntityAlive()) continue;
            if (actor instanceof EntityAbyssalGuardian && !((EntityAbyssalGuardian) actor).siteOwned())
                local[Species.FANGFISH.ordinal()]++;
            else if (actor instanceof EntityDiverZombie) local[Species.ZOMBIE.ordinal()]++;
            else if (actor instanceof EntityDiverSkeleton) local[Species.SKELETON.ordinal()]++;
        }
        int total = local[0] + local[1] + local[2];
        int limit = trench ? 6 : 4;
        Species[] group = undeadTicket ? composition(undead, trench, local[0]) : new Species[0];
        if (fishTicket && placeActor(world, player, Species.FANGFISH, x, y, z, null, fish, true,
                census, local, total, limit) != null) {
            total++;
            hostile++;
        }
        EntityLiving first = null;
        for (Species species : group) {
            if (hostile >= HOSTILE_LIMIT) {
                Census.add(census, Event.NATIVE_CAP);
                return;
            }
            EntityLiving actor = placeActor(world, player, species, x, y, z, first, undead, trench,
                    census, local, total, limit);
            if (actor != null) {
                if (first == null) first = actor;
                total++;
                hostile++;
            }
        }
    }

    private static Species[] composition(Random random, boolean trench, int fish) {
        if (!trench) {
            if (fish < Species.FANGFISH.limit && random.nextInt(10) == 0) return new Species[] {Species.FANGFISH};
            Species first = random.nextInt(3) == 0 ? Species.SKELETON : Species.ZOMBIE;
            if (random.nextInt(5) == 0)
                return new Species[] {first, random.nextInt(3) == 0 ? Species.SKELETON : Species.ZOMBIE};
            return new Species[] {first};
        }
        int roll = random.nextInt(100);
        if (roll < 5) return new Species[] {Species.ZOMBIE, Species.ZOMBIE, Species.SKELETON};
        if (roll < 20) return new Species[] {Species.ZOMBIE, Species.SKELETON};
        if (roll < 34) return new Species[] {Species.ZOMBIE, Species.ZOMBIE};
        return new Species[] {roll >= 78 ? Species.SKELETON : Species.ZOMBIE};
    }

    private static EntityLiving placeActor(World world, EntityPlayer player, Species species, int x, int y, int z,
            EntityLiving first, Random random, boolean trench, Census census, int[] local, int total, int limit) {
        if (total >= limit || local[species.ordinal()] >= species.limit) {
            Census.add(census, Event.LOCAL_CAP);
            return null;
        }
        EntityLiving actor = species.create(world);
        if (!search(world, player, actor, species, x, y, z, first, random, trench, census)) return null;
        local[species.ordinal()]++;
        Census.add(census, Event.values()[Event.FANGFISH.ordinal() + species.ordinal()]);
        return actor;
    }

    private static boolean search(World world, EntityPlayer player, EntityLiving actor, Species species,
            int x, int y, int z, EntityLiving first, Random random, boolean trench, Census census) {
        boolean fish = species == Species.FANGFISH;
        int radius = first != null ? 7 : fish && trench ? 24 : 26;
        int attempts = !trench ? 6 : fish ? 12 : 16;
        int near = trench ? 14 : 16, far = trench && !fish ? 32 : 34;
        for (int i = 0; i < attempts; i++) {
            int xx = (first == null ? x : SwimRoute.floor(first.posX)) + random.nextInt(radius * 2 + 1) - radius;
            int zz = (first == null ? z : SwimRoute.floor(first.posZ)) + random.nextInt(radius * 2 + 1) - radius;
            if (!world.getChunkProvider().chunkExists(xx >> 4, zz >> 4)) {
                Census.add(census, Event.UNLOADED);
                continue;
            }
            BiomeGenBase biome = world.getBiomeGenForCoords(xx, zz);
            if (!AbyssalWorldgen.isTrench(biome.biomeID) && (trench || biome != BiomeGenBase.ocean)) {
                Census.add(census, Event.HABITAT);
                continue;
            }
            int yy;
            if (fish || !trench) {
                yy = Math.min(fish ? 42 : 56, y - (trench ? 1 : 4) + random.nextInt(13) - 6);
            } else {
                int base = first == null ? y : SwimRoute.floor(first.posY);
                boolean seabed = first == null && i % 3 < (species == Species.ZOMBIE ? 2 : 1);
                yy = Math.max(MIN_TRENCH_Y, Math.min(56, base + random.nextInt(first == null ? 25 : 11)
                        - (first == null ? 12 : 5)));
                if (seabed || world.getBlockMaterial(xx, yy, zz) != Material.water)
                    yy = terrace(world, xx, base, zz, random);
                if (yy < 0) {
                    Census.add(census, Event.WATER);
                    continue;
                }
            }
            if (yy < (trench || fish ? MIN_TRENCH_Y : 28)) {
                Census.add(census, Event.DEPTH);
                continue;
            }
            double distance = player.getDistanceSq(xx + 0.5, yy, zz + 0.5);
            if (distance < near * near || distance > far * far) {
                Census.add(census, Event.DISTANCE);
                continue;
            }
            Site site = ObservatorySites.nearby(world, xx, zz);
            if (site != null && site.excludesWild(xx, yy, zz)) {
                Census.add(census, Event.OBSERVATORY);
                continue;
            }
            actor.setPosition(xx + 0.5, yy + 0.08, zz + 0.5);
            if (!SwimRoute.clear(actor, actor.posX, actor.boundingBox.minY, actor.posZ)) {
                Census.add(census, Event.WATER);
                continue;
            }
            if (!SwimRoute.canInsert(actor) || !fish && trench
                    && !openSides(actor, species == Species.SKELETON ? 2 : 1)) {
                Census.add(census, Event.CLEARANCE);
                continue;
            }
            if (trench && GuardianEncounters.inView(actor, player)) {
                Census.add(census, Event.VISIBLE);
                continue;
            }
            if (fish) ((EntityAbyssalGuardian) actor).home(new int[] {xx, yy, zz}, null, -1);
            if (world.spawnEntityInWorld(actor)) return true;
            Census.add(census, Event.INSERTION);
        }
        return false;
    }

    private static int terrace(World world, int x, int y, int z, Random random) {
        boolean water = false;
        for (int scan = Math.min(56, y + 22); scan >= Math.max(MIN_TRENCH_Y - 1, y - 18); scan--) {
            Material material = world.getBlockMaterial(x, scan, z);
            if (material == Material.water) water = true;
            else if (water && material.isSolid()) return Math.min(56, scan + 1 + random.nextInt(3));
        }
        return -1;
    }

    private static boolean openSides(EntityLiving actor, int required) {
        for (int[] side : SIDES) {
            if (SwimRoute.swept(actor, actor.posX, actor.boundingBox.minY, actor.posZ, side[0], 0, side[1])
                    && --required == 0) return true;
        }
        return false;
    }
}
