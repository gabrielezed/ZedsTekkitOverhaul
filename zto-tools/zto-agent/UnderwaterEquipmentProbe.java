import cpw.mods.fml.client.FMLClientHandler;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.registry.FMLRegistry;
import buildcraft.core.DefaultProps;
import buildcraft.transport.pipes.PipeItemsDiamond;
import ic2.api.Direction;
import ic2.api.Items;
import ic2.common.EnergyNet;
import ic2.common.TileEntityCable;
import ic2.common.TileEntityGenerator;
import java.io.File;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.logging.Logger;
import net.minecraft.client.Minecraft;
import zed.tekkitoverhaul.config.ZtoConfigLoader;
import zed.tekkitoverhaul.distillation.DistillationRegistry;
import zed.tekkitoverhaul.agent.ZTOAgent;
import zed.tekkitoverhaul.exploration.abyssal.MarineType;
import zed.tekkitoverhaul.exploration.underwater.TileAirCompressor;
import zed.tekkitoverhaul.exploration.underwater.UnderwaterRegistry;

/** Production-obfuscated gameplay fixture. No window, input or OpenGL context is created. */
public final class UnderwaterEquipmentProbe {
    private static final int MASK = 22268, TANK = 22269, FLIPPERS = 22270, COMPRESSOR = 3031;
    private static final String OXYGEN = "ZTO_OxygenTicks", EU = "ZTO_CompressorEU";

    public static void main(String[] args) {
        try {
            run(new File(args[0]), args.length > 1 && "distillation".equals(args[1]));
            System.exit(0); // The native region I/O thread otherwise keeps the fixture alive.
        } catch (Throwable failure) {
            failure.printStackTrace();
            System.exit(1);
        }
    }

    static Fixture startFixture(File root, String name) throws Exception {
        Files.createDirectories(new File(root, "config").toPath());
        Field directory = Minecraft.class.getDeclaredField("aj");
        directory.setAccessible(true);
        directory.set(null, root);
        FMLClientHandler handler = FMLClientHandler.instance();
        Fixture world = new Fixture(root, name);
        FMLCommonHandler.instance().beginLoading(handler);
        FMLRegistry.registerRegistry(new ClientRegistry());
        Files.createFile(new File(root, name + "/.zto-disposable").toPath());
        HeadlessClient client = new HeadlessClient();
        client.F = root;
        client.f = world;
        client.p = new aaw(null, null) {
            @Override public int a(java.awt.image.BufferedImage image) { return 0; }
            @Override public int b(String path) { return 0; }
            @Override public int[] a(String path) { return new int[256 * 256]; }
        };
        Field clientField = FMLClientHandler.class.getDeclaredField("client");
        clientField.setAccessible(true);
        clientField.set(handler, client);
        Field mods = Loader.class.getDeclaredField("mods");
        mods.setAccessible(true);
        mods.set(Loader.instance(), new ArrayList<>());
        new mod_IC2().load();
        return world;
    }

    private static void run(File root, boolean distillation) throws Exception {
        Fixture world = startFixture(root, distillation ? "distillation" : "underwater");
        Minecraft client = ModLoader.getMinecraftInstance();
        ModLoader.registerTileEntity(TileEntityCable.class, "Cable");
        ModLoader.registerTileEntity(TileEntityGenerator.class, "Generator");
        BuildCraftCore.initialize();
        if (distillation) {
            DistillationRegistry.register(ZtoConfigLoader.load(new File(root, "config").toPath(), false,
                    Logger.getLogger("distillation-fixture")), new zed.tekkitoverhaul.mod_ZedsTekkitOverhaul());
            DistillationVisualProbe.run(root, world, client);
            return;
        }
        registerDiamondPipe();
        UnderwaterRegistry.register(ZtoConfigLoader.load(new File(root, "config").toPath(), false,
                Logger.getLogger("underwater-fixture")));
        verifyRecipes();
        verifyMask(client, world);
        verifyNativeFog(client, world, root);
        yw diver = NaturalSpawnProbe.join(world);
        verifyBreathing(world, diver);
        verifyTankRecovery(world);
        verifySwimming(world, diver);
        verifyTangleweed(world, diver);
        verifyMachine(root, world, diver);
    }

