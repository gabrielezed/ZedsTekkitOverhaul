import buildcraft.energy.EngineStone;
import buildcraft.core.DefaultProps;
import buildcraft.core.ItemBuildCraftTexture;
import buildcraft.api.EntityPassiveItem;
import buildcraft.api.Orientations;
import buildcraft.energy.TileEngine;
import buildcraft.factory.TileTank;
import buildcraft.transport.BlockGenericPipe;
import buildcraft.transport.PipeTransportItems;
import buildcraft.transport.TileGenericPipe;
import buildcraft.transport.pipes.PipeItemsCobblestone;
import buildcraft.transport.pipes.PipeLiquidsStone;
import ic2.common.Ic2Items;
import ic2.common.ITickCallback;
import ic2.common.TileEntityCable;
import ic2.common.TileEntityGenerator;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.TreeMap;
import static java.util.stream.Collectors.toList;

/** Checks actual vanilla and Tekkit tiles, not the planned block identities. */
final class ObservatoryFurnishingProbe {
    private final Map<String, Integer> totals = new TreeMap<>();
    private final Map<String, Integer> previewed = new TreeMap<>();
    private int linkedPipes;
    private boolean fueledGenerator, poweredEngine, movedLiquid, movedItem;

    static void registerTransport() {
        String id = BuildCraftCore.mainConfiguration.getOrCreateBlockIdProperty("pipe.id", DefaultProps.GENERIC_PIPE_ID).value;
        BuildCraftTransport.genericPipeBlock = new BlockGenericPipe(Integer.parseInt(id));
        BuildCraftTransport.pipeWaterproof = new ItemBuildCraftTexture(DefaultProps.PIPE_WATERPROOF_ID);
        BuildCraftTransport.pipeItemsCobblestone = BlockGenericPipe.registerPipe(DefaultProps.PIPE_ITEMS_COBBLESTONE_ID,
                PipeItemsCobblestone.class);
        BuildCraftTransport.pipeLiquidsStone = BlockGenericPipe.registerPipe(DefaultProps.PIPE_LIQUIDS_STONE_ID,
                PipeLiquidsStone.class);
        ModLoader.registerTileEntity(TileGenericPipe.class, "net.minecraft.src.buildcraft.transport.GenericPipe");
    }

    enum Kind { BOOKSHELF, BARS, TABLE, PLANKS, GLASS, RUBBLE, CHEST, GENERATOR, CABLE, ITEM_PIPE, FLUID_PIPE, ENGINE, TANK, TANGLEWEED }

    static final class At {
        final Kind kind;
        final String role;
        final int x, y, z, facing;
        String contents;

        At(Object cell) throws Exception {
            kind = Kind.valueOf(field(cell, "kind").toString());
            role = field(cell, "role").toString();
            x = (Integer) field(cell, "x");
            y = (Integer) field(cell, "y");
            z = (Integer) field(cell, "z");
            facing = (Integer) field(cell, "facing");
        }

        String where() { return x + ", " + y + ", " + z; }
    }

    static final class Sample {
        final List<At> cells;
        At emptied, removed, salvaged;

        Sample(List<At> cells) { this.cells = cells; }

        int ownerScore() {
            EnumSet<Kind> kinds = EnumSet.noneOf(Kind.class);
            for (At at : cells) kinds.add(at.kind);
            return kinds.size() + (kinds.contains(Kind.GENERATOR) ? 4 : 0)
                    + (kinds.contains(Kind.ENGINE) ? 4 : 0) + (kinds.contains(Kind.TANK) ? 4 : 0);
        }
    }

