package zed.tekkitoverhaul.territory;

import net.minecraft.src.BiomeGenBase;
import net.minecraft.src.EntityPlayer;
import net.minecraft.src.ISaveHandler;
import net.minecraft.src.World;
import net.minecraft.src.WorldChunkManager;

/** World-owned territorial clock and regional evidence. The save handler identifies one save across portal transitions. */
public final class TerritorialActivityService {
    private World world;
    private ISaveHandler save;
    private TerritorialWorldState state;
    private final Observer localObserver = new Observer();
    private Object binding = new Object();
    private long frame;
    private boolean sampling;

    public void bind(World incoming) {
        if (incoming == world) return;
        if (incoming != null && incoming.isRemote) incoming = null;
        ISaveHandler handler = incoming == null ? null : incoming.getSaveHandler();
        if (handler != save) state = null;
        world = incoming;
        save = handler;
        binding = new Object();
        frame = 0;
        sampling = false;
        localObserver.reset(binding, null);
        if (overworld()) {
            if (state == null) state = TerritorialWorldState.load(world);
            else if ("READY".equals(state.status)) state.attach(world);
        }
    }

    /** Singleplayer convenience entry point for callers that supply one observer per world tick. */
    public void tick(EntityPlayer player, boolean paused) {
        if (advance(world, paused)) observe(world, localObserver, player);
    }

    /** Called once by the world owner, even when there is no eligible observer. */
    public boolean advance(World context, boolean paused) {
        if (context != world) return false;
        sampling = !paused && ready();
        if (!sampling) return false;
        frame++;
        state.activity.advance();
        state.checkpoint(false);
        return true;
    }

    /** One transient sampling cursor per observer. Call after an accepted world advance. */
    public void observe(World context, Observer observer, EntityPlayer player) {
        if (context != world || !sampling) return;
        EntityPlayer current = eligible(player) ? player : null;
        if (observer.binding != binding || observer.player != current) observer.reset(binding, current);
        if (current == null || observer.lastFrame == frame) return;
        observer.lastFrame = frame;
        if (++observer.ticks != TerritorialActivity.SAMPLE_TICKS) return;
        observer.ticks = 0;
        if (validPosition(current)) {
            state.checkpoint(state.activity.observe(observer.visit, block(current.posX), block(current.posZ)));
        } else {
            observer.visit.clear();
        }
    }

    public static final class Observer {
        private final TerritorialActivity.Visit visit = new TerritorialActivity.Visit();
        private EntityPlayer player;
        private Object binding;
        private long lastFrame;
        private int ticks;

        private void reset(Object binding, EntityPlayer player) {
            this.binding = binding;
            this.player = player;
            visit.clear();
            ticks = 0;
            lastFrame = 0;
        }

        public void clear() { reset(null, null); }
    }

    public ThreatAssessment assess(World context, EntityPlayer player) {
        if (context != world || !ready() || !eligible(player) || !validPosition(player)) return null;
        return assess(block(player.posX), block(player.posZ));
    }

    /** Bounded read for a loaded site anchor on the simulation thread. */
    public ThreatAssessment assessSite(World context, int x, int y, int z) {
        if (context != world || !ready() || !TerritorialActivity.inBounds(x)
                || !TerritorialActivity.inBounds(z) || !world.blockExists(x, y, z)) return null;
        return assess(x, z);
    }

    private ThreatAssessment assess(int x, int z) {
        // The legacy biome manager consults its biome cache and generation layers, with no chunk lookup.
        WorldChunkManager biomes = world.getWorldChunkManager();
        ThreatAssessment.Environment environment = environmentAt(biomes, x, z);
        int nearby = environmentAt(biomes, x - 8, z).contribution + environmentAt(biomes, x + 8, z).contribution
                + environmentAt(biomes, x, z - 8).contribution + environmentAt(biomes, x, z + 8).contribution;
        int environmental = (2 * environment.contribution + nearby + 3) / 6;
        int regionX = TerritorialActivity.cell(x), regionZ = TerritorialActivity.cell(z);
        TerritorialActivity activity = state.activity;
        return new ThreatAssessment(0, regionX, regionZ, activity.blended(x, z), environment, environmental,
                activity.records.containsKey(TerritorialActivity.key(regionX, regionZ)));
    }