    static void registerDiamondPipe() throws Exception {
        // Use BuildCraft's own item registration without constructing its OpenGL pipe renderer.
        Method createPipe = BuildCraftTransport.class.getDeclaredMethod("createPipe", int.class, Class.class,
                String.class, Object.class, Object.class, Object.class);
        createPipe.setAccessible(true);
        BuildCraftTransport.pipeItemsDiamond = (yr) createPipe.invoke(null, DefaultProps.PIPE_ITEMS_DIAMOND_ID,
                PipeItemsDiamond.class, "Diamond Transport Pipe", yr.n, pb.M, yr.n);
    }

    private static void verifyNativeFog(Minecraft client, Fixture world, File root) throws Exception {
        Class<?> capture = Class.forName("org.lwjgl.opengl.GL11");
        Field density = capture.getField("fogDensity");
        Method fog = lr.class.getDeclaredMethod("a", int.class, float.class);
        fog.setAccessible(true);
        Field config = Config.class.getDeclaredField("gameSettings");
        config.setAccessible(true);
        Object oldSettings = config.get(null);
        // The native settings constructor queries a graphical context.
        Field unsafeField = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
        unsafeField.setAccessible(true);
        sun.misc.Unsafe allocator = (sun.misc.Unsafe) unsafeField.get(null);
        config.set(null, client.A = (hu) allocator.allocateInstance(hu.class));
        Class.forName("org.lwjgl.opengl.GLContext").getField("capabilities").set(null,
                allocator.allocateInstance(org.lwjgl.opengl.ContextCapabilities.class));
        try {
            vq local = client.h;
            client.i = local;
            aaw previousEngine = client.p;
            final ArrayList<int[]> uploads = new ArrayList<>();
            client.p = new aaw(null, null) {
                @Override public int a(java.awt.image.BufferedImage image) { return 7; }
                @Override public int b(String path) { return 0; }
                @Override public void a(int[] colors, int width, int height, int texture) {
                    check(width == 16 && height == 16 && texture == 7, "native lightmap upload dimensions and ID");
                    uploads.add(colors.clone());
                    try { capture.getField("boundTexture").setInt(null, texture); }
                    catch (ReflectiveOperationException failure) { throw new AssertionError(failure); }
                }
            };
            lr renderer = new lr(client);
            Field colorsField = lr.class.getDeclaredField("Q");
            colorsField.setAccessible(true);
            int[] colors = (int[]) colorsField.get(renderer);
            colors[0] = 0xff001020;
            colors[1] = 0xffc0d0e0;
            int x = 291, y = 22, z = 291;
            local.c(x + 0.5, y + 0.25, z + 0.5, 0, 0);
            world.b(x, y, z, 9, 0);
            world.b(x, y + 1, z, 9, 0);
            local.ap.b[3] = null;
            checkDensity(fog, renderer, density, 0.1F);
            check(uploads.isEmpty(), "no mask preserves cached native lightmap");
            local.ap.b[3] = new aan(MASK, 1, 0);
            checkDensity(fog, renderer, density, 0.1F / 3.5F);
            check(uploads.size() == 1 && uploads.get(0)[0] == 0xff5c6670
                    && uploads.get(0)[1] == 0xffd7e1eb && colors[0] == 0xff001020
                    && capture.getField("boundTexture").getInt(null) == 91,
                    "mask lifts native dark and lit entries, preserves source and restores GL binding");
            client.A.ofClearWater = true;
            checkDensity(fog, renderer, density, 0.02F / 3.5F);
            local.ap.b[3] = null;
            checkDensity(fog, renderer, density, 0.02F);
            check(uploads.size() == 2 && uploads.get(1)[0] == colors[0], "helmet removal restores native upload");
            local.ap.b[3] = new aan(MASK, 1, 0);
            zed.tekkitoverhaul.exploration.abyssal.AbyssalRegistry.register(
                    ZtoConfigLoader.load(new File(root, "config").toPath(), false, Logger.getLogger("fog-fixture")), 100);
            world.b(x, y - 1, z, 3032, 0);
            check(zed.tekkitoverhaul.exploration.abyssal.MarineType.KELP.place(world, x, y, z, 0),
                    "place occupied native water before rendering");
            checkDensity(fog, renderer, density, 0.02F / 3.5F);
            check(uploads.size() == 3, "Kelp enables enhancement without redundant Clear Water upload");
            world.b(x, y, z, 9, 0);
            check(MarineType.valueOf("TANGLEWEED").place(world, x, y, z, 0), "plant Tangleweed in camera cell");
            checkDensity(fog, renderer, density, 0.02F / 3.5F);
            check(uploads.size() == 3, "Tangleweed preserves native water fog and lightmap");
            Method nativeUpdate = lr.class.getDeclaredMethod("e");
            nativeUpdate.setAccessible(true);
            nativeUpdate.invoke(renderer);
            int nativeDark = colors[0];
            check(uploads.size() == 4 && uploads.get(3)[0] == nativeDark, "native renderer refreshed lightmap");
            checkDensity(fog, renderer, density, 0.02F / 3.5F);
            check(uploads.size() == 5 && uploads.get(4)[0] != nativeDark, "native refresh reapplies enhancement");
            yw other = new yw(world) { @Override public void ab() {} };
            other.c(x + 0.5, y + 0.25, z + 0.5, 0, 0);
            other.ap.b[3] = new aan(MASK, 1, 0);
            client.i = other;
            checkDensity(fog, renderer, density, 0.02F);
            check(uploads.size() == 6 && uploads.get(5)[0] == nativeDark, "other camera restores native lightmap");
            client.i = local;
            checkDensity(fog, renderer, density, 0.02F / 3.5F);
            world.b(x, y, z, 11, 0);
            world.b(x, y + 1, z, 11, 0);
            checkDensity(fog, renderer, density, 2.0F);
            check(uploads.size() == 8 && uploads.get(7)[0] == nativeDark, "lava restores native lightmap");
            world.b(x, y + 1, z, 0, 0);
            world.b(x, y, z, 0, 0);
            world.b(x, y, z, 9, 0);
            world.b(x, y + 1, z, 9, 0);
            checkDensity(fog, renderer, density, 0.02F / 3.5F);
            world.b(x, y, z, 0, 0);
            world.b(x, y + 1, z, 0, 0);
            density.setFloat(null, Float.NaN);
            fog.invoke(renderer, 0, 1.0F);
            check(Float.isNaN(density.getFloat(null)) && capture.getField("fogMode").getInt(null) == 9729,
                    "air after immersion selects native linear fog");
            check(uploads.size() == 10 && uploads.get(9)[0] == nativeDark, "air restores native lightmap");
            client.p = previousEngine;
            System.out.println("PASS actual OptiFine fog and lightmap uploads for water, Clear Water, Kelp, helmet removal, alternate camera, lava and air");
        } finally {
            config.set(null, oldSettings);
        }
    }