    Sample inspect(xd world, Object plan, File previews, int sample) throws Exception {
        // Native liquid pipes first tick after the world clock has advanced.
        if (world.w() == 0) world.a(1L);
        ic2Validation(world);
        List<At> cells = cells(plan);
        Map<String, Integer> count = new TreeMap<>();
        for (At at : cells) {
            verify(world, at);
            count.merge(at.kind.name(), 1, Integer::sum);
            totals.merge(at.kind.name(), 1, Integer::sum);
        }
        Map<String, Integer> roleCounts = new TreeMap<>();
        Object[] roles = (Object[]) field(field(plan, "furnishings"), "roles");
        Object[] pieces = (Object[]) field(plan, "pieces");
        for (int i = 0; i < roles.length; i++) {
            String kind = field(pieces[i], "kind").toString();
            if (Arrays.asList("GALLERY", "OBSERVATION", "ARCHIVE", "CISTERN", "RUIN").contains(kind))
                roleCounts.merge(roles[i].toString(), 1, Integer::sum);
        }
        int chestCount = count.getOrDefault("CHEST", 0);
        check(chestCount >= 5 && chestCount <= 9, "site retains the side-room chests plus the shrine: " + count);
        check(cells.stream().filter(c -> c.kind == Kind.CHEST && c.role.equals("SANCTUARY")).count() == 1,
                "single sanctuary chest");
        for (At at : cells) {
            if (at.kind != Kind.ITEM_PIPE && at.kind != Kind.FLUID_PIPE) continue;
            for (int[] step : new int[][] {{1,0},{0,1}}) {
                if (world.a(at.x + step[0], at.y, at.z + step[1]) != BuildCraftTransport.genericPipeBlock.bO) continue;
                TileGenericPipe neighbor = (TileGenericPipe) world.b(at.x + step[0], at.y, at.z + step[1]);
                TileGenericPipe pipe = (TileGenericPipe) world.b(at.x, at.y, at.z);
                if (pipe.pipe.getClass() == neighbor.pipe.getClass()) {
                    check(BuildCraftTransport.genericPipeBlock.isPipeConnected(world, at.x, at.y, at.z,
                            at.x + step[0], at.y, at.z + step[1]), "same-type pipe segments have native connectivity");
                    linkedPipes++;
                }
            }
        }
        System.out.println("PASS native furnishings site " + sample + " " + count + " | roles " + roleCounts);
        if (previews != null) preview(world, previews, sample, plan, cells);
        if (sample > 0) exercise(world, cells);
        return new Sample(cells);
    }

