package zed.tekkitoverhaul.exploration.abyssal.guardian;

import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.WeakHashMap;
import net.minecraft.src.BiomeGenBase;
import net.minecraft.src.EntityLiving;
import net.minecraft.src.EntityPlayer;
import net.minecraft.src.IMob;
import net.minecraft.src.Material;
import net.minecraft.src.World;
import zed.tekkitoverhaul.exploration.abyssal.worldgen.AbyssalHabitat;
import zed.tekkitoverhaul.exploration.abyssal.worldgen.AbyssalWorldgen;
import zed.tekkitoverhaul.exploration.abyssal.worldgen.ObservatorySites;
import zed.tekkitoverhaul.exploration.abyssal.worldgen.ObservatorySites.Site;

/** Renewable aquatic admissions. Observatory inhabitants use their own ledger. */
public final class WildAquaticEncounters {
    private static final int LOCAL_RADIUS = 48, TRENCH_LIMIT = 18, OCEAN_LIMIT = 4, NATIVE_CAP = 70;
    private static final boolean DEV = Boolean.getBoolean("zto.dev");
    private static final Map<World, Census> DIAGNOSTICS = new WeakHashMap<World, Census>();

    private enum Species {
        FANGFISH(5, 2, 1, 2, 140, 40, AbyssalHabitat.VENT_FIELDS),
        ZOMBIE(10, 3, 2, 4, 100, 0, AbyssalHabitat.WOODLAND),
        SKELETON(6, 2, 1, 3, 120, 20, AbyssalHabitat.EXPANSE);

        final int limit, oceanLimit, smallest, largest, interval, offset;
        final AbyssalHabitat habitat;

        Species(int limit, int oceanLimit, int smallest, int largest, int interval, int offset, AbyssalHabitat habitat) {
            this.limit = limit;
            this.oceanLimit = oceanLimit;
            this.smallest = smallest;
            this.largest = largest;
            this.interval = interval;
            this.offset = offset;
            this.habitat = habitat;
        }

        EntityLiving create(World world) {
            switch (this) {
                case FANGFISH: return new EntityAbyssalGuardian(world);
                case ZOMBIE: return new EntityDiverZombie(world);
                default: return new EntityDiverSkeleton(world);
            }
        }
    }

    private enum Event { OCEAN, NATIVE_CAP, LOCAL_CAP, HABITAT, UNLOADED, WATER, CLEARANCE,
        OBSERVATORY, DISTANCE, VISIBLE, INSERTION }

    private static final class Census {
        final int[] rejected = new int[Event.values().length];
        final int[] cycles = new int[3], attempts = new int[3], inserted = new int[3];

        int count(Event event) { return rejected[event.ordinal()]; }
    }

    private WildAquaticEncounters() {}

    private static Census census(World world) {
        if (!DEV) return null;
        Census existing = DIAGNOSTICS.get(world);
        if (existing != null) return existing;
        Census created = new Census();
        DIAGNOSTICS.put(world, created);
        return created;
    }

    private static void record(Census census, Event event) {
        if (census != null) increment(census.rejected, event.ordinal());
    }

    private static void increment(int[] counts, int index) {
        if (counts[index] < Integer.MAX_VALUE) counts[index]++;
    }

    public static String[] diagnostics(World world) {
        EntityPlayer player = world != null && !world.playerEntities.isEmpty()
                ? (EntityPlayer) world.playerEntities.get(0) : null;
        return diagnostics(world, player);
    }

    public static String[] diagnostics(World world, EntityPlayer player) {
        Census c = DIAGNOSTICS.get(world);
        if (c == null) c = new Census();
        int[] local = player == null ? new int[3] : population(world, player);
        return new String[] {
            "Local (48 blocks): " + speciesCounts(local),
            "Cycles: " + speciesCounts(c.cycles) + " / ocean " + c.count(Event.OCEAN),
            "Candidates: " + speciesCounts(c.attempts),
            "Inserted: " + speciesCounts(c.inserted),
            "Caps: local " + c.count(Event.LOCAL_CAP) + " / ocean native " + c.count(Event.NATIVE_CAP),
            "Habitat " + c.count(Event.HABITAT) + " / unloaded " + c.count(Event.UNLOADED)
                    + " / water " + c.count(Event.WATER),
            "Clearance " + c.count(Event.CLEARANCE) + " / ruin " + c.count(Event.OBSERVATORY)
                    + " / distance " + c.count(Event.DISTANCE),
            "Visible " + c.count(Event.VISIBLE) + " / native insertion " + c.count(Event.INSERTION)
        };
    }

    private static String speciesCounts(int[] counts) {
        return "fish " + counts[0] + " / zombie " + counts[1] + " / skeleton " + counts[2];
    }