    private static void checkDensity(Method fog, lr renderer, Field density, float expected) throws Exception {
        density.setFloat(null, Float.NaN);
        fog.invoke(renderer, 0, 1.0F);
        float actual = density.getFloat(null);
        check(Math.abs(actual - expected) < 1E-7, "renderer density " + actual + " expected " + expected);
    }

    private static void verifyRecipes() {
        aan rubber = Items.getItem("rubber");
        aan cell = Items.getItem("cell");
        aan alloy = Items.getItem("advancedAlloy");
        aan boots = Items.getItem("rubberBoots");
        aan carbon = Items.getItem("carbonPlate");
        aan compressor = Items.getItem("compressor");
        aan pipe = new aan(BuildCraftTransport.pipeItemsDiamond);
        recipe(MASK, null, new aan(102, 1, 0), null, rubber, null, rubber, null, new aan(334, 1, 0), null);
        recipe(TANK, alloy, cell, alloy, alloy, new aan(299, 1, 0), alloy, null, null, null);
        recipe(FLIPPERS, carbon, boots, carbon, carbon, null, carbon, null, null, null);
        recipe(COMPRESSOR, pipe, null, pipe, cell, compressor, cell, cell, null, cell);
        System.out.printf("PASS native shaped recipes and metadata, IDs %d, %d, %d, %d%n",
                MASK, TANK, FLIPPERS, COMPRESSOR);
    }