    private static void verify(xd world, At at) {
        kw tile;
        int id = world.a(at.x, at.y, at.z);
        switch (at.kind) {
            case BOOKSHELF: check(id == 47, at.kind + " block"); break;
            case BARS: check(id == 101, at.kind + " block"); break;
            case TABLE: check(id == 58, at.kind + " block"); break;
            case PLANKS: check(id == 5, at.kind + " block"); break;
            case GLASS: check(id == 102, at.kind + " block"); break;
            case RUBBLE: check(id == 48, at.kind + " block"); break;
            case TANGLEWEED:
                check(id == 3052 && world.e(at.x, at.y, at.z) == 8 && world.a(at.x, at.y + 1, at.z) == 9,
                        "Tangleweed remains full-depth water with native water overhead at " + at.where());
                break;
            case CHEST:
                check(id == 54 && world.e(at.x, at.y, at.z) == at.facing, "native chest/facing at " + at.where());
                hb chest = (hb) world.b(at.x, at.y, at.z);
                int stacks = 0;
                for (int slot = 0; slot < chest.a(); slot++) {
                    aan stack = chest.k_(slot);
                    if (stack == null) continue;
                    stacks++;
                    if (at.role.equals("SANCTUARY")) {
                        check(stack.c == 368 && (stack.a == 2 || stack.a == 3), "native sanctuary pearl stack");
                        continue;
                    }
                    check(stack.c != 368 && stack.c != 381 && yr.e[stack.c] != null && stack.a > 0,
                            "allowlisted native loot has no pearl or eye");
                    if (stack.c == Ic2Items.reBattery.c) check(stack.i() == Ic2Items.reBattery.i(),
                            "native RE-Battery is uncharged");
                }
                if (at.role.equals("SANCTUARY")) check(stacks == 1, "one guaranteed stack in the shrine");
                else check(stacks >= 2 && stacks <= 5, "weighted native chest has two to five stacks");
                at.contents = contents(chest);
                break;
            case GENERATOR:
                tile = world.b(at.x, at.y, at.z);
                check(id == Ic2Items.generator.c && tile instanceof TileEntityGenerator, "IC2 Generator identity");
                TileEntityGenerator generator = (TileEntityGenerator) tile;
                check(generator.getFacing() == at.facing && generator.storage == 0 && generator.fuel == 0
                        && generator.k_(0) == null && generator.k_(1) == null && !generator.getActive(),
                        "Generator has native orientation and is empty and inactive");
                generator.n_();
                check(generator.isAddedToEnergyNet(), "native Generator joins IC2 EnergyNet");
                break;
            case CABLE:
                tile = world.b(at.x, at.y, at.z);
                check(id == Ic2Items.insulatedCopperCableBlock.c && tile instanceof TileEntityCable,
                        "IC2 insulated copper cable identity");
                TileEntityCable cable = (TileEntityCable) tile;
                check(cable.cableType == Ic2Items.insulatedCopperCableItem.i() && cable.cableType == 0,
                        "native Cable TileEntity holds copper insulation subtype");
                cable.n_();
                check(cable.isAddedToEnergyNet(), "native Cable joins IC2 EnergyNet");
                break;
            case ITEM_PIPE:
            case FLUID_PIPE:
                tile = world.b(at.x, at.y, at.z);
                check(id == BuildCraftTransport.genericPipeBlock.bO && tile instanceof TileGenericPipe, "native BC pipe block");
                TileGenericPipe pipe = (TileGenericPipe) tile;
                pipe.n_();
                check(BlockGenericPipe.isValid(pipe.pipe), "pipe bound to native world and container");
                if (at.kind == Kind.ITEM_PIPE) {
                    check(pipe.pipe instanceof PipeItemsCobblestone && pipe.pipeId == BuildCraftTransport.pipeItemsCobblestone.bQ
                            && ((PipeTransportItems) pipe.pipe.transport).travelingEntities.isEmpty(), "empty native item pipe");
                } else {
                    check(pipe.pipe instanceof PipeLiquidsStone && pipe.pipeId == BuildCraftTransport.pipeLiquidsStone.bQ
                            && pipe.getLiquidQuantity() == 0, "empty native liquid pipe");
                }
                break;
            case ENGINE:
                TileEngine engine = (TileEngine) world.b(at.x, at.y, at.z);
                check(id == BuildCraftEnergy.engineBlock.bO && world.e(at.x, at.y, at.z) == 1, "native Steam Engine subtype");
                check(engine.engine instanceof EngineStone && engine.orientation == at.facing && engine.engine.energy == 0
                        && engine.k_(0) == null && engine.progressPart == 0 && !engine.isBurning(),
                        "Steam Engine is oriented, unpowered, unfueled and dormant");
                break;
            case TANK:
                TileTank tank = (TileTank) world.b(at.x, at.y, at.z);
                check(id == BuildCraftFactory.tankBlock.bO && tank.getLiquidQuantity() == 0
                        && tank.getLiquidId() == 0 && tank.getCapacity() == 16000, "native empty sixteen-bucket tank");
                break;
        }
    }

    void sameContents(xd world, Sample sample) {
        for (At a : sample.cells) if (a.kind == Kind.CHEST)
            check(contents((hb) world.b(a.x, a.y, a.z)).equals(a.contents), "loot stable in opposite generation order");
    }

    void salvage(xd world, Sample sample) {
        List<At> treasure = sample.cells.stream().filter(c -> c.kind == Kind.CHEST).collect(toList());
        sample.emptied = treasure.stream().filter(c -> c.role.equals("SANCTUARY")).findFirst().get();
        sample.removed = treasure.stream().filter(c -> c != sample.emptied).findFirst().get();
        hb chest = (hb) world.b(sample.emptied.x, sample.emptied.y, sample.emptied.z);
        for (int i = 0; i < chest.a(); i++) chest.a(i, null);
        world.g(sample.removed.x, sample.removed.y, sample.removed.z, 9);
        for (At at : sample.cells) {
            if (at.kind != Kind.CABLE) continue;
            check(pb.m[Ic2Items.insulatedCopperCableBlock.c].getBlockDropped(world, at.x, at.y, at.z, 0, 0)
                    .stream().anyMatch(stack -> ((aan) stack).c == Ic2Items.insulatedCopperCableItem.c),
                    "native cable salvage identity");
            sample.salvaged = at;
            world.g(at.x, at.y, at.z, 9);
            break;
        }
    }