    static void tick(World world, EntityPlayer player, int x, int z, Site site, long tick) {
        if (player.posY > 66 || !world.getChunkProvider().chunkExists(x >> 4, z >> 4)) return;
        boolean diving = player.isInWater();
        if (!diving && tick % 320 != 0) return;
        BiomeGenBase biome = world.getBiomeGenForCoords(x, z);
        boolean trench = AbyssalWorldgen.isTrench(biome.biomeID);
        if (trench ? !diving : biome != BiomeGenBase.ocean || tick % 320 != 0) return;
        Census census = census(world);
        long seed = world.getSeed() ^ tick * 0x9E3779B97F4A7C15L ^ ((long) x << 32) ^ (z & 0xffffffffL);
        if (trench) replenish(world, player, x, z, tick, seed, census);
        else ocean(world, player, x, z, site, seed, census);
    }

    private static int[] population(World world, EntityPlayer player) {
        int[] local = new int[3];
        for (Object entry : world.getEntitiesWithinAABB(EntityLiving.class,
                player.boundingBox.expand(LOCAL_RADIUS, LOCAL_RADIUS, LOCAL_RADIUS))) {
            EntityLiving actor = (EntityLiving) entry;
            if (!actor.isEntityAlive()) continue;
            if (actor instanceof EntityAbyssalGuardian && !((EntityAbyssalGuardian) actor).siteOwned()) local[0]++;
            else if (actor instanceof EntityDiverZombie) local[1]++;
            else if (actor instanceof EntityDiverSkeleton) local[2]++;
        }
        return local;
    }

    private static void replenish(World world, EntityPlayer player, int x, int z, long tick, long seed, Census c) {
        int[] local = null;
        for (Species species : Species.values()) {
            if (tick % species.interval != species.offset) continue;
            int index = species.ordinal();
            if (c != null) increment(c.cycles, index);
            if (local == null) local = population(world, player);
            int reserved = 0;
            for (int other = 0; other < local.length; other++) {
                if (other != index) reserved += Math.max(0, 2 - local[other]);
            }
            int room = Math.min(species.limit - local[index],
                    TRENCH_LIMIT - local[0] - local[1] - local[2] - reserved);
            if (room <= 0) {
                record(c, Event.LOCAL_CAP);
                continue;
            }
            Random random = new Random(seed ^ (0xAAC51BE83043B5BDL * (index + 1)));
            int group = Math.min(room, species.smallest + random.nextInt(species.largest - species.smallest + 1));
            EntityLiving leader = null;
            for (int member = 0; member < group; member++) {
                EntityLiving actor = trenchActor(world, player, species, x, z, leader, random, c);
                if (actor == null) break;
                if (leader == null) leader = actor;
                local[index]++;
            }
        }
    }

    private static EntityLiving trenchActor(World world, EntityPlayer player, Species species, int x, int z,
            EntityLiving leader, Random random, Census c) {
        EntityLiving actor = species.create(world);
        for (int attempt = 0; attempt < (leader == null ? 24 : 12); attempt++) {
            if (c != null) increment(c.attempts, species.ordinal());
            double angle = random.nextDouble() * 2 * Math.PI;
            int radius = leader == null ? 22 + random.nextInt(21) : 3 + random.nextInt(5);
            int xx = (leader == null ? x : SwimRoute.floor(leader.posX)) + (int) Math.round(radius * Math.cos(angle));
            int zz = (leader == null ? z : SwimRoute.floor(leader.posZ)) + (int) Math.round(radius * Math.sin(angle));
            if (!world.getChunkProvider().chunkExists(xx >> 4, zz >> 4)) {
                record(c, Event.UNLOADED);
                continue;
            }
            if (!AbyssalWorldgen.isTrench(world.getBiomeGenForCoords(xx, zz).biomeID)
                    || leader == null && attempt < 10
                    && AbyssalHabitat.at(world.getSeed(), xx, zz) != species.habitat) {
                record(c, Event.HABITAT);
                continue;
            }
            // Start at the swimmer's depth where possible so an overhang can shelter fish.
            int top = Math.min(61, Math.max(2, SwimRoute.floor(player.posY) + 10));
            while (top < 61 && world.getBlockMaterial(xx, top + 1, zz) == Material.water) top++;
            while (top > 1 && world.getBlockMaterial(xx, top, zz) != Material.water) top--;
            int bottom = top;
            while (bottom > 1 && world.getBlockMaterial(xx, bottom - 1, zz) == Material.water) bottom--;
            int water = top - bottom + 1;
            if (water < 4 || !world.getBlockMaterial(xx, bottom - 1, zz).isSolid()) {
                record(c, Event.WATER);
                continue;
            }
            int y = bottom + elevation(species, random, water);
            if (leader != null && Math.abs(y - leader.posY) > 7) continue;
            double distance = player.getDistanceSq(xx + 0.5, y, zz + 0.5);
            if (distance < 21 * 21 || distance > 46 * 46) {
                record(c, Event.DISTANCE);
                continue;
            }
            if (insert(world, actor, species, xx, y, zz, c, player, distance)) return actor;
        }
        return null;
    }

