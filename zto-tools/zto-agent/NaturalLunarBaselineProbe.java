import java.io.File;
import java.nio.file.Path;
import java.util.logging.Logger;
import zed.tekkitoverhaul.assault.AssaultDiagnostics;
import zed.tekkitoverhaul.assault.SiegeDirector;
import zed.tekkitoverhaul.assault.SiteSiege;
import zed.tekkitoverhaul.config.ZtoConfig;
import zed.tekkitoverhaul.config.ZtoConfigLoader;
import zed.tekkitoverhaul.lunar.LunarCalendar;
import zed.tekkitoverhaul.lunar.LunarEvent;
import zed.tekkitoverhaul.lunar.LunarSnapshot;
import zed.tekkitoverhaul.survival.aerial.AerialEcology;
import zed.tekkitoverhaul.territory.NaturalSpawnPressure;
import zed.tekkitoverhaul.territory.TerritorialActivityService;

/** Counts natural events for a stationary observer in a cabin on native Default terrain. */
public final class NaturalLunarBaselineProbe extends SettlementProbe {
    private NaturalLunarBaselineProbe(File root) throws Exception { super(root); }

    public static void main(String[] args) {
        try {
            File root = new File(args[0]);
            int days = Integer.parseInt(args[1]);
            long seed = Long.parseLong(args[2]);
            String profile = args.length > 3 ? args[3] : "both";
            if (!profile.equals("both") && !profile.equals("default") && !profile.equals("owner"))
                throw new IllegalArgumentException("Expected both, default or owner");
            NaturalLunarBaselineProbe probe = new NaturalLunarBaselineProbe(root);
            if (!profile.equals("owner")) probe.campaign(seed, days, "default", root.toPath().resolve("default-config"));
            if (!profile.equals("default")) probe.campaign(seed, days, "owner", root.toPath().resolve("owner-config"));
        } catch (Throwable failure) {
            failure.printStackTrace();
            System.exit(1);
        }
        System.exit(0);
    }