    void verifyReload(xd world, Sample sample, int[] clearedPlant) throws Exception {
        if (world.w() == 0) world.a(1L);
        ic2Validation(world);
        for (At a : sample.cells) {
            if (a == sample.removed || a == sample.salvaged) {
                check(world.a(a.x, a.y, a.z) == 9 && world.b(a.x, a.y, a.z) == null, "salvage remains absent after reopening");
            } else if (a.kind == Kind.TANGLEWEED && a.x == clearedPlant[0] && a.y == clearedPlant[1]
                    && a.z == clearedPlant[2]) {
                check(world.a(a.x, a.y, a.z) == 9 && world.e(a.x, a.y, a.z) == 0,
                        "cleared Tangleweed remains source water after reopening");
            } else if (a == sample.emptied) {
                check(contents((hb) world.b(a.x, a.y, a.z)).isEmpty(), "opened and emptied chest remains empty");
            } else {
                String before = a.contents;
                verify(world, a);
                if (a.kind == Kind.CHEST) check(a.contents.equals(before), "native chest contents survive reopening");
            }
        }
        System.out.println("PASS save/reopen preserves loot, salvaged furniture and cleared Tangleweed");
    }

    private static void ic2Validation(xd world) throws Exception {
        java.lang.reflect.Field field = mod_IC2.class.getDeclaredField("singleTickCallbacks");
        field.setAccessible(true);
        Map<?, ?> worlds = (Map<?, ?>) field.get(null);
        Queue<?> callbacks = (Queue<?>) worlds.get(world);
        if (callbacks == null) return;
        // Execute callbacks queued by native TileEntity.validate, without IC2's LWJGL keyboard tick.
        Object callback;
        while ((callback = callbacks.poll()) != null) ((ITickCallback) callback).tickCallback(world);
    }

    void complete() {
        check(linkedPipes > 0 && totals.keySet().containsAll(Arrays.asList(
                "BOOKSHELF", "BARS", "CHEST", "CABLE", "GENERATOR", "ITEM_PIPE", "FLUID_PIPE", "ENGINE", "TANK")),
                "representative sites exercise every native integration: " + totals);
        System.out.println("Native furnishing totals " + totals + " across all admitted sites, " + linkedPipes + " linked pipe pairs");
        check(fueledGenerator && poweredEngine && movedLiquid && movedItem,
                "native recovery and operation: Generator " + fueledGenerator + ", Engine " + poweredEngine
                        + ", liquid " + movedLiquid + ", item " + movedItem);
    }

    private void exercise(xd world, List<At> cells) {
        for (At at : cells) {
            if (!fueledGenerator && at.kind == Kind.GENERATOR) {
                TileEntityGenerator generator = (TileEntityGenerator) world.b(at.x, at.y, at.z);
                yw player = new yw(world) { @Override public void ab() {} };
                check(generator.getGuiContainer(player) instanceof ic2.common.ContainerBaseGenerator
                        && generator.wrenchCanRemove(player) && generator.getWrenchDropRate() > 0,
                        "native Generator container and wrench behavior");
                generator.a(1, new aan(263, 1, 0));
                for (int tick = 0; tick < 8; tick++) generator.n_();
                check(generator.fuel > 0 && generator.storage > 0, "generated Generator accepts coal and produces EU");
                fueledGenerator = true;
                System.out.println("PASS generated Generator accepts coal and produces EU");
            }
            if (!poweredEngine && at.kind == Kind.ENGINE) {
                TileEngine engine = (TileEngine) world.b(at.x, at.y, at.z);
                world.g(at.x + 1, at.y - 1, at.z, 4);
                world.d(at.x + 1, at.y, at.z, 76, 5);
                check(world.x(at.x, at.y, at.z), "native redstone supplies the generated engine");
                engine.a(0, new aan(263, 1, 0));
                for (int tick = 0; tick < 8; tick++) engine.n_();
                check(engine.isBurning() && engine.engine.energy > 0, "generated Steam Engine responds to coal and redstone");
                poweredEngine = true;
                System.out.println("PASS generated Steam Engine accepts coal and redstone");
            }
            if (!movedLiquid && at.kind == Kind.TANK) movedLiquid = liquid(world, at, cells);
            if (!movedItem && at.kind == Kind.ITEM_PIPE) movedItem = items(world, at, cells);
        }
    }

