import java.io.File;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.logging.Logger;
import ic2.api.Items;
import ic2.common.ItemArmorJetpackElectric;
import ee.EEMaps;
import ee.TileCondenser;
import codechicken.nei.ShapedRecipeHandler;
import net.minecraft.client.Minecraft;
import zed.tekkitoverhaul.agent.ZTOAgent;
import zed.tekkitoverhaul.config.ZtoConfig;
import zed.tekkitoverhaul.config.ZtoConfigLoader;
import zed.tekkitoverhaul.distillation.DistillateType;
import zed.tekkitoverhaul.distillation.DistillationRegistry;
import zed.tekkitoverhaul.exploration.expedition.EntityExpeditionBoat;
import zed.tekkitoverhaul.exploration.expedition.ExpeditionItemModels;
import zed.tekkitoverhaul.exploration.expedition.ExpeditionRegistry;
import zed.tekkitoverhaul.exploration.expedition.RenderExpeditionBoat;
import zed.tekkitoverhaul.exploration.underwater.UnderwaterRegistry;
import zed.tekkitoverhaul.survival.weather.JetpackWeather;
import zed.tekkitoverhaul.survival.aerial.EntityAerialPredator;
import zed.tekkitoverhaul.settlement.SettlementRecognition;
import zed.tekkitoverhaul.settlement.WorldProvenance;
import zed.tekkitoverhaul.territory.TerritorialActivityService;

/** Native entity movement and interaction on a deterministic, disposable water fixture. */
public final class ExpeditionProbe {
    private static final double X = 293.5, Y = 61.03, Z = 293.5;

    public static void main(String[] args) {
        try {
            run(new File(args[0]), args.length > 2 && "owner-save".equals(args[2]));
            System.exit(0);
        } catch (Throwable failure) {
            failure.printStackTrace();
            System.exit(1);
        }
    }

    private static void run(File root, boolean ownerSave) throws Exception {
        UnderwaterEquipmentProbe.Fixture world = UnderwaterEquipmentProbe.startFixture(root,
                ownerSave ? "ZTO Offshore Expeditions - LV Bay" : "expedition");
        ZtoConfig config = ZtoConfigLoader.load(new File(root, "config").toPath(), false, Logger.getLogger("expedition"));
        BuildCraftCore.initialize();
        BuildCraftEnergy.initialize();
        BuildCraftFactory.initialize();
        UnderwaterEquipmentProbe.registerDiamondPipe();
        DistillationRegistry.register(config, new zed.tekkitoverhaul.mod_ZedsTekkitOverhaul());
        UnderwaterRegistry.register(config);
        ExpeditionRegistry.register(config);
        verifyOverlay(config.oxygenTank + 256);
        check(ZTOAgent.expeditionActive(xd.class.getClassLoader()), "native world collision hook installed");
        check("ZTO.ExpeditionBoat".equals(aao.a(config.expeditionEntity)), "registered hull identity");
        verifyRecipes(config);
        verifyItemModels(config);
        verifyEe2(world, config);
        verifyFutureVersion(world);
        if (ownerSave) {
            ownerWorld(world, config);
            return;
        }
        for (int x = 284; x <= 311; x++) for (int z = 281; z <= 312; z++) {
            for (int y = 58; y <= 65; y++) world.b(x, y, z, y <= 60 ? 9 : 0, 0);
        }
        EntityExpeditionBoat boat = new EntityExpeditionBoat(world);
        boat.c(X, Y, Z, 0, 0);
        check(world.a(boat), "native entity insertion");
        Minecraft client = ModLoader.getMinecraftInstance();
        vq player = new vq(client, world, new fc("ExpeditionFixture", ""), 0) {
            @Override public void b(String message) {}
        };
        client.h = player;
        client.i = player;
        client.c = new aes(client);
        player.a = new oy();
        world.d.add(player);
        player.c(X, Y + .4, Z, 0, 0);
        player.b(0, -.8, 0);
        near(player.y.b, Y, "stationary deck supports native falling player");
        player.b(.6, -.08, .4);
        near(player.o, X + .6, "native walk moves independently across deck");
        near(player.y.b, Y, "walking retains deck contact");

        Method passenger = declared("updatePassenger");
        Method advance = declared("advance", double.class, double.class, double.class, float.class);
        passenger.invoke(boat);
        check(move(advance, boat, 0, 0, .4, 8), "advance with passenger");
        double angle = Math.toRadians(8);
        near(player.o, X + .6 * Math.cos(angle) - .4 * Math.sin(angle), "turn transforms passenger X");
        near(player.q, Z + .4 + .6 * Math.sin(angle) + .4 * Math.cos(angle), "turn transforms passenger Z");
        player.b(0, .42, 0);
        passenger.invoke(boat);
        double previous = player.q;
        check(move(advance, boat, 0, 0, .4, 0), "advance while jumping");
        near(player.q, previous + .4, "airborne player stays over the translating deck");
        player.b(0, -.72, 0);
        near(player.y.b, Y, "native landing on the turned deck");

        player.c(X + 2.72, Y - .48, Z + .8, 90, 0);
        player.b(-.45, .64, 0);
        player.b(-.50, -.30, 0);
        near(player.y.b, Y, "board from water through the low side opening");
        player.b(1.2, 0, 0);
        player.b(0, -.44, 0);
        check(player.y.b < Y - .30, "player can leave the deck and enter the water");

        player.c(X - 1.9, Y, Z + .8, -90, 55);
        lr renderer = new lr(client);
        renderer.a(1F);
        check(client.z != null && client.z.g == boat, "pinned OptiFine picking selects the nearer hull surface");
        WorldProvenance provenance = new WorldProvenance();
        provenance.register();
        provenance.bind(world);
        provenance.bindPlayer(player);
        player.ap.a[0] = new aan(5, 2, 1);
        boat.c(player);
        check(player.ap.a[0].a == 1, "native right click installs metadata-bearing held planks");
        ady state = new ady();
        boat.d(state);
        check(state.n("Deck").d() == 1, "one ship-local cell in native NBT");
        check(provenance.snapshot(world, (int) X, (int) Y, (int) Z).sections == 0,
                "native deck construction never produces world-block provenance");
        aan tile = new aan(61, 1, 0);
        player.ap.a[0] = tile;
        boat.c(player);
        check(tile.a == 1, "unsupported furnace stays in hand");
        player.c(X - 1, Y + 1.2, Z + .8, 0, 90);
        renderer.a(1F);
        check(client.z != null && client.z.g == boat && client.z.subHit >= 0, "pinned picking identifies the installed cell");
        check(boat.a(md.a(player), 1), "native attack removes the selected block");
        check(world.b.stream().filter(e -> e instanceof fq && ((fq)e).a.c == 5 && ((fq)e).a.i() == 1).count() == 1,
                "removal drops exactly one plank with metadata");

        player.c(X, Y + 3, Z - 11, 0, 0);
        passenger.invoke(boat);
        double wall = Math.floor(boat.q + 5.3);
        for (int x = 289; x <= 299; x++) world.b(x, 61, (int) wall, 4, 0);
        for (int i = 0; i < 12; i++) move(advance, boat, 0, 0, .4, 0);
        check(boat.q < wall - 4.2, "native dock arrests the advancing bow");
        check(world.a(293, 61, (int) wall) == 4, "collision preserves the dock");
        install(player, boat, -1, 0, stack(5));
        world.b((int) X - 2, 62, (int) boat.q, 4, 0);
        double side = boat.o;
        for (int i = 0; i < 6; i++) move(advance, boat, -.35, 0, 0, -2);
        check(boat.o > side - .35 && world.a((int) X - 2, 62, (int) boat.q) == 4,
                "native overhead beam stops the superstructure with hull clearance");
        world.b((int) X - 2, 62, (int) boat.q, 0, 0);
        System.out.println("PASS pinned native deck walking, jumping, turning transport, local construction and dock collision");
        world.b(boat);
        world.n();
        verifyMachinery(root, world, client, player, config);
        verifyLvBay(root, client, config);
        verifyFall(root, client);
        verifyPassengerInterpolation(root, client);
        verifyDockLaunch(root, client, config);
        verifyShelter(root);
        verifyCoastalOccupation(root);
    }

