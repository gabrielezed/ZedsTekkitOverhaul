import java.awt.image.BufferedImage;
import java.awt.Color;
import java.awt.Graphics2D;
import java.io.File;
import java.io.DataOutputStream;
import java.nio.file.Files;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.HashSet;
import java.util.Set;
import java.util.Locale;
import java.util.logging.Logger;
import javax.imageio.ImageIO;
import zed.tekkitoverhaul.agent.ZTOAgent;
import zed.tekkitoverhaul.config.ZtoConfig;
import zed.tekkitoverhaul.settlement.SettlementRecognition;
import zed.tekkitoverhaul.settlement.WorldProvenance;
import zed.tekkitoverhaul.territory.TerritorialActivityService;
import zed.tekkitoverhaul.config.ZtoConfigLoader;
import zed.tekkitoverhaul.exploration.abyssal.AbyssalRegistry;
import zed.tekkitoverhaul.exploration.abyssal.AbyssalWaterFaces;
import zed.tekkitoverhaul.exploration.abyssal.guardian.EntityAbyssalEnderkin;
import zed.tekkitoverhaul.exploration.abyssal.guardian.EntityDiverZombie;
import zed.tekkitoverhaul.exploration.abyssal.guardian.EntityDiverSkeleton;
import zed.tekkitoverhaul.exploration.abyssal.guardian.DiverArrow;
import zed.tekkitoverhaul.exploration.abyssal.guardian.AquaticDevelopment;
import zed.tekkitoverhaul.exploration.abyssal.guardian.AquaticDevelopment.Species;
import zed.tekkitoverhaul.exploration.abyssal.guardian.EntityAbyssalGuardian;
import zed.tekkitoverhaul.exploration.abyssal.guardian.GuardianEncounters;
import zed.tekkitoverhaul.exploration.abyssal.guardian.EntityAbyssalCustodian;
import zed.tekkitoverhaul.exploration.abyssal.guardian.WildAquaticEncounters;
import zed.tekkitoverhaul.exploration.abyssal.guardian.client.GuardianWorldTick;
import zed.tekkitoverhaul.mod_ZedsTekkitOverhaul;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.TickType;
import net.minecraft.client.Minecraft;
import zed.tekkitoverhaul.exploration.abyssal.worldgen.AbyssalWorldgen;
import zed.tekkitoverhaul.exploration.abyssal.worldgen.ObservatorySites;
import zed.tekkitoverhaul.exploration.abyssal.worldgen.ObservatorySites.Site;
import zed.tekkitoverhaul.exploration.abyssal.worldgen.TrenchRegion;
import zed.tekkitoverhaul.survival.tactical.EntityEnderPulse;

/** Uses the reobfuscated candidate, pinned provider, installed native entity classes and Anvil. */
public final class ObservatoryProbe {
    public static void main(String[] args) {
        try {
            run(new File(args[0]), new File(args[1]), args.length > 2 && "custodian".equals(args[2]), args.length > 3);
            System.exit(0);
        } catch (Throwable failure) {
            failure.printStackTrace();
            System.exit(1);
        }
    }

    private static void run(File root, File previews, boolean custodianOnly, boolean ownerSave) throws Exception {
        UnderwaterEquipmentProbe.startFixture(root, "setup");
        ZtoConfig config = ZtoConfigLoader.load(new File(root, "config").toPath(), false, Logger.getLogger("observatory"));
        AbyssalRegistry.register(config, 100);
        AbyssalWorldgen.register(config.abyssalId("biome.abyssalTrench"));
        ObservatorySites.register();
        AbyssalWaterFaces.register();
        GuardianEncounters.register();
        ModLoader.registerTileEntity(ic2.common.TileEntityCable.class, "Cable");
        ModLoader.registerTileEntity(ic2.common.TileEntityGenerator.class, "Generator");
        new mod_BuildCraftCore();
        new mod_BuildCraftTransport();
        new mod_BuildCraftEnergy();
        new mod_BuildCraftFactory();
        BuildCraftCore.initialize();
        mod_BuildCraftCore.initialized = true; // The fixture owns no GL display and registers no renderers.
        ObservatoryFurnishingProbe.registerTransport();
        BuildCraftFactory.initialize();
        BuildCraftEnergy.initialize();
        ModLoader.registerTileEntity(buildcraft.energy.TileEngine.class, "net.minecraft.src.buildcraft.energy.Engine");
        FMLCommonHandler.instance().registerWorldGenerator(new mod_ZedsTekkitOverhaul());
        zed.tekkitoverhaul.survival.tactical.TacticalHostiles.register();
        zed.tekkitoverhaul.survival.tactical.TacticalHostiles.registerEggs(config);
        zed.tekkitoverhaul.survival.aerial.AerialPredators.register();
        zed.tekkitoverhaul.survival.aerial.AerialPredators.registerEgg(config.aerialPredatorEgg);
        zed.tekkitoverhaul.survival.aerial.AerialPredators.registerSkelebirdEgg(config.skelebirdEgg);
        zed.tekkitoverhaul.survival.aerial.AerialPredators.registerMagpieEgg(config.magpieEgg);
        zed.tekkitoverhaul.assault.SiegeDirector.registerSiteInfantry();
        zed.tekkitoverhaul.survival.CreatureEggs.register(config.abyssalId("item.creatureEgg"));
        zed.tekkitoverhaul.survival.CreatureEggs.audit();
        CustodianProbe.verifyCreativeCatalog(config);
        zed.tekkitoverhaul.emc.EnderPearlScarcity.register();
        verifyDamageFeedback(root);
        CustodianProbe.tacticalSwimming(world(root, "custodian-sparring", 501));
        Class<?> planClass = Class.forName("zed.tekkitoverhaul.exploration.abyssal.worldgen.ObservatoryPlan");
        Method candidate = method(ObservatorySites.class, "candidate", long.class, int.class, int.class);
        Method survey = method(ObservatorySites.class, "procedural", xd.class, planClass);
        List<long[]> discovered = new ArrayList<>();
        int nominal = 0, eligible = 0, surveyed = 0;
        long started = System.nanoTime();
        for (long seed : new long[] {32021, -32021, 32022, -32022}) {
            xd world = world(root, "survey-" + seed, seed);
            check(ObservatorySites.supported(world), "pinned Anvil world supported");
            for (int gz = -9; gz <= 9; gz++) for (int gx = -9; gx <= 9; gx++) {
                nominal++;
                Object plan = candidate.invoke(null, seed, gx, gz);
                if (plan == null) continue;
                eligible++;
                Object layout = survey.invoke(null, world, plan);
                if (layout == null) continue;
                surveyed++;
                if (discovered.size() < 14) discovered.add(new long[] {seed, gx, gz});
                System.out.printf("Suitable seed=%d entrance=%s pieces=%d transitions=%d swim=%d%n", seed,
                        Arrays.toString(point(layout, "entrance")), ((Object[]) field(layout, "pieces")).length,
                        get(layout, "transitions"), get(layout, "swimDistance"));
            }
        }
        System.out.printf(Locale.ROOT, "Surveyed %d cells: %d candidates, %d suitable (%.4f per million blocks), %.0f ms%n",
                nominal, eligible, surveyed, surveyed * 1e6 / (nominal * 512.0 * 512.0),
                (System.nanoTime() - started) / 1e6);
        check(discovered.size() >= 5, "representative survey found five distinct sites");
        discovered.sort((a, b) -> Boolean.compare(b[0] == -32021 && b[1] == 6 && b[2] == -9,
                a[0] == -32021 && a[1] == 6 && a[2] == -9));
        if (!custodianOnly) {
            verifySwimming(root);
            verifyDivers(root);
        }
        verifyWaterFace(root);
        int completed = 0;
        verifyLegacy(root, 1);
        verifyLegacy(root, 2);
        verifyLegacy(root, 3);
        verifyLegacy(root, 4);
        verifyLegacy(root, 5);
        verifyLegacy(root, 6);
        verifyLegacy(root, 7);
        verifyLegacy(root, 8);
        ObservatoryFurnishingProbe evidence = new ObservatoryFurnishingProbe();
        long[] ownerLocation = null;
        int ownerScore = -1;
        for (long[] sample : discovered) {
            long seed = sample[0];
            String name = "fresh-" + completed + "-" + sample[1] + "-" + sample[2];
            xd world = world(root, name, seed);
            Object anchor = candidate.invoke(null, seed, (int) sample[1], (int) sample[2]);
            Object plan = survey.invoke(null, world, anchor);
            int x = get(plan, "x"), z = get(plan, "z"), y = point(plan, "entrance")[1];
            int minX = get(plan, "minX") >> 4, maxX = get(plan, "maxX") >> 4;
            int minZ = get(plan, "minZ") >> 4, maxZ = get(plan, "maxZ") >> 4;
            if (world.z().a(x >> 4, z >> 4)) continue;
            long generation = System.nanoTime();
            world.d(x >> 4, z >> 4);
            if ((x >> 4) != maxX || (z >> 4) != maxZ)
                check(!world.z().a(maxX, maxZ), "first slice did not ask for the opposite corner");
            load(world, minX, maxX, minZ, maxZ, completed % 2 != 0);
            Site site = ObservatorySites.nearby(world, x, z);
            if (site == null || !site.ready(world)) {
                System.out.println("Unready native candidate at " + x + ", " + z + ": " + (site == null ? "unadmitted" : site.status()));
                continue;
            }
            check(site.revision() == 9 && site.count() >= 10 && site.count() <= 11, "furnished procedural plan and finite allocation");
            plan = field(site, "plan");
            System.out.printf("Native site seed=%d entrance=%d,%d,%d id=%x allocated=%d generation=%.0f ms%n",
                    seed, x, y, z, site.identity(), site.count(), (System.nanoTime() - generation) / 1e6);
            long signature = proceduralGeometry(world, site, plan, previews, completed);
            verifyLighting(world, minX, maxX, minZ, maxZ, plan);
            if (seed == 32022 && x == 4758 && z == 2830) verifyOwnerFurnishingFaces(world);
            ObservatoryFurnishingProbe.Sample furniture = evidence.inspect(world, plan, previews, completed);
            if (furniture.ownerScore() > ownerScore) {
                ownerScore = furniture.ownerScore();
                ownerLocation = sample;
            }
            if (completed == 0) {
                xd reverse = world(root, "reverse-order", seed);
                load(reverse, minX, maxX, minZ, maxZ, true);
                Site reverseSite = ObservatorySites.nearby(reverse, x, z);
                check(reverseSite != null && reverseSite.ready(reverse), "reverse native order retained every owned slice");
                check(signature == proceduralGeometry(reverse, reverseSite, plan, null, 0), "reverse native geometry matches");
                evidence.sameContents(reverse, furniture);
                verifyRuinOccupation(reverse, reverseSite, furniture, false);
                verifyLocalPatrol(reverse, reverseSite, minX, minZ, maxX, maxZ);
                int[] arena = site.arenaCenter();
                defendOld(root, seed, minX, minZ, maxX, maxZ, x, z, arena[0], arena[2]);
                verifyActors(world, site, x, y, z);
                CustodianProbe.verifyEggs(world, site, config);
                CustodianProbe.exercise(world, site);
                int[] actorHome = site.home(0);
                int actorChunkX = actorHome[0] >> 4, actorChunkZ = actorHome[2] >> 4;
                String population = site.status();
                world.a(new uh(0, y, 0));
                ((ko) world.z()).d(actorChunkX, actorChunkZ);
                world.z().a();
                world.n();
                ce.a.a();
                check(!world.z().a(actorChunkX, actorChunkZ) && !site.ready(world), "native eviction released a site slice");
                world.d(actorChunkX, actorChunkZ);
                check(site.ready(world) && site.status().equals(population), "eviction and reload did not consume slots");
                int modifiedX = x, modifiedZ = z;
                world.g(modifiedX, y + 2, modifiedZ, 5);
                evidence.salvage(world, furniture);
                int[] weed = firstTangleweed(world, plan);
                check(weed != null && zed.tekkitoverhaul.exploration.abyssal.MarineType.valueOf("TANGLEWEED").block()
                        .removeBlockByPlayer(world, null, weed[0], weed[1], weed[2]), "native colony can be cleared");
                world.z().a(true, null);
                ce.a.a();
                agp.a();
                xd reopened = world(root, name, seed);
                load(reopened, minX, maxX, minZ, maxZ, true);
                Site saved = ObservatorySites.nearby(reopened, x, z);
                check(saved != null && saved.identity() == site.identity() && saved.ready(reopened), "native slice stamps and record reopened");
                check(reopened.a(modifiedX, y + 2, modifiedZ) == 5, "player edit survived without repair");
                check(reopened.b(EntityAbyssalEnderkin.class) > 0, "living population reopened from native entity NBT");
                check(saved.status().equals(site.status()), "population ledger survived save and reopen");
                evidence.verifyReload(reopened, furniture, weed);
                CustodianProbe.reopened(reopened, saved);
                int[] shrine = saved.shrineChest();
                check(pb.m[54].removeBlockByPlayer(reopened, null, shrine[0], shrine[1], shrine[2]),
                        "native sanctuary chest can be mined after emptying");
                verifyCaster(reopened, saved);
                reopened.q = 0;
                for (Object entry : new ArrayList<>(reopened.b)) {
                    if (entry instanceof EntityAbyssalEnderkin) ((EntityAbyssalEnderkin) entry).J_();
                }
                check(!saved.status().endsWith("| 0 retired"), "Peaceful retires native living site actors");
                reopened.z().a(true, null);
                ce.a.a();
                agp.a();
                xd terminal = world(root, name, seed);
                load(terminal, minX, maxX, minZ, maxZ, true);
                CustodianProbe.terminal(terminal, ObservatorySites.nearby(terminal, x, z));
                check(terminal.a(shrine[0], shrine[1], shrine[2]) != 54 && terminal.b(shrine[0], shrine[1], shrine[2]) == null,
                        "native reload cannot restore a destroyed sanctuary chest");
                verifyRuinOccupation(terminal, ObservatorySites.nearby(terminal, x, z), furniture, true);
                if (!custodianOnly) verifyWild(root, seed);
            }
            completed++;
        }
        check(completed >= 5, "at least five complete native Observatory candidates");
        evidence.complete();
        if (!custodianOnly) verifySecondTrench(root);
        System.out.printf("Native admission: %d of %d surveyed sites exercised to completion%n", completed, surveyed);
        if (ownerSave) {
            long[] sample = ownerLocation;
            xd owner = world(root, CustodianProbe.OWNER_SAVE, sample[0], 0);
            Object anchor = candidate.invoke(null, sample[0], (int) sample[1], (int) sample[2]);
            Object plan = survey.invoke(null, owner, anchor);
            load(owner, get(plan, "minX") >> 4, get(plan, "maxX") >> 4,
                    get(plan, "minZ") >> 4, get(plan, "maxZ") >> 4, false);
            int x = get(plan, "x"), z = get(plan, "z");
            Site site = ObservatorySites.nearby(owner, x, z);
            check(site != null && site.ready(owner), "owner fixture native site");
            int[] entrance = site.entrance();
            approachViews(owner, site, field(site, "plan"), previews, "owner");
            int[] eye = site.arenaCenter();
            eye[1] += 1;
            AbyssalSceneSnapshot.write(owner::d, new File(previews, "owner-sanctuary.zvox"), eye, site.shrineChest());
            int[] openWater = ownerWater(owner, x, z);
            CustodianProbe.ownerSave(root, owner, site, config, x, z, entrance, openWater);
            evidence.ownerCoordinates(new File(root, CustodianProbe.OWNER_SAVE), field(site, "plan"));
            int[] naturalDive = naturalOwnerDive(owner, site, x, z);
            Files.write(new File(root, CustodianProbe.OWNER_SAVE + "/Dive locations.txt").toPath(),
                    Arrays.asList("Natural Diver habitat " + Arrays.toString(naturalDive)),
                    java.nio.charset.StandardCharsets.UTF_8, java.nio.file.StandardOpenOption.APPEND);
            System.out.println("Owner native Diver habitat " + Arrays.toString(naturalDive));
            LivingAbyssSurvey.export(owner, x, z, previews, new File(root, CustodianProbe.OWNER_SAVE + "/Dive locations.txt"));
            System.out.printf("Owner entrance seed=%d %s%n", sample[0], Arrays.toString(entrance));
        }
        System.out.println("PASS native Observatory placement, alternatives, stamps, old terrain and finite Enderkin persistence");
    }

