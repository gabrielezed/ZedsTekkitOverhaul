import cpw.mods.fml.common.registry.FMLRegistry;
import ic2.api.ElectricItem;
import ic2.common.ItemArmorQuantumSuit;
import java.io.File;
import java.nio.file.Files;
import zed.tekkitoverhaul.assault.AssaultDiagnostics;
import zed.tekkitoverhaul.assault.SiegeDirector;
import zed.tekkitoverhaul.assault.SiteSiege;
import zed.tekkitoverhaul.hopper.BlockHopper;
import zed.tekkitoverhaul.hopper.HopperRegistry;
import zed.tekkitoverhaul.hopper.TileHopper;
import zed.tekkitoverhaul.lunar.LunarCalendar;
import zed.tekkitoverhaul.territory.TerritorialActivityService;

/** Exercises ordinary siege discovery with a site recognized through the generic equipment path. */
public final class ModdedSiteSiegeProbe extends TacticalSiteSiegeProbe {
    private enum Supply { SINGLE, BUFFERED, REDUNDANT, SHIELDED }
    private final ItemArmorQuantumSuit[] quantumParts = new ItemArmorQuantumSuit[4];

    private ModdedSiteSiegeProbe(File root) throws Exception { super(root); }

    public static void main(String[] args) {
        try {
            ModdedSiteSiegeProbe probe = new ModdedSiteSiegeProbe(new File(args[0]));
            if (args.length == 3 && "owner-save".equals(args[1])) {
                probe.ownerSupplyFixture(new File(args[0]), Integer.parseInt(args[2]));
                System.exit(0);
            }
            if (args.length > 1 && "normal".equals(args[1])) {
                ModdedSettlementProbe.register(true);
                probe.normalSupplyComparisons();
                System.exit(0);
            }
            if (args.length > 1 && "armor".equals(args[1])) {
                probe.naturalArmorComparisons();
                System.exit(0);
            }
            probe.mixedModSite();
            probe.protectedEquipment();
            probe.infiltration("open");
            probe.infiltration("interrupt");
            probe.infiltration("sealed");
            probe.infiltration("cargo");
            probe.normalSupplyComparisons();
            probe.naturalArmorComparisons();
        } catch (Throwable failure) {
            failure.printStackTrace();
            System.exit(1);
        }
        System.exit(0);
    }

    private void ownerSupplyFixture(File root, int hopperId) throws Exception {
        FMLRegistry.registerRegistry(new ClientRegistry());
        HopperRegistry.block = new BlockHopper(hopperId);
        ModLoader.registerTileEntity(TileHopper.class, "ZTOHopper");
        String name = "ZTO C4 - Supply Line";
        tacticalHouse(name, 64, false);
        toggle(X, Y, Z + 2);
        int x = X + 2, z = Z + 1;
        check(world.g(x, Y, z, hopperId), "owner workshop supply hopper", here());
        world.f(x, Y, z, 5);
        world.g(x + 1, Y, z, 54);
        TileHopper source = (TileHopper) world.b(x, Y, z);
        for (int slot = 0; slot < source.a(); slot++) source.a(slot, new aan(263, 64, 0));
        player.ap.a[0] = new aan(267, 1, 0);
        player.ap.a[1] = new aan(261, 1, 0);
        player.ap.a[2] = new aan(262, 32, 0);
        player.ap.a[3] = new aan(297, 16, 0);
        player.ap.a[4] = new aan(4, 32, 0);
        player.ap.a[5] = new aan(324, 1, 0);
        player.ap.b[0] = new aan(309, 1, 0);
        player.ap.b[1] = new aan(308, 1, 0);
        player.ap.b[2] = new aan(307, 1, 0);
        player.ap.b[3] = new aan(306, 1, 0);

        ticks(28800);
        long start = siegeDusk(0) - 600;
        world.a(start);
        world.B().a(X + 2, Y, Z + 2);
        save();
        ady lunar = new ady();
        lunar.a("Schema", 1);
        lunar.a("Baseline", 0L);
        lunar.a("Adjustment", 0L);
        lunar.a("Watermark", start);
        ady envelope = new ady();
        envelope.a("data", lunar);
        Files.write(new File(root, name + "/data/zto_lunar.dat").toPath(), at.a(envelope));
        open(name, false);
        prepare(X, Z);
        player.e(world.B().h());
        TileHopper reopened = (TileHopper) world.b(x, Y, z);
        check(world.w() == start && here().id == 1 && stock(reopened) == 320 && reopened.facing() == 5,
                "owner world reopens before dusk with the recognized site and stocked native line", here());
        System.out.printf("PASS disposable owner world, ticks to Full Moon=%d, hopper ID=%d, fuel=%d%n",
                600, hopperId, stock(reopened));
    }