    @SuppressWarnings("unchecked")
    private void campaign(long seed, int days, String profile, Path configDirectory) throws Exception {
        ZtoConfig config = ZtoConfigLoader.load(configDirectory, false, Logger.getLogger("NaturalLunarBaseline"));
        open("campaign-" + profile, new fj(seed, 0, true, false, vx.b));
        int[] location = foundation();
        int x = location[0], y = location[1], z = location[2];
        world.B().a(x, y, z);
        for (int dx = -9; dx <= 9; dx++)
            for (int dz = -9; dz <= 9; dz++) world.d((x >> 4) + dx, (z >> 4) + dz);
        world.q = 2;
        for (int dx = 0; dx < 5; dx++) {
            for (int dz = 0; dz < 5; dz++) {
                for (int dy = -1; dy <= 3; dy++) world.g(x + dx, y + dy, z + dz, 0);
            }
        }
        room(x, y, z, true);
        position(x + 2, y, z + 2);
        walk();
        ticks(560);
        int siteId = recognized("campaign cabin", true).id;
        world.d.add(player);

        TerritorialActivityService territory = new TerritorialActivityService();
        territory.bind(world);
        NaturalSpawnPressure spawning = new NaturalSpawnPressure(territory,
                config.territorialHostileCapBonusPercent, config.naturalEnderkinSpawning);
        spawning.bind(world);
        spawning.register();
        AerialEcology aerial = new AerialEcology(config.naturalAerialEncounters, config.lunarAerialEncounters,
                config.aerialEncounterCooldownSeconds, territory, spawning);
        aerial.bind(world);
        LunarCalendar calendar = new LunarCalendar(1, 0, 0, Long.MIN_VALUE, () -> {}, failure -> {
            throw new AssertionError(failure);
        });
        calendar.rebaseline(0, world.w(), LunarEvent.Cause.LOADED);
        SiegeDirector director = new SiegeDirector(config.playerAssault, config.assaultSpawnBudget,
                config.assaultWaveInterval, config.assaultActiveCap, config.assaultOuterRadius,
                config.lunarPatrols, config.lunarOutdoorLightPressure, config.experimentalEnderkinEncounters);
        director.attachAerialEcology(aerial);
        director.attachSites(config.experimentalSiteSieges, config.siteSiegeStructuralBreaching, settlements);
        AssaultDiagnostics diagnostics = new AssaultDiagnostics(300);
        director.setDiagnostics(diagnostics);
        director.bind(world, calendar.view());

        System.out.printf("Campaign %s seed=%d site=%d at %d,%d,%d Normal Enderkin=%s territoryRoster=%s days=%d%n",
                profile, seed, siteId, x, y, z, config.experimentalEnderkinEncounters,
                config.experimentalTerritorialThreat, days);
        long start = world.w();
        int startingMajorCount = 0, healthAtDusk = player.bb();
        int siteWarningsAtDusk = 0, assaultWarningsAtDusk = 0;
        int occupiedDusks = 0, recognizedDusks = 0, fullMoons = 0;
        long firstDamage = -1;
        for (long offset = 1; offset <= (long) days * LunarSnapshot.DAY; ++offset) {
            wu.b();
            bo.b();
            world.c();
            world.n();
            long time = world.w();
            if (time != start + offset) throw new AssertionError("Native clock discontinuity at " + time);
            if (time % LunarSnapshot.DAY == LunarSnapshot.NIGHT_START) {
                startingMajorCount = director.snapshot(world).starts;
                siteWarningsAtDusk = world.siteWarnings;
                assaultWarningsAtDusk = world.assaultWarnings;
                healthAtDusk = player.bb();
                firstDamage = -1;
            }
            ticks(1);
            territory.tick(player, false);
            aerial.tick(player, false);
            calendar.observe(time);
            director.tick(player, false, territory, config.experimentalTerritorialThreat);
            LunarSnapshot lunar = calendar.view().snapshot();
            if (lunar.timeOfDay == LunarSnapshot.NIGHT_START) {
                boolean occupied = healthAtDusk > 0;
                int recognized = occupied ? here().id : 0;
                if (occupied) ++occupiedDusks;
                if (recognized > 0) ++recognizedDusks;
                if (lunar.isFullMoon()) ++fullMoons;
                System.out.printf("Dusk profile=%s tick=%d phase=%s occupied=%s recognized=%d nativeHostiles=%d%n",
                        profile, time, lunar.phase, occupied, recognized, world.b(xf.class));
                if (lunar.isFullMoon()) battlefield("eligible dusk", director.siteSiegeSnapshot(world), spawning.snapshot(world));
            }
            if (lunar.night && player.bb() < healthAtDusk && firstDamage < 0) firstDamage = time;
            if (lunar.isFullMoon() && lunar.timeOfDay == LunarSnapshot.NIGHT_END) {
                SiteSiege.Snapshot site = director.siteSiegeSnapshot(world);
                SiegeDirector.Snapshot assault = director.snapshot(world);
                int majorStarts = assault.starts - startingMajorCount;
                int siteWarnings = world.siteWarnings - siteWarningsAtDusk;
                int assaultWarnings = world.assaultWarnings - assaultWarningsAtDusk;
                System.out.printf("Full Moon profile=%s opportunity=%s site=%d routes=%d candidates=%d sitePhase=%s siteWarnings=%d "
                                + "siteAttempts=%d siteInserted=%d siteArrivals=%d siteResult=%s/%s "
                                + "assaultStarts=%d assaultWarnings=%d attempts=%d ground=%d airSlots=%d assaultResult=%s/%s firstDamageAnySource=%d%n",
                        profile, site.opportunity, site.site, site.validRoutes, site.candidates, site.phase, siteWarnings,
                        site.attempts, site.inserted, site.arrivals, site.objectiveOutcome, site.outcome,
                        majorStarts, assaultWarnings, majorStarts == 0 ? 0 : assault.attempts,
                        majorStarts == 0 ? 0 : assault.spawns.size(),
                        majorStarts == 0 ? 0 : assault.aerialAllocation, assault.state, assault.reason, firstDamage);
                battlefield("after resolution", site, spawning.snapshot(world));
                for (Object event : diagnostics.history()) {
                    String line = event.toString();
                    if (!line.contains("] SITE_SIEGE | ")) continue;
                    long timestamp = Long.parseLong(line.substring(1, line.indexOf(']')));
                    if (timestamp >= time - LunarSnapshot.NIGHT_END + LunarSnapshot.NIGHT_START)
                        System.out.println(line);
                }
            }
        }
        System.out.printf("Campaign complete profile=%s fullMoons=%d occupiedDusks=%d recognizedDusks=%d%n",
                profile, fullMoons, occupiedDusks, recognizedDusks);
        ce.a.a();
        agp.a();
    }

    private static void battlefield(String phase, SiteSiege.Snapshot site, NaturalSpawnPressure.Snapshot spawn) {
        System.out.printf("Battlefield %s: site=%d insertedHistory=%d loaded=%d unloaded=%d unknown=%d dead=%d released=%d "
                        + "historyTruncated=%s ordinaryCap=%d entryPopulation=%d%n",
                phase, site.censusSite, site.censusInserted, site.censusLoaded, site.censusUnloaded, site.censusUnknown,
                site.censusDead, site.censusReleased, site.censusTruncated, spawn.effectiveCap, spawn.count);
    }

    private int[] foundation() {
        uh spawn = world.x();
        for (int dx = -192; dx <= 192; dx += 6) {
            for (int dz = -192; dz <= 192; dz += 6) {
                int x = spawn.a + dx, z = spawn.c + dz;
                world.d(x >> 4, z >> 4);
                int y = world.e(x, z);
                if (y < 63 || y > 115) continue;
                boolean level = true;
                for (int sx = -3; sx <= 5 && level; sx++)
                    for (int sz = -1; sz <= 5 && level; sz++)
                        level = solidSurface(world.a(x + sx, y - 1, z + sz)) && world.e(x + sx, z + sz) == y;
                if (level) return new int[] {x, y, z};
            }
        }
        throw new AssertionError("No dry foundation near native spawn for seed " + world.v());
    }

    private static boolean solidSurface(int block) { return block == 2 || block == 3 || block == 12; }
}