    private static void verifyMask(Minecraft client, Fixture world) throws Exception {
        Class.forName("lr", false, UnderwaterEquipmentProbe.class.getClassLoader()).getDeclaredMethods();
        vq local = new vq(client, world, new fc("UnderwaterFixture", ""), 0);
        client.h = local;
        float original = 0.1F;
        check(ZTOAgent.underwaterFog(original, local) == original, "camera without mask keeps native fog");
        local.ap.b[3] = new aan(MASK, 1, 0);
        check(Math.abs(ZTOAgent.underwaterFog(original, local) - original / 3.50F) < 1E-7,
                "mask callback applies only the proposed water fog density");
        check(ZTOAgent.underwaterFog(original, new yw(world) { @Override public void ab() {} }) == original,
                "other cameras retain native density");
        for (int id : new int[] {MASK, TANK, FLIPPERS}) {
            aan stack = new aan(id, 1, 0);
            String texture = ((forge.IArmorTextureProvider) stack.a()).getArmorTextureFile(stack);
            check(UnderwaterRegistry.class.getResource(texture) != null, "worn texture resolves for " + id);
        }
        System.out.println("PASS renderer linkage, local mask density selection and worn texture resource lookup");
    }

    private static void recipe(int id, aan... pattern) {
        ade grid = new ade(new dd() {
            @Override public boolean b(yw player) { return true; }
        }, 3, 3);
        for (int index = 0; index < pattern.length; index++) {
            grid.a(index, pattern[index] == null ? null : pattern[index].k());
        }
        aan result = fr.a().a(grid);
        check(result != null && result.c == id, "exact native recipe " + id);
        if (id == TANK) check(charge(result) == 0 && !result.d(), "new tank is empty and nonstackable");
        for (int index = 0; index < pattern.length; index++) {
            if (pattern[index] == null) continue;
            aan wrong = pattern[index].k();
            wrong.b(wrong.i() + 1);
            grid.a(index, wrong);
            aan rejected = fr.a().a(grid);
            check(rejected == null || rejected.c != id, "no wildcard at slot " + index + " of " + id);
            grid.a(index, pattern[index].k());
        }
    }

    private static void verifyBreathing(Fixture world, yw diver) {
        diver.c(288.5, 6, 288.5, 0, 0);
        for (int y = 5; y <= 9; y++) world.b(288, y, 288, 8, 1);
        aan spare = tank(200);
        diver.ap.a[0] = spare;
        diver.B();
        check(diver.Y() == 299 && charge(spare) == 200, "carried tank does not supply native air");
        diver.ap.b[3] = new aan(MASK, 1, 0);
        diver.B();
        check(diver.Y() == 298, "mask has no breathing effect");
        aan worn = tank(3);
        diver.ap.b[2] = worn;
        for (int i = 2; i >= 0; i--) {
            diver.B();
            check(diver.Y() == 298 && charge(worn) == i, "one charge per submerged native air update");
        }
        diver.B();
        check(diver.Y() == 297, "normal air resumes after final oxygen");
        diver.g(-19);
        int health = diver.bb();
        diver.B();
        check(diver.Y() == 0 && diver.bb() < health, "empty tank preserves native drowning");
        diver.ap.b[2] = spare;
        diver.B();
        check(diver.Y() == 0 && charge(spare) == 199, "charged swap holds air without replenishing reserve");
        diver.ap.a[0] = null;
        diver.ap.b[2] = null;
        diver.B();
        check(diver.Y() == -1, "unequipping stops breathing support");
        diver.ap.b[2] = spare;
        diver.aT.a = true;
        diver.B();
        check(charge(spare) == 199, "creative invulnerability avoids consumption");
        diver.aT.a = false;
        diver.c(288.5, 10, 288.5, 0, 0);
        diver.B();
        check(diver.Y() == 300 && charge(spare) == 199, "surfacing restores air only");
        diver.c(288.5, 6, 288.5, 0, 0);
        diver.B();
        check(diver.Y() == 300 && charge(spare) == 198, "re-entry continues prior charge");
        ady saved = new ady();
        diver.b(saved);
        yw restored = new yw(world) { @Override public void ab() {} };
        restored.a(saved);
        check(charge(restored.ap.b[2]) == 198, "player armor NBT round trip");
        diver.ap.b[2] = tank(6000);
        diver.g(300);
        for (int tick = 0; tick < 6000; tick++) diver.B();
        check(charge(diver.ap.b[2]) == 0 && diver.Y() == 300, "full tank lasts exactly 6000 submerged updates");
        diver.B();
        check(diver.Y() == 299, "full tank eventually exhausts");
        System.out.println("PASS native air, flowing water, final charge, drowning, swaps, creative and player NBT");
    }