    private void normalSupplyComparisons() throws Exception {
        for (Supply layout : Supply.values()) normalSupplyLine(layout, 0, true);
        normalSupplyLine(Supply.SINGLE, 3, false);
    }

    private void normalSupplyLine(Supply layout, int cycle, boolean expectReserve) throws Exception {
        int site = tacticalHouse("natural-normal-supply-" + layout.name().toLowerCase(java.util.Locale.ROOT) + "-" + cycle, 64, false);
        toggle(X, Y, Z + 2);
        int x = X + 2, z = Z + 1;
        check(world.g(x, Y, z, 188), "native supply hopper", here());
        world.f(x, Y, z, 5);
        world.g(x + 1, Y, z, 54);
        TileHopper source = (TileHopper) world.b(x, Y, z);
        io output = (io) world.b(x + 1, Y, z);
        for (int slot = 0; slot < source.a(); slot++) source.a(slot, new aan(263, 64, 0));
        int stock = source.a() * 64;
        TileHopper backup = null;
        io alternateOutput = null;
        if (layout == Supply.BUFFERED) {
            output.a(0, new aan(263, 64, 0));
            stock += 64;
        } else if (layout == Supply.REDUNDANT) {
            world.g(X + 6, Y, z, 188);
            world.f(X + 6, Y, z, 5);
            world.g(X + 7, Y, z, 54);
            backup = (TileHopper) world.b(X + 6, Y, z);
            alternateOutput = (io) world.b(X + 7, Y, z);
            for (int slot = 0; slot < backup.a(); slot++) backup.a(slot, new aan(263, 64, 0));
            stock += backup.a() * 64;
        } else if (layout == Supply.SHIELDED) {
            for (int y = Y; y <= Y + 1; y++) {
                world.g(x - 1, y, z, 1);
                world.g(x, y, z + 1, 1);
            }
            world.g(x, Y + 1, z, 1);
        }

        siegeTerritory = new TerritorialActivityService();
        siegeTerritory.bind(world);
        NaturalSpawnProbe.establish(siegeTerritory, player);
        long dusk = siegeDusk(cycle);
        LunarCalendar calendar = siegeCalendar(120 + cycle, dusk - 1, Long.MIN_VALUE);
        world.q = 2;
        SiegeDirector director = siegeDirector(true, calendar);
        AssaultDiagnostics diagnostics = new AssaultDiagnostics(64);
        director.setDiagnostics(diagnostics);
        long time = waitForSiege(director, calendar, dusk);
        SiteSiege.Snapshot opened = director.siteSiegeSnapshot(world);
        check(opened.origin == SiteSiege.Origin.NATURAL && opened.site == site && opened.intensity == SiteSiege.Intensity.HIGH
                        && opened.plannedRoles.containsKey("SABOTEUR") == expectReserve,
                "natural Normal force reserves occasional industrial pressure: " + siegeDetails(opened), here());
        if (layout == Supply.SINGLE && cycle == 0) compareNativeArmor();
        int pausedTicks = 0, afterPause = 0, maintainedDuringPause = 0, consumed = 0;
        boolean beforePause = false;
        for (int age = 0; age < 1800; age++) {
            player.l(20);
            siegeTicks(director, calendar, time++, 1);
            SiteSiege.Snapshot view = director.siteSiegeSnapshot(world);
            if (view.wave == 1 && view.elapsed == 250) {
                // Clear the defended entry through native damage before the reserve.
                for (Object actor : new java.util.ArrayList<Object>(world.b))
                    if (actor instanceof yy) ((yy) actor).a(md.a(player), 100);
            }
            int before = stock(output);
            boolean paused = source.isDisrupted();
            source.n_();
            int sent = stock(output) - before;
            int alternate = 0;
            if (backup != null) {
                int beforeAlternate = stock(alternateOutput);
                backup.n_();
                alternate = stock(alternateOutput) - beforeAlternate;
            }
            if (layout == Supply.BUFFERED && age % 8 == 0) {
                aan demand = output.a(0, 1);
                if (demand != null) {
                    consumed += demand.a;
                    alternate += demand.a;
                }
            }
            if (paused) {
                pausedTicks++;
                check(sent == 0, "leased hopper emits no stock", here());
                maintainedDuringPause += alternate;
            } else if (pausedTicks == 0) beforePause |= sent > 0;
            else afterPause += sent;
            check(stock(source) + stock(output) + stock(backup) + stock(alternateOutput) + consumed == stock,
                    "native inventories and observed demand conserve all stock", here());
            if (view.kind == SiegeDirector.EncounterKind.NONE) break;
        }
        SiteSiege.Snapshot observed = director.siteSiegeSnapshot(world);
        boolean expectPause = expectReserve && layout != Supply.SHIELDED;
        boolean reportedPause = diagnostics.history().stream().anyMatch(event ->
                event.toString().contains("First objective action | INDUSTRIAL_DISRUPTION_APPLIED"));
        check(beforePause && (expectPause ? pausedTicks > 0 && afterPause >= 2 : pausedTicks == 0)
                        && reportedPause == expectPause && observed.structuralChanges == 0
                        && observed.kind == SiegeDirector.EncounterKind.NONE,
                "physical approach, reversible Normal disruption and native output resume: "
                        + siegeDetails(observed) + " | industry " + observed.industry + " | paused " + pausedTicks, here());
        if (layout == Supply.BUFFERED || layout == Supply.REDUNDANT)
            check(maintainedDuringPause > 0, "protected stock or alternate feed supplies demand during the lease", here());
        int survivors = 0;
        for (Object actor : world.b) if (actor instanceof yy && ((yy) actor).bb() > 0) survivors++;
        System.out.printf("PASS natural Normal %s cycle %d: reserved=%s approach=%d paused=%d uninterrupted=%d "
                        + "resumed=%d conserved=%d survivors=%d outcome=%s%n", layout,
                cycle, expectReserve, observed.arrivals, pausedTicks, maintainedDuringPause, afterPause, stock, survivors, observed.outcome);
        director.bind(null, null);
        if (layout == Supply.SINGLE && cycle == 0) repeatWithSurvivors(site, observed);
    }