    private static boolean liquid(xd world, At tankAt, List<At> cells) {
        for (At at : cells) {
            int dx = at.x - tankAt.x, dz = at.z - tankAt.z;
            if (at.kind != Kind.FLUID_PIPE || at.y != tankAt.y || Math.abs(dx) + Math.abs(dz) != 1) continue;
            TileTank tank = (TileTank) world.b(tankAt.x, tankAt.y, tankAt.z);
            TileGenericPipe pipe = (TileGenericPipe) world.b(at.x, at.y, at.z);
            check(pipe.fill(direction(dx, dz), 180, 9, true) == 180, "native liquid inlet accepts a test volume");
            for (int tick = 0; tick < 120; tick++) {
                world.a(world.w() + 1);
                pipe.n_();
                tank.n_();
            }
            check(tank.getLiquidQuantity() > 0 && tank.getLiquidId() == 9, "generated pipe sends water to generated tank");
            System.out.println("PASS generated Stone Waterproof Pipe delivered water to the native Tank");
            return true;
        }
        return false;
    }

    private static boolean items(xd world, At first, List<At> cells) {
        for (At second : cells) {
            int dx = second.x - first.x, dz = second.z - first.z;
            if (second.kind != Kind.ITEM_PIPE || second.y != first.y || Math.abs(dx) + Math.abs(dz) != 1) continue;
            int x = second.x + dx, z = second.z + dz, y = first.y;
            if (world.a(x, y, z) != 9 || world.a(x + dx, y, z + dz) != 9) continue;
            int id = BuildCraftTransport.pipeItemsCobblestone.bQ;
            check(BlockGenericPipe.createPipe(world, x, y, z, id) != null
                    && world.d(x, y, z, BuildCraftTransport.genericPipeBlock.bO, 0), "extend generated item-pipe run");
            world.g(x + dx, y, z + dz, 54);
            hb chest = (hb) world.b(x + dx, y, z + dz);
            TileGenericPipe a = (TileGenericPipe) world.b(first.x, y, first.z);
            TileGenericPipe b = (TileGenericPipe) world.b(second.x, y, second.z);
            TileGenericPipe extension = (TileGenericPipe) world.b(x, y, z);
            extension.n_();
            Orientations direction = direction(dx, dz);
            a.entityEntering(new EntityPassiveItem(world, first.x + 0.5 - dx * 0.4, y + 0.3,
                    first.z + 0.5 - dz * 0.4, new aan(4, 1, 0)), direction);
            for (int tick = 0; tick < 420 && contents(chest).isEmpty(); tick++) {
                world.a(world.w() + 1);
                a.n_();
                b.n_();
                extension.n_();
            }
            check(!contents(chest).isEmpty(), "the extended native item pipes delivered the item");
            System.out.println("PASS extended generated Cobblestone Transport Pipe run delivered an item");
            return true;
        }
        return false;
    }

    private static Orientations direction(int dx, int dz) {
        return dx > 0 ? Orientations.XPos : dx < 0 ? Orientations.XNeg : dz > 0 ? Orientations.ZPos : Orientations.ZNeg;
    }