    private static void verifyShelter(File root) throws Exception {
        UnderwaterEquipmentProbe.Fixture world = new UnderwaterEquipmentProbe.Fixture(root, "expedition-shelter");
        world.rain = true;
        yw player = NaturalSpawnProbe.join(world);
        player.ap.b[2] = new aan(new ItemArmorJetpackElectric(22101, 0, 0));
        JetpackWeather weather = JetpackWeather.LOCAL;
        weather.configure(true, () -> player);

        Class<?> exposure = Class.forName("zed.tekkitoverhaul.survival.aerial.AerialExposure");
        java.lang.reflect.Constructor<?> constructor = exposure.getDeclaredConstructor();
        constructor.setAccessible(true);
        Method sample = exposure.getDeclaredMethod("sample", yw.class);
        sample.setAccessible(true);
        Field band = exposure.getDeclaredField("band");
        band.setAccessible(true);

        EntityExpeditionBoat boat = new EntityExpeditionBoat(world);
        boat.c(X, Y, Z, 0, 0);
        check(world.a(boat), "shelter hull inserts natively");
        ady state = save(boat);
        no cells = state.n("Deck");
        boolean ok = shelterCase("open deck", player, boat, 0, false, weather, constructor, sample, band);
        addCoverCell(cells, 0, 2, 0);
        boat.e(state);
        ok &= shelterCase("roofed deck", player, boat, 0, true, weather, constructor, sample, band);
        for (int side : new int[] {-1, 1}) for (int y = 0; y < 2; y++) {
            addCoverCell(cells, side, y, 0);
            addCoverCell(cells, 0, y, side);
        }
        boat.e(state);
        ok &= shelterCase("cabin", player, boat, 0, true, weather, constructor, sample, band);
        Method dive = EntityAerialPredator.class.getDeclaredMethod("unobstructed", double.class, double.class,
                double.class, double.class, double.class, double.class);
        dive.setAccessible(true);
        EntityAerialPredator bird = new EntityAerialPredator(world);
        check(!(Boolean) dive.invoke(bird, X, Y + 1.5, Z + 3, X, Y + 1.5, Z),
                "cabin wall blocks a lateral approach");
        no opening = new no();
        addCoverCell(opening, 0, 2, 0);
        for (int side : new int[] {-1, 1}) for (int y = 0; y < 2; y++) {
            addCoverCell(opening, side, y, 0);
            if (side < 0) addCoverCell(opening, 0, y, side);
        }
        state.a("Deck", opening);
        boat.e(state);
        ok &= shelterCase("cabin with an open side", player, boat, 0, true, weather, constructor, sample, band);
        check((Boolean) dive.invoke(bird, X, Y + 1.5, Z + 3, X, Y + 1.5, Z),
                "a native hull opening leaves the horizontal corridor clear under the roof");
        ok &= shelterCase("open deck beside cabin", player, boat, 2, false, weather, constructor, sample, band);
        Method advance = declared("advance", double.class, double.class, double.class, float.class);
        check(move(advance, boat, 0, 0, .4, 0), "shelter hull translates");
        ok &= shelterCase("translating cabin", player, boat, 0, true, weather, constructor, sample, band);
        check(move(advance, boat, 0, 0, 0, 32), "shelter hull rotates");
        ok &= shelterCase("rotated cabin", player, boat, 0, true, weather, constructor, sample, band);
        ok &= shelterCase("rotated open deck", player, boat, 2, false, weather, constructor, sample, band);
        world.g(294, 61, 299, 4);
        ok &= shelterCase("cabin beside dock", player, boat, 0, true, weather, constructor, sample, band);
        world.g(288, 64, 288, 4);
        player.c(288.5, Y, 288.5, 0, 0);
        ok &= shelterAt("world block roof", player, true, weather, constructor, sample, band);
        check(ok, "ship-local overhead cover must reach both exposure consumers");
        check(!(Boolean) dive.invoke(bird, boat.o, Y + 5, boat.q, boat.o, Y + 1, boat.q),
                "active dive lane crosses the cabin roof");
        double openX = boat.o - 2 * Math.sin(Math.toRadians(boat.u));
        double openZ = boat.q + 2 * Math.cos(Math.toRadians(boat.u));
        check((Boolean) dive.invoke(bird, openX, Y + 5, openZ, openX, Y + 1, openZ),
                "active dive lane remains clear above an open deck");
    }

    private static void addCoverCell(no cells, int x, int y, int z) {
        ady row = new ady();
        row.a("Cell", (y * 7 + z + 3) * 3 + x + 1);
        row.a("Block", 5);
        row.a("Meta", 0);
        cells.a(row);
    }

    private static boolean shelterCase(String label, yw player, EntityExpeditionBoat boat, int localZ,
                                       boolean expected, JetpackWeather weather, java.lang.reflect.Constructor<?> constructor,
                                       Method sample, Field band) throws Exception {
        double heading = Math.toRadians(boat.u);
        player.c(boat.o - localZ * Math.sin(heading), Y, boat.q + localZ * Math.cos(heading), 0, 0);
        return shelterAt(label, player, expected, weather, constructor, sample, band);
    }

    private static boolean shelterAt(String label, yw player, boolean expected, JetpackWeather weather,
                                     java.lang.reflect.Constructor<?> constructor, Method sample, Field band) throws Exception {
        Object exposure = constructor.newInstance();
        sample.invoke(exposure, player);
        boolean aerial = "COVERED".equals(band.get(exposure).toString());
        weather.tick(null, null, true);
        weather.tick(player.k, player, false);
        check(weather.available(), "pinned IC2 weather hook active");
        boolean rain = !weather.exposed();
        System.out.printf("Shelter %s: aerial cover=%s rain cover=%s%n", label, aerial, rain);
        return aerial == expected && rain == expected;
    }

    private static void verifyCoastalOccupation(File root) throws Exception {
        UnderwaterEquipmentProbe.Fixture world = new UnderwaterEquipmentProbe.Fixture(root, "expedition-coast");
        yw player = NaturalSpawnProbe.join(world);
        TerritorialActivityService territory = new TerritorialActivityService();
        WorldProvenance provenance = new WorldProvenance();
        SettlementRecognition sites = new SettlementRecognition(territory, provenance);
        territory.bind(world);
        provenance.register();
        provenance.bind(world);
        provenance.bindPlayer(player);
        sites.bind(world);
        EntityExpeditionBoat boat = new EntityExpeditionBoat(world);
        setMachinery(boat, "anchored", true);
        for (int region = 0; region < 3; region++) {
            double x = X + (region - 2) * 64;
            boat.c(x, Y, Z, 0, 0);
            player.c(x, Y, Z, 0, 0);
            for (int tick = 0; tick < 100; tick++) territory.tick(player, false);
            check(territory.snapshot(world, player).presence == 0, "passage through one cell remains nomadic");
        }
        check(world.a(boat), "anchored hull inserts at the final berth");
        for (int tick = 0; tick < 4800; tick++) {
            territory.tick(player, false);
            sites.tick(player, false);
        }
        check(territory.snapshot(world, player).presence == 4 && sites.snapshot(world, (int) X, 61, (int) Z).siteCount == 0,
                "anchored observer contributes presence without creating a vessel site");

        int dockX = 306, dockZ = 295, feet = 64;
        SettlementProbe.buildOccupiedFixtureRoom(world, player, dockX, feet, dockZ);
        for (int tick = 0; tick < 2400; tick++) {
            player.c(dockX + 1.5 + tick / 20 % 3, feet, dockZ + 1.5 + tick / 60 % 3, 0, 0);
            territory.tick(player, false);
            sites.tick(player, false);
        }
        SettlementRecognition.Snapshot dock = sites.snapshot(world, dockX + 2, feet, dockZ + 2);
        check(dock.id > 0 && dock.siteCount == 1, "native dockside construction has a terrestrial identity: " + dock.reason);
        check(sites.snapshot(world, (int) X, 61, (int) Z).id == 0
                        && provenance.snapshot(world, (int) X, 61, (int) Z).position.equals("Unknown history"),
                "dockside identity and provenance do not transfer to the anchored ship");
        System.out.println("PASS offshore passage, anchored occupation, dockside recognition and hull separation");
    }

