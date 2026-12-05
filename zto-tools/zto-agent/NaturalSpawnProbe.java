import java.io.File;
import zed.tekkitoverhaul.territory.NaturalSpawnPressure;
import zed.tekkitoverhaul.territory.TerritorialActivityService;

/** Headless comparison using the pinned Tekkit World, entity checks and ordinary spawning pass. */
public final class NaturalSpawnProbe {
    static final fj SETTINGS = new fj(32021L, 0, false, false, vx.c);

    public static void main(String[] args) {
        File root = new File(args[0]);
        mod_MinecraftForge.SPAWNER_MAKE_MORE_RANDOM = false;
        TerritorialActivityService territory = new TerritorialActivityService();
        NaturalSpawnPressure pressure = new NaturalSpawnPressure(territory, 70, true);
        pressure.register();
        xd quiet = open(root, "quiet", 18000);
        yw visitor = join(quiet);
        territory.bind(quiet);
        pressure.bind(quiet);
        NaturalSpawnPressure.Snapshot baseline = populate(quiet, pressure, "quiet night");
        int lowCount = quiet.b(xf.class);
        check(baseline.hookActive && baseline.increasePercent == 0 && baseline.count > baseline.vanillaCap
                        && baseline.limitedPasses > 0 && "Vanilla cap exceeded".equals(baseline.status),
                "quiet native guard trips when pass-entry count exceeds the cap");
        check(territory.snapshot(quiet, visitor).localActivity == 0, "quiet region has no history");

        xd occupied = open(root, "occupied", 18000);
        yw resident = join(occupied);
        territory.bind(occupied);
        pressure.bind(occupied);
        for (int tick = 0; tick < 4800; tick++) territory.tick(resident, false);
        check(territory.snapshot(occupied, resident).presence == 4, "four minutes produce modest presence");
        for (int tick = 4800; tick < 39600; tick++) territory.tick(resident, false);
        check(territory.snapshot(occupied, resident).presence == 33, "sustained presence saturates");
        occupied.z.a(); // MapStorage saves the production ledger through the native save handler.
        NaturalSpawnPressure.Snapshot elevated = populate(occupied, pressure, "occupied night");
        int highCount = occupied.b(xf.class);
        check(elevated.vanillaCap == baseline.vanillaCap && elevated.increasePercent == 70
                        && elevated.effectiveCap == baseline.vanillaCap + baseline.vanillaCap * 70 / 100
                        && elevated.count >= elevated.effectiveCap && elevated.limitedPasses > 0,
                "matched occupied world reaches the configured boosted cap");
        check(highCount > lowCount && elevated.successfulSpawns > baseline.successfulSpawns,
                "the matched occupied run gains native hostile insertions and population");

        xd reopened = open(root, "occupied", 6000);
        yw returned = join(reopened);
        territory.bind(reopened);
        pressure.bind(reopened);
        check(territory.snapshot(reopened, returned).presence == 33, "native ledger reload");
        check(populate(reopened, pressure, "reopened daylight").effectiveCap == elevated.effectiveCap && reopened.b(yy.class) == 0,
                "daylight blocks light-sensitive hostiles at high activity");
        vf.a(reopened, false, false);
        check(pressure.snapshot(reopened).count < 0, "world disables hostile spawning");
        returned.c(800, 4, 800, 0, 0);
        for (int tick = 0; tick < 7200; tick++) territory.tick(returned, false);
        returned.c(288, 4, 288, 0, 0);
        check(territory.snapshot(reopened, returned).presence == 32, "absence decay after reload");
        for (int tick = 0; tick < 400; tick++) territory.tick(returned, false);
        check(territory.snapshot(reopened, returned).returns == 2, "qualified return contribution");
        returned.c(800, 4, 800, 0, 0);
        for (int tick = 0; tick < 72000; tick++) territory.tick(returned, false);
        returned.c(288, 4, 288, 0, 0);
        vf.a(reopened, true, false);
        NaturalSpawnPressure.Snapshot decayed = pressure.snapshot(reopened);
        check(decayed.effectiveCap < elevated.effectiveCap && decayed.effectiveCap > decayed.vanillaCap,
                "absence lowers the actual cap on return");

        NaturalSpawnPressure disabled = new NaturalSpawnPressure(territory, 0);
        disabled.register();
        disabled.bind(reopened);
        vf.a(reopened, true, false);
        check(disabled.snapshot(reopened).effectiveCap == baseline.vanillaCap, "zero bonus restores the vanilla cap");
        System.out.println("PASS native light restrictions, disabled spawning, territorial reload, decay and return");
    }

    static xd open(File root, String name, long time) {
        xd world = new xd(new aia(root, name, false), name, SETTINGS);
        world.q = 2; // Normal difficulty.
        world.a(time);
        world.q(); // Refresh native skylight after setting the fixture time.
        world.r.setSeed(3981L);
        return world;
    }

    static void establish(TerritorialActivityService territory, yw resident) {
        // Retain the 24-point occupied fixture used by the ecology and assault comparisons.
        for (int tick = 0; tick < 28800; tick++) territory.tick(resident, false);
    }

    @SuppressWarnings("unchecked")
    static yw join(xd world) {
        yw player = new yw(world) {
            @Override
            public void ab() {}
        };
        player.c(288, 4, 288, 0, 0);
        world.d.add(player);
        return player;
    }

    static NaturalSpawnPressure.Snapshot populate(xd world, NaturalSpawnPressure pressure) {
        return populate(world, pressure, "ordinary spawning");
    }

    private static NaturalSpawnPressure.Snapshot populate(xd world, NaturalSpawnPressure pressure, String sample) {
        // The graphical client normally prepares the player's surrounding chunks.
        for (int x = 9; x <= 27; x++) {
            for (int z = 9; z <= 27; z++) world.d(x, z);
        }
        NaturalSpawnPressure.Snapshot state = pressure.snapshot(world);
        for (int pass = 0; pass < 5000; pass++) {
            long insertedBefore = state.successfulSpawns;
            vf.a(world, true, false);
            state = pressure.snapshot(world);
            long inserted = state.successfulSpawns - insertedBefore;
            int room = Math.max(0, state.effectiveCap - state.count);
            if (state.effectiveCap > state.vanillaCap && inserted > room)
                throw new AssertionError(sample + " pass " + pass + " inserted " + inserted + " into " + room
                        + " available slots (entry " + state.count + ", cap " + state.effectiveCap + ")");
            if (state.effectiveCap == state.vanillaCap && state.count > state.vanillaCap && inserted != 0)
                throw new AssertionError(sample + " pass " + pass + " inserted above the native entry cap");
        }
        System.out.printf("%s: native=%d entry=%d vanilla=%d effective=%d inserted=%d cappedPasses=%d status=%s lastRejection=%s light=%d%n",
                sample, world.b(xf.class), state.count, state.vanillaCap, state.effectiveCap, state.successfulSpawns,
                state.limitedPasses, state.status, state.lastEcologyRejection, world.f);
        return state;
    }

    private static void check(boolean expected, String description) {
        if (!expected) throw new AssertionError(description);
    }
}
