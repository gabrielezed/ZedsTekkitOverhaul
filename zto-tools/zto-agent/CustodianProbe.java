import ee.EEBase;
import ee.EEMaps;
import ee.TileCondenser;
import ee.TransTabletData;
import java.io.File;
import java.nio.file.Files;
import java.nio.charset.StandardCharsets;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;
import zed.tekkitoverhaul.config.ZtoConfig;
import zed.tekkitoverhaul.emc.EmcIntegration;
import zed.tekkitoverhaul.exploration.abyssal.guardian.CustodianBalance;
import zed.tekkitoverhaul.exploration.abyssal.guardian.AquaticDevelopment;
import zed.tekkitoverhaul.exploration.abyssal.guardian.CustodianBalance.Attack;
import zed.tekkitoverhaul.exploration.abyssal.guardian.EntityAbyssalCustodian;
import zed.tekkitoverhaul.exploration.abyssal.guardian.EntityAbyssalEnderkin;
import zed.tekkitoverhaul.exploration.abyssal.guardian.GuardianEncounters;
import zed.tekkitoverhaul.exploration.abyssal.worldgen.ObservatorySites.Site;

/** Exercises the reobfuscated Custodian in the existing disposable native Observatory fixture. */
final class CustodianProbe {
    private static final int PEARL = 368, EYE = 381;
    static final String OWNER_SAVE = "ZTO The Living Abyss - Rebalanced";