    private static void verifyItemModels(ZtoConfig config) {
        ExpeditionItemModels.register();
        for (int id : new int[]{config.expeditionHull, config.expeditionEngine, config.expeditionHelm,
                config.expeditionAlternator, config.expeditionBelt}) {
            for (forge.IItemRenderer.ItemRenderType purpose : new forge.IItemRenderer.ItemRenderType[]{
                    forge.IItemRenderer.ItemRenderType.INVENTORY, forge.IItemRenderer.ItemRenderType.ENTITY,
                    forge.IItemRenderer.ItemRenderType.EQUIPPED}) {
                check(forge.MinecraftForgeClient.getItemRenderer(stack(id + 256), purpose) instanceof ExpeditionItemModels,
                        "registered native miniature model for " + purpose + "/" + id);
            }
        }
    }

    private static void verifyLvBay(File root, Minecraft client, ZtoConfig config) throws Exception {
        UnderwaterEquipmentProbe.Fixture world = new UnderwaterEquipmentProbe.Fixture(root, "expedition-lv");
        client.f = world;
        vq player = new vq(client, world, new fc("ExpeditionLV", ""), 0) {
            @Override public void b(String message) {}
        };
        client.h = player;
        client.i = player;
        player.a = new oy();
        for (int x = 284; x <= 303; x++) for (int z = 284; z <= 303; z++) {
            for (int y = 57; y <= 66; y++) world.b(x, y, z, y <= 60 ? 9 : 0, 0);
        }
        EntityExpeditionBoat boat = new EntityExpeditionBoat(world);
        boat.c(X, Y, Z, 0, 0);
        check(world.a(boat), "LV ship inserted");
        install(player, boat, 1, -2, ic2("batBox"));
        for (String invalid : new String[] {"inductionFurnace", "miner", "pump", "massFabricator", "mfeUnit"}) {
            aan stack = ic2(invalid);
            if (stack == null) continue;
            aim(player, boat, 1, -1, 2);
            player.ap.a[0] = stack;
            boat.c(player);
            check(player.ap.a[0] == stack && stack.a == 1, "reject unsupported or world-dependent " + invalid);
        }
        checkMachine(player, client, boat, "electroFurnace", stack(15), stack(265), 1, 130, 390);
        checkMachine(player, client, boat, "macerator", stack(15), ic2("ironDust"), 2, 400, 800);
        checkMachine(player, client, boat, "extractor", ic2("resin"), ic2("rubber"), 3, 400, 800);
        checkMachine(player, client, boat, "compressor", ic2("plantBall"),
                ic2("compressedPlantBall"), 1, 400, 800);
        checkMachine(player, client, boat, "recycler", stack(4), null, 0, 45, 45);

        install(player, boat, 1, -1, ic2("canner"));
        dd canner = machinePanel(player, client, boat);
        player.ap.a[9] = ic2("tinCan");
        player.ap.a[9].a = 8;
        check(canner.a(3, 0, true, player) != null && canner.b(2).b().a == 8, "Canner accessory slot shift-click");
        player.ap.a[9] = stack(260);
        check(canner.a(3, 0, true, player) != null && canner.b(0).b().c == 260, "Canner food slot");
        setMachinery(boat, "energy", 1000);
        for (int tick = 0; tick < 100; tick++) boat.J_();
        check(canner.b(1).b() != null && canner.b(1).b().c == ic2("filledTinCan").c
                && canner.b(1).b().a == 2 && save(boat).f("StoredEU") == 900, "native Canner food and EU contract");
        check(canner.a(1, 0, true, player) != null && canner.a(2, 0, true, player) != null, "Canner output and empty tins recovered");
        client.s = null;
        check(boat.a(md.a(player), 1), "remove empty Canner");

        install(player, boat, 1, -1, ic2("electrolyzer"));
        dd electrolyzer = machinePanel(player, client, boat);
        player.ap.a[9] = ic2("waterCell");
        check(electrolyzer.a(2, 0, true, player) != null, "Electrolyzer takes native water cell");
        setMachinery(boat, "energy", 40000);
        for (int tick = 0; tick < 20; tick++) boat.J_();
        ady state = save(boat);
        check(state.f("DeckVersion") == 2 && state.f("StoredEU") == 39960, "Electrolyzer pays native LV cell rate");
        EntityExpeditionBoat reloaded = new EntityExpeditionBoat(world);
        reloaded.e(state);
        check(save(reloaded).n("Deck").equals(state.n("Deck")), "LV machine inventory and process state round-trip");
        setMachinery(boat, "energy", 0);
        for (int tick = 0; tick < 20; tick++) boat.J_();
        check(save(boat).f("StoredEU") == 40, "Electrolyzer returns the exact previously stored 40 EU");
        setMachinery(boat, "energy", 40000);
        for (int tick = 0; tick < 5000; tick++) boat.J_();
        check(save(boat).f("StoredEU") == 30000 && electrolyzer.b(1).b() == null, "half cell costs 10000 EU");
        setMachinery(boat, "energy", 40000);
        for (int tick = 0; tick < 5000; tick++) boat.J_();
        check(save(boat).f("StoredEU") == 30000 && electrolyzer.b(0).b() == null
                && electrolyzer.b(1).b().a(ic2("electrolyzedWaterCell")), "one native electrolyte cell costs 20000 EU");
        check(world.b((int) X + 1, (int) Y, (int) Z - 1) == null, "LV machinery has no world tile");
        setMachinery(boat, "energy", 0);
        for (int tick = 0; tick <= 7000; tick++) boat.J_();
        int recovered = save(boat).f("StoredEU");
        check(recovered == 12002 && electrolyzer.b(1).b() == null
                && electrolyzer.b(0).b().a(ic2("waterCell")), "native LV discharge stops above the 30% threshold");
        setMachinery(boat, "energy", 0);
        for (int tick = 0; tick < 1000; tick++) boat.J_();
        check(save(boat).f("StoredEU") + recovered == 14000, "native LV discharge transfers exactly 14000 EU in total");
        check(electrolyzer.a(0, 0, true, player) != null && boat.a(md.a(player), 1), "remove discharged Electrolyzer");
        System.out.println("PASS seven native IC2 LV machines, cargo and EU, blocked world/MV machines, schema 2 reload and all Forge model registrations");
    }

    private static void checkMachine(vq player, Minecraft client, EntityExpeditionBoat boat, String key,
                                     aan input, aan result, int count, int ticks, int eu) throws Exception {
        install(player, boat, 1, -1, ic2(key));
        dd panel = machinePanel(player, client, boat);
        player.ap.a[9] = input;
        check(panel.a(2, 0, true, player) != null && panel.b(0).b().c == input.c, key + " input Shift-click");
        setMachinery(boat, "energy", 1000);
        boat.J_();
        if ("macerator".equals(key)) verifyMaceratorMesh(boat, ic2(key));
        for (int tick = 1; tick < ticks; tick++) boat.J_();
        check(save(boat).f("StoredEU") == 1000 - eu && panel.b(0).b() == null, key + " consumes its native power and ingredient");
        aan output = panel.b(1).b();
        if (result != null) check(output != null && output.c == result.c && output.i() == result.i() && output.a == count,
                key + " returns the native recipe output");
        if (output != null) check(panel.a(1, 0, true, player) != null, key + " extracts output");
        client.s = null;
        check(boat.a(md.a(player), 1), key + " dismantles to a stateless registered block");
    }