    private static void verifyLegacy(File root, int revision) throws Exception {
        long seed = 32021;
        int x = -1170, y = 22, z = 765;
        String name = "legacy-revision-" + revision;
        xd legacy = world(root, name, seed);
        File directory = new File(root, name + "/data/zto-observatories");
        Files.createDirectories(directory.toPath());
        Object plan = method(ObservatorySites.class, "candidate", long.class, int.class, int.class)
                .invoke(null, seed, -3, 1);
        if (revision >= 6) {
            plan = method(ObservatorySites.class, "procedural", xd.class,
                    typeWithField(plan.getClass(), "id")).invoke(null, legacy, plan);
            y = 11;
        }
        Field id = typeWithField(plan.getClass(), "id").getDeclaredField("id");
        id.setAccessible(true);
        File record = new File(directory, "-3.1.dat");
        try (DataOutputStream stream = new DataOutputStream(Files.newOutputStream(record.toPath()))) {
            stream.writeInt(0x5a544f53);
            stream.writeInt(revision);
            stream.writeLong(id.getLong(plan));
            stream.writeInt(x);
            stream.writeInt(z);
            stream.writeInt(y);
            if (revision >= 6) {
                method(plan.getClass(), "write", DataOutputStream.class).invoke(plan, stream);
            } else if (revision >= 4) {
                stream.writeByte(12);
                stream.writeByte(1);
                if (revision == 5) stream.writeByte(1);
            }
            stream.writeLong(0L);
            stream.writeInt(1);
            stream.writeInt(1);
            stream.writeInt(0);
            stream.writeBoolean(false);
        }
        load(legacy, get(plan, "minX") >> 4, get(plan, "maxX") >> 4, get(plan, "minZ") >> 4, get(plan, "maxZ") >> 4, false);
        Site old = ObservatorySites.nearby(legacy, x, z);
        check(old != null && old.revision() == revision && old.ready(legacy) && old.consumed(0) && old.terminal(0)
                && (revision >= 3 ? old.count() >= 8 && old.count() <= 12 : old.count() >= 16), "historical layout and finite slot allocation remain readable");
        if (revision < 7) {
            check(old.furnishingStatus().equals("Historical interior"), "no furnishing plan attached to an old revision");
        } else {
            check(!old.furnishingStatus().equals("Historical interior"), "revision seven keeps its native furnishings");
            if (revision == 7) check(firstTangleweed(legacy, field(old, "plan")) == null, "revision seven's original layout has no Tangleweed");
        }
        yw player = NaturalSpawnProbe.join(legacy);
        int[] approach = revision >= 6 ? old.home(1) : new int[] {x, y + 2, z};
        player.c(approach[0] + 0.5, approach[1] + 1, approach[2] + 0.5, 180, 0);
        for (int tick = 0; tick < 1800; tick += 20) {
            legacy.a((long) tick);
            GuardianEncounters.tick(legacy, player);
        }
        check(revision == 1 ? legacy.b(EntityAbyssalGuardian.class) > 0 && legacy.b(EntityAbyssalEnderkin.class) == 0
                : legacy.b(EntityAbyssalEnderkin.class) > 0, "historical site population species");
        check(old.shrineChest() == null && old.rewardsDefeat(), "historical site retains the native defeat reward");
        CustodianProbe.legacy(legacy, old, player);
        System.out.println("PASS revision-" + revision + " architecture, Custodian and terminal slot compatibility");
    }

    private static void verifyDamageFeedback(File root) throws Exception {
        List<String> emitted = new ArrayList<>();
        xd world = new xd(new aia(root, "damage-feedback", false), "damage-feedback", new fj(32021, 0, true, false, vx.b)) {
            @Override public void a(nn entity, String sound, float volume, float pitch) {
                if (sound != null) emitted.add(sound);
            }
        };
        world.q = 2;
        fill(world, 1024, 76, 1024, 5);
        yw player = NaturalSpawnProbe.join(world);
        sd manager = new sd();
        new zed.tekkitoverhaul.survival.aerial.client.AerialSoundRegistration().onLoadSoundSettings(manager);
        List<String> roster = new ArrayList<>();
        for (java.util.Map.Entry<String, Class<? extends nn>> entry : aao.getEntityToClassMapping().entrySet()) {
            if (entry.getKey().startsWith("ZTO.") && acq.class.isAssignableFrom(entry.getValue()))
                roster.add(entry.getKey());
        }
        java.util.Collections.sort(roster);
        check(roster.size() == 15, "all 15 native registered living ZTO creatures covered");
        for (String id : roster) {
            acq actor = (acq) aao.a(id, world);
            boolean aquatic = id.contains("Abyssal") || id.contains("Diver");
            actor.c(1024.5, aquatic ? 75 : 84, 1024.5, 0, 0);
            check(world.a(actor), "native insertion for " + id);
            emitted.clear();
            int hp = actor.bb();
            int damage = Math.max(1, Math.min(4, hp / 3));
            check(actor.a(md.a(player), damage) && actor.bb() < hp && get(actor, "bA") > 0, id + " native melee and hurt window");
            if (id.contains("Abyssal")) verifyHurtTint(id, actor);
            check(emitted.size() == 1, id + " emitted exactly one native hurt cue");
            String hurt = emitted.get(0);
            int wounded = actor.bb();
            check(!actor.a(md.a(player), damage) && actor.bb() == wounded && emitted.size() == 1, id + " native immunity");
            actor.Y = 0;
            check(actor.a(md.a(new nm(world), player), 2) && actor.bb() < wounded && emitted.size() == 2
                    && hurt.equals(emitted.get(1)), id + " native projectile and hurt cue");
            actor.Y = 0;
            check(actor.a(md.a(player), 250) && actor.bb() <= 0 && emitted.size() == 3, id + " native death cue");
            for (String cue : new String[] {hurt, emitted.get(2)}) {
                if (!cue.startsWith("zto.")) continue;
                ub clip = manager.getSoundsPool().a(cue);
                check(clip != null, "registered " + cue);
                paulscode.sound.codecs.CodecWav codec = new paulscode.sound.codecs.CodecWav();
                check(codec.initialize(clip.b), "pinned codec opens " + cue);
                paulscode.sound.SoundBuffer buffer = codec.readAll();
                check(buffer != null && buffer.audioFormat.getChannels() == 1
                        && buffer.audioFormat.getSampleRate() == 22050 && buffer.audioData.length > 4000,
                        "native positional WAV " + cue);
                codec.cleanup();
            }
            System.out.printf("Damage feedback %s | melee, projectile, immunity, hurt/death events PASS | %s / %s%n",
                    id, hurt, emitted.get(2));
            world.b(actor);
        }
    }

    private static void verifyHurtTint(String id, acq actor) throws Exception {
        Class<?> type = Class.forName("zed.tekkitoverhaul.exploration.abyssal.guardian.client.Render"
                + id.substring("ZTO.".length()));
        java.lang.reflect.Constructor<?> constructor = type.getDeclaredConstructor();
        constructor.setAccessible(true);
        Object renderer = constructor.newInstance();
        Method tint = method(type, "a", acq.class, float.class, float.class);
        int dim = (Integer) tint.invoke(renderer, actor, .08F, .5F);
        int lit = (Integer) tint.invoke(renderer, actor, .9F, .5F);
        check(dim >>> 24 > 0 && (dim >>> 16 & 255) > (dim >>> 8 & 255) && lit == 0,
                id + " low-light native color pass preserves ordinary light behavior");
    }

    private static void verifyWaterFace(File root) throws Exception {
        xd water = world(root, "ceiling", 32021);
        load(water, 63, 65, 63, 65, false);
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) for (int dy = -1; dy <= 1; dy++)
            water.d(1024 + dx, 82 + dy, 1024 + dz, 9);
        water.d(1024, 83, 1024, 3036);
        vl renderer = new vl(water);
        adz.a.b();
        check(!renderer.n(pb.B, 1024, 82, 1024), "OptiFine emits no fluid face beneath full Abyssal Bricks");
        water.d(1024, 83, 1024, 1);
        check(renderer.n(pb.B, 1024, 82, 1024), "ordinary stone keeps native liquid rendering");
        water.d(1024, 83, 1024, 0);
        check(renderer.n(pb.B, 1024, 82, 1024), "open water keeps its surface face");
        water.d(1024, 83, 1024, 9);
        int[][] neighbors = {{0,-1,0},{0,1,0},{0,0,-1},{0,0,1},{-1,0,0},{1,0,0}};
        int[] architecture = {3044, 3045, 3046, 3050, 3051};
        for (int block : architecture) for (int side = 0; side < neighbors.length; side++) {
            int[] offset = neighbors[side];
            int x = 1024 + offset[0], y = 82 + offset[1], z = 1024 + offset[2];
            water.d(x, y, z, block);
            check(!renderer.n(pb.B, 1024, 82, 1024), "no submerged quad beside architecture " + block + " side " + side);
            check(water.a(1024, 82, 1024) == 9 && water.e(1024, 82, 1024) == 0, "source water is unchanged");
            water.d(x, y, z, 9);
        }
        water.d(1025, 82, 1023, 3046);
        water.d(1025, 82, 1024, 3046);
        water.d(1025, 82, 1025, 3046);
        check(!renderer.n(pb.B, 1024, 82, 1024), "water covering a submerged slab row has no side seam");
        water.d(1025, 83, 1024, 0);
        check(renderer.n(pb.B, 1024, 82, 1024), "water at the exposed end of a slab row keeps its side");
        water.d(1025, 83, 1024, 9);
        water.d(1025, 82, 1023, 9);
        water.d(1025, 82, 1025, 9);
        water.d(1024, 83, 1024, 0);
        check(renderer.n(pb.B, 1024, 82, 1024), "true open surface next to a slab is retained");
        water.d(1024, 83, 1024, 9);
        water.d(1025, 82, 1024, 0);
        check(renderer.n(pb.B, 1024, 82, 1024), "side of an open water column is retained");
        water.d(1025, 82, 1024, 9);
        water.d(1024, 81, 1024, 3046);
        for (int side = 2; side < neighbors.length; side++) {
            int[] offset = neighbors[side];
            water.d(1024 + offset[0], 81, 1024 + offset[2], 3036);
        }
        check(!renderer.n(pb.B, 1024, 82, 1024), "no bottom quad over a flooded landing with dry slab-level neighbors");