    private static void verifyTankRecovery(Fixture world) {
        yw diver = NaturalSpawnProbe.join(world);
        diver.aA = "UnderwaterRecovery";
        diver.c(288.5, 9, 288.5, 0, 0);
        aan worn = tank(120);
        diver.ap.b[2] = worn;
        diver.B();
        check(diver.Y() == 300 && charge(worn) == 120, "water below the eyes does not use oxygen");
        diver.c(288.5, 6, 288.5, 0, 0);
        diver.b(new alg(13, 60, 0)); // Native Water Breathing.
        diver.B();
        check(diver.Y() == 300 && charge(worn) == 120, "native Water Breathing does not use oxygen");

        yw survivor = NaturalSpawnProbe.join(world);
        survivor.c(288.5, 6, 288.5, 0, 0);
        aan malformed = tank(-1);
        survivor.ap.b[2] = malformed;
        survivor.B();
        check(survivor.Y() == 299, "negative oxygen behaves like an empty tank");
        malformed.d.a(OXYGEN, "120");
        survivor.B();
        check(survivor.Y() == 298, "mistyped oxygen behaves like an empty tank");
        survivor.ap.b[2] = tank(Integer.MAX_VALUE);
        survivor.B();
        check(survivor.Y() == 298 && charge(survivor.ap.b[2]) == 5999, "excess oxygen is clamped before use");

        diver.a(md.k);
        int recovered = 0;
        for (Object entry : world.b) {
            if (entry instanceof fq && ((fq) entry).a.c == TANK && charge(((fq) entry).a) == 120) recovered++;
        }
        check(diver.ap.b[2] == null && recovered == 1, "native death drops exactly one charged tank");
        System.out.println("PASS shallow water, Water Breathing, malformed oxygen NBT and charged death drop");
    }

    private static void verifySwimming(Fixture world, yw diver) {
        for (int x = 290; x <= 305; x++) {
            for (int z = 288; z <= 294; z++) {
                world.g(x, 4, z, 1);
                for (int y = 5; y <= 12; y++) world.g(x, y, z, 9);
                world.g(x, 19, z, 1);
            }
        }
        double ordinary = swim(diver, 10, false, 1);
        double flippers = swim(diver, 10, true, 1);
        check(ordinary > 0.2 && Math.abs(flippers / ordinary - 1.25) < .015,
                "water travel ratio " + flippers / ordinary);
        double land = swim(diver, 22, false, 1);
        double finsOnLand = swim(diver, 22, true, 1);
        check(Math.abs(land - finsOnLand) < 1E-6, "land acceleration is unchanged: " + land + " / " + finsOnLand);
        check(Math.abs(swim(diver, 10, false, 0) - swim(diver, 10, true, 0)) < 1E-6,
                "stationary water drift is unchanged");
        check(Math.abs(swim(diver, 10, false, 1) - ordinary) < 1E-6,
                "unequipping restores native thrust");
        for (int y = 5; y <= 12; y++) world.g(299, y, 290, 1);
        double wall = swim(diver, 10, true, 1);
        check(wall > 0.5D && wall <= 1.21D, "flippers remain bounded by native wall collision: " + wall);
        System.out.printf("PASS 20-tick native travel: %.4f blocks vanilla, %.4f with flippers%n", ordinary, flippers);
    }

    private static double swim(yw diver, int y, boolean fins, float forward) {
        diver.c(297.5, y, 290.5, -90, 0);
        diver.r = diver.s = diver.t = 0;
        diver.z = false;
        diver.ap.b[0] = fins ? new aan(FLIPPERS, 1, 0) : null;
        for (int tick = 0; tick < 20; tick++) {
            diver.B();
            diver.a_(0F, forward);
        }
        return diver.o - 297.5D;
    }