    private static ThreatAssessment.Environment environmentAt(WorldChunkManager biomes, int x, int z) {
        if (!TerritorialActivity.inBounds(x) || !TerritorialActivity.inBounds(z)) {
            return ThreatAssessment.Environment.BASELINE;
        }
        BiomeGenBase biome = biomes.getBiomeGenAt(x, z);
        if (biome == BiomeGenBase.swampland) return ThreatAssessment.Environment.SWAMPLAND;
        if (biome == BiomeGenBase.desert || biome == BiomeGenBase.desertHills
                || biome == BiomeGenBase.extremeHills || biome == BiomeGenBase.extremeHillsEdge
                || biome == BiomeGenBase.iceMountains) return ThreatAssessment.Environment.EXPOSED;
        return ThreatAssessment.Environment.BASELINE;
    }

    public Snapshot snapshot(World context, EntityPlayer player) {
        if (context == null || context != world) return null;
        ThreatAssessment threat = assess(context, player);
        String status = !overworld() ? "OUTSIDE_OVERWORLD" : state == null ? "UNREADABLE" : state.status;
        return new Snapshot(status, world.worldProvider.worldType, threat, ready() ? state.activity : null);
    }

    private boolean overworld() { return world != null && world.worldProvider.worldType == 0; }
    private boolean ready() { return overworld() && state != null && "READY".equals(state.status); }

    /** Read-only regional evidence with no biome or threat evaluation. */
    public int activityAt(World context, int x, int z) {
        if (context != world || !ready() || !TerritorialActivity.inBounds(x)
                || !TerritorialActivity.inBounds(z)) return -1;
        return state.activity.recognitionAt(x, z);
    }

    public long observationClock(World context) {
        return context == world && ready() ? state.activity.clock : -1L;
    }
    private static int block(double position) { return (int) Math.floor(position); }

    private boolean eligible(EntityPlayer player) {
        return player != null && player.worldObj == world && player.isEntityAlive()
                && !player.isPlayerSleeping() && !player.capabilities.isCreativeMode;
    }

    private static boolean validPosition(EntityPlayer player) {
        return TerritorialActivity.inBounds(player.posX) && TerritorialActivity.inBounds(player.posZ);
    }

    public static final class Snapshot {
        public final String status;
        public final int dimension, count, capacity, presence, returns, localActivity;
        public final long clock, observationAge;
        public final int presenceDecayTicks = TerritorialActivity.PRESENCE_DECAY;
        public final int returnDecayTicks = TerritorialActivity.RETURN_DECAY;
        public final String lastEviction;
        public final ThreatAssessment threat;

        private Snapshot(String status, int dimension, ThreatAssessment threat, TerritorialActivity activity) {
            this.status = status;
            this.dimension = dimension;
            this.threat = threat;
            capacity = TerritorialActivity.CAPACITY;
            count = activity == null ? 0 : activity.records.size();
            clock = activity == null ? 0 : activity.clock;
            lastEviction = activity != null && activity.evicted ? "LEAST_DECAYED_ACTIVITY" : "NONE";
            TerritorialActivity.Record record = threat == null ? null
                    : activity.records.get(TerritorialActivity.key(threat.regionX, threat.regionZ));
            presence = record == null ? 0 : record.presenceAt(clock) / TerritorialActivity.SAMPLES_PER_POINT;
            returns = record == null ? 0 : record.returnsAt(clock);
            localActivity = presence + returns;
            observationAge = record == null ? -1 : clock - record.seen;
        }
    }
}