    private static dd machinePanel(vq player, Minecraft client, EntityExpeditionBoat boat) {
        aim(player, boat, 1, -1, 2);
        boat.c(player);
        check(client.s != null && client.s.getClass().getName().startsWith("ic2.platform.Gui"),
                "onboard machine opens the native IC2 screen");
        return ((gb) client.s).d;
    }

    private static void verifyPassengerInterpolation(File root, Minecraft client) throws Exception {
        for (boolean boatFirst : new boolean[] {true, false}) {
            UnderwaterEquipmentProbe.Fixture world = new UnderwaterEquipmentProbe.Fixture(root,
                    boatFirst ? "expedition-interpolation-ship-first" : "expedition-interpolation-player-first");
            client.f = world;
            for (int cx = 16; cx <= 21; cx++) for (int cz = 16; cz <= 21; cz++) world.d(cx, cz);
            for (int x = 287; x <= 300; x++) for (int z = 287; z <= 300; z++) world.b(x, 60, z, 9, 0);
            EntityExpeditionBoat boat = new EntityExpeditionBoat(world);
            boat.c(X, Y, Z, 25, 0);
            vq player = new vq(client, world, new fc("ExpeditionInterpolation", ""), 0) {
                @Override public void J_() {
                    super.B();
                    b(.06, -.01, 0);
                }
            };
            client.h = player;
            client.i = player;
            player.a = new oy();
            player.c(X, Y, Z, 0, 0);
            if (boatFirst) check(world.a(boat), "insert ship before player");
            check(world.a((nn) player), "insert interpolation player");
            if (!boatFirst) check(world.a(boat), "insert player before ship");
            field(boat, "speed").setDouble(boat, .55);
            for (int tick = 0; tick < 5; tick++) {
                double x = player.o - boat.o, y = player.p - boat.p, z = player.q - boat.q;
                int playerTick = player.V, boatTick = boat.V;
                world.n();
                check(player.V == playerTick + 1 && boat.V == boatTick + 1, "both native entity updates ran");
                check(Math.abs(boat.q - boat.P) > .3, "the native world tick moved the hull");
                for (double t : new double[] {0, .25, .5, .75, 1}) {
                    near(lerp(player.N, player.o, t) - lerp(boat.N, boat.o, t), x + .06 * t, "camera X moves smoothly relative to deck");
                    near(lerp(player.O, player.p, t) - lerp(boat.O, boat.p, t), y, "camera Y moves smoothly relative to deck");
                    near(lerp(player.P, player.q, t) - lerp(boat.P, boat.q, t), z, "camera Z moves smoothly relative to deck");
                    near(lerp(player.l, player.o, t) - lerp(boat.l, boat.o, t), x + .06 * t, "view X interpolates from the same origin");
                    near(lerp(player.m, player.p, t) - lerp(boat.m, boat.p, t), y, "view Y interpolates from the same origin");
                    near(lerp(player.n, player.q, t) - lerp(boat.n, boat.q, t), z, "view Z interpolates from the same origin");
                }
            }
        }
        System.out.println("PASS camera and view interpolation across native ship-first and player-first world ticks");
    }

    private static void verifyDockLaunch(File root, Minecraft client, ZtoConfig config) throws Exception {
        UnderwaterEquipmentProbe.Fixture world = new UnderwaterEquipmentProbe.Fixture(root, "expedition-dock-launch");
        client.f = world;
        java.util.List<String> messages = new java.util.ArrayList<String>();
        vq player = new vq(client, world, new fc("ExpeditionDock", ""), 0) {
            @Override public void b(String message) { messages.add(message); }
        };
        client.h = player;
        client.i = player;
        player.a = new oy();
        for (int x = 285; x <= 302; x++) for (int z = 286; z <= 303; z++) {
            world.b(x, 60, z, z < 292 ? 5 : 9, 0);
            world.b(x, 61, z, z < 292 ? 5 : 0, 0);
            world.b(x, 62, z, 0, 0);
        }
        player.c(X, 62, 291.1, 0, 55);
        aan item = stack(config.expeditionHull + 256);
        item.a().a(item, world, player);
        EntityExpeditionBoat boat = null;
        for (Object value : world.b) if (value instanceof EntityExpeditionBoat) boat = (EntityExpeditionBoat) value;
        check(boat != null && item.a == 0, "native hull item shifts and turns to launch next to the dock: " + messages);
        check(Math.abs(boat.u % 180F) == 90F && boat.q >= 294.5 && boat.q <= 296.5,
                "launch finds limited broadside clearance beside the dock");
        boat.A();

        for (int x = 285; x <= 302; x++) world.b(x, 61, 294, 4, 0);
        item = stack(config.expeditionHull + 256);
        item.a().a(item, world, player);
        item.a().a(item, world, player);
        check(item.a == 1 && messages.size() == 1, "blocked berth retains the hull and debounces repeated feedback");
        for (Object value : world.b) {
            check(!(value instanceof EntityExpeditionBoat) || ((nn) value).G, "no live hull spawns past the barrier");
        }
        System.out.println("PASS dockside hull offset and heading fallback, blocked berth and item conservation");
    }

    private static double lerp(double from, double to, double t) {
        return from + (to - from) * t;
    }

    private static void verifyFall(File root, Minecraft client) throws Exception {
        UnderwaterEquipmentProbe.Fixture world = new UnderwaterEquipmentProbe.Fixture(root, "expedition-fall");
        client.f = world;
        vq player = new vq(client, world, new fc("ExpeditionFall", ""), 0) {
            @Override public void b(String message) {}
            @Override public void a(ajw stat, int amount) {}
        };
        client.h = player;
        client.i = player;
        player.a = new oy();
        world.d.add(player);
        double x = 290.5, z = 293.5;
        for (int xx = 284; xx <= 310; xx++) for (int zz = 286; zz <= 300; zz++) {
            for (int y = 55; y <= 64; y++) {
                int block = y == 55 ? 1 : xx >= 297 && y <= 60 ? 9 : 0;
                world.b(xx, y, zz, block, 0);
            }
        }
        EntityExpeditionBoat dry = new EntityExpeditionBoat(world);
        dry.c(x, 91, z, 0, 0);
        check(world.a(dry), "dry drop hull inserted");
        install(player, dry, -1, 0, stack(54));
        aim(player, dry, -1, 0, 2);
        dry.c(player);
        dd chest = ((gb) client.s).d;
        player.ap.a[9] = new aan(265, 13, 0);
        check(chest.a(27, 0, true, player) != null, "load crash cargo");
        chest.a(player);
        client.s = null;
        player.c(x, 91, z, 0, 0);
        player.b(0, -.01, 0);
        setMachinery(dry, "anchored", true);
        for (int i = 0; i < 5; i++) dry.J_();
        check(dry.p < 90, "dry hull accelerates under gravity while anchored");
        for (int ticks = 0; ticks < 80 && !dry.G; ticks++) dry.J_();
        check(dry.G && player.bb() <= 0, "hard dry impact wrecks the hull and applies fatal fall damage"
                + " (wrecked=" + dry.G + ", health=" + player.bb() + ", y=" + dry.p + ")");
        int cargo = 0, chests = 0;
        for (Object value : world.b) if (value instanceof fq) {
            aan stack = ((fq) value).a;
            if (stack.c == 265) cargo += stack.a;
            if (stack.c == 54) chests += stack.a;
        }
        check(cargo == 13 && chests == 1, "crash drops the chest and contents once");

        for (int y = 56; y <= 91; y++) world.b(287, y, 289, 8, 8);
        EntityExpeditionBoat waterfall = new EntityExpeditionBoat(world);
        waterfall.c(287.5, 91, 289.5, 0, 0);
        check(world.a(waterfall), "waterfall drop hull inserted");
        for (int ticks = 0; ticks < 80 && !waterfall.G; ticks++) waterfall.J_();
        check(waterfall.G, "falling water does not support the hull or cushion dry ground");

        EntityExpeditionBoat wet = new EntityExpeditionBoat(world);
        wet.c(304.5, 91, z, 0, 0);
        check(world.a(wet), "water drop hull inserted");
        for (int ticks = 0; ticks < 80; ticks++) wet.J_();
        check(!wet.G && Math.abs(wet.p - Y) < .02, "source water arrests the fall and remains navigable");
        System.out.println("PASS accelerating dry and waterfall falls, anchored descent, fatal player damage, crash salvage and safe water landing");
    }