    private static void verifyTangleweed(Fixture world, yw diver) {
        int x = 293, y = 6, z = 293;
        world.g(x, y - 1, z, 1);
        world.g(x, y, z, 9);
        world.g(x, y + 1, z, 9);
        double[] open = tangleweedTravel(diver, x, y, z);
        MarineType weed = MarineType.valueOf("TANGLEWEED");
        check(weed.place(world, x, y, z, 0), "cutting places into full submerged water");
        pb plant = weed.block();
        check(plant.c(world, x, y, z) == null && world.e(x, y, z) == 8,
                "full-depth occupied water has no collision box");
        double[] tangled = tangleweedTravel(diver, x, y, z);
        for (int axis = 0; axis < 3; axis++)
            check(Math.abs(tangled[axis] / open[axis] - 0.55) < 1E-6, "repeatable 55% displacement on axis " + axis);
        for (int i = 3; i < 6; i++)
            check(Math.abs(tangled[i] - open[i]) < 1E-6, "drag preserves stored velocity on axis " + (i - 3));
        diver.c(x + .5, y, z + .5, 0, 0);
        diver.B();
        check(diver.H(), "player still swims in occupied water");
        check(plant.a(8, world.r, 0) == 22280, "ordinary harvest supplies a recoverable cutting");
        check(plant.removeBlockByPlayer(world, diver, x, y, z) && world.a(x, y, z) == 9 && world.e(x, y, z) == 0,
                "ordinary removal restores native source water");
        double[] cleared = tangleweedTravel(diver, x, y, z);
        for (int i = 0; i < open.length; i++)
            check(Math.abs(cleared[i] - open[i]) < 1E-6, "cleared cell restores native swim " + i);
        System.out.println("PASS Tangleweed applies 45% drag to all displacement axes without accumulating velocity loss");
    }

    private static double[] tangleweedTravel(yw diver, int x, int y, int z) {
        double[] result = new double[6];
        diver.ap.b[0] = null;
        diver.r = 0.11;
        diver.s = 0.24;
        diver.t = 0.06;
        for (int tick = 0; tick < 5; tick++) {
            diver.c(x + .5, y, z + .5, 0, 0);
            diver.B();
            double beforeY = diver.p;
            diver.a_(0F, 1F);
            result[0] += diver.o - x - .5;
            result[1] += diver.p - beforeY;
            result[2] += diver.q - z - .5;
        }
        result[3] = diver.r;
        result[4] = diver.s;
        result[5] = diver.t;
        return result;
    }