        water.d(1025, 82, 1024, 3051);
        water.d(1025, 83, 1024, 3047);
        water.d(1026, 82, 1024, 3036);
        water.d(1025, 82, 1023, 3046);
        water.d(1025, 82, 1025, 3046);
        check(!renderer.n(pb.B, 1024, 82, 1024), "inset base beneath a flooded column emits no blue side quad");
        water.d(1025, 83, 1023, 0);
        water.d(1025, 83, 1025, 0);
        check(renderer.n(pb.B, 1024, 82, 1024), "an inset base with dry column shoulders retains the water side");
        water.d(1025, 82, 1024, 9);

        water.d(1024, 81, 1024, 3050);
        water.d(1024, 83, 1024, 3050);
        check(!renderer.n(pb.B, 1024, 82, 1024), "the flooded space between shelves emits no horizontal blue quad");
        for (int side = 2; side < neighbors.length; side++) {
            int[] offset = neighbors[side];
            water.d(1024 + offset[0], 83, 1024 + offset[2], 0);
        }
        check(AbyssalWaterFaces.allowsFace(water, 1024, 82, 1024, 0), "a dry shelf edge retains the bottom face");
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) for (int dy = -1; dy <= 1; dy++)
            water.d(1030 + dx, 82 + dy, 1024 + dz, 11);
        water.d(1031, 82, 1024, 3046);
        check(renderer.n(pb.D, 1030, 82, 1024), "lava retains its native contact quad");
        System.out.println("PASS pinned OptiFine water faces on six sides of five submerged shapes, masonry, open water and lava");

        for (int dx = -1; dx <= 1; dx++) for (int dy = -1; dy <= 1; dy++) for (int dz = -1; dz <= 1; dz++)
            renderCell(water, 1040 + dx, 82 + dy, 1040 + dz, 9);
        water.b(1041, 82, 1040, 3052, 8);
        check(!renderer.n(pb.B, 1040, 82, 1040), "adjacent occupied water produces no false water quad");
        renderCell(water, 1040, 83, 1040, 0);
        check(renderer.n(pb.B, 1040, 82, 1040), "real water surface remains visible beside Tangleweed");

        int[] furnishings = {54, 101, 102, ic2.common.Ic2Items.insulatedCopperCableBlock.c,
                BuildCraftTransport.genericPipeBlock.bO, BuildCraftEnergy.engineBlock.bO, BuildCraftFactory.tankBlock.bO};
        for (int block : furnishings) for (int side = 0; side < neighbors.length; side++) {
            int[] offset = neighbors[side];
            int x = 1040, y = 82, z = 1040;
            for (int dx = -2; dx <= 2; dx++) for (int dy = -2; dy <= 2; dy++) for (int dz = -2; dz <= 2; dz++)
                renderCell(water, x + dx, y + dy, z + dz, 9);
            renderCell(water, x + offset[0], y + offset[1], z + offset[2], block);
            renderCell(water, x + 2 * offset[0], y + 2 * offset[1], z + 2 * offset[2], 3036);
            check(!renderer.n(pb.B, x, y, z), "no native water quad against submerged furnishing " + block + " side " + side);
            renderCell(water, x, y, z, 8);
            check(!renderer.n(pb.A, x, y, z), "flowing water uses the same visibility rule " + block + " side " + side);
            renderCell(water, x, y, z, 9);
            check(water.a(x, y, z) == 9 && water.e(x, y, z) == 0, "render path preserves the source block and metadata");
            renderCell(water, x + 2 * offset[0], y + 2 * offset[1], z + 2 * offset[2], 1);
            check(renderer.n(pb.B, x, y, z), "ordinary underwater furnishing keeps its native water face " + block);
            renderCell(water, x + 2 * offset[0], y + 2 * offset[1], z + 2 * offset[2], 3036);
            for (int edge = 0; edge < neighbors.length; edge++) {
                if (edge / 2 == side / 2) continue;
                int[] step = neighbors[edge];
                renderCell(water, x + offset[0] + step[0], y + offset[1] + step[1], z + offset[2] + step[2], 0);
            }
            check(AbyssalWaterFaces.allowsFace(water, x, y, z, side), "dry furnishing edge keeps its water face " + block);
        }
        renderCell(water, 1040, 83, 1040, 0);
        check(renderer.n(pb.B, 1040, 82, 1040), "furnished room retains a genuine water surface");
        renderCell(water, 1040, 83, 1040, 47);
        renderCell(water, 1041, 83, 1040, 3036);
        renderCell(water, 1040, 83, 1041, 9);
        check(!AbyssalWaterFaces.allowsFace(water, 1040, 82, 1040, 1), "no false top face below a submerged bookshelf");
        renderCell(water, 1040, 83, 1040, 3050);
        renderCell(water, 1041, 82, 1040, 101);
        renderCell(water, 1042, 82, 1040, 3036);
        renderCell(water, 1040, 82, 1039, 9);
        renderCell(water, 1041, 82, 1039, 9);
        renderCell(water, 1040, 83, 1039, 9);
        check(!AbyssalWaterFaces.allowsFace(water, 1040, 82, 1040, 5), "water beside a submerged grate wraps around the bars");
        renderCell(water, 1040, 83, 1039, 0);
        renderCell(water, 1040, 83, 1041, 0);
        check(AbyssalWaterFaces.allowsFace(water, 1040, 82, 1040, 5), "bars under a dry-edged grate keep their water face");
        // A water cell beneath bars can continue straight back into the aisle beside a column base.
        for (int dx = -2; dx <= 2; dx++) for (int dy = -2; dy <= 2; dy++) for (int dz = -2; dz <= 2; dz++)
            renderCell(water, 1040 + dx, 82 + dy, 1040 + dz, 3036);
        renderCell(water, 1040, 82, 1040, 9);
        renderCell(water, 1039, 82, 1040, 9);
        renderCell(water, 1040, 83, 1040, 101);
        renderCell(water, 1041, 82, 1040, 3051);
        check(!renderer.n(pb.B, 1040, 82, 1040), "the fully flooded pedestal corner emits no blue quad");
        renderCell(water, 1039, 83, 1040, 0);
        check(renderer.n(pb.B, 1040, 82, 1040), "a real surface in the aisle retains the pedestal contact");
        renderCell(water, 1039, 82, 1040, 3036);
        check(renderer.n(pb.B, 1040, 82, 1040), "an isolated source retains the pedestal contact");
        System.out.println("PASS pinned OptiFine water faces on six sides of seven vanilla, IC2 and BuildCraft furnishings");
    }

    private static void verifyOwnerFurnishingFaces(xd world) {
        int[][] contacts = {
                {4769, 18, 2824, 2, 54},
                {4774, 19, 2824, 2, 101},
                {4776, 21, 2843, 4, ic2.common.Ic2Items.insulatedCopperCableBlock.c},
                {4795, 21, 2852, 3, BuildCraftEnergy.engineBlock.bO},
                {4797, 22, 2851, 3, 101},
                {4795, 21, 2858, 2, BuildCraftFactory.tankBlock.bO},
                {4796, 21, 2858, 2, BuildCraftTransport.genericPipeBlock.bO}
        };
        int[][] offsets = {{0,-1,0},{0,1,0},{0,0,-1},{0,0,1},{-1,0,0},{1,0,0}};
        for (int[] contact : contacts) {
            int x = contact[0], y = contact[1], z = contact[2], outward = contact[3];
            int[] offset = offsets[outward];
            check(world.a(x, y, z) == contact[4] && wet(world.a(x + offset[0], y + offset[1], z + offset[2])),
                    "generated furnishing and water match the screenshot location " + Arrays.toString(contact));
            for (int side = 0; side < offsets.length; side++) {
                int wx = x + offsets[side][0], wy = y + offsets[side][1], wz = z + offsets[side][2];
                if (wet(world.a(wx, wy, wz))) {
                    check(!AbyssalWaterFaces.allowsFace(world, wx, wy, wz, side ^ 1),
                            "generated room suppresses furnishing water face " + Arrays.toString(contact) + " side " + side);
                }
            }
        }
        int[][] alcoves = {
                {4768, 21, 2845, 3, 3051}, // Power room pedestal under bars.
                {4797, 21, 2851, 3, BuildCraftTransport.genericPipeBlock.bO},
                {4797, 21, 2851, 4, 3051},
                {4807, 18, 2831, 4, 3050}, // Low archive grates and inset column bases.
                {4806, 18, 2833, 2, 3051},
                {4803, 18, 2835, 3, 3051},
                {4802, 18, 2837, 5, 3050},
                {4797, 19, 2837, 0, 3050}, // Undersides visible from the flooded aisle.
                {4806, 21, 2831, 0, 3050},
                {4803, 21, 2837, 0, 3050}
        };
        for (int[] face : alcoves) {
            int x = face[0], y = face[1], z = face[2], side = face[3];
            int[] offset = offsets[side];
            int nx = x + offset[0], ny = y + offset[1], nz = z + offset[2];
            check(wet(world.a(x, y, z)) && world.a(nx, ny, nz) == face[4],
                    "remaining screenshot contact matches native terrain " + Arrays.toString(face));
            check(!AbyssalWaterFaces.allowsFace(world, x, y, z, side),
                    "flooded alcove suppresses remaining water face " + Arrays.toString(face));
        }
        // Audit the photographed recesses as volumes so the test also covers the adjacent trim.
        int[][] volumes = {{4767, 19, 2838, 11, 9, 11}, {4792, 19, 2848, 13, 9, 12}, {4795, 16, 2831, 16, 9, 16}};
        for (int[] volume : volumes) for (int x = volume[0]; x < volume[0] + volume[3]; x++) {
            for (int y = volume[1]; y < volume[1] + volume[4]; y++) for (int z = volume[2]; z < volume[2] + volume[5]; z++) {
                int fluid = world.a(x, y, z);
                if (!wet(fluid)) continue;
                for (int side = 0; side < offsets.length; side++) {
                    int nx = x + offsets[side][0], ny = y + offsets[side][1], nz = z + offsets[side][2];
                    int block = world.a(nx, ny, nz);
                    if (!(block >= 3044 && block <= 3051 || block == 54 || block == 101 || block == 102
                            || block == ic2.common.Ic2Items.insulatedCopperCableBlock.c
                            || block == BuildCraftTransport.genericPipeBlock.bO || block == BuildCraftEnergy.engineBlock.bO
                            || block == BuildCraftFactory.tankBlock.bO)) continue;
                    check(!pb.m[fluid].a((ali) world, nx, ny, nz, side) || !AbyssalWaterFaces.allowsFace(world, x, y, z, side),
                            "remaining native water quad in a photographed room at " + x + "," + y + "," + z
                                    + " side " + side + " against " + block);
                }
            }
        }
        System.out.println("PASS all ten reproduced sides and undersides, with no native furnishing quad left in the three photographed recesses");
        System.out.println("PASS screenshot coordinates have continuous water at the native archive, cable and BuildCraft contacts");
    }

    private static void renderCell(xd world, int x, int y, int z, int block) {
        // This fixture exercises the renderer without creating or ticking machinery.
        zg[] sections = world.d(x >> 4, z >> 4).i();
        if (sections[y >> 4] == null) sections[y >> 4] = new zg(y & ~15);
        sections[y >> 4].a(x & 15, y & 15, z & 15, block);
    }

    private static void verifyLighting(xd world, int minX, int maxX, int minZ, int maxZ, Object plan) throws Exception {
        int baseX = get(plan, "x"), floor = get(plan, "y"), baseZ = get(plan, "z");
        Method voxel = method(plan.getClass(), "voxel", int.class, int.class, int.class, int.class);
        int lamps = 0, litWater = 0, seams = 0;
        int[][] sides = {{1,0,0}, {-1,0,0}, {0,1,0}, {0,-1,0}, {0,0,1}, {0,0,-1}};
        for (int x = minX * 16; x < (maxX + 1) * 16; x++) for (int z = minZ * 16; z < (maxZ + 1) * 16; z++) {
            for (int y = floor; y <= 52; y++) {
                if (world.a(x, y, z) != 3038) continue;
                lamps++;
                check(world.b(wl.b, x, y, z) == 5, "generated lamp retains native block emission");
                for (int[] d : sides) {
                    int wx = x + d[0], wy = y + d[1], wz = z + d[2];
                    if (((Integer) voxel.invoke(plan, wx - baseX, wy - floor, wz - baseZ, 0) & 255) != 1) continue;
                    check(world.a(wx, wy, wz) == 9, "architectural lamp borders native still water");
                    check(world.e(wx, wy, wz) == 0, "lit Observatory water is a native source");
                    check(world.b(wl.b, wx, wy, wz) >= 2, "native lamp reaches adjacent water");
                    litWater++;
                    if (wx >> 4 != x >> 4 || wz >> 4 != z >> 4) seams++;
                }
            }
        }
        check(lamps >= 4 && litWater >= 8, "architectural lighting exists");
        System.out.printf("PASS %d lamps and %d source-water light samples, %d across chunk seams%n", lamps, litWater, seams);
    }

    private static void verifyDivers(File root) throws Exception {
        xd tank = world(root, "divers", 32021);
        load(tank, 61, 67, 61, 67, false);
        fill(tank, 1024, 82, 1024, 8);
        tank.g(1026, 82, 1028, 3038);
        check(tank.b(wl.b, 1026, 82, 1028) == 5 && tank.b(wl.b, 1027, 82, 1028) == 2,
                "manually placed native lamp matches generated emission and attenuation");
        yw swimmer = new yw(tank) { @Override public void ab() {} };
        swimmer.c(1024.5, 84, 1027.5, 0, 0);
        check(tank.a((nn) swimmer), "registered native diver target");
        EntityDiverZombie zombie = new EntityDiverZombie(tank);
        zombie.c(1019.5, 82, 1027.5, 0, 0);
        check(tank.a(zombie), "Diver Zombie inserted");
        int health = swimmer.bb();
        for (int tick = 0; tick < 130 && swimmer.bb() == health; tick++) zombie.J_();
        check(swimmer.bb() == health - 3 && zombie.o > 1022 && zombie.p > 82.1, "Diver Zombie swims in three axes and uses native melee");
        zombie.A();
        tank.n();
        yw archerTarget = new yw(tank) { @Override public void ab() {} };
        archerTarget.c(1029.5, 83, 1024.5, 0, 0);
        swimmer.c(1017.5, 82, 1017.5, 0, 0);
        check(tank.a((nn) archerTarget), "registered native arrow target");
        EntityDiverSkeleton skeleton = new EntityDiverSkeleton(tank);
        skeleton.c(1024.5, 82, 1024.5, 0, 0);
        check(tank.a(skeleton), "Diver Skeleton inserted");
        boolean sawArrow = false, aimed = false;
        for (int tick = 0; tick < 110 && archerTarget.bb() == 20; tick++) {
            skeleton.J_();
            aimed |= skeleton.aiming();
            for (Object entry : new ArrayList<>(tank.b)) if (entry instanceof DiverArrow) {
                DiverArrow arrow = (DiverArrow) entry;
                check(arrow.c == skeleton, "native shooter attribution");
                arrow.J_();
                sawArrow = true;
            }
        }
        check(aimed && sawArrow && archerTarget.bb() < 20, "Diver Skeleton hits through native water drag");
        String previousDev = System.getProperty("zto.dev");
        System.setProperty("zto.dev", "true");
        check(!AquaticDevelopment.disposable(tank), "developer insertion rejected in an ordinary save");
        Files.createFile(new File(root, "divers/.zto-disposable-test").toPath());
        archerTarget.c(1024.5, 83, 1024.5, 0, 0);
        check(AquaticDevelopment.spawn(tank, archerTarget, Species.ENDERKIN).startsWith("Spawned manual"),
                "developer can observe a transitory Enderkin in a disposable save");
        for (Object object : tank.b) if (object instanceof EntityAbyssalEnderkin) {
            EntityAbyssalEnderkin manual = (EntityAbyssalEnderkin) object;
            check(!manual.c(new ady()) && manual.siteIdentity() == 0, "manual actor has neither persistent entity nor site slot");
        }
        if (previousDev == null) System.clearProperty("zto.dev");
        else System.setProperty("zto.dev", previousDev);
        System.out.println("PASS native scuba melee, ranged wind-up, underwater arrow and manual lamp comparison");
    }

    private static void verifyCaster(xd world, Site site) {
        EntityAbyssalEnderkin actor = null;
        for (Object object : world.b) if (object instanceof EntityAbyssalEnderkin) {
            EntityAbyssalEnderkin candidate = (EntityAbyssalEnderkin) object;
            if (candidate.M()) { actor = candidate; break; }
        }
        check(actor != null, "living minion for casting");
        int x = (int) Math.floor(actor.o), y = (int) Math.floor(actor.p), z = (int) Math.floor(actor.q);
        fill(world, x, y + 1, z, 8);
        for (Object object : new ArrayList<>(world.b))
            if (object instanceof EntityAbyssalEnderkin && object != actor) ((nn) object).A();
        actor.c(x + 0.5, y + 1, z + 0.5, 0, 0);
        yw player = new yw(world) { @Override public void ab() {} };
        player.c(x + 0.5, y + 1.8, z + 7.5, 0, 0);
        check(world.a((nn) player), "native pulse target");
        boolean aimed = false, shot = false;
        for (int tick = 0; tick < 100 && player.bb() == 20; tick++) {
            actor.J_();
            aimed |= actor.casting() > 0;
            for (Object object : new ArrayList<>(world.b)) if (object instanceof EntityEnderPulse) {
                EntityEnderPulse pulse = (EntityEnderPulse) object;
                if (pulse.G) continue;
                check(pulse.getShooter() == actor, "pulse keeps caster attribution");
                if (!shot) check(pulse.o < actor.o - 0.15 && pulse.q > actor.q + 0.25, "first pulse originates at the extended right hand");
                pulse.J_();
                shot = true;
            }
        }
        check(aimed && shot && player.bb() == 18, "native submerged casting deals one two-HP hit");
        double startX = actor.o, startY = actor.p, startZ = actor.q;
        for (int tick = 0; tick < 35; tick++) actor.J_();
        check(actor.f(startX, startY, startZ) < 0.25, "caster holds range during recharge instead of circling away");
        double px = player.o, py = player.p, pz = player.q;
        for (int yy = y - 1; yy <= y + 4; yy++) world.g(x, yy, z + 4, 3036);
        EntityEnderPulse blocked = new EntityEnderPulse(actor, x + 0.5, y + 1.2, z + 1.5, px, py, pz);
        for (int i = 0; i < 12 && !blocked.G; i++) blocked.J_();
        check(blocked.G && blocked.q < z + 5 && player.bb() == 18, "masonry intercepts the same pulse");
        System.out.println("PASS right-hand charge and release, attributed 2 HP damage and masonry collision");
    }

    private static void fill(xd world, int centerX, int centerY, int centerZ, int radius) {
        for (int z = centerZ - radius; z <= centerZ + radius; z++) {
            for (int x = centerX - radius; x <= centerX + radius; x++) {
                for (int y = centerY - 2; y <= centerY + 6; y++) {
                    boolean shell = x == centerX - radius || x == centerX + radius
                            || z == centerZ - radius || z == centerZ + radius
                            || y == centerY - 2 || y == centerY + 6;
                    world.g(x, y, z, shell ? 1 : 9);
                }
            }
        }
    }

    private static void verifyWild(File root, long seed) throws Exception {
        xd world = world(root, "wild", seed);
        TrenchRegion trench = AbyssalWorldgen.locate(world, 0, 0);
        check(trench != null, "wild fixture found a Trench");
        int cx = trench.x >> 4, cz = trench.z >> 4;
        load(world, cx - 3, cx + 3, cz - 3, cz + 3, false);
        check(AbyssalWorldgen.isTrench(world.a(trench.x, trench.z).M)
                && ObservatorySites.nearby(world, trench.x, trench.z) == null, "wild fixture uses deep saved Trench outside ruins");
        yw visitor = NaturalSpawnProbe.join(world);
        visitor.c(trench.x + 0.5, 42, trench.z + 0.5, 0, 0);
        visitor.B();
        check(visitor.H(), "Fangfish fixture has a submerged Survival visitor");
        for (int tick = 20; tick <= 1200; tick += 20) {
            world.a((long) tick);
            GuardianEncounters.tick(world, visitor);
        }
        check(world.b(EntityAbyssalGuardian.class) > 0, "open Trench has Fangfish within one minute of a dive");
        for (int tick = 1220; tick <= 6400; tick += 20) {
            world.a((long) tick);
            GuardianEncounters.tick(world, visitor);
        }
        int wild = 0;
        for (Object entry : world.b) {
            if (!(entry instanceof EntityAbyssalGuardian)) continue;
            EntityAbyssalGuardian actor = (EntityAbyssalGuardian) entry;
            check(!actor.siteOwned() && AbyssalWorldgen.isTrench(
                    world.a((int) Math.floor(actor.o), (int) Math.floor(actor.q)).M), "wild actor is in deep Trench");
            wild++;
        }
        int divers = world.b(EntityDiverZombie.class) + world.b(EntityDiverSkeleton.class);
        check(wild > 0 && wild <= 3 && wild + divers <= 8, "shared aquatic cap");
        check(world.b(EntityDiverZombie.class) > 0 && world.b(EntityDiverZombie.class) <= 4
                && world.b(EntityDiverSkeleton.class) > 0 && world.b(EntityDiverSkeleton.class) <= 3, "species caps");
        check(world.b(EntityAbyssalEnderkin.class) == 0, "only environmental species occur away from ruins");
        System.out.println("PASS wild Trench ecology: " + wild + " Fangfish and " + divers + " divers");
        for (String row : WildAquaticEncounters.diagnostics(world)) System.out.println(row);

        load(world, cx - 7, cx + 7, cz - 7, cz + 7, false);
        int[] deep = deepWater(world, trench);
        check(deep != null, "natural Trench water extends below the former Diver cutoff");
        check(world.a(deep[0], deep[2]).a(acf.c).stream().anyMatch(entry -> ((bg) entry).a == all.class),
                "Trench keeps native Squid spawn entry");
        clearWild(world);
        visitor.c(deep[0] + 0.5, deep[1], deep[2] + 0.5, 0, 0);
        visitor.B();
        check(visitor.H(), "deep natural Survival visit is submerged");
        int zombieTick = 0, skeletonTick = 0;
        for (int tick = 6420; tick <= 13600; tick += 20) {
            visitor.u = (tick / 20 % 8) * 45;
            world.a((long) tick);
            GuardianEncounters.tick(world, visitor);
            if (zombieTick == 0 && world.b(EntityDiverZombie.class) > 0) zombieTick = tick - 6400;
            if (skeletonTick == 0 && world.b(EntityDiverSkeleton.class) > 0) skeletonTick = tick - 6400;
        }
        check(zombieTick > 0 && skeletonTick > 0, "both Diver species enter native deep water");
        check(world.b(EntityAbyssalGuardian.class) + world.b(EntityDiverZombie.class)
                + world.b(EntityDiverSkeleton.class) <= 8, "deep combined cap");
        System.out.printf("PASS deep natural Trench dive at %s: Zombie after %d ticks, Skeleton after %d ticks%n",
                Arrays.toString(deep), zombieTick, skeletonTick);
        for (String row : WildAquaticEncounters.diagnostics(world)) System.out.println(row);
        simulateDepth(world, visitor, deep[0], 27, deep[2], 14000, 5400, "terrace");
        simulateDepth(world, visitor, deep[0], 52, deep[2], 20000, 5400, "upper");
        int[] ocean = ordinaryOcean(world, trench);
        if (ocean != null) simulateDepth(world, visitor, ocean[0], ocean[1], ocean[2], 26000, 9600, "ordinary ocean");
        else System.out.println("Ordinary ocean comparison unavailable near this sampled Trench");
        clearWild(world);
        visitor.c(deep[0] + 0.5, 27, deep[2] + 0.5, 0, 0);
        visitor.B();
        for (int i = 0; i < 70; i++) {
            ajg hostile = new ajg(world);
            hostile.c(deep[0] + 0.5, 75, deep[2] + 0.5, 0, 0);
            check(world.a(hostile), "native hostile cap control inserts ordinary Zombie");
        }
        for (int tick = 36000; tick <= 37800; tick += 20) {
            world.a((long) tick);
            GuardianEncounters.tick(world, visitor);
        }
        check(world.b(EntityDiverZombie.class) > 0 && world.b(EntityDiverSkeleton.class) > 0
                && world.b(EntityAbyssalGuardian.class) > 0, "Trench replenishes all three above the native hostile cap");
        for (Object actor : new ArrayList<>(world.b)) if (actor instanceof ajg) ((nn) actor).A();
        world.n();
        clearWild(world);
        world.q = 0;
        for (int tick = 38000; tick <= 39800; tick += 20) {
            world.a((long) tick);
            GuardianEncounters.tick(world, visitor);
        }
        check(world.b(EntityDiverZombie.class) + world.b(EntityDiverSkeleton.class)
                + world.b(EntityAbyssalGuardian.class) == 0, "Peaceful blocks wild aquatic admission");
        System.out.println("PASS local Trench policy under native hostile pressure and Peaceful controls");
        for (String row : WildAquaticEncounters.diagnostics(world)) System.out.println(row);
        world.q = 2;
        world.d.remove(visitor);
        Minecraft client = ModLoader.getMinecraftInstance();
        xd previousWorld = client.f;
        vq previousPlayer = client.h;
        try {
            client.f = world;
            client.h = new vq(client, world, new fc("LivingAbyss", ""), 0) {
                @Override public void a(ajw stat, int amount) { }
            };
            world.d.add(client.h);
            GuardianWorldTick.register(client);
            travellingDive(world, client.h, trench);
        } finally {
            world.d.remove(client.h);
            client.h = previousPlayer;
            client.f = previousWorld;
        }
    }

    private static void travellingDive(xd world, yw visitor, TrenchRegion region) {
        List<Set<Integer>> seen = Arrays.asList(new HashSet<>(), new HashSet<>(), new HashSet<>());
        int[] first = new int[3];
        int submerged = 0;
        for (int tick = 1; tick <= 4400; tick++) {
            double angle = tick * 0.004;
            double radius = 17 + 5 * Math.sin(angle * 0.65);
            double x = region.x + 0.5 + radius * Math.cos(angle);
            double z = region.z + 0.5 + radius * Math.sin(angle);
            int bx = (int) Math.floor(x), bz = (int) Math.floor(z);
            int y = 40 + (int) (5 * Math.cos(angle * 0.3));
            while (y < 57 && (world.a(bx, y, bz) != 9 || world.a(bx, y + 1, bz) != 9)) y++;
            visitor.c(x, y + 0.2, z, (float) (angle * 180 / Math.PI), 0);
            visitor.g(300);
            if (visitor.bb() < 10) visitor.l(20);
            world.a(41000L + tick);
            visitor.B();
            world.n();
            FMLCommonHandler fml = FMLCommonHandler.instance();
            fml.rescheduleTicks();
            fml.tickEnd(EnumSet.of(TickType.WORLD));
            if (visitor.H()) submerged++;
            if (tick % 20 != 0) continue;
            for (Object entry : world.b) {
                int kind = entry instanceof EntityAbyssalGuardian ? 0 : entry instanceof EntityDiverZombie ? 1
                        : entry instanceof EntityDiverSkeleton ? 2 : -1;
                if (kind < 0) continue;
                nn actor = (nn) entry;
                if (actor.M() && actor.f(visitor) <= 18 * 18 && visitor.m(actor)) {
                    seen.get(kind).add(actor.f);
                    if (first[kind] == 0) first[kind] = tick;
                }
            }
        }
        check(submerged > 4200 && first[0] > 0 && first[1] > 0 && first[2] > 0,
                "scripted 220-second Survival route comes within sight of every renewable species: " + seen);
        System.out.printf("Moving dive submerged=%d/4400, first fish/zombie/skeleton ticks=%s, distinct=%d/%d/%d%n",
                submerged, Arrays.toString(first), seen.get(0).size(), seen.get(1).size(), seen.get(2).size());
    }

    private static void simulateDepth(xd world, yw visitor, int x, int y, int z, int start, int duration, String habitat) {
        clearWild(world);
        visitor.c(x + 0.5, y, z + 0.5, 0, 0);
        visitor.B();
        check(visitor.H(), "native water at " + habitat);
        int fish = 0, zombie = 0, skeleton = 0;
        for (int tick = start; tick <= start + duration; tick += 20) {
            world.a((long) tick);
            visitor.u = (tick / 20 % 8) * 45;
            GuardianEncounters.tick(world, visitor);
            if (fish == 0 && world.b(EntityAbyssalGuardian.class) > 0) fish = tick - start + 20;
            if (zombie == 0 && world.b(EntityDiverZombie.class) > 0) zombie = tick - start + 20;
            if (skeleton == 0 && world.b(EntityDiverSkeleton.class) > 0) skeleton = tick - start + 20;
        }
        System.out.printf("Natural %s Y%d at %d,%d over %d ticks: first fish/zombie/skeleton %d/%d/%d, end %d/%d/%d%n",
                habitat, y, x, z, duration, fish, zombie, skeleton, world.b(EntityAbyssalGuardian.class),
                world.b(EntityDiverZombie.class), world.b(EntityDiverSkeleton.class));
        if (!habitat.equals("ordinary ocean")) check(zombie > 0 && skeleton > 0, "both Diver species at " + habitat);
    }

    private static void clearWild(xd world) {
        for (Object entry : new ArrayList<>(world.b)) {
            if (entry instanceof EntityAbyssalGuardian || entry instanceof EntityDiverZombie
                    || entry instanceof EntityDiverSkeleton) ((nn) entry).A();
        }
        world.n();
    }

    private static int[] ordinaryOcean(xd world, TrenchRegion trench) {
        for (int dz = -65; dz <= 65; dz += 5) for (int dx = -65; dx <= 65; dx += 5) {
            int x = trench.x + dx, z = trench.z + dz;
            if (world.a(x, z).M == 0 && world.a(x, 49, z) == 9 && world.a(x, 50, z) == 9)
                return new int[] {x, 49, z};
        }
        return null;
    }

    private static void verifySecondTrench(File root) throws Exception {
        xd world = world(root, "wild-second-seed", 32022);
        TrenchRegion region = AbyssalWorldgen.locate(world, 0, 0);
        check(region != null, "second seed contains a Trench");
        load(world, (region.x >> 4) - 3, (region.x >> 4) + 3, (region.z >> 4) - 3, (region.z >> 4) + 3, false);
        check(AbyssalWorldgen.isTrench(world.a(region.x, region.z).M)
                && ObservatorySites.nearby(world, region.x, region.z) == null, "second habitat is natural Trench water");
        simulateDepth(world, NaturalSpawnProbe.join(world), region.x, 37, region.z, 0, 5400, "second seed");
    }

    private static int[] deepWater(xd world, TrenchRegion trench) {
        for (int y = 20; y <= 25; y++)
            for (int dz = -96; dz <= 96; dz++) for (int dx = -96; dx <= 96; dx++) {
                int x = trench.x + dx, z = trench.z + dz;
                if (AbyssalWorldgen.isTrench(world.a(x, z).M) && ObservatorySites.nearby(world, x, z) == null
                        && world.a(x, y, z) == 9 && world.a(x, y + 1, z) == 9 && world.a(x, y + 2, z) == 9)
                    return new int[] {x, y, z};
            }
        return null;
    }

    private static int[] ownerWater(xd world, int x, int z) {
        for (int dz : new int[] {-18, 18, -24, 24, -30, 30}) for (int dx : new int[] {22, -22, 15, -15, 0}) {
            int wx = x + dx, wz = z + dz;
            boolean clear = true;
            for (int zz = wz - 2; zz <= wz + 2; zz++) for (int xx = wx - 2; xx <= wx + 2; xx++)
                for (int y = 55; y <= 60; y++) clear &= world.a(xx, y, zz) == 9;
            if (clear) return new int[] {wx, 55, wz};
        }
        throw new AssertionError("owner fixture needs a clear native open-water station");
    }

    private static int[] naturalOwnerDive(xd world, Site site, int x, int z) {
        for (int y = 23; y <= 39; y++) for (int dz = -40; dz <= 40; dz++) for (int dx = -40; dx <= 40; dx++) {
            int wx = x + dx, wz = z + dz;
            if (dx * dx + dz * dz < 24 * 24 || dx * dx + dz * dz > 40 * 40
                    || site.excludesWild(wx, y, wz)) continue;
            if (AbyssalWorldgen.isTrench(world.a(wx, wz).M)
                    && world.a(wx, y, wz) == 9 && world.a(wx, y + 1, wz) == 9 && world.a(wx, y + 2, wz) == 9)
                return new int[] {wx, y, wz};
        }
        throw new AssertionError("owner fixture needs natural deep Trench habitat near the entrance");
    }

    private static void verifySwimming(File root) throws Exception {
        xd tank = world(root, "swim", 32021);
        load(tank, 63, 65, 63, 65, false);
        for (int z = 1020; z <= 1036; z++) for (int x = 1020; x <= 1036; x++) {
            for (int y = 79; y <= 91; y++) {
                boolean shell = x == 1020 || x == 1036 || z == 1020 || z == 1036 || y == 79 || y == 91;
                tank.g(x, y, z, shell ? 1 : 9);
            }
        }
        yw swimmer = NaturalSpawnProbe.join(tank);
        swimmer.c(1024.5, 83, 1025.5, 0, 0);
        EntityAbyssalGuardian actor = new EntityAbyssalGuardian(tank);
        actor.c(1022.5, 81.08, 1025.5, 0, 0);
        check(tank.a(actor), "native Guardian insertion");
        boolean prepared = false, recovered = false, hit = false;
        int startHealth = swimmer.bb();
        long started = System.nanoTime();
        for (int tick = 0; tick < 170; tick++) {
            actor.J_();
            if (actor.state() == EntityAbyssalGuardian.State.WIND_UP) {
                if (!prepared) check(swimmer.bb() == startHealth, "wind-up preceded the first hit");
                prepared = true;
            }
            if (actor.state() == EntityAbyssalGuardian.State.RECOVER) recovered = true;
            if (swimmer.bb() < startHealth) {
                hit = true;
                break;
            }
        }
        check(prepared && recovered && hit && swimmer.bb() == startHealth - 4,
                "normal survival damage follows wind-up and lunge: " + actor.state() + " / " + swimmer.bb());
        check(actor.p > 81.6 && actor.o > 1023, "native swim progressed horizontally and vertically");
        System.out.printf(Locale.ROOT, "PASS native 3D movement and 4 HP normal-difficulty lunge, %.1f ms%n",
                (System.nanoTime() - started) / 1e6);
        actor.A();
        for (int z = 1021; z <= 1031; z++) for (int y = 80; y <= 90; y++) tank.g(1028, y, z, 1);
        swimmer.c(1026.5, 82, 1029.5, 0, 0);
        EntityAbyssalGuardian navigator = new EntityAbyssalGuardian(tank);
        navigator.c(1022.5, 82.08, 1029.5, 0, 0);
        check(tank.a(navigator), "native navigator insertion");
        for (int tick = 0; tick < 24 && navigator.state() != EntityAbyssalGuardian.State.ALERT; tick++) navigator.J_();
        check(navigator.state() == EntityAbyssalGuardian.State.ALERT, "guard notices a player in open water");
        swimmer.c(1031.5, 83, 1029.5, 0, 0);
        boolean reachedOtherSide = false;
        for (int tick = 0; tick < 240; tick++) {
            navigator.J_();
            if (navigator.o > 1029.2) {
                reachedOtherSide = true;
                break;
            }
        }
        check(reachedOtherSide, "bounded navigation found a route around a solid partition: "
                + navigator.state() + " at " + navigator.o + "," + navigator.p + "," + navigator.q);
        for (int y = 83; y <= 86; y++) tank.g(1031, y, 1029, 0);
        navigator.J_();
        check(navigator.state() == EntityAbyssalGuardian.State.RETURN, "dry player breaks pursuit");
        System.out.println("PASS solid partition detour and release at a dry refuge");
    }

    private static void defendOld(File root, long seed, int minX, int minZ, int maxX, int maxZ, int x, int z, int bx, int bz)
            throws Exception {
        zed.tekkitoverhaul.agent.ZTOAgent.registerTrench(null);
        xd writer = world(root, "old", seed);
        writer.g(bx, 48, bz, 54);
        hb chest = (hb) writer.b(bx, 48, bz);
        chest.a(0, new aan(264, 3, 0));
        writer.z().a(true, null);
        ce.a.a();
        agp.a();
        Field field = AbyssalWorldgen.class.getDeclaredField("CALLBACK");
        field.setAccessible(true);
        @SuppressWarnings("unchecked")
        java.util.function.BiFunction<Object[], int[], Object> callback =
                (java.util.function.BiFunction<Object[], int[], Object>) field.get(null);
        zed.tekkitoverhaul.agent.ZTOAgent.registerTrench(callback);
        xd old = world(root, "old", seed);
        old.d(x >> 4, z >> 4);
        check(!old.z().a(bx >> 4, bz >> 4), "whole-footprint header test did not load the saved slice");
        load(old, minX, maxX, minZ, maxZ, false);
        check(ObservatorySites.nearby(old, x, z) == null, "one existing corner vetoes whole structure");
        check(old.a(bx, 48, bz) == 54 && ((hb) old.b(bx, 48, bz)).k_(0).a == 3, "old chest and contents preserved");
    }

    private static long proceduralGeometry(xd world, Site site, Object plan, File previews, int sample) throws Exception {
        Object[] pieces = (Object[]) field(plan, "pieces");
        int[][] links = (int[][]) field(plan, "links");
        int[] apertures = (int[]) field(plan, "openings");
        int baseX = get(plan, "x"), baseY = get(plan, "y"), baseZ = get(plan, "z");
        int minX = get(plan, "minX"), minZ = get(plan, "minZ"), maxX = get(plan, "maxX"), maxZ = get(plan, "maxZ");
        int lo = 52, hi = 0, covered = 0, columns = 0, stairs = 0, rooms = 0, branches = 0, turns = 0, edges = 0;
        int nativeChanges = 0, wetChanges = 0, lostWater = 0, authored = 0;
        java.util.Set<Integer> levels = new java.util.TreeSet<>();
        long signature = 1;
        Class<?> type = pieces[0].getClass();
        Method roof = method(type, "roof", int.class, int.class), floor = method(type, "floor", int.class);
        Method across = method(type, "across", int.class, int.class), along = method(type, "along", int.class, int.class);
        Method voxel = method(plan.getClass(), "voxel", int.class, int.class, int.class, int.class);
        Method material = method(plan.getClass(), "material", int.class);
        int[] ids = new int[17];
        ids[1] = 9;
        for (int i = 2; i < ids.length; i++) ids[i] = (Integer) material.invoke(null, i);
        for (int i = 0; i < pieces.length; i++) {
            Object piece = pieces[i];
            Object kind = field(piece, "kind");
            String name = kind.toString();
            int degree = 0;
            for (Object port : (Object[]) field(piece, "ports")) {
                if (port == null) continue;
                int side = get(port, "index");
                if ((apertures[i] & 1 << side) == 0) continue;
                int x = get(port, "x"), y = get(port, "y"), z = get(port, "z");
                for (int h = 1; h <= 3; h++) check(world.a(x, y + h, z) == 9, "native connector has three source-water blocks");
                if (links[i][side] >= 0) degree++;
            }
            if (degree >= 3) branches++;
            if (name.equals("TURN") || name.equals("ANTECHAMBER") || degree == 2 && links[i][1] < 0) turns++;
            if ((Boolean) method(kind.getClass(), "chamber").invoke(kind)) rooms++;
            if (i > 0) levels.add(get(piece, "y"));
            edges += degree;
            for (int x = get(piece, "minX"); x <= get(piece, "maxX"); x++) {
                for (int z = get(piece, "minZ"); z <= get(piece, "maxZ"); z++) {
                    int u = (Integer) across.invoke(piece, x, z), v = (Integer) along.invoke(piece, x, z);
                    int ceiling = (Integer) roof.invoke(piece, u, v), ground = (Integer) floor.invoke(piece, v);
                    int bottom = get(piece, "minY"), top = get(piece, "maxY");
                    lo = Math.min(lo, bottom);
                    hi = Math.max(hi, top);
                    if (i != 0) {
                        columns++;
                        if (world.a(x, ceiling + 1, z) != 0 && !wet(world.a(x, ceiling + 1, z))) covered++;
                    }
                    for (int y = bottom; y <= top; y++) {
                        int planned = (Integer) voxel.invoke(plan, x - baseX, y - baseY, z - baseZ, 0), cell = planned & 255;
                        if (cell == 0) continue;
                        int actual = world.a(x, y, z), meta = world.e(x, y, z);
                        authored++;
                        if (cell < ids.length && (actual != ids[cell] || meta != (planned >>> 8))) {
                            nativeChanges++;
                            if (cell == 1) {
                                wetChanges++;
                                if (!wet(actual)) lostWater++;
                            }
                        }
                        signature = signature * 31 + actual * 16 + meta;
                        if ((actual == 3044 || actual == 3045) && y == ground) {
                            int dir = get(piece, "direction");
                            boolean prevHigher = v > 0 && (Integer) floor.invoke(piece, v - 1) == y + 1;
                            boolean nextHigher = v + 1 < get(piece, "length") && (Integer) floor.invoke(piece, v + 1) == y + 1;
                            check(prevHigher || nextHigher, "native stair belongs to a real riser");
                            int uphill = prevHigher ? (dir + 2) & 3 : dir;
                            check(meta == new int[] {2,1,3,0}[uphill], "native stair high half faces uphill");
                            stairs++;
                        }
                    }
                }
            }
        }
        check(stairs > 0 && covered * 100 >= columns * 90,
                "native stairs and geological containment: stairs=" + stairs + " roof=" + covered + "/" + columns);
        check(nativeChanges * 100 <= authored && lostWater <= 16,
                "native population preserves the authored volume: " + nativeChanges + "/" + authored
                        + ", water=" + wetChanges + ", lost=" + lostWater);
        int[] start = site.entrance(), boss = site.arenaCenter();
        check(firstTangleweed(world, plan) != null, "native interior contains sheltered Tangleweed");
        check(swimmable(world, start, boss, null, plan), "actually generated water route is navigable");
        for (Object piece : pieces) {
            int dir = get(piece, "direction"), v = get(piece, "length") / 2;
            int[] center = {get(piece, "x") + new int[] {0,-1,0,1}[dir] * v,
                    (Integer) floor.invoke(piece, v) + 1, get(piece, "z") + new int[] {1,0,-1,0}[dir] * v};
            check(swimmable(world, start, center, null, plan),
                    "native furnished route reaches " + field(piece, "kind") + " " + Arrays.toString(center));
        }
        check(opaqueBetween(world, start, boss), "early view has a physical masonry interruption from "
                + Arrays.toString(start) + " to " + Arrays.toString(boss));
        System.out.printf("Layout %d | %d pieces | %d chambers | %d junctions | %d turning pieces | %d loops | floors %s | %d transitions | %d swim blocks | cover %d/%d | %d stairs | arena %s | population changed %d/%d voxels (%d water)%n",
                sample, pieces.length, rooms, branches, turns, edges / 2 - pieces.length + 1, levels,
                get(plan, "transitions"), get(plan, "swimDistance"), covered, columns, stairs, Arrays.toString(boss),
                nativeChanges, authored, wetChanges);
        if (previews != null) {
            drawProcedural(world, previews, sample, pieces, links, minX, minZ, maxX, maxZ, lo, hi, start);
            if (sample == 0) approachViews(world, site, plan, previews, "sample-0");
        }
        return signature;
    }

    static int[] firstTangleweed(xd world, Object plan) throws Exception {
        int weed = zed.tekkitoverhaul.exploration.abyssal.MarineType.valueOf("TANGLEWEED").block().bO;
        for (int x = get(plan, "minX"); x <= get(plan, "maxX"); x++) {
            for (int z = get(plan, "minZ"); z <= get(plan, "maxZ"); z++) {
                if (!world.z().a(x >> 4, z >> 4)) continue;
                for (int y = 11; y < 52; y++) if (world.a(x, y, z) == weed) return new int[] {x, y, z};
            }
        }
        return null;
    }

    private static void approachViews(xd world, Site site, Object plan, File previews, String prefix) throws Exception {
        int[] start = site.entrance();
        int dir = get(((Object[]) field(plan, "pieces"))[0], "direction");
        int dx = new int[] {0,-1,0,1}[dir], dz = new int[] {1,0,-1,0}[dir];
        AbyssalSceneSnapshot.write(world::d, new File(previews, prefix + "-portal.zvox"),
                new int[] {start[0] - 5 * dx, start[1] + 4, start[2] - 5 * dz},
                new int[] {start[0] + 4 * dx, start[1] + 1, start[2] + 4 * dz});
        AbyssalSceneSnapshot.write(world::d, new File(previews, prefix + "-stair.zvox"),
                new int[] {start[0] + 2 * dx, start[1] + 2, start[2] + 2 * dz},
                new int[] {start[0] + 11 * dx, start[1] - 4, start[2] + 11 * dz});
    }

    private static final Color[] LEVEL_COLORS = {new Color(59,130,156), new Color(98,157,123),
            new Color(153,124,176), new Color(172,142,91), new Color(164,100,111)};

    private static boolean opaqueBetween(xd world, int[] from, int[] to) {
        int steps = 8 * (Math.abs(to[0] - from[0]) + Math.abs(to[1] - from[1]) + Math.abs(to[2] - from[2]));
        for (int i = 1; i < steps; i++) {
            double t = i / (double) steps;
            int x = (int) Math.floor(from[0] + .5 + (to[0] - from[0]) * t);
            int y = (int) Math.floor(from[1] + 1.5 + (to[1] - from[1]) * t);
            int z = (int) Math.floor(from[2] + .5 + (to[2] - from[2]) * t);
            int block = world.a(x, y, z);
            if (block == 3036 || block == 3037 || block == 3048 || block == 3049) return true;
        }
        return false;
    }

    private static void drawProcedural(xd world, File previews, int sample, Object[] pieces, int[][] links,
            int minX, int minZ, int maxX, int maxZ, int lo, int hi, int[] entrance) throws Exception {
        check(previews.isDirectory() || previews.mkdirs(), "preview directory");
        int scale = 7, margin = 25, width = (maxX - minX + 1) * scale, height = (maxZ - minZ + 1) * scale;
        BufferedImage plan = new BufferedImage(width + 2 * margin, height + 3 * margin, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = plan.createGraphics();
        graphics.setColor(new Color(20, 31, 41));
        graphics.fillRect(0, 0, plan.getWidth(), plan.getHeight());
        graphics.setColor(Color.WHITE);
        graphics.drawString("Observatory " + (sample + 1) + "   Entrance " + Arrays.toString(entrance)
                + "   North is up", margin, 17);
        int[] centerX = new int[pieces.length], centerZ = new int[pieces.length];
        for (int i = 0; i < pieces.length; i++) {
            Object p = pieces[i];
            int x = margin + (get(p, "minX") - minX) * scale, z = margin + (get(p, "minZ") - minZ) * scale;
            int w = (get(p, "maxX") - get(p, "minX") + 1) * scale, d = (get(p, "maxZ") - get(p, "minZ") + 1) * scale;
            centerX[i] = x + w / 2;
            centerZ[i] = z + d / 2;
            graphics.setColor(LEVEL_COLORS[Math.min(LEVEL_COLORS.length - 1, (get(p, "y") - lo) / 3)]);
            graphics.fillRect(x, z, w, d);
            graphics.setColor(new Color(231, 239, 228));
            graphics.drawRect(x, z, w, d);
        }
        graphics.setStroke(new java.awt.BasicStroke(2));
        graphics.setColor(new Color(239, 235, 200));
        for (int i = 0; i < pieces.length; i++) for (int j : links[i]) if (j > i)
            graphics.drawLine(centerX[i], centerZ[i], centerX[j], centerZ[j]);
        for (int i = 0; i < pieces.length; i++) {
            String name = field(pieces[i], "kind").toString();
            String label = name.substring(0, Math.min(5, name.length())) + " " + get(pieces[i], "y");
            int x = centerX[i] - graphics.getFontMetrics().stringWidth(label) / 2, z = centerZ[i];
            graphics.setColor(new Color(20, 31, 41));
            graphics.fillRect(x - 3, z - 11, graphics.getFontMetrics().stringWidth(label) + 6, 15);
            graphics.setColor(Color.WHITE);
            graphics.drawString(label, x, z);
        }
        graphics.drawString("Piece labels show the floor Y at the entry face. Lines show open connectors.", margin, height + 2 * margin);
        graphics.dispose();
        ImageIO.write(plan, "png", new File(previews, "procedural-" + (sample + 1) + "-graph.png"));

        int roof = Math.max(hi + 4, entrance[1] + 7);
        section(world, previews, sample, true, entrance[2], minX, maxX, lo, roof);
        section(world, previews, sample, false, entrance[0], minZ, maxZ, lo, roof);
    }

    private static void section(xd world, File previews, int sample, boolean alongX, int fixed,
                                int min, int max, int lo, int roof) throws Exception {
        int scale = 7, margin = 25, width = Math.max(410, (max - min + 1) * scale + margin * 2);
        int height = (roof - lo + 1) * scale + margin * 3;
        String coordinate = (alongX ? "Z " : "X ") + fixed;
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.setColor(new Color(20, 31, 41));
        g.fillRect(0, 0, width, height);
        for (int k = min; k <= max; k++) for (int y = lo; y <= roof; y++) {
            int block = alongX ? world.a(k, y, fixed) : world.a(fixed, y, k);
            int tint = wet(block) ? 0x377997 : architecture(block) ? 0xb2a491
                    : block == 0 ? 0x243746 : 0x475650;
            if (block == 3044 || block == 3045) tint = 0xd2b374;
            if (block == 3038) tint = 0xe6e4b2;
            g.setColor(new Color(tint));
            g.fillRect(margin + (k - min) * scale, margin + (roof - y) * scale, scale, scale);
        }
        g.setColor(Color.WHITE);
        g.drawString("Observatory " + (sample + 1) + "   Native section at " + coordinate, margin, 17);
        for (int y = lo; y <= roof; y++) if (y % 5 == 0)
            g.drawString(Integer.toString(y), 5, margin + (roof - y) * scale + 6);
        g.drawString("Blue water   Tan masonry   Gold stairs   Grey geology   Pale lamps", margin, height - 20);
        g.dispose();
        ImageIO.write(image, "png", new File(previews, "procedural-" + (sample + 1) + "-section-"
                + coordinate.replace(" ", "").toLowerCase(Locale.ROOT) + ".png"));
    }

    static Object field(Object object, String name) throws Exception {
        Field field = typeWithField(object.getClass(), name).getDeclaredField(name);
        field.setAccessible(true);
        return field.get(object);
    }

    private static int[] point(Object object, String name) throws Exception {
        return (int[]) method(object.getClass(), name).invoke(object);
    }

    private static void verifyBurial(xd world, Site site, Object plan, int floor, File previews, int index) throws Exception {
        Method position = method(plan.getClass(), "position", int.class, int.class, int.class);
        Method roof = method(plan.getClass(), "coverRoof", int.class, int.class);
        int width = get(plan, "width"), length = get(plan, "length");
        BufferedImage top = new BufferedImage(2 * width + 1, length + 6, BufferedImage.TYPE_INT_RGB);
        BufferedImage interior = new BufferedImage(top.getWidth(), top.getHeight(), BufferedImage.TYPE_INT_RGB);
        BufferedImage section = new BufferedImage(length + 6, 54, BufferedImage.TYPE_INT_RGB);
        int covered = 0, qualifying = 0, lamps = 0, details = 0;
        for (int v = -5; v <= length; v++) for (int u = -width; u <= width; u++) {
            int[] at = (int[]) position.invoke(plan, u, 0, v);
            int tx = at[0], tz = at[2], surface = 52;
            while (surface > floor && (wet(world.a(tx, surface, tz)) || world.a(tx, surface, tz) == 0)) surface--;
            int cover = (Integer) roof.invoke(plan, u, v);
            int exposed = world.a(tx, surface,tz);
            top.setRGB(u+width,v+5,color(exposed));
            interior.setRGB(u+width,v+5,color(world.a(tx,floor+3,tz)));
            if (cover >= 0) {
                qualifying++;
                if (surface >= floor + cover + 3 && !architecture(exposed)) covered++;
            }
            for (int y = floor - 1; y <= Math.min(53, floor + (site.revision() >= 5 ? 32 : 30)); y++) {
                int block = world.a(tx,y,tz);
                if (block == 3038 && y <= floor + 12) lamps++;
                if (block >= 3044 && block <= 3051) details++;
                if (u == 0) section.setRGB(v+5,53-y,color(block));
            }
        }
        check(qualifying > 500 && covered >= qualifying * 0.8, "native natural roof cover " + covered + "/" + qualifying);
        check(lamps >= 6 && details >= 24, "native contextual lamps and architectural blocks " + lamps + "/" + details);
        Field frozen = Site.class.getDeclaredField("plan");
        frozen.setAccessible(true);
        Object portal = frozen.get(site);
        int sill = get(portal, "sill");
        int[] mouth = (int[]) position.invoke(plan, 0, 0, -2);
        mouth[1] = floor + sill + 1;
        int profile = site.revision() == 5 ? get(portal, "profile") : -1;
        String entrance = profile < 0 ? (flag(portal, "recessed") ? "recessed" : "terraced")
                : new String[] {"frames", "cleft", "terrace"}[profile];
        System.out.printf("Portal %s approach=%d,%d,%d%n", entrance, mouth[0], mouth[1], mouth[2]);
        int jamb = profile < 0 ? get(portal, "jamb") : profile == 0 ? 4 : profile == 1 ? 3 : 5;
        for (int u = 1 - jamb; u < jamb; u++) {
            int[] opening = (int[]) position.invoke(portal, u, 1, 0);
            for (int rise = 0; rise < 4; rise++)
                check(wet(world.a(opening[0], opening[1] + sill + rise, opening[2])), "clear portal aperture");
        }
        if (profile >= 0) verifyRib(world, portal, position, sill);
        int[] center = site.arenaCenter();
        check(wet(world.a(mouth[0],mouth[1],mouth[2])), "flooded entrance shaft");
        check(swimmable(world, mouth, center, null, null), "native entrance to chamber");
        check(swimmable(world, mouth, center, site.arenaEntry(false), null), "native alternative path around blocked inner approach");
        check(previews.isDirectory() || previews.mkdirs(), "preview directory");
        scene(world, position, portal, previews, index, "arrival", 8, sill+5, -17, 0, sill+3, 1);
        scene(world, position, portal, previews, index, "portal", 1, sill+3, -8, 0, sill+3, 4);
        scene(world, position, portal, previews, index, "threshold", 0, sill+2, site.revision() == 5 ? 1 : -2,
                0, sill-1, 8);
        if (index == 0) {
            scene(world, position, portal, previews, index, "descent", 0, 6, 10, 0, 4, 20);
            scene(world, position, portal, previews, index, "cistern", 2, 5, 22, -4, 2, 30);
            scene(world, position, portal, previews, index, "vault", 3, 4, length-15, 0, 5, length+1);
        }
        writeMap(top, previews, "buried-" + index + "-seabed");
        writeMap(interior, previews, "buried-" + index + "-interior");
        writeMap(section, previews, "buried-" + index + "-section");
        BufferedImage front = new BufferedImage(17, 17, BufferedImage.TYPE_INT_RGB);
        BufferedImage threshold = new BufferedImage(17, 17, BufferedImage.TYPE_INT_RGB);
        for (int u = -8; u <= 8; u++) for (int rise = -5; rise <= 11; rise++) {
            int[] face = (int[]) position.invoke(plan, u, 0, 0);
            int[] inside = (int[]) position.invoke(plan, u, 0, 3);
            int height = floor + sill + rise;
            front.setRGB(u + 8, 11 - rise, color(world.a(face[0], height, face[2])));
            threshold.setRGB(u + 8, 11 - rise, color(world.a(inside[0], height, inside[2])));
        }
        writeMap(front, previews, "buried-" + index + "-portal-front");
        writeMap(threshold, previews, "buried-" + index + "-vestibule-section");
        exterior(world, position, plan, floor + sill, 8, 10,
                new File(previews, "buried-" + index + "-portal-isometric.png"));
        BufferedImage arena = new BufferedImage(21, 13, BufferedImage.TYPE_INT_RGB);
        for (int u = -10; u <= 10; u++) for (int h = -1; h <= 11; h++) {
            int[] at = (int[]) position.invoke(plan, u, 0, length - 9);
            arena.setRGB(u + 10, 11 - h, color(world.a(at[0], floor + h, at[2])));
        }
        writeMap(arena, previews, "buried-" + index + "-arena-section");
        diverView(world, position, plan, floor, sill + 2, -5, 1, length, previews, index, "approach");
        diverView(world, position, plan, floor, sill + 2, 3, -1, length, previews, index, "threshold");
        if (index == 0) {
            diverView(world, position, plan, floor, 7, 7, 1, length, previews, index, "gallery");
            diverView(world, position, plan, floor, 5, 20, 1, length, previews, index, "hall");
            diverView(world, position, plan, floor, 4, length - 15, 1, length, previews, index, "chamber");
        }
        System.out.printf("PASS native burial %d/%d covered, %d lamps, %d details%n",
                covered, qualifying, lamps, details);
    }

    private static void verifyRib(xd world, Object plan, Method position, int sill) throws Exception {
        int span = 21, levels = 16;
        int[][] blocks = new int[span][levels];
        boolean[][] supported = new boolean[span][levels];
        ArrayDeque<int[]> route = new ArrayDeque<>();
        for (int u = 0; u < span; u++) for (int h = 0; h < levels; h++) {
            int[] at = (int[]) position.invoke(plan, u - span / 2, sill + h - 4, 0);
            blocks[u][h] = world.a(at[0], at[1], at[2]);
            if (h == 0 && blocks[u][h] != 0 && !wet(blocks[u][h])) {
                supported[u][h] = true;
                route.add(new int[] {u,h});
            }
        }
        int[][] step = {{1,0},{-1,0},{0,1},{0,-1}};
        while (!route.isEmpty()) {
            int[] cell = route.removeFirst();
            for (int[] delta : step) {
                int u = cell[0] + delta[0], h = cell[1] + delta[1];
                if (u < 0 || u >= span || h < 0 || h >= levels || supported[u][h]
                        || blocks[u][h] == 0 || wet(blocks[u][h])) continue;
                supported[u][h] = true;
                route.add(new int[] {u,h});
            }
        }
        int courses = 0;
        for (int u = 0; u < span; u++) for (int h = 0; h < levels; h++) if (blocks[u][h] == 3049) {
            check(supported[u][h], "stepped portal frieze shares a face-connected course with its footing");
            courses++;
        }
        check(courses >= 5, "native portal has a continuous frieze");
    }

    private static void scene(xd world, Method position, Object plan, File previews, int index, String name,
                              int u, int h, int v, int focusU, int focusH, int focusV) throws Exception {
        int[] camera = (int[]) position.invoke(plan, u, h, v);
        int[] target = (int[]) position.invoke(plan, focusU, focusH, focusV);
        AbyssalSceneSnapshot.write(world::d, new File(previews, "site-" + index + "-" + name + ".zvox"), camera, target);
    }

    /** Bounded perspective diagnostic using generated block IDs, with a fixed water attenuation. */
    private static void diverView(xd world, Method position, Object plan, int floor, int cameraY, int cameraV,
                                  int direction, int length, File previews, int index, String name) throws Exception {
        int minV = Math.max(-5, cameraV - (direction < 0 ? 16 : 0));
        int maxV = Math.min(length, cameraV + (direction > 0 ? 24 : 0));
        int[][][] blocks = new int[maxV - minV + 1][21][31];
        for (int v = minV; v <= maxV; v++) for (int u = -10; u <= 10; u++) {
            int[] at = (int[]) position.invoke(plan, u, 0, v);
            for (int h = 0; h <= 30; h++)
                blocks[v - minV][u + 10][h] = world.a(at[0], floor + h, at[2]);
        }
        BufferedImage image = new BufferedImage(240, 150, BufferedImage.TYPE_INT_RGB);
        int waterColor = 0x173843;
        for (int row = 0; row < image.getHeight(); row++) for (int col = 0; col < image.getWidth(); col++) {
            double dx = direction * (col - 119.5) / 174;
            double dy = (74.5 - row) / 174;
            int pixel = waterColor;
            for (double distance = 0.25; distance <= 24; distance += 0.25) {
                int v = (int) Math.floor(cameraV + 0.5 + direction * distance);
                int u = (int) Math.floor(0.5 + dx * distance);
                int h = (int) Math.floor(cameraY + 0.5 + dy * distance);
                if (v < minV || v > maxV || u < -10 || u > 10 || h < 0 || h > 30) break;
                int id = blocks[v - minV][u + 10][h];
                if (id == 0 || wet(id)) continue;
                int surface = color(id);
                double amount = 1 / (1 + distance * 0.09);
                int r = (int) ((surface >> 16) * amount + (waterColor >> 16) * (1 - amount));
                int g = (int) ((surface >> 8 & 255) * amount + (waterColor >> 8 & 255) * (1 - amount));
                int b = (int) ((surface & 255) * amount + (waterColor & 255) * (1 - amount));
                pixel = r << 16 | g << 8 | b;
                break;
            }
            image.setRGB(col, row, pixel);
        }
        ImageIO.write(image, "png", new File(previews, "buried-" + index + "-" + name + "-perspective.png"));
    }

    private static void writeMap(BufferedImage map, File target, String name) throws Exception {
        BufferedImage enlarged = new BufferedImage(map.getWidth()*6, map.getHeight()*6, BufferedImage.TYPE_INT_RGB);
        java.awt.Graphics2D graphics = enlarged.createGraphics();
        graphics.drawImage(map, 0, 0, enlarged.getWidth(), enlarged.getHeight(), null);
        graphics.dispose();
        ImageIO.write(enlarged, "png", new File(target, name + ".png"));
    }

    private static boolean swimmable(xd world, int[] start, int[] goal, int[] blocked, Object plan) throws Exception {
        ArrayDeque<int[]> frontier = new ArrayDeque<>();
        java.util.Set<String> seen = new java.util.HashSet<>();
        Method voxel = plan == null ? null : method(plan.getClass(), "voxel", int.class, int.class, int.class, int.class);
        int originX = plan == null ? 0 : get(plan, "x"), originY = plan == null ? 0 : get(plan, "y"),
                originZ = plan == null ? 0 : get(plan, "z");
        frontier.add(start);
        int[][] moves = {{1,0,0},{-1,0,0},{0,1,0},{0,-1,0},{0,0,1},{0,0,-1}};
        while (!frontier.isEmpty()) {
            int[] p = frontier.remove();
            if (Arrays.equals(p, goal)) return true;
            for (int[] d : moves) {
                int x=p[0]+d[0], y=p[1]+d[1], z=p[2]+d[2];
                if (Math.abs(x-start[0]) > 66 || Math.abs(z-start[2]) > 66 || y < 11 || y > 53) continue;
                if (blocked != null && Math.abs(x-blocked[0]) <= 2 && Math.abs(z-blocked[2]) <= 2) continue;
                if (voxel != null && (((Integer) voxel.invoke(plan, x - originX, y - originY, z - originZ, 0) & 255) != 1
                        || ((Integer) voxel.invoke(plan, x - originX, y + 1 - originY, z - originZ, 0) & 255) != 1))
                    continue;
                if (!world.z().a(x >> 4,z >> 4) || !wet(world.a(x,y,z)) || !wet(world.a(x,y+1,z))) continue;
                if (seen.add(x + "/" + y + "/" + z)) frontier.add(new int[] {x,y,z});
            }
        }
        return false;
    }

    private static boolean architecture(int block) { return block >= 3036 && block <= 3038 || block >= 3044 && block <= 3051; }
    private static int color(int block) {
        return wet(block) ? 0x17586e : block == 3038 ? 0xb5cda2 : architecture(block) ? 0x88978d
                : block == 0 ? 0x12222a : 0x46534b;
    }

    private static void verifyArchitecture(xd world, Site site, Object plan, int floor, File previews, int index) throws Exception {
        Method position = method(plan.getClass(), "position", int.class, int.class, int.class);
        int[] entrance = (int[]) position.invoke(plan, 0, 2, -2);
        int[] center = site.arenaCenter();
        entrance[1] += floor;
        int[] gate = site.arenaEntry(false);
        check(previews.isDirectory() || previews.mkdirs(), "preview directory");
        int half = get(plan, "width");
        int length = get(plan, "length");
        BufferedImage layout = new BufferedImage((half * 2 + 1) * 5, (length + 6) * 5, BufferedImage.TYPE_INT_RGB);
        BufferedImage section = new BufferedImage((length + 6) * 5, 20 * 5, BufferedImage.TYPE_INT_RGB);
        for (int v = -5; v <= length; v++) {
            for (int u = -half; u <= half; u++) {
                int[] p = (int[]) position.invoke(plan, u, 0, v);
                tile(layout, (half + u) * 5, (v + 5) * 5, world.a(p[0], floor + 2, p[2]));
            }
            int[] p = (int[]) position.invoke(plan, 0, 0, v);
            for (int h = -7; h <= 12; h++) tile(section, (v + 5) * 5, (12 - h) * 5, world.a(p[0], floor + h, p[2]));
        }
        ImageIO.write(layout, "png", new File(previews, "site-" + index + "-plan.png"));
        ImageIO.write(section, "png", new File(previews, "site-" + index + "-section.png"));
        BufferedImage arena = new BufferedImage(105, 100, BufferedImage.TYPE_INT_RGB);
        for (int u = -10; u <= 10; u++) {
            int[] p = (int[]) position.invoke(plan, u, 0, length - 9);
            for (int h = -7; h <= 12; h++) tile(arena, (u + 10) * 5, (12 - h) * 5, world.a(p[0], floor + h, p[2]));
        }
        ImageIO.write(arena, "png", new File(previews, "site-" + index + "-arena-section.png"));
        exterior(world, position, plan, floor, half, length, new File(previews, "site-" + index + "-exterior.png"));
        if (!traversable(world, plan, entrance, center, null)) {
            for (int h = 1; h <= 6; h++) {
                StringBuilder row = new StringBuilder();
                for (int v = -5; v <= length; v++) {
                    int[] p = (int[]) position.invoke(plan, 0, h, v);
                    row.append(wet(world.a(p[0], p[1] + floor, p[2])) ? '.' : '#');
                }
                System.out.println("Centerline y+" + h + ": " + row);
            }
            throw new AssertionError("native water route from entrance to future arena");
        }
        check(traversable(world, plan, entrance, center, gate), "side annex routes around sealed main arena gate");
    }

    private static void exterior(xd world, Method position, Object plan, int floor, int half, int length, File output)
            throws Exception {
        BufferedImage image = new BufferedImage(610, 320, BufferedImage.TYPE_INT_RGB);
        java.awt.Graphics2D draw = image.createGraphics();
        draw.setColor(new java.awt.Color(16, 35, 44));
        draw.fillRect(0, 0, image.getWidth(), image.getHeight());
        for (int depth = half + length; depth >= -half - 5; depth--) {
            for (int v = length; v >= -5; v--) {
                int u = depth - v;
                if (u < -half || u > half) continue;
                int[] p = (int[]) position.invoke(plan, u, 0, v);
                for (int h = -7; h <= 11; h++) {
                    int id = world.a(p[0], floor + h, p[2]);
                    if (id == 0 || wet(id)) continue;
                    int x = 435 + (u - v) * 5, y = 222 - depth * 2 - h * 5;
                    int color = id == 3049 ? 0x929681 : id == 3047 ? 0x687c79 : id == 3048 ? 0x87908c
                            : id == 3037 || id == 3045 ? 0x555d52 : color(id);
                    draw.setColor(new java.awt.Color(color).darker());
                    draw.fillPolygon(new int[] {x - 5, x, x, x - 5}, new int[] {y, y + 2, y + 7, y + 5}, 4);
                    draw.setColor(new java.awt.Color(color));
                    draw.fillPolygon(new int[] {x, x + 5, x + 5, x}, new int[] {y + 2, y, y + 5, y + 7}, 4);
                    draw.setColor(new java.awt.Color(color).brighter());
                    draw.fillPolygon(new int[] {x - 5, x, x + 5, x}, new int[] {y, y - 2, y, y + 2}, 4);
                }
            }
        }
        draw.dispose();
        ImageIO.write(image, "png", output);
    }

    private static boolean traversable(xd world, Object plan, int[] from, int[] to, int[] gate) throws Exception {
        int minX = get(plan, "minX"), maxX = get(plan, "maxX");
        int minZ = get(plan, "minZ"), maxZ = get(plan, "maxZ");
        int width = maxX - minX + 1, depth = maxZ - minZ + 1;
        int bottom = from[1] - 1;
        boolean[] seen = new boolean[width * depth * 6];
        ArrayDeque<int[]> open = new ArrayDeque<>();
        open.add(from);
        int[][] directions = {{1,0,0}, {-1,0,0}, {0,0,1}, {0,0,-1}, {0,1,0}, {0,-1,0}};
        int rotation = get(plan, "rotation");
        while (!open.isEmpty()) {
            int[] p = open.removeFirst();
            if (Arrays.equals(p, to)) return true;
            for (int[] d : directions) {
                int x = p[0] + d[0], y = p[1] + d[1], z = p[2] + d[2];
                if (x < minX || x > maxX || z < minZ || z > maxZ || y < bottom || y >= bottom + 6) continue;
                if (gate != null && ((rotation & 1) == 0 ? z == gate[2] && Math.abs(x - gate[0]) <= 3
                        : x == gate[0] && Math.abs(z - gate[2]) <= 3)) continue;
                int i = x - minX + (z - minZ + (y - bottom) * depth) * width;
                if (seen[i] || !wet(world.a(x, y, z)) || !wet(world.a(x, y + 1, z))) continue;
                seen[i] = true;
                open.addLast(new int[] {x,y,z});
            }
        }
        return false;
    }

    private static void verifyRuinOccupation(xd world, Site site, ObservatoryFurnishingProbe.Sample furniture,
                                             boolean looted) {
        long identity = site.identity();
        int revision = site.revision();
        String population = site.status();
        TerritorialActivityService territory = new TerritorialActivityService();
        WorldProvenance provenance = new WorldProvenance();
        SettlementRecognition settlements = new SettlementRecognition(territory, provenance);
        territory.bind(world);
        provenance.register();
        provenance.bind(world);
        settlements.register();
        settlements.bind(world);
        ObservatoryFurnishingProbe.At engine = null;
        for (ObservatoryFurnishingProbe.At at : furniture.cells) {
            if (at.kind == ObservatoryFurnishingProbe.Kind.ENGINE && world.b(at.x, at.y, at.z) instanceof buildcraft.energy.TileEngine) {
                engine = at;
                break;
            }
        }
        check(engine != null, "occupation control includes an original engine");
        int x = engine.x, y = engine.y, z = engine.z;
        check(settlements.snapshot(world, x, y, z).siteCount == 0, "native untouched or looted ruin has no settlement");
        yw observer = NaturalSpawnProbe.join(world);
        observer.c(x + 1.5, y, z + .5, 0, 0);
        provenance.bindPlayer(observer);
        for (int tick = 0; tick < 140; tick++) {
            territory.tick(observer, false);
            settlements.tick(observer, false);
        }
        check(settlements.snapshot(world, x, y, z).siteCount == 0, "brief visit does not confer settlement status");
        buildcraft.energy.TileEngine nativeEngine = (buildcraft.energy.TileEngine) world.b(x, y, z);
        dd container = new buildcraft.energy.ContainerEngine(observer.ap, nativeEngine);
        // Use the successful callback contract with the native linked container and a headless observer.
        ZTOAgent.observeSiteUse(true, world, observer, x, y, z, world.a(x, y, z), observer.aq, container, null, null);
        for (int tick = 0; tick < 4800; tick++) {
            territory.tick(observer, false);
            settlements.tick(observer, false);
        }
        SettlementRecognition.Snapshot original = settlements.snapshot(world, x, y, z);
        check(original.siteCount == 0 && territory.snapshot(world, observer).presence >= 4
                        && provenance.snapshot(world, x, y, z).sections == 0,
                "sustained occupation and one native utility still require corroborating construction: " + original.reason);
        if (looted) {
            int[] entry = site.arenaEntry(false);
            int roomX = entry[0] - 2, roomZ = entry[2] - 2, feet = entry[1] + 1;
            SettlementProbe.buildOccupiedFixtureRoom(world, observer, roomX, feet, roomZ);
            for (int tick = 0; tick < 2400; tick++) {
                observer.c(roomX + 1.5 + tick / 20 % 3, feet, roomZ + 1.5 + tick / 60 % 3, 0, 0);
                territory.tick(observer, false);
                settlements.tick(observer, false);
            }
            SettlementRecognition.Snapshot room = settlements.snapshot(world, roomX + 2, feet, roomZ + 2);
            check(room.id > 0 && room.confidence.startsWith("Observed"),
                    "occupied construction inside a repurposed site receives independent identity: " + room.reason);
            int[] shrine = site.shrineChest();
            check(world.a(shrine[0], shrine[1], shrine[2]) != 54, "rebuilding the entrance cannot regenerate the shrine chest");
            CustodianProbe.terminal(world, site);
        }
        check(site.identity() == identity && site.revision() == revision && site.ready(world)
                && site.status().equals(population), "settlement observations preserve Observatory stamps and finite patrols");
        settlements.bind(null);
        provenance.bind(null);
        territory.bind(null);
        world.d.remove(observer);
        System.out.println("PASS Observatory occupation " + (looted ? "after defeat, plunder and refurbishment" : "with intact stamps and machinery"));
    }

    private static void verifyActors(xd world, Site site, int x, int y, int z) {
        yw player = NaturalSpawnProbe.join(world);
        int[] center = site.arenaCenter();
        player.c(center[0] + 0.5, center[1] + 1, center[2] + 0.5, 0, 0);
        int lastAdmission = -160, previous = 0;
        for (int attempt = 0; attempt < 90; attempt++) {
            int[] at = attempt % 3 == 0 ? site.arenaEntry(false) : attempt % 3 == 1 ? site.home(2) : center;
            player.c(at[0] + 0.5, at[1] + 1, at[2] + 0.5, attempt % 2 == 0 ? 0 : 180, 0);
            int tick = attempt * 20;
            world.a(tick);
            GuardianEncounters.tick(world, player);
            int now = world.b(EntityAbyssalEnderkin.class);
            if (now != previous) {
                check(now == previous + 1 && tick - lastAdmission >= 160, "finite admission pacing");
                lastAdmission = tick;
                previous = now;
            }
        }
        int admitted = world.b(EntityAbyssalEnderkin.class);
        check(world.b(EntityAbyssalGuardian.class) == 0, "revised site admits only Enderkin");
        check(admitted >= 2 && admitted <= site.count(), "bounded local admission: " + admitted);
        EntityAbyssalEnderkin killed = null;
        for (Object entry : world.b) {
            if (!(entry instanceof EntityAbyssalEnderkin)) continue;
            EntityAbyssalEnderkin actor = (EntityAbyssalEnderkin) entry;
            if (actor.siteIdentity() == site.identity()) {
                killed = actor;
                break;
            }
        }
        check(killed != null && killed.siteIdentity() == site.identity() && killed.bb() == 12, "registered site actor health and identity");
        String before = site.status();
        killed.a(md.a(player), 100);
        check(!site.status().equals(before) && site.status().contains("1 dead"), "native death recorded immediately");
        for (int attempt = 0; attempt < 90; attempt++) {
            world.a(attempt * 20L);
            GuardianEncounters.tick(world, player);
        }
        check(world.b(EntityAbyssalEnderkin.class) <= admitted, "death consumed slot after revisits");
        player.c(x + 500, y + 10, z + 500, 0, 0);
        System.out.println("Local finite population: " + site.status());
    }

    private static void verifyLocalPatrol(xd world, Site site, int minX, int minZ, int maxX, int maxZ) {
        world.a(new uh(0, 64, 0));
        int[] unloaded = null;
        for (int cz = minZ; cz <= maxZ && unloaded == null; cz++) for (int cx = minX; cx <= maxX; cx++) {
            if (!world.z().a(cx, cz)) continue;
            ((ko) world.z()).d(cx, cz);
            world.z().a();
            if (!site.ready(world)) {
                unloaded = new int[] {cx, cz};
                break;
            }
            world.d(cx, cz);
        }
        check(unloaded != null, "a distant site slice is missing from the loaded footprint");
        yw visitor = NaturalSpawnProbe.join(world);
        for (int tick = 0; tick < 1200 && world.b(EntityAbyssalEnderkin.class) == 0; tick += 20) {
            int[] station = site.home(tick / 20 % site.count());
            if (!site.patrolReady(world, tick / 20 % site.count())) continue;
            visitor.c(station[0] + 0.5, station[1] + 0.5, station[2] + 0.5, tick / 20 % 8 * 45, 0);
            world.a((long) tick);
            GuardianEncounters.tick(world, visitor);
        }
        check(world.b(EntityAbyssalEnderkin.class) == 1 && world.b(EntityAbyssalCustodian.class) == 0
                        && !world.z().a(unloaded[0], unloaded[1]),
                "local patrol admits without loading a missing slice or admitting the Custodian");
        System.out.println("PASS finite local patrol with unloaded wing and no legitimate Custodian admission");
    }

    private static void load(xd world, int minX, int maxX, int minZ, int maxZ, boolean reverse) {
        for (int z = minZ - 1; z <= maxZ + 1; z++) for (int x = minX - 1; x <= maxX + 1; x++)
            world.d(reverse ? minX + maxX - x : x, reverse ? minZ + maxZ - z : z);
    }

    private static boolean wet(int block) { return block == 8 || block == 9; }

    private static void tile(BufferedImage image, int x, int y, int block) {
        int color = wet(block) ? 0x1c657c : block == 0 ? 0x101a22
                : block == 3036 ? 0x777c6f : block == 3037 ? 0x515747 : block == 3038 ? 0xbbdbb8 : 0x30343b;
        for (int dz = 0; dz < 5; dz++) for (int dx = 0; dx < 5; dx++) image.setRGB(x + dx, y + dz, color);
    }

    private static xd world(File root, String name, long seed) throws Exception { return world(root, name, seed, 0); }

    private static xd world(File root, String name, long seed, int gameType) throws Exception {
        // Model a new client session. The vanilla stronghold search walks the pooled array tail.
        for (Field field : ad.class.getDeclaredFields()) {
            field.setAccessible(true);
            if (field.getType() == int.class) field.setInt(null, 256);
            else if (List.class.isAssignableFrom(field.getType())) ((List<?>) field.get(null)).clear();
        }
        xd world = new xd(new aia(root, name, false), name, new fj(seed, gameType, true, false, vx.b)) {
            @Override public void a(nn entity, String sound, float volume, float pitch) {}
            @Override public void a(double x, double y, double z, String sound, float volume, float pitch) {}
        };
        world.q = 2;
        return world;
    }

    private static int get(Object object, String name) throws Exception {
        Field field = typeWithField(object.getClass(), name).getDeclaredField(name);
        field.setAccessible(true);
        return field.getInt(object);
    }

    private static boolean flag(Object object, String name) throws Exception {
        Field field = typeWithField(object.getClass(), name).getDeclaredField(name);
        field.setAccessible(true);
        return field.getBoolean(object);
    }

    private static Class<?> typeWithField(Class<?> type, String name) throws Exception {
        try { type.getDeclaredField(name); return type; }
        catch (NoSuchFieldException missing) {
            if (type.getSuperclass() == null) throw missing;
            return typeWithField(type.getSuperclass(), name);
        }
    }

    private static Method method(Class<?> owner, String name, Class<?>... types) throws Exception {
        try {
            Method method = owner.getDeclaredMethod(name, types);
            method.setAccessible(true);
            return method;
        } catch (NoSuchMethodException missing) {
            if (owner.getSuperclass() == null) throw missing;
            return method(owner.getSuperclass(), name, types);
        }
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