    private static void verifyRecipes(ZtoConfig config) {
        aan plank = stack(5), wood = stack(17), boat = stack(333);
        recipe(config.expeditionHull, plank, null, plank, wood, boat, wood, boat, boat, boat);
        aan iron = ic2("refinedIronIngot"), gear = new aan(BuildCraftCore.ironGearItem);
        aan piston = stack(33), tank = new aan(BuildCraftFactory.tankBlock);
        recipe(config.expeditionEngine, iron, gear, iron, piston, new aan(BuildCraftEnergy.engineBlock, 1, 2),
                piston, iron, tank, iron);
        aan incorrect = craft(iron, gear, iron, piston, new aan(BuildCraftEnergy.engineBlock, 1, 1), piston, iron, tank, iron);
        check(incorrect == null || incorrect.c != config.expeditionEngine + 256, "Steam Engine is rejected");
        aan stick = stack(280);
        recipe(config.expeditionHelm, null, stick, null, stick, stack(265), stick, plank, plank, plank);
        aan copper = ic2("insulatedCopperCableItem");
        recipe(config.expeditionAlternator, iron, copper, iron, copper, ic2("electronicCircuit"),
                copper, iron, gear, iron);
        aan rubber = ic2("rubber"), string = stack(287);
        recipe(config.expeditionBelt, rubber, string, rubber, rubber, null, rubber, null, string, null);
        System.out.println("PASS all five native crafting recipes, NEI shaped-recipe lookup and exact BuildCraft engine metadata");
    }

    private static void verifyEe2(xd world, ZtoConfig config) throws Exception {
        TileCondenser condenser = new TileCondenser();
        for (int id : new int[] {config.expeditionHull, config.expeditionEngine, config.expeditionHelm,
                config.expeditionAlternator, config.expeditionBelt}) {
            condenser.a(0, stack(id + 256));
            check(EEMaps.getEMC(id + 256) == 0 && !condenser.canCondense(), "expedition items have no default EMC");
        }
        // Verify native output construction even if a local profile prices the portable hull.
        int hullId = config.expeditionHull + 256;
        EEMaps.addEMC(hullId, 128);
        aan template = stack(hullId);
        template.d = new ady();
        template.d.a("FuelEighths", 128000);
        template.d.a("StoredEU", 40000);
        condenser.i = world;
        condenser.a(0, template);
        condenser.scaledEnergy = 128 * 80;
        Field initialized = TileCondenser.class.getDeclaredField("initialized");
        initialized.setAccessible(true);
        initialized.set(condenser, true);
        condenser.n_();
        aan result = condenser.k_(1);
        check(result != null && result.c == hullId && result.d == null && condenser.target() == template,
                "native Condenser prices a portable hull without copying any vessel state");
        System.out.println("PASS EE2 default EMC and state-free output with an explicitly priced hull");
    }

    private static void verifyFutureVersion(xd world) {
        EntityExpeditionBoat source = new EntityExpeditionBoat(world);
        source.c(X, Y, Z, 0, 0);
        ady future = save(source);
        future.a("DeckVersion", 3);
        future.a("FutureCargo", 17);
        source.e(future);
        source.J_();
        ady retained = save(source);
        check(retained.f("DeckVersion") == 3 && retained.f("FutureCargo") == 17 && source.p == Y,
                "unknown deck version retains its payload and remains stationary");
    }

    private static aan craft(aan... input) {
        ade grid = new ade(new dd() {
            @Override public boolean b(yw player) { return true; }
        }, 3, 3);
        for (int n = 0; n < input.length; n++) grid.a(n, input[n]);
        return fr.a().a(grid);
    }

    private static void recipe(int id, aan... input) {
        aan result = craft(input);
        check(result != null && result.c == id + 256 && result.a == 1 && result.d == null,
                "native recipe yields a single stateless component " + id);
        ShapedRecipeHandler browser = new ShapedRecipeHandler();
        browser.loadCraftingRecipes(result);
        check(browser.getNumRecipes() == 1 && browser.getResultStack(0).item.c == result.c,
                "pinned NEI locates the expedition recipe " + id);
    }