    private void repeatWithSurvivors(int site, SiteSiege.Snapshot previous) {
        java.util.List<yy> survivors = new java.util.ArrayList<yy>();
        for (Object actor : world.b)
            if (actor instanceof yy && ((yy) actor).bb() > 0) survivors.add((yy) actor);
        check(!survivors.isEmpty() && previous.censusReleased > 0, "native survivors remain after control ends", here());

        // Use the next contiguous Full-Moon boundary with the surviving entities still loaded.
        // This fixture isolates occupancy and does not model eight days of natural movement.
        long dusk = siegeDusk(1);
        LunarCalendar calendar = siegeCalendar(140, dusk - 1, Long.MIN_VALUE);
        world.q = 2;
        SiegeDirector director = siegeDirector(true, calendar);
        long time = waitForSiege(director, calendar, dusk);
        SiteSiege.Snapshot admitted = director.siteSiegeSnapshot(world);
        check(admitted.site == site && admitted.origin == SiteSiege.Origin.NATURAL && admitted.boundary == dusk,
                "remaining native actors are observed during the next natural admission", here());
        for (int tick = 0; tick < 1800; tick++) {
            player.l(20);
            siegeTicks(director, calendar, time++, 1);
            if (director.siteSiegeSnapshot(world).kind == SiegeDirector.EncounterKind.NONE) break;
        }
        SiteSiege.Snapshot ended = director.siteSiegeSnapshot(world);
        int retained = 0;
        for (yy actor : survivors)
            if (world.b.contains(actor) && actor.bb() > 0) retained++;
        check(ended.kind == SiegeDirector.EncounterKind.NONE && ended.peak <= ended.activeCap && retained > 0,
                "second force ends within its cap and retains previously released actors", here());
        System.out.printf("PASS repeated natural site %d: %d prior survivors, %d still alive, %d new insertions, %d arrivals, %s%n",
                site, survivors.size(), retained, ended.inserted, ended.arrivals, ended.failures);
        director.bind(null, null);
    }