    private static int elevation(Species species, Random random, int water) {
        switch (species) {
            case ZOMBIE: return random.nextInt(Math.min(4, water - 2));
            case FANGFISH: return random.nextInt(Math.min(8, (water - 1) / 2));
            default: return Math.min(water - 3, 3 + random.nextInt(Math.min(13, water - 2)));
        }
    }

    private static boolean insert(World world, EntityLiving actor, Species species, int x, int y, int z,
            Census c, EntityPlayer diver, double distance) {
        Site site = ObservatorySites.nearby(world, x, z);
        if (site != null && site.excludesWild(x, y, z)) {
            record(c, Event.OBSERVATORY);
            return false;
        }
        actor.setPosition(x + 0.5, y + 0.08, z + 0.5);
        if (!SwimRoute.clear(actor, actor.posX, actor.boundingBox.minY, actor.posZ)) {
            record(c, Event.WATER);
            return false;
        }
        if (!SwimRoute.canInsert(actor)) {
            record(c, Event.CLEARANCE);
            return false;
        }
        if (diver != null) {
            if (distance < 36 * 36 && GuardianEncounters.inView(actor, diver)) {
                record(c, Event.VISIBLE);
                return false;
            }
            List<?> nearby = world.getEntitiesWithinAABB(EntityLiving.class, actor.boundingBox.expand(2, 2, 2));
            for (Object entry : nearby) {
                if (entry instanceof EntityAbyssalGuardian || entry instanceof EntityDiverZombie
                        || entry instanceof EntityDiverSkeleton) {
                    record(c, Event.CLEARANCE);
                    return false;
                }
            }
        }
        if (species == Species.FANGFISH) ((EntityAbyssalGuardian) actor).home(new int[] {x, y, z}, null, -1);
        if (!world.spawnEntityInWorld(actor)) {
            record(c, Event.INSERTION);
            return false;
        }
        if (c != null) increment(c.inserted, species.ordinal());
        return true;
    }

    private static void ocean(World world, EntityPlayer player, int x, int z, Site site, long seed, Census c) {
        record(c, Event.OCEAN);
        Random random = new Random(seed ^ 0xAAC51BE83043B5BDL);
        if (random.nextInt(10) != 0) return;
        int y = SwimRoute.floor(player.posY);
        if (site != null && site.excludesWild(x, y, z)) {
            record(c, Event.OBSERVATORY);
            return;
        }
        int hostile = world.countEntities(IMob.class);
        if (hostile >= NATIVE_CAP) {
            record(c, Event.NATIVE_CAP);
            return;
        }
        int[] local = population(world, player);
        int total = local[0] + local[1] + local[2];
        Species[] group;
        if (local[0] < Species.FANGFISH.oceanLimit && random.nextInt(10) == 0) {
            group = new Species[] {Species.FANGFISH};
        } else {
            Species first = random.nextInt(3) == 0 ? Species.SKELETON : Species.ZOMBIE;
            group = random.nextInt(5) == 0
                    ? new Species[] {first, random.nextInt(3) == 0 ? Species.SKELETON : Species.ZOMBIE}
                    : new Species[] {first};
        }
        EntityLiving first = null;
        for (Species species : group) {
            if (hostile >= NATIVE_CAP || total >= OCEAN_LIMIT || local[species.ordinal()] >= species.oceanLimit) continue;
            boolean fish = species == Species.FANGFISH;
            int radius = first == null ? 26 : 7;
            EntityLiving actor = species.create(world);
            for (int i = 0; i < 6; i++) {
                int xx = (first == null ? x : SwimRoute.floor(first.posX)) + random.nextInt(radius * 2 + 1) - radius;
                int zz = (first == null ? z : SwimRoute.floor(first.posZ)) + random.nextInt(radius * 2 + 1) - radius;
                if (!world.getChunkProvider().chunkExists(xx >> 4, zz >> 4)) continue;
                BiomeGenBase biome = world.getBiomeGenForCoords(xx, zz);
                if (biome != BiomeGenBase.ocean && !AbyssalWorldgen.isTrench(biome.biomeID)) continue;
                int yy = Math.min(fish ? 42 : 56, y - 4 + random.nextInt(13) - 6);
                if (yy < (fish ? 12 : 28)) continue;
                double distance = player.getDistanceSq(xx + 0.5, yy, zz + 0.5);
                if (distance < 16 * 16 || distance > 34 * 34) continue;
                if (insert(world, actor, species, xx, yy, zz, c, null, distance)) {
                    if (first == null) first = actor;
                    total++;
                    local[species.ordinal()]++;
                    hostile++;
                    break;
                }
            }
        }
    }
}