    private static void verifyMachinery(File root, UnderwaterEquipmentProbe.Fixture world, Minecraft client,
                                        vq player, ZtoConfig config) throws Exception {
        // Use a fresh unobstructed lane for propulsion and save/reload.
        double x = 305.5, z = 293.5;
        player.c(x, Y + 2, z - .8, 0, 70);
        aan item = stack(config.expeditionHull + 256);
        item.a().a(item, world, player);
        EntityExpeditionBoat boat = null;
        for (Object entry : world.b) if (entry instanceof EntityExpeditionBoat && !((nn) entry).G) boat = (EntityExpeditionBoat) entry;
        check(boat != null && item.a == 0, "native hull item launches in water");
        x = boat.o;
        z = boat.q;
        int engine = config.expeditionEngine + 256, helm = config.expeditionHelm + 256;
        install(player, boat, 0, 3, stack(helm));
        install(player, boat, 0, -3, stack(engine));
        install(player, boat, 1, -3, stack(config.expeditionAlternator + 256));
        install(player, boat, 1, -2, ic2("batBox"));
        installCompressor(player, boat, config);
        check(front(boat, 1, -2) == 2 && front(boat, 1, -1) == 3,
                "batbox and compressor face their respective placers");
        verifyIc2TextureFacing(boat, 1, -2);
        install(player, boat, -1, 0, stack(54));

        aim(player, boat, 0, -3, 2);
        player.ap.a[0] = stack(config.expeditionBelt + 256);
        boat.c(player);
        check(player.ap.a[0] == null && save(boat).o("DriveBelt"), "fit belt by physical interaction");
        boat.c(player);
        dd panel = ((gb) client.s).d;
        int diesel = DistillationRegistry.bucketFor(DistillateType.DIESEL.id).bQ;
        player.ap.a[9] = stack(diesel);
        check(panel.a(2, 0, true, player) != null, "Shift-click Diesel input");
        boat.J_();
        check(save(boat).f("FuelEighths") == 8000 && panel.b(1).b().c == 325, "refuel accounts for the empty bucket");
        check(panel.a(1, 0, true, player) != null && panel.b(1).b() == null, "recover the empty bucket");
        client.s = null;

        setMachinery(boat, "running", true);
        for (int i = 0; i < 12; i++) boat.J_();
        ady generated = save(boat);
        int stored = generated.f("StoredEU"), fuel = generated.f("FuelEighths");
        check(stored > 0 && fuel == 8000 - 2 * 12 - stored && boat.q == z,
                "neutral generation consumes an exact eighth of a mB per accepted EU plus idle");
        setMachinery(boat, "energy", 39998);
        boat.J_();
        check(save(boat).f("StoredEU") == 40000 && save(boat).f("FuelEighths") == fuel - 4, "near-full BatBox only requests two EU");
        boat.J_();
        check(save(boat).f("FuelEighths") == fuel - 6, "full BatBox costs only idle fuel");

        aim(player, boat, 1, -2, 2);
        boat.c(player);
        check(client.s.getClass().getName().equals("ic2.platform.GuiElectricBlock"),
                "BatBox opens the native IC2 panel");
        dd batbox = ((gb) client.s).d;
        player.ap.a[9] = ic2("energyCrystal");
        check(batbox.a(1, 0, true, player) == null, "LV BatBox rejects higher tier item");
        player.ap.a[9] = ic2("miningDrill");
        check(batbox.a(1, 0, true, player) != null, "native LV drill enters the charging slot");
        boat.J_();
        aan drill = batbox.b(0).b();
        check(drill.d != null && drill.d.f("charge") == 40000 - save(boat).f("StoredEU"), "native drill charge equals BatBox debit");
        batbox.a(0, 0, true, player);
        client.s = null;

        aim(player, boat, 1, -1, 2);
        boat.c(player);
        dd compressor = ((gb) client.s).d;
        player.ap.a[9] = stack(config.oxygenTank + 256);
        check(compressor.a(1, 0, true, player) != null, "tank enters onboard compressor");
        setMachinery(boat, "running", false);
        stored = save(boat).f("StoredEU");
        boat.J_();
        check(compressor.b(0).b().d.f("ZTO_OxygenTicks") == 4 && save(boat).f("StoredEU") == stored - 1,
                "onboard compressor pays the fixed compressor's native work cycle");
        world.b((int) x + 1, 61, (int) z, 9, 0);
        boat.J_();
        check(compressor.b(0).b().d.f("ZTO_OxygenTicks") == 4, "flooded intake stops onboard charging");
        aim(player, boat, 1, -1, 2);
        player.u = 90;
        player.a.e = true;
        boat.c(player);
        player.a.e = false;
        check(front(boat, 1, -1) == 5, "sneak-right-click turns the existing compressor");
        boat.J_();
        check(compressor.b(0).b().d.f("ZTO_OxygenTicks") == 8,
                "compressor charges through the new grille direction while the former side is flooded");
        world.b((int) x + 1, 61, (int) z, 0, 0);
        client.s = null;

        aim(player, boat, 0, -3, 2);
        boat.c(player);
        panel = ((gb) client.s).d;
        setMachinery(boat, "fuel", 8003);
        player.ap.a[9] = stack(325);
        check(panel.a(2, 0, true, player) != null, "empty bucket enters stopped engine");
        boat.J_();
        check(save(boat).f("FuelEighths") == 3 && panel.b(1).b().c == diesel,
                "draining a whole Diesel bucket preserves fractional fuel");
        panel.a(1, 0, true, player);
        setMachinery(boat, "fuel", 8000);
        client.s = null;

        aim(player, boat, -1, 0, 2);
        boat.c(player);
        dd chest = ((gb) client.s).d;
        player.ap.a[9] = new aan(265, 12, 0);
        check(chest.a(27, 0, true, player) != null && chest.b(0).b().a == 12, "native Shift-click stores chest cargo");
        chest.a(player);
        client.s = null;
        check(!boat.a(md.a(player), 1), "occupied chest cannot be dismantled");

        final float[] input = {1, 0};
        player.a = new oy() {
            @Override public void a() { b = input[0]; a = input[1]; }
        };
        player.c(x, Y, z + 1.9, 0, 35);
        player.b(0, -.01, 0);
        boat.c(player);
        check(player.j == null && field(boat, "pilot").get(boat) == player, "right click engages a physical standing helm");
        setMachinery(boat, "running", true);
        setMachinery(boat, "anchored", true);
        for (int i = 0; i < 8; i++) {
            player.a.a();
            boat.J_();
        }
        check(boat.q > z + 1 && !save(boat).o("Anchored"), "forward helm thrust releases anchor");
        input[0] = -1;
        for (int i = 0; i < 18; i++) {
            player.a.a();
            boat.J_();
        }
        double before = boat.q;
        player.a.a();
        boat.J_();
        check(boat.q < before, "sustained reverse helm thrust backs the vessel");
        setMachinery(boat, "fuel", 1);
        player.a.a();
        boat.J_();
        check(!save(boat).o("EngineRunning") && save(boat).f("FuelEighths") == 1, "fuel exhaustion preserves exact residual");
        declared("releaseHelm").invoke(boat);
        check(player.j == null && field(boat, "pilot").get(boat) == null, "release restores ordinary player movement");
        for (int i = 0; i < 15; i++) boat.J_();
        int oldChunk = boat.ag;
        player.c(x, Y, z - 11, 0, 0);
        declared("updatePassenger").invoke(boat);
        Method advance = declared("advance", double.class, double.class, double.class, float.class);
        for (int i = 0; i < 36 && boat.ag == oldChunk; i++) {
            move(advance, boat, 0, 0, .55, 0);
            world.a(boat, false);
        }
        check(boat.ag != oldChunk, "native chunk index updates after populated vessel crosses the boundary");
        setMachinery(boat, "anchored", true);
        ady previous = save(boat);
        int chunkX = (int) Math.floor(boat.o / 16), chunkZ = boat.ag;
        ko provider = (ko) world.z();
        world.B().a(0, 64, 0);
        provider.d(chunkX, chunkZ);
        provider.a();
        world.n();
        check(!provider.a(chunkX, chunkZ) && !world.b.contains(boat), "native chunk eviction removes the loaded instance");
        ce.a.a();
        world.d(chunkX, chunkZ);
        long reentered = world.b.stream().filter(value -> value instanceof EntityExpeditionBoat).count();
        check(reentered == 1 && !world.b.contains(boat), "native chunk re-entry loads one new instance, found " + reentered);
        world.a(true, (rw) null);
        ce.a.a();
        agp.a();
        UnderwaterEquipmentProbe.Fixture reopened = new UnderwaterEquipmentProbe.Fixture(root, "expedition");
        EntityExpeditionBoat restored = null;
        for (Object value : reopened.b) if (value instanceof EntityExpeditionBoat && !((nn) value).G) restored = (EntityExpeditionBoat) value;
        check(restored != null, "native disk reload finds the vessel");
        ady retained = save(restored);
        check(retained.g("VesselMost") == previous.g("VesselMost")
                && retained.g("VesselLeast") == previous.g("VesselLeast"), "native disk reload keeps vessel identity");
        check(retained.f("StoredEU") == previous.f("StoredEU") && retained.f("FuelEighths") == 1,
                "native disk reload keeps resources: expected " + previous.f("StoredEU") + " EU, restored "
                        + retained.f("StoredEU") + " EU and " + retained.f("FuelEighths") + " fuel units");
        check(retained.o("DriveBelt") && retained.o("Anchored"), "native disk reload keeps drive and anchor");
        check(retained.n("Deck").equals(previous.n("Deck")), "native disk reload keeps deck cargo");
        verifyDismantling(reopened, client, restored, config);
        System.out.println("PASS helm propulsion and reverse, Diesel recovery, belt-linked generation, LV charging and onboard air");
        System.out.println("PASS native chest cargo, chunk crossing, eviction and re-entry, disk reload and controlled recovery");
    }