    private static int stock(io inventory) {
        if (inventory == null) return 0;
        int total = 0;
        for (int slot = 0; slot < inventory.a(); slot++) {
            aan stack = inventory.k_(slot);
            if (stack != null) total += stack.a;
        }
        return total;
    }

    private void compareNativeArmor() {
        yy aggressor = null;
        for (Object actor : world.b) if (actor instanceof yy) {
            aggressor = (yy) actor;
            break;
        }
        check(aggressor != null, "native natural assault supplies the damage source", here());
        int[] health = new int[3];
        long spent = 0;
        for (int gear = 0; gear < health.length; gear++) {
            yw defender = new yw(world) {
                @Override public void ab() {}
            };
            equip(defender, gear);
            if (gear == 2) spent = charge(defender);
            defender.a(md.a(aggressor), 10);
            health[gear] = defender.bb();
            if (gear == 2) spent -= charge(defender);
        }
        check(health[0] < health[1] && health[1] < health[2] && spent > 0,
                "native combat damage rewards better armor and charges QuantumSuit energy", here());
        System.out.printf("PASS same natural siege damage source: leather=%d HP, iron=%d HP, QuantumSuit=%d HP and %d EU%n",
                health[0], health[1], health[2], spent);
    }

    private void equip(yw defender, int gear) {
        int[] leather = {301, 300, 299, 298}, iron = {309, 308, 307, 306};
        for (int slot = 0; slot < defender.ap.b.length; slot++) {
            if (gear == 2) {
                if (quantumParts[slot] == null) quantumParts[slot] = new ItemArmorQuantumSuit(22040 + slot, 0, 0, 3 - slot);
                aan part = new aan(quantumParts[slot]);
                ElectricItem.charge(part, 1000000, 3, true, false);
                defender.ap.b[slot] = part;
            } else defender.ap.b[slot] = new aan(gear == 0 ? leather[slot] : iron[slot], 1, 0);
        }
    }

    private static long charge(yw player) {
        long stored = 0;
        for (aan part : player.ap.b)
            stored += ElectricItem.discharge(part, Integer.MAX_VALUE, 3, true, true);
        return stored;
    }

    private void naturalArmorComparisons() throws Exception {
        int[] health = new int[3];
        long spent = 0;
        for (int gear = 0; gear < health.length; gear++) {
            tacticalHouse("natural-armor-" + gear, 64, false);
            toggle(X, Y, Z + 2);
            equip(player, gear);
            long initialCharge = gear == 2 ? charge(player) : 0;
            position(X - 1, Y, Z + 2);
            long dusk = siegeDusk(0);
            LunarCalendar calendar = siegeCalendar(170 + gear, dusk - 1, Long.MIN_VALUE);
            world.q = 2;
            SiegeDirector director = siegeDirector(true, calendar);
            long time = waitForSiege(director, calendar, dusk);
            int hitTick = -1;
            for (int tick = 0; tick < 650; tick++) {
                siegeTicks(director, calendar, time++, 1);
                long used = gear == 2 ? initialCharge - charge(player) : 0;
                if (player.bb() < 20 || used > 0) {
                    hitTick = tick;
                    spent += used;
                    break;
                }
            }
            SiteSiege.Snapshot current = director.siteSiegeSnapshot(world);
            check(current.origin == SiteSiege.Origin.NATURAL && hitTick >= 0,
                    "natural assault reaches the defender with gear " + gear + ": " + siegeDetails(current), here());
            health[gear] = player.bb();
            System.out.printf("Natural frontage gear=%d first hit=+%d HP=%d EU=%d%n", gear, hitTick, health[gear], spent);
            director.bind(null, null);
        }
        check(health[0] < health[1] && health[1] < health[2] && spent > 0,
                "natural frontage retains iron and powered armor advantages", here());
    }