    static void ownerSave(File root, xd world, Site site, ZtoConfig config, int x, int z, int[] entrance,
                          int[] openWater) throws Exception {
        yw diver = fixturePlayer(world);
        admit(world, site, diver);
        EntityAbyssalCustodian boss = actor(world);
        check(boss.bb() == CustodianBalance.HEALTH, "owner fixture contains a legitimate full-health Custodian");
        world.b(diver);

        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++)
            world.g(x + dx, 64, z + dz, 5);
        world.g(x + 1, 65, z, 54);
        hb chest = (hb) world.b(x + 1, 65, z);
        chest.a(0, new aan(config.underwaterMask + 256, 1, 0));
        chest.a(1, new aan(config.flippers + 256, 1, 0));
        for (int slot = 2; slot < 6; slot++) {
            aan tank = new aan(config.oxygenTank + 256, 1, 0);
            tank.d = new ady();
            tank.d.a("ZTO_OxygenTicks", 6000);
            chest.a(slot, tank);
        }
        chest.a(6, new aan(267, 1, 0));
        chest.a(7, new aan(308, 1, 0));
        chest.a(8, new aan(20, 32, 0));
        chest.a(9, new aan(297, 8, 0));
        for (int i = 0; i < 8; i++) chest.a(10 + i, new aan(3044 + i, 8, 0));
        chest.a(18, new aan(config.abyssalId("block.abyssalLamp"), 8, 0));
        chest.a(19, new aan(261, 1, 0));
        chest.a(20, new aan(262, 32, 0));
        chest.a(21, new aan(config.airCompressor, 1, 0));
        chest.a(22, new aan(ic2.common.Ic2Items.generator.c, 1, ic2.common.Ic2Items.generator.i()));
        chest.a(23, new aan(ic2.common.Ic2Items.insulatedCopperCableItem.c, 4,
                ic2.common.Ic2Items.insulatedCopperCableItem.i()));
        chest.a(24, new aan(263, 12, 0));
        chest.a(25, new aan(333, 1, 0));
        world.g(x - 1, 65, z + 1, 54);
        hb advanced = (hb) world.b(x - 1, 65, z + 1);
        Method ic2 = Class.forName("ic2.api.Items").getMethod("getItem", String.class);
        Method charge = Class.forName("ic2.api.ElectricItem").getMethod("charge", aan.class,
                int.class, int.class, boolean.class, boolean.class);
        String[] parts = {"quantumHelmet", "quantumBodyarmor", "quantumLeggings", "quantumBoots", "nanoSaber"};
        for (int slot = 0; slot < parts.length; slot++) {
            aan stack = (aan) ic2.invoke(null, parts[slot]);
            check(stack != null && (Integer) charge.invoke(null, stack, 1_000_000, 3, true, false) > 0,
                    "charged advanced equipment " + parts[slot]);
            advanced.a(slot, stack);
        }
        world.g(x - 2, 65, z, 3047);
        world.g(x - 2, 66, z, 3038);
        world.g(x - 2, 67, z, 3049);
        world.a(new uh(x, 65, z));
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) {
            for (int dy = 0; dy <= 5; dy++)
                check(world.a(openWater[0] + dx, openWater[1] + dy, openWater[2] + dz) == 9,
                        "clear native water for creature inspection");
        }
        world.g(openWater[0], 64, openWater[2], 3047);
        world.g(openWater[0], 65, openWater[2], 3038);
        ArrayList<String> locations = new ArrayList<>();
        locations.add("Disposable Survival world. Equip the mask, flippers and a charged tank from the platform chest.");
        locations.add("The chest also contains a bow and iron sword, plus a Generator, insulated copper cable, coal and an Air Compressor.");
        locations.add("The Observatory has a legitimate Custodian. Use a return dive to compare sword and bow tactics.");
        locations.add("The separate platform chest contains a charged QuantumSuit and Nano Saber.");
        locations.add("Platform " + x + ", 65, " + z);
        locations.add("Sanctuary entrance " + java.util.Arrays.toString(site.arenaEntry(false)));
        locations.add("Sanctuary chest " + java.util.Arrays.toString(site.shrineChest()));
        locations.add("Entrance " + java.util.Arrays.toString(entrance));
        locations.add("Open water for Creative Spawn Eggs " + java.util.Arrays.toString(openWater));
        locations.add("Sheltered Tangleweed " + java.util.Arrays.toString(ObservatoryProbe.firstTangleweed(world, field(site, "plan"))));
        nearbyHabitats(world, x, z, locations);
        world.a(true, null);
        world.n();
        ce.a.a();
        agp.a();
        File save = new File(root, OWNER_SAVE);
        Files.createFile(new File(save, ".zto-disposable-test").toPath());
        Files.write(new File(save, "Dive locations.txt").toPath(), locations, StandardCharsets.UTF_8);
        check(new File(save, "level.dat").isFile(), "owner fixture saved level.dat");
        for (String location : locations) System.out.println("Owner fixture | " + location);
        System.out.println("PASS marked owner save on the surface above the buried entrance");
    }

    private static void nearbyHabitats(xd world, int x, int z, ArrayList<String> locations) {
        int[] species = {3039, 3035, 3043}, best = new int[species.length];
        int[][] position = new int[species.length][3];
        for (int cz = (z >> 4) - 5; cz <= (z >> 4) + 5; cz++) {
            for (int cx = (x >> 4) - 5; cx <= (x >> 4) + 5; cx++) {
                ack chunk = world.d(cx, cz);
                int[] counts = new int[species.length];
                int[][] points = new int[species.length][3];
                for (int u = 0; u < 16; u++) for (int v = 0; v < 16; v++) for (int y = 16; y <= 49; y++) {
                    int block = chunk.a(u, y, v);
                    for (int i = 0; i < species.length; i++) if (block == species[i]) {
                        counts[i]++;
                        points[i][0] = (cx << 4) + u;
                        points[i][1] = y;
                        points[i][2] = (cz << 4) + v;
                    }
                }
                for (int i = 0; i < species.length; i++) if (counts[i] > best[i]) {
                    best[i] = counts[i];
                    position[i] = points[i];
                }
            }
        }
        String[] names = {"Kelp canopy", "Fossil formation", "Ghost Anemone habitat"};
        for (int i = 0; i < names.length; i++)
            if (best[i] > 0) locations.add(names[i] + " " + java.util.Arrays.toString(position[i]));
    }

    static void verifyCreativeCatalog(ZtoConfig config) throws Exception {
        // The tab only needs its normal block icon. Do not initialize the graphical Foundry renderer.
        zed.tekkitoverhaul.crafting.AdvancedCraftingRegistry.advancedTable = pb.M;
        Class<?> type = Class.forName("zed.tekkitoverhaul.creative.CreativeCatalog");
        java.lang.reflect.Constructor<?> constructor = type.getDeclaredConstructor(java.util.List.class);
        constructor.setAccessible(true);
        aan pig = new aan(383, 1, 90), chickenEgg = new aan(344, 1, 0);
        int creatureEgg = config.abyssalId("item.creatureEgg") + 256;
        aan siegeZombie = new aan(creatureEgg, 1, 9), siegeSkeleton = new aan(creatureEgg, 1, 10);
        Object catalog = constructor.newInstance(java.util.Arrays.asList(pig, pig.m(), chickenEgg, siegeZombie, siegeSkeleton));
        Object[] tabs = (Object[]) field(catalog, "tabs");
        int eggTab = -1;
        for (int i = 0; i < tabs.length; i++) if (tabs[i] != null && "Spawn Eggs".equals(field(tabs[i], "title"))) eggTab = i;
        check(eggTab >= 0, "Spawn Eggs category is present");
        java.util.List<?> entries = (java.util.List<?>) method(catalog, "entries", int.class, String.class).invoke(catalog, eggTab, "");
        check(entries.size() == zed.tekkitoverhaul.survival.CreatureEggs.entries().size(), "native plus ZTO entries deduplicate");
        for (Object entry : entries) {
            aan stack = (aan) field(entry, "stack");
            check(zed.tekkitoverhaul.survival.CreatureEggs.isEgg(stack) && stack.c != 344, "egg tab contains only usable eggs");
        }
        java.util.List<?> search = (java.util.List<?>) method(catalog, "entries", int.class, String.class)
                .invoke(catalog, 5, "custodian");
        check(search.size() == 1, "ordinary Creative search finds the Custodian egg");
        for (int tab : new int[] {1, 2}) {
            java.util.List<?> generalEntries = (java.util.List<?>) method(catalog, "entries", int.class, String.class)
                    .invoke(catalog, tab, "");
            for (Object entry : generalEntries)
                check(!zed.tekkitoverhaul.survival.CreatureEggs.isEgg((aan) field(entry, "stack")),
                        "general categories omit spawn eggs");
        }
        check(((java.util.List<?>) method(catalog, "entries", int.class, String.class)
                .invoke(catalog, 5, "siege")).isEmpty(), "legacy siege metadata stays out of Creative search");
        System.out.println("PASS Creative Spawn Eggs category, filtering, search and deduplication");
    }

    static void verifyEggs(xd world, Site site, ZtoConfig config) {
        int id = config.abyssalId("item.creatureEgg") + 256;
        yr egg = yr.e[id];
        int[] p = site.arenaCenter();
        yw player = fixturePlayer(world);
        place(player, p[0] + 0.5, p[1] + 1.5, p[2] + 0.5);
        player.aT.d = true;
        for (int metadata : new int[] {9, 10}) {
            aan retired = new aan(id, 1, metadata);
            check(!egg.a(retired, player, world, p[0], p[1], p[2], 1) && retired.a == 1,
                    "saved siege egg cannot spawn or consume its stack");
        }
        // Use the actual item entry point, with the viewer aimed into open chamber water.
        int consumed = 0;
        for (int slot = 0; slot < site.count(); slot++) if (site.consumed(slot)) consumed++;
        String status = site.custodian().status();
        aan stack = new aan(id, 1, 4);
        check(egg instanceof zed.tekkitoverhaul.survival.CreatureEggs
                && zed.tekkitoverhaul.survival.CreatureEggs.isEgg(stack), "real Custodian egg stack");
        egg.a(stack, world, player);
        EntityAbyssalCustodian test = null;
        for (Object entity : world.b)
            if (entity instanceof EntityAbyssalCustodian && !((EntityAbyssalCustodian) entity).c(new ady()))
                test = (EntityAbyssalCustodian) entity;
        check(test != null && stack.a == 1, "open-water egg inserts a temporary Custodian without consuming Creative stack");
        test.a(md.a(player),100);
        check(pearls(world) == 0 && status.equals(site.custodian().status()), "manual boss has no progression ownership");
        world.b(test);
        int still = 0;
        for (int slot = 0; slot < site.count(); slot++) if (site.consumed(slot)) still++;
        check(consumed == still, "manual creature cannot touch the finite patrol ledger");
        world.b(player);
        System.out.println("PASS egg catalog entries and independent manual ownership");
    }

    static void legacy(xd world, Site site, yw player) {
        admit(world, site, player);
        check(world.b(EntityAbyssalCustodian.class) == 1, "historical Custodian admission");
        EntityAbyssalCustodian boss = actor(world);
        int before = pearls(world);
        boss.a(md.a(player), CustodianBalance.HEALTH + 20);
        check(pearls(world) == before + 1 && !site.custodian().available(),
                "historical native death still issues exactly one pearl");
    }

    static void tacticalSwimming(xd world) throws Exception {
        double x = 1024.5, y = 84.08, z = 1024.5;
        for (int cx = 63; cx <= 65; cx++) for (int cz = 63; cz <= 65; cz++) world.d(cx, cz);
        for (int bx = 1014; bx <= 1034; bx++) for (int bz = 1014; bz <= 1034; bz++)
            for (int by = 79; by <= 95; by++) world.g(bx, by, bz, by == 79 ? 1 : 9);
        int[] melee = spar(world, x, y, z, false, false);
        int[] bow = spar(world, x, y, z, true, false);
        int[] phaseTwo = spar(world, x, y, z, true, true);
        check(melee[0] >= 2 && melee[2] > 0 && melee[4] >= 3 && melee[5] > 0,
                "sustained sword pressure permits damage and prompts disengagement and counterattacks");
        check(bow[0] >= 2 && bow[3] >= 2 && bow[4] >= 3,
                "native arrows can wound the Custodian while it changes range and elevation");
        check(phaseTwo[0] >= 2 && phaseTwo[0] < phaseTwo[6] && phaseTwo[3] >= 2 && phaseTwo[7] > 0,
                "phase-two repositioning leaves projectile counterplay");
        passiveRoute(world, x, y, z);
    }

    private static void passiveRoute(xd world, double x, double y, double z) throws Exception {
        yw player = fixturePlayer(world);
        place(player, x, y + 1.6, z + 7);
        EntityAbyssalCustodian boss = new EntityAbyssalCustodian(world);
        boss.c(x, y, z, 0, 0);
        check(AquaticDevelopment.insertManual(boss), "insert Custodian for the approach test");
        int[] times = (int[]) field(field(boss, "combat"), "cooldown");
        times[Attack.BLINK.ordinal()] = times[Attack.COMPRESSION.ordinal()] = 300;
        int wallZ = (int) z + 3;
        for (int bx = (int) x - 1; bx <= (int) x + 1; bx++)
            for (int by = (int) y - 2; by <= (int) y + 6; by++) world.g(bx, by, wallZ, 1);
        double best = 7;
        for (int tick = 0; tick < 120; tick++) {
            bo.b();
            double diverX = x + (tick < 40 ? 0 : Math.sin((tick - 40) * 0.035) * 1.4);
            place(player, diverX, y + 1.6, z + 7);
            boss.J_();
            best = Math.min(best, Math.hypot(boss.o - diverX, boss.q - player.q));
        }
        check(best < 4.25, "passive diver provokes an approach around solid cover: " + best);
        place(player, x, y + 26, z);
        double before = Math.hypot(boss.o - x, boss.q - z);
        for (int tick = 0; tick < 100; tick++) {
            bo.b();
            boss.J_();
        }
        check(boss.pose() == EntityAbyssalCustodian.DORMANT && Math.hypot(boss.o - x, boss.q - z) < before,
                "disengaged Custodian returns to patrol after retreat");
        place(player, boss.o, boss.p + 1.6, boss.q - 2.5);
        boss.J_();
        check(field(field(boss, "combat"), "target") == player, "returning diver can re-engage the same actor");
        Object combat = field(boss, "combat");
        check(((java.util.List<?>) method(combat, "responders").invoke(combat)).isEmpty(),
                "no surviving responders in the flooded test room");
        int patrols = world.b(EntityAbyssalEnderkin.class);
        method(combat, "resonance").invoke(combat);
        check(world.b(EntityAbyssalEnderkin.class) == patrols, "Resonance cannot replace defeated patrols");
        world.b(boss);
        world.b(player);
        System.out.printf(java.util.Locale.ROOT, "PASS passive approach, obstacle swim, retreat and re-entry (closest %.2f blocks)%n", best);
    }

    private static int[] spar(xd world, double x, double y, double z, boolean bow, boolean phaseTwo) throws Exception {
        world.r.setSeed(501L);
        yw player = fixturePlayer(world);
        double playerZ = z + (bow ? 4.5 : 2.5);
        place(player, x, y + 1.3, playerZ);
        player.ap.a[0] = new aan(bow ? 261 : 267, 1, 0);
        EntityAbyssalCustodian boss = new EntityAbyssalCustodian(world);
        boss.c(x, y, z, 0, 0);
        check(AquaticDevelopment.insertManual(boss), "insert actor in flooded tactical fixture");
        if (phaseTwo) boss.l(CustodianBalance.SECOND_PHASE);
        ArrayList<nm> shots = new ArrayList<>();
        int hits = 0, breaks = 0, counters = 0, launched = 0;
        int lastHealth = boss.bb(), lastDiverHealth = player.bb();
        double minY = y, maxY = y, minX = x, maxX = x, minZ = z, maxZ = z;
        boolean close = false;
        double diverX = x, diverY = y + 1.3, diverZ = playerZ;
        int[] attacks = new int[Attack.values().length];
        for (int tick = 0; tick < 220 && boss.M(); tick++) {
            bo.b();
            if (!bow && tick > 22) {
                double dx = boss.o - diverX, dy = boss.p + 0.9 - diverY, dz = boss.q - diverZ;
                double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
                if (distance > 2.1) {
                    diverX += dx * 0.19 / distance;
                    diverY += dy * 0.19 / distance;
                    diverZ += dz * 0.19 / distance;
                }
            }
            place(player, diverX, diverY, diverZ);
            if (player.bb() < 8) {
                player.l(20);
                lastDiverHealth = 20;
            }
            double distance = Math.hypot(player.o - boss.o, player.q - boss.q);
            boolean nowClose = distance < 3.2 && Math.abs(boss.p - y) < 2.5;
            if (tick > 27 && close && !nowClose) breaks++;
            close = nowClose;
            if (tick >= 26 && tick % 15 == 11) {
                if (bow) {
                    nm arrow = new nm(world, player, boss, 1.6F, 0);
                    arrow.b(2);
                    check(world.a(arrow), "insert a native arrow");
                    launched++;
                    shots.add(arrow);
                } else if (close) {
                    player.k(boss);
                }
            }
            for (nm shot : shots) if (!shot.G) shot.J_();
            if (boss.bb() < lastHealth) hits++;
            lastHealth = boss.bb();
            if (boss.M()) boss.J_();
            if (boss.pose() >= EntityAbyssalCustodian.ATTACK && boss.poseTick() == 1)
                attacks[boss.pose() - EntityAbyssalCustodian.ATTACK]++;
            minY = Math.min(minY, boss.p);
            maxY = Math.max(maxY, boss.p);
            minX = Math.min(minX, boss.o);
            maxX = Math.max(maxX, boss.o);
            minZ = Math.min(minZ, boss.q);
            maxZ = Math.max(maxZ, boss.q);
            if (player.bb() < lastDiverHealth) counters++;
            lastDiverHealth = player.bb();
        }
        for (nm shot : shots) world.b(shot);
        world.b(boss);
        world.b(player);
        double horizontal = Math.hypot(maxX - minX, maxZ - minZ);
        System.out.printf(java.util.Locale.ROOT,
                "Custodian spar %s phase %d | %d accepted blows / %d arrows | %d close escapes | %d counter hits | "
                        + "%.2f vertical range, %.2f horizontal range | %d HP%n",
                bow ? "bow" : "sword", phaseTwo ? 2 : 1, hits, launched, breaks, counters, maxY - minY, horizontal,
                lastHealth);
        System.out.println("Encounter selected " + java.util.Arrays.toString(attacks));
        return new int[] {hits, breaks, counters, (int) (maxY - minY), (int) horizontal,
                attacks[Attack.PRESSURE.ordinal()], launched, attacks[Attack.COMPRESSION.ordinal()] + attacks[Attack.BLINK.ordinal()]};
    }

    static void exercise(xd world, Site site) throws Exception {
        yw player = fixturePlayer(world);
        if (site.revision() >= 6 && site.custodian().available()) {
            int[] entrance = site.entrance();
            place(player, entrance[0] + .5, entrance[1] + 1, entrance[2] + .5);
            world.a(2000L);
            GuardianEncounters.tick(world, player);
            check(site.custodian().available(), "the entrance cannot activate the procedural encounter");
        }
        admit(world, site, player);
        EntityAbyssalCustodian boss = actor(world);
        check(boss.bb() == CustodianBalance.HEALTH && site.custodian().status().equals("reserved"), "native admission and health");
        int[] shrine = site.shrineChest();
        if (shrine != null) {
            hb chest = (hb) world.b(shrine[0], shrine[1], shrine[2]);
            int[] gate = site.arenaEntry(false);
            double frontX = shrine[0] + 0.5 + Math.signum(gate[0] - shrine[0]),
                    frontZ = shrine[2] + 0.5 + Math.signum(gate[2] - shrine[2]);
            place(player, frontX, shrine[1] + 0.4, frontZ);
            Object combat = field(boss, "combat");
            set(combat, "target", player);
            check((Boolean) method(combat, "shrineThreat", bo.class).invoke(combat,
                    bo.a(frontX, shrine[1] + 0.8, frontZ)), "diver at the chest triggers sanctuary interception");
            check(chest.k_(13).c == PEARL && chest.a_(player) && boss.M(),
                    "native inventory can be used while the legitimate Custodian lives");
        }
        System.out.printf("Custodian r%d site=%x position=%.2f,%.2f,%.2f%n", site.revision(), site.identity(),
                boss.o, boss.p, boss.q);
        double x = boss.o, y = boss.p, z = boss.q;
        // A controlled lane inside the actual loaded arena. All edits are confined to this disposable save.
        for (int bx = (int) Math.floor(x) - 1; bx <= Math.floor(x) + 1; bx++)
            for (int bz = (int) Math.floor(z) - 1; bz <= Math.floor(z) + 6; bz++)
                for (int by = (int) Math.floor(y); by <= Math.floor(y) + 3; by++)
                    world.g(bx, by, bz, 9);
        place(player, x, y + 1.25, z + 4);
        Object combat = field(boss, "combat");
        set(combat, "target", player);
        Method begin = method(combat, "begin", Attack.class);
        Method advance = method(combat, "advance");
        int health = player.bb();
        begin.invoke(combat, Attack.STRIKE);
        advance(advance, combat, Attack.STRIKE.windup);
        check(player.bb() == health, "strike wind-up causes no damage");
        advance(advance, combat, Attack.STRIKE.active);
        check(player.bb() == health - 5 && boss.strikeReach() > 4, "visible limb deals one native 5 HP strike: HP=" + player.bb() + " reach=" + boss.strikeReach() + " wet=" + player.H());
        advance(advance, combat, Attack.STRIKE.recover);
        check(player.bb() == health - 5, "recovery cannot deal a second strike hit");

        place(player, x, y + 1.25, z + 4);
        int wall = (int) Math.floor(z) + 2;
        for (int bx = (int) Math.floor(x) - 1; bx <= Math.floor(x) + 1; bx++)
            for (int by = (int) Math.floor(y); by <= Math.floor(y) + 3; by++) world.g(bx, by, wall, 1);
        begin.invoke(combat, Attack.STRIKE);
        advance(advance, combat, Attack.STRIKE.windup + Attack.STRIKE.active);
        check(player.bb() == health - 5 && boss.strikeReach() < 2, "wall clips strike and physical reach");
        begin.invoke(combat, Attack.PRESSURE);
        advance(advance, combat, Attack.PRESSURE.windup + 1);
        check(player.bb() == health - 5, "wall blocks pressure");
        for (int bx = (int) Math.floor(x) - 1; bx <= Math.floor(x) + 1; bx++)
            for (int by = (int) Math.floor(y); by <= Math.floor(y) + 3; by++) world.g(bx, by, wall, 9);
        player.l(20);
        clearHurt(player);
        begin.invoke(combat, Attack.PRESSURE);
        advance(advance, combat, Attack.PRESSURE.windup + 1);
        check(player.bb() == 18 && player.t > 0 && player.t <= 0.8, "open-water pressure damage and bounded displacement");

        Method landing = method(combat, "landing");
        bo destination = (bo) landing.invoke(combat);
        check(destination != null, "bounded search finds a native submerged Riftstep candidate");
        int bx = (int) Math.floor(destination.a), by = (int) Math.floor(destination.b), bz = (int) Math.floor(destination.c);
        int replaced = world.a(bx, by, bz);
        world.g(bx, by, bz, 1);
        set(combat, "destination", destination);
        begin.invoke(combat, Attack.BLINK);
        advance(advance, combat, Attack.BLINK.windup + 1);
        check(boss.o == x && boss.p == y && boss.q == z, "changed Riftstep destination cancels before movement");
        world.g(bx, by, bz, replaced);

        destination = (bo) landing.invoke(combat);
        check(destination != null, "clear Riftstep destination");
        set(combat, "destination", destination);
        begin.invoke(combat, Attack.BLINK);
        advance(advance, combat, Attack.BLINK.windup + 1);
        double span = Math.sqrt(square(boss.o - x) + square(boss.p - y) + square(boss.q - z));
        check(span >= CustodianBalance.BLINK_MIN && span <= CustodianBalance.BLINK_MAX && boss.bb() == CustodianBalance.HEALTH,
                "Riftstep changes native position while preserving health");
        advance(advance, combat, Attack.BLINK.recover);
        place(boss, x, y, z);
        place(player, x, y + 1.25, z + 4);
        verifyPhysical(world, boss, player, combat, begin, advance);
        verifyResonance(world, boss, begin, advance, combat);
        verifyCompression(world, boss, combat, begin, advance);
        boss.l(CustodianBalance.SECOND_PHASE);
        boss.B();
        method(combat, "tick").invoke(combat);
        method(combat, "tick").invoke(combat);
        check(boss.pose() == EntityAbyssalCustodian.TRANSITION && boss.bb() == CustodianBalance.SECOND_PHASE,
                "phase two transforms without healing");

        place(player, x, y + 25, z);
        player.B();
        method(combat, "tick").invoke(combat);
        check(boss.pose() == EntityAbyssalCustodian.DORMANT && boss.bb() == CustodianBalance.SECOND_PHASE, "retreat stops the attack without healing");
        world.q = 0;
        boss.J_();
        check(!boss.G && boss.bb() == CustodianBalance.SECOND_PHASE && pearls(world) == 0, "Peaceful suspends boss without a reward or health reset");
        world.q = 2;

        Method resize = method(boss, "resize", float.class);
        check((Boolean) resize.invoke(boss, CustodianBalance.COMPRESSED_SCALE), "save the actual arena actor compressed");
        ady tag = new ady();
        check(boss.c(tag), "site-owned boss writes native NBT");
        for (int legacyHealth : new int[] {80, 61, 0}) {
            tag.a("Health", (short) legacyHealth);
            EntityAbyssalCustodian migrated = new EntityAbyssalCustodian(world);
            migrated.e(tag);
            check(migrated.bb() == legacyHealth && migrated.M() == (legacyHealth > 0),
                    "legacy health is preserved and zero health stays terminal");
        }
        tag.a("Health", (short) boss.bb());
        EntityAbyssalCustodian duplicate = new EntityAbyssalCustodian(world);
        duplicate.e(tag);
        check(world.a(duplicate), "insert duplicate for reconciliation");
        duplicate.J_();
        check(duplicate.G && pearls(world) == 0 && boss.M(), "duplicate removed without taking the canonical reward");
        player.A();
        System.out.println("PASS native strike, masonry, pressure, Riftstep, phase, retreat, Peaceful and duplicate reconciliation");
    }

    static void reopened(xd world, Site site) throws Exception {
        EntityAbyssalCustodian boss = actor(world);
        check(boss.bb() == CustodianBalance.SECOND_PHASE && (Boolean) field(boss, "phaseTwo") && Math.abs(boss.bodyScale() - 0.38F) < 0.001F,
                "native world reload preserves HP, phase and physical Compression");
        yw player = fixturePlayer(world);
        place(player, boss.o, boss.p + 1.2, boss.q + 3);
        int pearls = pearls(world);
        aan looting = new aan(267, 1, 0);
        looting.a(jt.n, 3);
        player.ap.a[player.ap.c] = looting;
        boss.a(md.a(player), CustodianBalance.HEALTH + 20);
        check(pearls(world) == pearls && site.custodian().status().startsWith("defeated"),
                "revision-nine native defeat is terminal and drops no pearl");
        boss.a(md.a(player));
        check(pearls(world) == pearls, "duplicate death callback does not repeat reward");

        for (int i = 0; i < 12; i++) {
            jg enderman = new jg(world);
            enderman.c(boss.o, boss.p, boss.q, 0, 0);
            check(world.a(enderman), "place native Enderman");
            if (i < 6) enderman.a(md.a(player), 100);
            else enderman.a(md.k, 100);
        }
        check(pearls(world) == pearls, "ordinary Enderman death cannot issue pearls");
        check(!site.custodian().available(), "terminal site cannot admit a replacement");
        EntityAbyssalCustodian unowned = new EntityAbyssalCustodian(world);
        unowned.c(boss.o, boss.p, boss.q, 0, 0);
        check(world.a(unowned) && !unowned.c(new ady()), "unowned preview actor cannot save");
        unowned.a(md.a(player), 100);
        check(pearls(world) == pearls, "unowned preview actor cannot issue a pearl");
        verifyEe2(player);
        player.A();
        System.out.println("PASS native Custodian reload, terminal sanctuary defeat and ordinary Enderman suppression");
    }

    static void terminal(xd world, Site site) {
        yw player = fixturePlayer(world);
        admit(world, site, player);
        check(site.custodian().status().startsWith("defeated"), "terminal record survived process-local reload");
        for (Object object : new ArrayList<>(world.b)) if (object instanceof EntityAbyssalCustodian) {
            EntityAbyssalCustodian corpse = (EntityAbyssalCustodian) object;
            corpse.J_();
            check(!corpse.M(), "terminal record rejects a stale native living snapshot on its first update");
            for (int tick = 1; tick <= 20 && !corpse.G; tick++) corpse.J_();
            check(corpse.G, "saved corpse expires or stale actor is reconciled");
        }
        check(pearls(world) <= 1, "reopen does not create another drop");
        world.b(player);
        System.out.println("PASS completed Observatory after native reload");
    }

    private static void verifyEe2(yw player) {
        EEMaps.addEMC(PEARL, 1024);
        EEMaps.addEMC(EYE, 1552);
        EEMaps.addEMC(1, 1);
        TileCondenser condenser = new TileCondenser();
        condenser.scaledEnergy = 500000;
        TransTabletData tablet = new TransTabletData("custodian-scarcity");
        tablet.player = player;
        tablet.latentEnergy = 5000;
        for (int id : new int[] {PEARL, EYE}) {
            EEBase.addPlayerKnowledge(player, id, 0);
            check(EEBase.playerKnows(player, id, 0), "loaded pre-existing EE2 knowledge");
        }
        condenser.a(0, new aan(PEARL, 1, 0));
        check(condenser.canCondense(), "EE2 positive-value condenser control");
        EmcIntegration integration = new EmcIntegration();
        integration.protectBeforeFirstWorld();
        for (int id : new int[] {PEARL, EYE}) {
            aan stack = new aan(id, 1, 0);
            condenser.a(0, stack);
            tablet.items[8] = stack;
            tablet.displayResults(5000);
            check(EEMaps.getEMC(id) == 0 && !condenser.canCondense() && condenser.target() == stack,
                    "preloaded EE2 condenser target retained and gated for " + id);
            for (int slot = 9; slot < tablet.items.length; slot++)
                check(tablet.items[slot] == null || tablet.items[slot].c != id, "tablet rejects protected output " + id);
        }
        check(EEMaps.getEMC(1) == 1, "unrelated EMC preserved");
        for (int id : new int[] {PEARL, EYE})
            check(EEBase.playerKnows(player, id, 0), "learnt identity itself retained");
        System.out.println("PASS pinned EE2 EMC, native condenser and tablet output gates for both identities");
    }

    private static void verifyPhysical(xd world, EntityAbyssalCustodian boss, yw player, Object combat,
                                       Method begin, Method advance) throws Exception {
        double x = boss.o, y = boss.p, z = boss.q;
        player.l(20);
        clearHurt(player);
        place(player, x, y + 1.05, z + 2.3);
        begin.invoke(combat, Attack.SWEEP);
        advance(advance, combat, Attack.SWEEP.windup);
        check(player.bb() == 20, "sweep has a readable wind-up");
        advance(advance, combat, Attack.SWEEP.active);
        check(player.bb() == 17, "rotating tentacles can connect once at hip height");
        player.l(20);
        clearHurt(player);
        place(player, x, y + 3.95, z + 2.3);
        begin.invoke(combat, Attack.SWEEP);
        advance(advance, combat, Attack.SWEEP.end());
        check(player.bb() == 20, "vertical escape clears the sweep");

        Method lunge = method(combat, "moveLunge");
        place(player, x, y + 2.4, z + 5);
        begin.invoke(combat, Attack.LUNGE);
        advance(advance, combat, Attack.LUNGE.windup);
        for (int i = 0; i < Attack.LUNGE.active; i++) {
            advance.invoke(combat);
            lunge.invoke(combat);
        }
        check(boss.q > z + 2 && player.bb() == 16, "physical charge can hit one diver with the converging arms");
        place(boss, x, y, z);
        player.l(20);
        clearHurt(player);
        place(player, x, y + 2.4, z + 5);
        begin.invoke(combat, Attack.LUNGE);
        advance(advance, combat, Attack.LUNGE.windup);
        place(player, x + 3, y + 2.4, z + 5);
        for (int i = 0; i < Attack.LUNGE.active; i++) {
            advance.invoke(combat);
            lunge.invoke(combat);
        }
        check(boss.q > z + 2 && player.bb() == 20, "locked charge moves physically and can miss");
        place(boss, x, y, z);
        place(player, x, y + 2.4, z + 5);
        int bx = (int) Math.floor(x), by = (int) Math.floor(y) + 2, bz = (int) Math.floor(z) + 2;
        int replaced = world.a(bx, by, bz);
        begin.invoke(combat, Attack.LUNGE);
        advance(advance, combat, Attack.LUNGE.windup);
        world.g(bx, by, bz, 1);
        for (int i = 0; i < Attack.LUNGE.active; i++) {
            advance.invoke(combat);
            lunge.invoke(combat);
        }
        check(boss.q < bz && player.bb() == 20, "masonry stops the committed lunge");
        world.g(bx, by, bz, replaced);
        place(boss, x, y, z);
        place(player, x, y + 1.25, z + 4);
        System.out.println("PASS native sweep, vertical dodge, lunge miss and physical block stop");
    }

    private static void verifyCompression(xd world, EntityAbyssalCustodian boss, Object combat,
                                          Method begin, Method advance) throws Exception {
        double feet = boss.y.b;
        double full = boss.y.e - boss.y.b;
        begin.invoke(combat, Attack.COMPRESSION);
        advance(advance, combat, Attack.COMPRESSION.windup);
        check(Math.abs(boss.bodyScale() - 0.38) < 0.01 && boss.y.e - boss.y.b < full * 0.4
                && Math.abs(boss.y.b - feet) < 0.001, "native Compression AABB shrinks about its feet");
        int health = boss.bb();
        check(boss.a(md.a((yw) field(combat, "target")), 2) && boss.bb() < health && boss.bA > 0,
                "compressed hit uses the native hurt window");
        boss.l(health);
        boss.Y = 0;
        ady tag = new ady();
        check(boss.c(tag), "save compressed legitimate actor");
        EntityAbyssalCustodian copy = new EntityAbyssalCustodian(world);
        copy.e(tag);
        check(Math.abs(copy.y.e - copy.y.b - (boss.y.e - boss.y.b)) < 0.001 && copy.bb() == boss.bb(),
                "compressed body dimensions and health round-trip through native NBT");
        int x = (int) Math.floor(boss.o), y = (int) Math.floor(feet) + 2, z = (int) Math.floor(boss.q);
        int previous = world.a(x,y,z);
        world.g(x,y,z,1);
        advance(advance, combat, Attack.COMPRESSION.active + Attack.COMPRESSION.recover);
        check(boss.bodyScale() < 0.65, "solid masonry blocks re-expansion");
        Method expand = method(combat, "expand");
        set(combat, "compressedUntil", 0);
        for (int i = 0; i < 20; i++) expand.invoke(combat);
        check(boss.bodyScale() < 0.65, "failed expansion never clips through masonry");
        world.g(x,y,z,previous);
        for (int i = 0; i < 20; i++) expand.invoke(combat);
        check(boss.bodyScale() == 1 && Math.abs(boss.y.e - boss.y.b - full) < 0.001, "clear water permits re-expansion");
        System.out.println("PASS native Compression size, feet anchoring, blocked expansion and NBT");
    }

    private static void verifyResonance(xd world, EntityAbyssalCustodian boss, Method begin, Method advance, Object combat)
            throws Exception {
        yw player = (yw) field(combat, "target");
        for (int attempt = 0; attempt < 20; attempt++) {
            world.a(attempt * 20L);
            GuardianEncounters.tick(world, player);
        }
        int existing = world.b(EntityAbyssalEnderkin.class);
        Map<EntityAbyssalEnderkin, double[]> stations = new LinkedHashMap<>();
        for (Object object : new ArrayList<>(world.b)) if (object instanceof EntityAbyssalEnderkin) {
            EntityAbyssalEnderkin minion = (EntityAbyssalEnderkin) object;
            if (!minion.M()) continue;
            stations.put(minion, new double[] {minion.o, minion.p, minion.q});
            place(minion, boss.o + 1.6, boss.p, boss.q + 3);
        }
        begin.invoke(combat, Attack.RESONANCE);
        advance(advance, combat, Attack.RESONANCE.windup + 1);
        int responders = 0;
        for (Object object : world.b) if (object instanceof EntityAbyssalEnderkin
                && field(object, "resonanceTarget") == player) responders++;
        check(responders >= 1 && responders <= CustodianBalance.RESONANCE_LIMIT
                && world.b(EntityAbyssalEnderkin.class) == existing, "resonance rallies bounded surviving actors only: " + responders);
        advance(advance, combat, Attack.RESONANCE.recover);
        for (Map.Entry<EntityAbyssalEnderkin, double[]> station : stations.entrySet()) {
            double[] at = station.getValue();
            place(station.getKey(), at[0], at[1], at[2]);
        }
        System.out.println("PASS native same-site resonance with a finite response");
    }

    private static void admit(xd world, Site site, yw player) {
        int[] p = site.arenaCenter();
        place(player, p[0] + 0.5, p[1] + 1.4, p[2] + 4.5);
        world.a(2000L);
        GuardianEncounters.tick(world, player);
        GuardianEncounters.tick(world, player);
    }

    private static yw fixturePlayer(xd world) {
        yw player = new yw(world) { @Override public void ab() {} };
        check(world.a((nn) player), "fixture player inserted");
        return player;
    }

    private static void place(acq player, double x, double y, double z) {
        player.c(x, y, z, 0, 0);
        player.k.a(player, false);
        player.B();
    }

    private static EntityAbyssalCustodian actor(xd world) {
        EntityAbyssalCustodian boss = null;
        for (Object object : world.b) if (object instanceof EntityAbyssalCustodian && ((nn) object).M()) {
            check(boss == null, "exactly one living Custodian");
            boss = (EntityAbyssalCustodian) object;
        }
        check(boss != null, "living Custodian");
        return boss;
    }

    private static int pearls(xd world) {
        int count = 0;
        for (Object object : world.b) if (object instanceof fq && ((fq) object).a.c == PEARL) count += ((fq) object).a.a;
        return count;
    }

    private static void clearHurt(yw player) { player.Y = 0; }
    private static double square(double value) { return value * value; }
    private static void advance(Method advance, Object combat, int ticks) throws Exception {
        for (int i = 0; i < ticks && field(combat,"attack") != null; i++) {
            bo.b();
            // Reuse the vector pool as the native client does between ticks.
            bo.b(999, 999, 999);
            advance.invoke(combat);
        }
    }

    private static Field member(Object owner, String name) throws Exception {
        Field field = owner.getClass().getDeclaredField(name);
        field.setAccessible(true);
        return field;
    }
    private static Object field(Object owner, String name) throws Exception { return member(owner, name).get(owner); }
    private static void set(Object owner, String name, Object value) throws Exception { member(owner, name).set(owner, value); }
    private static Method method(Object owner, String name, Class<?>... parameters) throws Exception {
        Method method = owner.getClass().getDeclaredMethod(name, parameters);
        method.setAccessible(true);
        return method;
    }
    private static void check(boolean met, String label) { if (!met) throw new AssertionError(label); }
}