    private static void verifyMachine(File root, Fixture world, yw diver) throws Exception {
        int x = 289, y = 5, z = 295;
        int[] fronts = {2, 5, 3, 4};
        int[][] grilles = {{0, -1}, {1, 0}, {0, 1}, {-1, 0}};
        for (int quadrant = 0; quadrant < fronts.length; quadrant++) {
            int placedX = x + 2 + quadrant * 3;
            world.g(placedX, y - 1, z, 1);
            check(world.a(placedX, y - 1, z) == 1, "support for compressor ItemBlock placement");
            diver.c(288, y, 288, quadrant * 90F, 0);
            aan stack = new aan(COMPRESSOR, 1, 0);
            check(stack.a(diver, world, placedX, y - 1, z, 1) && stack.a == 0,
                    "native ItemBlock places compressor for quadrant " + quadrant);
            verifyCompressorFacing(world, placedX, y, z, fronts[quadrant]);
            TileAirCompressor placed = (TileAirCompressor) world.b(placedX, y, z);
            int faceX = placedX + grilles[quadrant][0], faceZ = z + grilles[quadrant][1];
            world.g(faceX, y, faceZ, 20);
            placed.n_();
            check(!placed.demandsEnergy(), "solid cover blocks the facing grille " + fronts[quadrant]);
            world.g(faceX, y, faceZ, 9);
            check(!placed.demandsEnergy(), "source water blocks the facing grille " + fronts[quadrant]);
            world.g(faceX, y, faceZ, 0);
            check(placed.demandsEnergy(), "air reopens the facing grille " + fronts[quadrant]);
        }
        check(world.g(x, y, z, COMPRESSOR), "legacy compressor placement");
        verifyCompressorFacing(world, x, y, z, 0);
        TileAirCompressor tile = (TileAirCompressor) world.b(x, y, z);
        tile.a(0, new aan(1, 1, 0));
        check(tile.k_(0) == null, "direct insertion rejects unrelated items");
        aan tank = tank(5997);
        aan other = tank(276);
        diver.ap.a[9] = tank;
        Constructor<?> ctor = Class.forName("zed.tekkitoverhaul.exploration.underwater.ContainerAirCompressor")
                .getDeclaredConstructor(aak.class, TileAirCompressor.class);
        ctor.setAccessible(true);
        dd container = (dd) ctor.newInstance(diver.ap, tile);
        aan stone = new aan(1, 1, 0);
        diver.ap.b(stone);
        container.a(0, 0, false, diver);
        check(tile.k_(0) == null && diver.ap.k() == stone, "normal click rejects unrelated items");
        diver.ap.b(other);
        container.a(0, 0, false, diver);
        check(charge(tile.k_(0)) == 276 && diver.ap.k() == null, "normal click inserts a charged tank");
        container.a(0, 1, false, diver);
        other = diver.ap.k();
        check(tile.k_(0) == null && charge(other) == 276, "right-click recovers one charged tank");
        diver.ap.b((aan) null);
        check(container.a(1, 0, true, diver) != null && tile.k_(0) == tank && diver.ap.a[9] == null, "shift-click inserts one tank");
        diver.ap.a[10] = other;
        check(container.a(2, 0, true, diver) == null && diver.ap.a[10] == other && tile.k_(0) == tank,
                "a second shift-click cannot replace an occupied machine slot");
        check(container.a(0, 0, true, diver) != null && tile.k_(0) == null && diver.ap.a[8] == tank,
                "shift-click retrieves the same tank");
        diver.ap.a[8] = null;
        tile.a(0, tank);
        tile.n_();
        check(charge(tank) == 5997, "no recharge without EU");
        aan copper = Items.getItem("insulatedCopperCableBlock");
        world.b(x - 1, y, z, copper.c, copper.i());
        TileEntityCable cable = (TileEntityCable) world.b(x - 1, y, z);
        cable.onCreated();
        aan generator = Items.getItem("generator");
        world.b(x - 2, y, z, generator.c, generator.i());
        TileEntityGenerator source = (TileEntityGenerator) world.b(x - 2, y, z);
        source.onCreated();
        source.a(1, new aan(263, 1, 0));
        EnergyNet net = EnergyNet.getForWorld(world);
        world.g(x, y, z - 1, 9);
        world.g(x, y, z + 1, 8);
        source.n_();
        tile.n_();
        check(source.isAddedToEnergyNet() && !tile.demandsEnergy() && charge(tank) == 5997 && buffered(tile) == 0,
                "a powered, flooded machine accepts no EU and adds no oxygen");
        world.g(x, y, z + 1, 0);
        source.n_();
        check(source.isAddedToEnergyNet() && net.getTotalEnergyConducted(cable) > 0
                && buffered(tile) > 0, "pinned IC2 EnergyNet delivers LV through a real Copper Cable");
        int before = buffered(tile);
        tile.n_();
        check(charge(tank) == 6000 && buffered(tile) == before - 1, "one paid, clamped final cycle");
        tile.n_();
        check(buffered(tile) == before - 1 && tile.injectEnergy(Direction.XN, 33) == 33,
                "full tank stops charging and overvoltage leaves the buffer intact");
        check(charge(other) == 276, "charging did not modify the second tank");
        tile.a(0, tank(1100));
        world.g(x, y, z + 1, 9);
        tile.n_();
        check(charge(tile.k_(0)) == 1100 && buffered(tile) == before - 1
                && tile.injectEnergy(Direction.XN, 32) == 32, "flooding preserves buffered EU and tank charge");
        world.a(true, (rw) null);
        ce.a.a();
        agp.a();
        tile.onChunkUnload();
        check(!tile.isAddedToEnergyNet(), "chunk unload disconnects the sink");
        Fixture reopened = new Fixture(root);
        verifyCompressorFacing(reopened, x, y, z, 0);
        for (int quadrant = 0; quadrant < fronts.length; quadrant++)
            verifyCompressorFacing(reopened, x + 2 + quadrant * 3, y, z, fronts[quadrant]);
        TileAirCompressor restored = (TileAirCompressor) reopened.b(x, y, z);
        ady state = new ady();
        if (restored != null) restored.b(state);
        check(restored != null && charge(restored.k_(0)) == 1100 && buffered(restored) == before - 1
                && !restored.isAddedToEnergyNet(), "disk reload block=" + reopened.a(x, y, z) + " state=" + state
                + " expected EU=" + (before - 1) + " cable EU=" + net.getTotalEnergyConducted(cable));
        restored.n_();
        check(restored.isAddedToEnergyNet() && !restored.demandsEnergy() && charge(restored.k_(0)) == 1100
                && buffered(restored) == before - 1, "flooded sink reconnects without charging after reload");
        reopened.g(x, y, z - 1, 0);
        restored.n_();
        check(charge(restored.k_(0)) == 1104 && buffered(restored) == before - 2,
                "draining either legacy grille resumes charging from saved EU");
        reopened.g(x, y, z, 0);
        int drops = 0;
        for (Object entry : reopened.b) {
            if (entry instanceof fq && ((fq) entry).a.c == TANK && charge(((fq) entry).a) == 1104) drops++;
        }
        check(drops == 1 && restored.k_(0) == null && !restored.isAddedToEnergyNet(), "break drops the charged tank once");
        check(reopened.g(x, y, z, COMPRESSOR), "compressor can be placed again after removal");
        TileAirCompressor replacement = (TileAirCompressor) reopened.b(x, y, z);
        replacement.n_();
        check(replacement != restored && replacement.k_(0) == null && buffered(replacement) == 0,
                "replacement starts empty and unpowered");
        for (int packet = 0; packet < 124; packet++) {
            check(replacement.injectEnergy(Direction.XN, 32) == 0, "buffer accepts a full LV packet");
        }
        check(replacement.injectEnergy(Direction.XN, 27) == 0 && buffered(replacement) == 3995,
                "buffer approaches capacity");
        check(replacement.injectEnergy(Direction.XN, 32) == 27 && buffered(replacement) == 4000
                && !replacement.demandsEnergy(), "buffer returns unused EU at capacity");
        System.out.println("PASS all four native compressor placements, saved facing and the legacy dual-grille fallback");
        System.out.println("PASS open, blocked and flooded air intakes, retained EU, and recharge after draining");
        System.out.println("PASS native IC2 EU through copper, normal and Shift-click transfers, bounded charging, disk reload, break and replacement");
    }