    private static void verifyDismantling(xd world, Minecraft client, EntityExpeditionBoat boat, ZtoConfig config)
            throws Exception {
        vq player = new vq(client, world, new fc("ExpeditionRecovery", ""), 0) {
            @Override public void b(String message) {}
        };
        client.f = world;
        client.h = player;
        client.i = player;
        player.a = new oy();
        aim(player, boat, 0, -3, 2);
        check(!boat.a(md.a(player), 1) && !boat.a(md.k, 20), "ordinary damage preserves a populated hull");
        boat.c(player);
        click(client.s, client, "drain");
        check(save(boat).f("FuelEighths") == 0, "engine panel explicitly discards the sub-bucket residual");
        client.s = null;
        aim(player, boat, 1, -2, 2);
        player.ap.a[0] = ic2("wrench");
        player.a.e = true;
        boat.c(player);
        player.a.e = false;
        click(client.s, client, "drain");
        check(save(boat).f("StoredEU") == 0, "BatBox panel explicitly discharges the buffer");
        client.s = null;
        aim(player, boat, 1, -1, 2);
        boat.c(player);
        dd compressor = ((gb) client.s).d;
        check(compressor.a(0, 0, true, player) != null, "recover charged tank from the installed compressor");
        client.s = null;
        aim(player, boat, -1, 0, 2);
        boat.c(player);
        dd chest = ((gb) client.s).d;
        check(chest.a(0, 0, true, player) != null, "recover chest contents once");
        chest.a(player);
        client.s = null;
        check(boat.a(md.a(player), 1) && chest.a(27, 0, true, player) == null, "removed chest invalidates the old container");
        aim(player, boat, 0, -3, 2);
        player.a.e = true;
        check(boat.a(md.a(player), 1) && !save(boat).o("DriveBelt"), "dismantle belt once");
        player.a.e = false;
        for (int[] mount : new int[][] {{0, -3}, {1, -3}, {1, -2}, {1, -1}, {0, 3}}) {
            aim(player, boat, mount[0], mount[1], 2);
            check(boat.a(md.a(player), 1), "recover empty module");
        }
        aim(player, boat, 0, 0, 2);
        player.a.e = true;
        check(boat.a(md.a(player), 1) && boat.G && !boat.a(md.a(player), 1), "recover empty hull exactly once");
        check(world.b.stream().filter(value -> value instanceof fq && ((fq) value).a.c == config.expeditionHull + 256
                && ((fq) value).a.d == null).count() == 1, "recovered hull has no portable cargo");
    }

    private static void click(vp screen, Minecraft client, String button) throws Exception {
        // Configure the production panel without starting NEI's graphical widget layout.
        Field minecraft = vp.class.getDeclaredField("p");
        minecraft.setAccessible(true);
        minecraft.set(screen, client);
        screen.q = 320;
        screen.r = 240;
        screen.c();
        gb container = (gb) screen;
        check(container.c <= 240 && container.f >= 0, "panel fits the 240-pixel native viewport");
        Field height = abp.class.getDeclaredField("b");
        height.setAccessible(true);
        abp actionButton = (abp) field(screen, button).get(screen);
        check(height.getInt(actionButton) == 20 && actionButton.d + 20 <= container.f + container.c - 82,
                "native button keeps the full skin above the player slots");
        if (container.c == 208) verifyEngineGauge(container);
        Method action = screen.getClass().getDeclaredMethod("a", abp.class);
        action.setAccessible(true);
        action.invoke(screen, actionButton);
    }

    private static void verifyEngineGauge(gb screen) throws Exception {
        yu input = screen.d.b(0), output = screen.d.b(1);
        check(input.e == output.e && output.d >= input.d + 18, "engine bucket wells align without touching");
        int x = field(screen, "FUEL_X").getInt(null);
        int width = field(screen, "FUEL_WIDTH").getInt(null);
        check(x > output.d + 17 && x + width <= screen.b - 7, "Diesel gauge fits beside the bucket wells");
        Method fill = screen.getClass().getDeclaredMethod("dieselGaugeFill", int.class);
        fill.setAccessible(true);
        int[] fuel = {0, 1, 24000, 127999, 128000};
        int[] pixels = {0, 1, 20, width - 3, width - 2};
        for (int i = 0; i < fuel.length; i++) {
            check((Integer) fill.invoke(null, fuel[i]) == pixels[i], "Diesel gauge fill at " + fuel[i] + " eighths of a mB");
        }
    }

    private static void install(vq player, EntityExpeditionBoat boat, int x, int z, aan stack) {
        aim(player, boat, x, z, 2);
        player.ap.a[0] = stack;
        boat.c(player);
        check(player.ap.a[0] == null, "install item " + stack.c + " at " + x + "," + z);
    }

    private static void installCompressor(vq player, EntityExpeditionBoat boat, ZtoConfig config) {
        aim(player, boat, 1, -1, 2);
        player.u = 180;
        player.ap.a[0] = stack(config.airCompressor);
        boat.c(player);
        check(player.ap.a[0] == null, "install the compressor with its grille clear of the BatBox");
    }

    private static int front(EntityExpeditionBoat boat, int x, int z) {
        no cells = save(boat).n("Deck");
        for (int i = 0; i < cells.d(); i++) {
            ady cell = (ady) cells.a(i);
            if (cell.f("Cell") == 3 * (z + 3) + x + 1) return cell.f("Front");
        }
        return -1;
    }

    private static void verifyIc2TextureFacing(EntityExpeditionBoat boat, int x, int z) throws Exception {
        Object deck = field(boat, "deck").get(boat);
        Object cell = ((Object[]) field(deck, "cells").get(deck))[3 * (z + 3) + x + 1];
        Method facing = cell.getClass().getDeclaredMethod("facePlacer", float.class);
        Method textureSide = cell.getClass().getDeclaredMethod("textureSide", int.class);
        facing.setAccessible(true);
        textureSide.setAccessible(true);
        int[] fronts = {2, 5, 3, 4};
        int[][] offsets = ic2.common.BlockMultiID.sideAndFacingToSpriteOffset;
        for (int direction = 0; direction < fronts.length; direction++) {
            facing.invoke(cell, direction * 90F);
            for (int side = 0; side < 6; side++) {
                int source = (Integer) textureSide.invoke(cell, side);
                check(offsets[source][3] == offsets[side][fronts[direction]], "ship uses native IC2 face at " + direction + "/" + side);
            }
        }
        facing.invoke(cell, 0F);
    }

    private static void verifyMaceratorMesh(EntityExpeditionBoat boat, aan stack) throws Exception {
        Object deck = field(boat, "deck").get(boat);
        Method index = deck.getClass().getDeclaredMethod("index", int.class, int.class, int.class);
        index.setAccessible(true);
        Object cell = ((Object[]) field(deck, "cells").get(deck))[(Integer) index.invoke(null, 1, 0, -1)];
        Object machine = field(cell, "machine").get(cell);
        check(field(machine, "active").getBoolean(machine), "macerator uses working sprites while processing");
        Method facing = cell.getClass().getDeclaredMethod("facePlacer", float.class);
        facing.setAccessible(true);
        Method emit = RenderExpeditionBoat.class.getDeclaredMethod("emitIc2Faces", wu.class, pb.class, cell.getClass(), boolean.class);
        emit.setAccessible(true);
        RenderExpeditionBoat vesselRenderer = new RenderExpeditionBoat();
        ic2.common.BlockMultiID nativeBlock = (ic2.common.BlockMultiID) pb.m[stack.c];
        xd world = boat.k;
        check(world.b(286, 63, 286, stack.c, stack.i()), "install native comparison macerator");
        ic2.common.TileEntityBlock nativeTile = (ic2.common.TileEntityBlock) world.b(286, 63, 286);
        Field nativeFacing = ic2.common.TileEntityBlock.class.getDeclaredField("facing");
        nativeFacing.setAccessible(true);
        vl nativeRenderer = new vl();
        int[] fronts = {2, 5, 3, 4};
        for (int direction = 0; direction < fronts.length; direction++) {
            facing.invoke(cell, direction * 90F);
            nativeFacing.setShort(nativeTile, (short) fronts[direction]);
            for (boolean active : new boolean[] {false, true}) {
                nativeTile.setActiveWithoutNotify(active);
                adz.a.b();
                for (int side = 0; side < 6; side++) {
                    int sprite = nativeBlock.d((ali) world, 286, 63, 286, side);
                    switch (side) {
                        case 0: nativeRenderer.a(nativeBlock, 0D, 0D, 0D, sprite); break;
                        case 1: nativeRenderer.b(nativeBlock, 0D, 0D, 0D, sprite); break;
                        case 2: nativeRenderer.c(nativeBlock, 0D, 0D, 0D, sprite); break;
                        case 3: nativeRenderer.d(nativeBlock, 0D, 0D, 0D, sprite); break;
                        case 4: nativeRenderer.e(nativeBlock, 0D, 0D, 0D, sprite); break;
                        case 5: nativeRenderer.f(nativeBlock, 0D, 0D, 0D, sprite); break;
                    }
                }
                int[] expected = takeFaceVertices();
                adz.a.b();
                emit.invoke(vesselRenderer, wu.a(0, 0, 0, 1, 1, 1), nativeBlock, cell, active);
                int[] actual = takeFaceVertices();
                for (int vertex = 0; vertex < 24; vertex++) for (int component = 0; component < 5; component++) {
                    int entry = vertex * 8 + component;
                    check(actual[entry] == expected[entry], "macerator world/ship position or UV differs at vertex " + vertex);
                }
            }
        }
        facing.invoke(cell, 0F);
        System.out.println("PASS Macerator native world/ship vertices and UVs for all four facings, idle and processing");
    }