    @SuppressWarnings("unchecked")
    private void mixedModSite() throws Exception {
        ModdedSettlementProbe.register(true);
        open("siege-mixed-mod-factory", false);
        prepare(X, Z);
        ModdedSettlementProbe.platform(this, X, Y, Z, 5, true);
        ModdedSettlementProbe.mixedEquipment(this, X, Y, Z);
        position(X + 2, Y, Z + 2);
        walk();
        ticks(560);
        int site = recognized("mixed-mod workshop without vanilla utilities", true).id;
        check(here().generic.associated == 8 && here().uses == 0
                        && settlements.locate(world, X + 2, Y, Z + 2).site.id == site,
                "mixed factory is discoverable through ordinary SiteQueries", here());
        world.d.add(player);
        world.auditChunks = true;
        long dusk = siegeDusk(0);
        LunarCalendar calendar = siegeCalendar(40, dusk - 1, Long.MIN_VALUE);
        SiegeDirector director = siegeDirector(true, calendar);
        waitForSiege(director, calendar, dusk);
        SiteSiege.Snapshot active = director.siteSiegeSnapshot(world);
        check(active.site == site && active.kind == SiegeDirector.EncounterKind.SITE_SIEGE
                        && active.inserted > 0 && director.snapshot(world).starts == 0 && world.chunkMisses == 0,
                "natural admission uses native approach geometry for mixed evidence: " + siegeDetails(active), here());
        System.out.println("PASS native mixed-mod site discovery and siege admission " + siegeDetails(active));
        director.bind(null, null);
    }

    @SuppressWarnings("unchecked")
    private void protectedEquipment() throws Exception {
        open("siege-protected-equipment", false);
        prepare(X, Z);
        room(X, Y, Z, true);
        position(X + 2, Y, Z + 2);
        walk();
        ticks(560);
        int site = recognized("workshop before installing door-side equipment", true).id;
        int[][] deviceCells = ModdedSettlementProbe.entranceEquipment(this, X, Y, Z + 2);
        world.d.add(player);
        ady[] before = captureDevices(deviceCells);
        long time = 6000;
        LunarCalendar calendar = siegeCalendar(82, time, Long.MIN_VALUE);
        SiegeDirector director = new SiegeDirector(true, 15, 900, 8, 16, false, false, false);
        director.attachSites(false, true, settlements);
        director.bind(world, calendar.view());
        world.auditChunks = true;
        director.requestTestSiege(world, player, SiteSiege.Profile.BREACH);
        long windup = waitForPhase(director, calendar, time, "PRESSURING");
        siegeTicks(director, calendar, windup, 65);
        SiteSiege.Snapshot active = director.siteSiegeSnapshot(world);
        check(active.site == site && active.entranceChanges == 1 && active.structuralChanges == 0
                        && (world.e(X, Y, Z + 2) & 4) != 0 && world.chunkMisses == 0,
                "eligible door opens between actual pack devices: " + siegeDetails(active), here());
        check(java.util.Arrays.equals(before, captureDevices(deviceCells)), "no tile mutation or duplication", here());
        director.cancelTestSiege(world);
        siegeTicks(director, calendar, windup + 65, 1);
        save();
        director.bind(null, null);
        open("siege-protected-equipment", false);
        prepare(X, Z);
        position(X + 2, Y, Z + 2);
        check(java.util.Arrays.equals(before, captureDevices(deviceCells)) && settlements.resolve(world, site) != null,
                "native inventories, energy and fluid NBT persist on reopen", here());
        System.out.println("PASS mixed workshop entrance, native cable and pipe, IC2 energy, BuildCraft fluid, hopper, chest and unknown tile");
    }