    private static void verifyCompressorFacing(xd world, int x, int y, int z, int front) {
        pb block = pb.m[COMPRESSOR];
        int grille = block.a(3, 0), casing = block.a(5, 0), cap = block.a(1, 0);
        check(grille != casing && cap != casing && cap != grille && block.a(2, 0) == casing,
                "item view has one grille and distinct casing and caps");
        check(world.a(x, y, z) == COMPRESSOR && world.e(x, y, z) == front, "stored compressor front " + front);
        for (int side = 0; side < 6; side++) {
            boolean isFront = front == 0 ? side == 2 || side == 3 : side == front;
            int expected = side < 2 ? cap : isFront ? grille : casing;
            check(block.d((ali)world, x, y, z, side) == expected, "compressor texture " + front + "/" + side);
        }
    }

    private static aan tank(int ticks) {
        aan stack = new aan(TANK, 1, 0);
        stack.d = new ady();
        stack.d.a(OXYGEN, ticks);
        return stack;
    }

    private static int charge(aan tank) { return tank.d == null ? 0 : tank.d.f(OXYGEN); }

    private static int buffered(TileAirCompressor tile) {
        ady data = new ady();
        tile.b(data);
        return data.f(EU);
    }

    private static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }

    static final class Fixture extends xd {
        final java.util.List<String> distillationSounds = new ArrayList<>();
        int motorSounds;
        boolean rain;
        Fixture(File root) {
            this(root, "underwater");
        }

        Fixture(File root, String name) {
            super(new aia(root, name, false), name, NaturalSpawnProbe.SETTINGS);
            q = 2;
            for (int x = 17; x <= 20; x++) for (int z = 17; z <= 20; z++) d(x, z);
        }

        @Override public boolean G() { return rain || super.G(); }
        @Override public void a(nn entity, String sound, float volume, float pitch) {}
        @Override public void a(double x, double y, double z, String sound, float volume, float pitch) {
            if (sound.startsWith("zto.distillation.")) distillationSounds.add(sound);
            if ("zto.motorboat.running".equals(sound)) motorSounds++;
        }
    }

    private static final class HeadlessClient extends Minecraft {
        HeadlessClient() { super(null, null, null, 1, 1, false); }
        @Override public void a(ja failure) { throw new AssertionError(failure); }
        @Override public void a(vp screen) { s = screen; }
    }
}