    private static int[] takeFaceVertices() throws Exception {
        // Read the pinned OptiFine tessellator buffer before the OpenGL upload.
        check(field(adz.a, "i").getInt(adz.a) == 24, "six four-vertex faces");
        int[] data = java.util.Arrays.copyOf((int[]) field(adz.a, "h").get(adz.a), 24 * 8);
        adz.a.z = false;
        return data;
    }

    private static void aim(vq player, EntityExpeditionBoat boat, int x, int z, double height) {
        player.c(boat.o + x, boat.p + height, boat.q + z, 0, 90);
        player.ap.a[0] = null;
    }

    private static ady save(EntityExpeditionBoat boat) {
        ady tag = new ady();
        boat.d(tag);
        return tag;
    }

    private static Field field(Object object, String name) throws Exception {
        Field field = object.getClass().getDeclaredField(name);
        field.setAccessible(true);
        return field;
    }

    private static void setMachinery(EntityExpeditionBoat boat, String name, Object value) throws Exception {
        Object machinery = field(boat, "machinery").get(boat);
        field(machinery, name).set(machinery, value);
    }

    private static aan ic2(String name) {
        aan stack = Items.getItem(name);
        return stack == null ? null : stack.k();
    }

    private static aan stack(int id) { return new aan(id, 1, 0); }

    private static void ownerWorld(UnderwaterEquipmentProbe.Fixture world, ZtoConfig config) throws Exception {
        for (int x = 281; x <= 327; x++) for (int z = 281; z <= 321; z++) {
            for (int y = 45; y <= 68; y++) world.b(x, y, z, y == 45 ? 12 : y <= 60 ? 9 : 0, 0);
        }
        for (int x = 284; x <= 320; x++) for (int z = 283; z <= 287; z++) world.b(x, 60, z, 5, 0);
        world.B().a(291, 61, 285);
        world.g(291, 61, 284, 54);
        io supplies = (io) world.b(291, 61, 284);
        int diesel = DistillationRegistry.bucketFor(DistillateType.DIESEL.id).bQ;
        aan chargedTank = stack(config.oxygenTank + 256);
        chargedTank.d = new ady();
        chargedTank.d.a("ZTO_OxygenTicks", 6000);
        aan[] contents = { stack(config.expeditionHelm + 256), stack(config.expeditionEngine + 256),
                stack(config.expeditionAlternator + 256), stack(config.expeditionBelt + 256), ic2("batBox"),
                stack(config.airCompressor), stack(54), stack(diesel), stack(diesel), stack(diesel),
                new aan(5, 48, 1), new aan(17, 16, 0), new aan(20, 16, 0), new aan(89, 8, 0), chargedTank,
                stack(config.underwaterMask + 256), stack(config.flippers + 256), ic2("miningDrill"),
                ic2("wrench"), new aan(325, 2, 0), stack(config.expeditionHull + 256), ic2("macerator"),
                new aan(15, 8, 0), ic2("extractor"), ic2("resin"), ic2("electrolyzer"), ic2("waterCell") };
        for (int i = 0; i < contents.length; i++) supplies.a(i, contents[i]);
        Minecraft client = ModLoader.getMinecraftInstance();
        vq player = new vq(client, world, new fc("ExpeditionOwner", ""), 0) {
            @Override public void b(String message) { throw new AssertionError(message); }
        };
        client.h = player;
        client.i = player;
        player.a = new oy();
        for (int i = 0; i < 3; i++) {
            EntityExpeditionBoat boat = new EntityExpeditionBoat(world);
            boat.c(291.5 + 11 * i, Y, 292.75, 0, 0);
            check(world.a(boat), "owner fixture hull " + i);
            setMachinery(boat, "anchored", true);
            if (i == 0) continue;
            install(player, boat, 0, 3, stack(config.expeditionHelm + 256));
            install(player, boat, 0, -3, stack(config.expeditionEngine + 256));
            setMachinery(boat, "fuel", i * 2000 * 8);
            if (i == 1) continue;
            install(player, boat, 1, -3, stack(config.expeditionAlternator + 256));
            install(player, boat, 1, -2, ic2("batBox"));
            installCompressor(player, boat, config);
            install(player, boat, -1, -1, stack(54));
            install(player, boat, -1, 0, new aan(20, 1, 0));
            install(player, boat, -1, 1, new aan(5, 1, 1));
            install(player, boat, -1, 2, stack(89));
            aim(player, boat, 0, -3, 2);
            player.ap.a[0] = stack(config.expeditionBelt + 256);
            boat.c(player);
            check(save(boat).o("DriveBelt"), "owner fixture belt");
            setMachinery(boat, "energy", 2200);
            aim(player, boat, -1, -1, 2);
            boat.c(player);
            dd cargo = ((gb) client.s).d;
            setCargo(cargo, player, 27, new aan(297, 6, 0));
            setCargo(cargo, player, 27, ic2("chainsaw"));
            cargo.a(player);
            client.s = null;
        }
        world.a(true, (rw) null);
        ce.a.a();
        agp.a();
        System.out.println("PASS marked owner world, dock (291, 61, 285), hulls (291.5/302.5/313.5, 61.03, 292.75)");
    }

    private static void setCargo(dd container, vq player, int slot, aan cargo) {
        player.ap.a[9] = cargo;
        check(container.a(slot, 0, true, player) != null, "owner fixture cargo");
    }

    private static Method declared(String name, Class<?>... parameters) throws Exception {
        Method method = EntityExpeditionBoat.class.getDeclaredMethod(name, parameters);
        method.setAccessible(true);
        return method;
    }

    private static boolean move(Method method, EntityExpeditionBoat boat, double x, double y, double z, float yaw)
            throws Exception {
        return (Boolean) method.invoke(boat, x, y, z, yaw);
    }

    private static void verifyOverlay(int tankId) {
        aan tank = new aan(tankId, 1, 0);
        tank.d = new ady();
        for (int charge : new int[] {0, 2500, 6000}) {
            tank.d.a("ZTO_OxygenTicks", charge);
            check(ZTOAgent.oxygenOverlayValue(tank, 0, 0) == (charge == 6000 ? 0 : 1), "IC2 bar visibility");
            check(ZTOAgent.oxygenOverlayValue(tank, 0, 1) == 6000 - charge, "display charge reads the item's NBT");
            check(ZTOAgent.oxygenOverlayValue(tank, 0, 2) == 6000 && tank.i() == 0, "display leaves armor damage untouched");
        }
        check(ZTOAgent.oxygenOverlayValue(new aan(1, 1, 0), 17, 1) == 17, "other items keep the native renderer values");
        tank.d.a("ZTO_OxygenTicks", 2500);
        java.util.List<String> tooltip = new java.util.ArrayList<>();
        tank.a().a(tank, tooltip);
        check(tooltip.equals(java.util.Collections.singletonList("Oxygen: 125 / 300 s")),
                "native tooltip uses a single seconds readout");
    }

    private static void near(double actual, double expected, String message) {
        check(Math.abs(actual - expected) < .006, message + " actual=" + actual + " expected=" + expected);
    }

    private static void check(boolean result, String message) {
        if (!result) throw new AssertionError(message);
    }
}