    private void infiltration(String layout) throws Exception {
        String saveName = "siege-infiltration-" + layout;
        tacticalHouse(saveName, layout.equals("sealed") ? 4 : 64, false);
        world.q = 3;
        int x = X + 2, z = Z + 1;
        boolean cargo = layout.equals("cargo");
        io hopper = null;
        if (cargo) {
            java.lang.reflect.Method register = aao.class.getDeclaredMethod("a", Class.class, String.class, int.class);
            register.setAccessible(true);
            register.invoke(null, zed.tekkitoverhaul.survival.tactical.EntitySaboteur.class, "ZTO.Saboteur", 209);
            place(ModdedSettlementProbe.pipeItem.bQ, x, Y - 1, z, 1);
        } else {
            world.g(x, Y, z, 188);
            hopper = (io) world.b(x, Y, z);
            hopper.a(0, new aan(263, 9, 0));
        }
        long time = 6000;
        LunarCalendar calendar = siegeCalendar(83, time, Long.MIN_VALUE);
        SiegeDirector director = siegeDirector(false, calendar);
        director.requestTestSiege(world, player, SiteSiege.Profile.AUTO, SiteSiege.Intensity.MAXIMUM);
        boolean windup = false;
        SiteSiege.Snapshot view = director.siteSiegeSnapshot(world);
        for (int i = 0; i < 800; i++) {
            siegeTicks(director, calendar, time++, 1);
            player.l(20);
            view = director.siteSiegeSnapshot(world);
            if (i == 290 && view.entranceChanges == 1) {
                // The defender clears the opened threshold before the industrial reserve arrives.
                for (Object actor : new java.util.ArrayList<Object>(world.b))
                    if (actor instanceof yy) ((yy) actor).a(md.a(player), 100);
            }
            windup |= view.industry.contains("pose 2");
            if (layout.equals("interrupt") && windup) {
                for (Object actor : new java.util.ArrayList<Object>(world.b))
                    if (actor instanceof zed.tekkitoverhaul.survival.tactical.EntitySaboteur)
                        ((yy) actor).a(md.a(player), 100);
            }
            if (cargo && view.industry.contains("COMPONENT_STOLEN")) break;
            if (view.industry.contains("APPLIED")) break;
        }
        if (cargo) {
            check(view.industry.contains("COMPONENT_STOLEN") && world.a(x, Y, z) == 0,
                    "one siege-assigned pipe removed | " + view.industry + " | " + siegeDetails(view), here());
            save();
            director.bind(null, null);
            open(saveName, false);
            prepare(X, Z);
            int recovered = 0;
            for (Object actor : new java.util.ArrayList<Object>(world.b)) {
                if (actor instanceof zed.tekkitoverhaul.survival.tactical.EntitySaboteur)
                    ((yy) actor).a(md.a(player), 100);
            }
            for (Object actor : world.b) {
                if (actor instanceof fq && ((fq) actor).a.c == ModdedSettlementProbe.pipeItem.bQ)
                    recovered += ((fq) actor).a.a;
            }
            check(recovered == 1 && world.a(x, Y, z) == 0, "one carried component recovered on reopen", here());
            System.out.println("PASS siege-assigned pipe teardown, Save/Quit in flight and one native recovery");
            return;
        }
        if (layout.equals("sealed")) {
            check(!view.insertedRoles.containsKey("SABOTEUR") && !windup && view.entranceChanges == 0,
                    "sealed workshop denies infiltration " + siegeDetails(view), here());
        } else check(windup && view.industry.contains("APPLIED") == layout.equals("open") && view.entranceChanges == 1
                        && Integer.valueOf(1).equals(view.insertedRoles.get("SABOTEUR")) && hopper.k_(0).a == 9,
                "physical infiltration and conserved fuel | " + view.industry + " | " + siegeDetails(view), here());
        if (layout.equals("open")) {
            position(X + 21, Y, Z + 2);
            siegeTicks(director, calendar, time++, 1);
            boolean validLease = false;
            for (Object actor : world.b) {
                if (actor instanceof zed.tekkitoverhaul.survival.tactical.EntitySaboteur) {
                    zed.tekkitoverhaul.survival.tactical.EntitySaboteur saboteur =
                            (zed.tekkitoverhaul.survival.tactical.EntitySaboteur) actor;
                    validLease |= saboteur.canMaintainDisruption(world.b(x, Y, z));
                }
            }
            check(validLease, "site disruption lease survives the defender leaving the machine room", here());
            position(X + 2, Y, Z + 2);
        }
        director.cancelTestSiege(world);
        siegeTicks(director, calendar, time, 1);
        save();
        director.bind(null, null);
        open(saveName, false);
        prepare(X, Z);
        check(((io) world.b(x, Y, z)).k_(0).a == 9, "stock survives siege cancellation and reopen", here());
        System.out.println("PASS site-assigned Saboteur " + layout + " and workshop stock on reopen");
    }

    private ady[] captureDevices(int[][] cells) {
        ady[] result = new ady[cells.length];
        for (int i = 0; i < cells.length; i++) {
            int[] cell = cells[i];
            kw device = world.b(cell[0], cell[1], cell[2]);
            check(device != null, "native device at entry " + i, here());
            result[i] = new ady();
            device.b(result[i]);
        }
        return result;
    }
}