    void ownerCoordinates(File save, Object plan) throws Exception {
        List<String> lines = new ArrayList<>();
        EnumSet<Kind> seen = EnumSet.noneOf(Kind.class);
        for (At at : cells(plan)) {
            if ((at.kind == Kind.CHEST || at.kind == Kind.GENERATOR || at.kind == Kind.ENGINE || at.kind == Kind.TANK
                    || at.kind == Kind.BOOKSHELF || at.kind == Kind.ITEM_PIPE) && seen.add(at.kind))
                lines.add(at.role + " " + at.kind + " " + at.where());
        }
        Files.write(new File(save, "Interior coordinates.txt").toPath(), lines, StandardCharsets.UTF_8);
        for (String line : lines) System.out.println("Owner furnishing | " + line);
    }

    private void preview(xd world, File output, int sample, Object plan, List<At> cells) throws Exception {
        List<String> rows = new ArrayList<>();
        rows.add("role\tkind\tx\ty\tz\tblock\tmetadata\tfacing\tloot");
        for (At at : cells) {
            rows.add(at.role + "\t" + at.kind + "\t" + at.x + "\t" + at.y + "\t" + at.z + "\t"
                    + world.a(at.x, at.y, at.z) + "\t" + world.e(at.x, at.y, at.z) + "\t" + at.facing + "\t"
                    + (at.contents == null ? "" : at.contents));
        }
        Files.write(new File(output, "furnishings-" + sample + ".tsv").toPath(), rows, StandardCharsets.UTF_8);
        for (String role : Arrays.asList("ARCHIVE", "STORAGE", "POWER", "PUMP", "COLLAPSED")) {
            if (previewed.getOrDefault(role, 0) >= 2) continue;
            Kind focus = role.equals("ARCHIVE") ? Kind.BOOKSHELF : role.equals("STORAGE") ? Kind.CHEST
                    : role.equals("POWER") ? Kind.GENERATOR : role.equals("PUMP") ? Kind.TANK : Kind.RUBBLE;
            for (At at : cells) {
                if (!at.role.equals(role) || at.kind != focus) continue;
                int[] camera = roomCamera(world, plan, at);
                if (camera == null) continue;
                File image = new File(output, "room-" + sample + "-" + role.toLowerCase(java.util.Locale.ROOT) + ".zvox");
                AbyssalSceneSnapshot.write(world::d, image, camera, new int[] {at.x, at.y, at.z});
                previewed.merge(role, 1, Integer::sum);
                break;
            }
        }
    }

    private static int[] roomCamera(xd world, Object plan, At at) throws Exception {
        for (Object piece : (Object[]) field(plan, "pieces")) {
            if (at.x < (Integer) field(piece, "minX") || at.x > (Integer) field(piece, "maxX")
                    || at.y < (Integer) field(piece, "minY") || at.y > (Integer) field(piece, "maxY")
                    || at.z < (Integer) field(piece, "minZ") || at.z > (Integer) field(piece, "maxZ")) continue;
            int dir = (Integer) field(piece, "direction"), v = (Integer) field(piece, "length") / 2;
            int dx = new int[] {0, -1, 0, 1}[dir], dz = new int[] {1, 0, -1, 0}[dir];
            int x = (Integer) field(piece, "x") + dx * v, y = (Integer) field(piece, "y") + 2;
            int z = (Integer) field(piece, "z") + dz * v;
            if (world.a(x, y, z) == 9) return new int[] {x, y, z};
        }
        return null;
    }

    private static List<At> cells(Object plan) throws Exception {
        Object furniture = field(plan, "furnishings");
        List<At> result = new ArrayList<>();
        for (Object cell : ((Map<?, ?>) field(furniture, "geometry")).values()) result.add(new At(cell));
        result.sort(java.util.Comparator.comparingInt((At at) -> at.z).thenComparingInt(at -> at.x).thenComparingInt(at -> at.y));
        return result;
    }

    private static String contents(hb chest) {
        StringBuilder signature = new StringBuilder();
        for (int i = 0; i < chest.a(); i++) {
            aan item = chest.k_(i);
            if (item != null) signature.append(i).append(':').append(item.c).append('/').append(item.i())
                    .append('x').append(item.a).append(' ');
        }
        return signature.toString();
    }

    private static Object field(Object source, String name) throws Exception { return ObservatoryProbe.field(source, name); }
    private static void check(boolean ok, String reason) { if (!ok) throw new AssertionError(reason); }
}
