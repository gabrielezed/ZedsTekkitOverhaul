package zed.tekkitoverhaul.exploration.abyssal.worldgen;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.src.Block;
import static zed.tekkitoverhaul.exploration.abyssal.worldgen.ObservatoryPlan.WATER;

/** Frozen revision-seven furnishing policy with revision-specific vegetation and sanctuary layers. */
final class ObservatoryFurnishings {
    private static final int FIRST_CODE = 32;
    private static final long ROLE_SALT = 0xA35C3144DAEE301BL, COMPOSITION_SALT = 0xAE05323AECA46979L;
    private static final long MACHINE_SALT = 0xEE575F38D03234B7L, DAMAGE_SALT = 0x65B2376829711187L;
    private static final long LOOT_SALT = 0xE8671321B15EF111L;
    private static final long COLONY_SALT = 0xA7824A8F28E7DDD7L;

    enum Role { QUIET, ARCHIVE, STORAGE, WORKSHOP, POWER, PUMP, GALLERY, CISTERN, COLLAPSED, SANCTUARY }

    enum Kind {
        BOOKSHELF(Block.bookShelf), BARS(Block.fenceIron), TABLE(Block.workbench),
        PLANKS(Block.planks), GLASS(Block.thinGlass), RUBBLE(Block.cobblestoneMossy),
        CHEST(null), GENERATOR(null), CABLE(null), ITEM_PIPE(null), FLUID_PIPE(null), ENGINE(null), TANK(null),
        TANGLEWEED(null);

        final Block block;
        final int code = FIRST_CODE + ordinal();

        Kind(Block block) { this.block = block; }

        boolean installation() { return block == null && this != TANGLEWEED; }

        static Kind from(int code) {
            return code >= FIRST_CODE && code < FIRST_CODE + CATALOG.length ? CATALOG[code - FIRST_CODE] : null;
        }
    }

    private static final Kind[] CATALOG = Kind.values();

    static final class Cell {
        final Kind kind;
        final Role role;
        final int x, y, z, facing;
        final long seed;

        Cell(Kind kind, Role role, int x, int y, int z, int facing, long seed) {
            this.kind = kind;
            this.role = role;
            this.x = x;
            this.y = y;
            this.z = z;
            this.facing = facing;
            this.seed = seed;
        }
    }

    private final ObservatoryPlanSix plan;
    private final Map<Integer, Cell> geometry = new HashMap<Integer, Cell>();
    private final Map<Long, List<Cell>> installations = new HashMap<Long, List<Cell>>();
    private final Role[] roles;
    private final int treasureLimit;
    private int treasure;
    private boolean severedRun;

    ObservatoryFurnishings(ObservatoryPlanSix plan, ObservatoryPiece[] pieces, final int[] depths) {
        this.plan = plan;
        roles = new Role[pieces.length];
        List<Integer> eligible = new ArrayList<Integer>();
        int chambers = 0;
        for (int i = 0; i < pieces.length; i++) {
            ObservatoryPiece.Kind kind = pieces[i].kind;
            roles[i] = Role.QUIET;
            if (kind.chamber() && kind != ObservatoryPiece.Kind.ARENA && kind != ObservatoryPiece.Kind.ANTECHAMBER)
                chambers++;
            if (kind == ObservatoryPiece.Kind.OBSERVATION || kind == ObservatoryPiece.Kind.GALLERY
                    || kind == ObservatoryPiece.Kind.CISTERN) eligible.add(i);
        }
        treasureLimit = Math.min(8, 3 + chambers / 2);
        Collections.sort(eligible, new Comparator<Integer>() {
            @Override public int compare(Integer a, Integer b) {
                return Long.compare(mix(ROLE_SALT, a, depths[a]), mix(ROLE_SALT, b, depths[b]));
            }
        });
        if (!eligible.isEmpty()) {
            boolean powerFirst = (mix(MACHINE_SALT, 0, 0) & 1) == 0;
            roles[eligible.get(0)] = powerFirst ? Role.POWER : Role.PUMP;
            if (eligible.size() > 1 && (chambers >= 7 || (mix(MACHINE_SALT, 0, 1) & 3) != 0))
                roles[eligible.get(1)] = powerFirst ? Role.PUMP : Role.POWER;
        }
        for (int i : eligible) {
            if (roles[i] != Role.QUIET) continue;
            roles[i] = Role.STORAGE;
            break;
        }
        for (int i = 2; i < pieces.length; i++) {
            ObservatoryPiece p = pieces[i];
            long roleRoll = mix(ROLE_SALT, i, depths[i]);
            if (roles[i] == Role.QUIET) {
                switch (p.kind) {
                    case ARCHIVE: roles[i] = Role.ARCHIVE; break;
                    case CISTERN: roles[i] = Role.CISTERN; break;
                    case RUIN: roles[i] = Role.COLLAPSED; break;
                    case OBSERVATION:
                        roles[i] = (roleRoll & 3) == 0 ? Role.QUIET : Role.STORAGE;
                        break;
                    case GALLERY:
                        roles[i] = (roleRoll & 3) < 2 ? Role.GALLERY
                                : (roleRoll & 3) == 2 ? Role.WORKSHOP : Role.STORAGE;
                        break;
                    default: break;
                }
            }
            compose(p, i);
        }
        // Supplement small layouts with single caches in secondary rooms.
        for (int i = pieces.length - 1; i >= 2 && treasure < Math.min(4, treasureLimit); i--) {
            Role role = roles[i];
            if (role == Role.GALLERY || role == Role.WORKSHOP || role == Role.CISTERN || role == Role.STORAGE
                    || role == Role.ARCHIVE || role == Role.COLLAPSED)
                cache(pieces[i], i, -side(i), pieces[i].length - 3);
        }
        if (plan.revision() >= ObservatoryPlanSix.RECLAIMED) colonies(pieces);
        int[] shrine = plan.shrineChest();
        if (shrine != null) {
            for (int i = 0; i < pieces.length; i++) {
                ObservatoryPiece p = pieces[i];
                if (p.kind != ObservatoryPiece.Kind.ARENA) continue;
                roles[i] = Role.SANCTUARY;
                if (!put(p, i, p.across(shrine[0], shrine[2]), p.along(shrine[0], shrine[2]), 2, Kind.CHEST))
                    throw new IllegalStateException("Sanctuary chest lacks water clearance");
                treasure++;
            }
        }
    }

    private void colonies(ObservatoryPiece[] pieces) {
        int colonies = 0;
        for (int room = 2; room < pieces.length && colonies < 4; room++) {
            Role role = roles[room];
            ObservatoryPiece p = pieces[room];
            boolean sheltered = role == Role.ARCHIVE || role == Role.COLLAPSED || role == Role.POWER
                    || role == Role.PUMP || role == Role.CISTERN || role == Role.GALLERY;
            long roll = mix(COLONY_SALT, room, 0);
            if (!sheltered || p.kind.half < 3 || (roll & 3) == 0) continue;
            if (colony(p, room, roll)) colonies++;
        }
        // Even a heavily occupied layout can keep a single overgrown side recess.
        for (int room = 2; room < pieces.length && colonies == 0; room++) {
            ObservatoryPiece p = pieces[room];
            if (p.kind.chamber() && p.kind != ObservatoryPiece.Kind.ARENA && p.kind != ObservatoryPiece.Kind.ANTECHAMBER
                    && colony(p, room, mix(COLONY_SALT, room, 1))) colonies++;
        }
    }

    private boolean colony(ObservatoryPiece p, int room, long roll) {
        int side = (roll & 4) == 0 ? 1 : -1;
        int start = Math.floorMod((int) (roll >> 8), p.length - 2);
        for (int direction : new int[] {side, -side}) {
            for (int u = p.kind.half - 1; u >= 2; u--) {
                int wall = direction * u;
                for (int offset = 0; offset < p.length - 2; offset++) {
                    int v = 1 + (start + offset) % (p.length - 2);
                    if (!plant(p, room, wall, v)) continue;
                    int adjacent = v + ((roll & 8) == 0 ? 1 : -1);
                    if (!plant(p, room, wall, adjacent)) plant(p, room, wall, 2 * v - adjacent);
                    if (u > 2 && (roll & 16) != 0) plant(p, room, wall - direction, adjacent);
                    return true;
                }
            }
        }
        return false;
    }

    private boolean plant(ObservatoryPiece p, int room, int u, int v) {
        if (!fits(p, room, u, v, 1, Kind.TANGLEWEED)) return false;
        int x = p.xAt(u, v), y = p.floor(v) + 1, z = p.zAt(u, v);
        int floor = plan.masonry(x, y - 1, z) & 255;
        if (floor == WATER || floor == ObservatoryPlan.UNTOUCHED
                || (plan.masonry(x, y + 1, z) & 255) != WATER || at(x, y + 1, z) != null) return false;
        // Keep the immediate approaches to chests and interactive machinery clear.
        for (int dz = -1; dz <= 1; dz++) for (int dx = -1; dx <= 1; dx++) {
            Cell neighbor = at(x + dx, y, z + dz);
            if (neighbor != null && neighbor.kind.installation()) return false;
        }
        return put(p, room, u, v, 1, Kind.TANGLEWEED);
    }

    private void compose(ObservatoryPiece p, int room) {
        int side = side(room), wall = side * (p.kind.half - 1);
        int gap = (int) (mix(DAMAGE_SALT, room, 0) & 1);
        switch (roles[room]) {
            case ARCHIVE:
                // Vertical rows of shelving, with a broken protected reading bay opposite.
                for (int v : new int[] {2, 3, p.length - 3, p.length - 2}) {
                    int shelf = put(p, room, wall, v, 1, Kind.BOOKSHELF) ? wall : wall - side;
                    if (shelf != wall) put(p, room, shelf, v, 1, Kind.BOOKSHELF);
                    if ((v & 1) != gap) put(p, room, shelf, v, 2, Kind.BOOKSHELF);
                }
                put(p, room, -wall, 1, 2, Kind.BARS);
                put(p, room, -wall, 3, 2, Kind.BARS);
                put(p, room, -wall, p.length - 3, 1, Kind.TABLE);
                cache(p, room, -side, 3 + gap);
                break;
            case STORAGE:
                put(p, room, wall, 1, 1, Kind.PLANKS);
                put(p, room, wall, 1, 2, Kind.PLANKS);
                put(p, room, wall - side, 2, 1, Kind.PLANKS);
                put(p, room, -wall, p.length - 2, 1, Kind.BARS);
                cache(p, room, -side, p.length - 3);
                if ((mix(COMPOSITION_SALT, room, 2) & 1) == 0) cache(p, room, side, 3);
                break;
            case WORKSHOP:
                put(p, room, wall, 1, 1, Kind.TABLE);
                put(p, room, wall, 3, 1, Kind.PLANKS);
                put(p, room, wall, 3, 2, Kind.GLASS);
                put(p, room, -wall, p.length - 3, 1, Kind.RUBBLE);
                cache(p, room, -side, 2);
                break;
            case POWER:
            case PUMP:
                installation(p, room, side);
                put(p, room, -wall, 1, 1, Kind.TABLE);
                put(p, room, -wall, 3, 2, Kind.BARS);
                if ((mix(COMPOSITION_SALT, room, 3) & 1) == 0) cache(p, room, -side, p.length - 3);
                break;
            case GALLERY:
                put(p, room, wall, 2 + gap, 2, Kind.BARS);
                put(p, room, wall, p.length - 3, 2, Kind.GLASS);
                if (!severedRun && (mix(DAMAGE_SALT, room, 2) & 1) == 0)
                    severedRun = put(p, room, wall, 1, 2, Kind.CABLE);
                break;
            case CISTERN:
                put(p, room, wall, 3, 2, Kind.BARS);
                put(p, room, wall, p.length - 3, 2, Kind.BARS);
                break;
            case COLLAPSED:
                put(p, room, wall, 2, 1, Kind.RUBBLE);
                put(p, room, wall, 3, 1, Kind.RUBBLE);
                put(p, room, -wall, p.length - 3, 1, Kind.BARS);
                if ((mix(DAMAGE_SALT, room, 1) & 1) == 0) cache(p, room, -side, 2);
                break;
            default: break;
        }
    }

    private void installation(ObservatoryPiece p, int room, int side) {
        long roll = mix(MACHINE_SALT, room, 0);
        boolean power = roles[room] == Role.POWER;
        Kind[] line = power
                ? new Kind[] {(roll & 3) == 0 ? Kind.CABLE : Kind.GENERATOR, Kind.CABLE, Kind.CABLE}
                : new Kind[] {(roll & 3) == 0 ? Kind.FLUID_PIPE : Kind.TANK, Kind.FLUID_PIPE, Kind.FLUID_PIPE};
        for (int s : new int[] {side, -side}) {
            for (int u = p.kind.half - 1; u >= 2; u--) {
                for (int v = 1; v < p.length - 3; v++) {
                    int wall = s * u;
                    if (!fits(p, room, wall, v, 1, line[0]) || !fits(p, room, wall, v + 1, 1, line[1])
                            || !fits(p, room, wall, v + 2, 1, line[2])
                            || slice(p.xAt(wall, v), p.zAt(wall, v)) != slice(p.xAt(wall, v + 2), p.zAt(wall, v + 2)))
                        continue;
                    for (int j = 0; j < line.length; j++) put(p, room, wall, v + j, 1, line[j]);
                    if (!power) {
                        // A separate supply run ends beside the missing pump.
                        supply(p, room, -s, roll);
                    }
                    return;
                }
            }
        }
        // A cramped annex can retain just the machine and a severed connection.
        for (int s : new int[] {side, -side}) for (int v = 1; v < p.length - 2; v++) {
            int u = s * 2;
            if (!fits(p, room, u, v, 1, line[0])) continue;
            put(p, room, u, v, 1, line[0]);
            if (slice(p.xAt(u, v), p.zAt(u, v)) == slice(p.xAt(u, v + 1), p.zAt(u, v + 1)))
                put(p, room, u, v + 1, 1, line[1]);
            if (!power) supply(p, room, -s, roll);
            return;
        }
    }

    private void supply(ObservatoryPiece p, int room, int side, long roll) {
        if ((roll & 7) < 5 && supply(p, room, side, true)) return;
        supply(p, room, side, false);
    }

    private boolean supply(ObservatoryPiece p, int room, int side, boolean withEngine) {
        for (int u = p.kind.half - 1; u >= 2; u--) for (int v = 2; v < p.length - 2; v++) {
            int wall = side * u;
            if (!fits(p, room, wall, v, 1, Kind.ITEM_PIPE) || !fits(p, room, wall, v + 1, 1, Kind.ITEM_PIPE)
                    || slice(p.xAt(wall, v), p.zAt(wall, v)) != slice(p.xAt(wall, v + 1), p.zAt(wall, v + 1)))
                continue;
            if (withEngine && (!fits(p, room, wall, v - 1, 1, Kind.ENGINE)
                    || slice(p.xAt(wall, v - 1), p.zAt(wall, v - 1)) != slice(p.xAt(wall, v), p.zAt(wall, v))))
                continue;
            put(p, room, wall, v, 1, Kind.ITEM_PIPE);
            put(p, room, wall, v + 1, 1, Kind.ITEM_PIPE);
            if (withEngine) put(p, room, wall, v - 1, 1, Kind.ENGINE);
            return true;
        }
        return false;
    }

    private void cache(ObservatoryPiece p, int room, int side, int preferred) {
        if (treasure >= treasureLimit) return;
        for (int s : new int[] {side, -side}) {
            for (int u = p.kind.half - 1; u >= 2; u--) for (int offset = 0; offset < p.length - 2; offset++) {
                int v = 1 + Math.floorMod(preferred - 1 + offset, p.length - 2);
                if (put(p, room, s * u, v, 1, Kind.CHEST)) {
                    treasure++;
                    return;
                }
            }
        }
    }

    private boolean fits(ObservatoryPiece p, int room, int u, int v, int rise, Kind kind) {
        boolean shrine = roles[room] == Role.SANCTUARY;
        if ((!shrine && Math.abs(u) < 2) || v < 1 || v >= p.length - 1) return false;
        // Leave the side-port approaches and their turn into the center lane open.
        if (plan.portOpen(room, u < 0 ? 2 : 3) && Math.abs(v - p.length / 2) <= 1) return false;
        int x = p.xAt(u, v), y = p.floor(v) + rise, z = p.zAt(u, v);
        if (kind.installation() && ((x & 15) == 0 || (x & 15) == 15 || (z & 15) == 0 || (z & 15) == 15)) return false;
        if ((plan.masonry(x, y, z) & 255) != WATER || at(x, y, z) != null) return false;
        if (kind.installation() && rise == 1 && (plan.masonry(x, y - 1, z) & 255) == WATER) return false;
        if (kind == Kind.CHEST) {
            int inward = u > 0 ? -1 : 1;
            int frontX = p.xAt(shrine ? u : u + inward, shrine ? v - 1 : v), frontZ = p.zAt(shrine ? u : u + inward, shrine ? v - 1 : v);
            if ((plan.masonry(x, y + 1, z) & 255) != WATER || at(x, y + 1, z) != null
                    || (plan.masonry(frontX, y, frontZ) & 255) != WATER || at(frontX, y, frontZ) != null) return false;
            for (int dz = -1; dz <= 1; dz++) for (int dx = -1; dx <= 1; dx++) {
                if (Math.abs(dx) + Math.abs(dz) != 1) continue;
                Cell neighbor = at(x + dx, y, z + dz);
                if (neighbor != null && neighbor.kind == Kind.CHEST) return false;
            }
        }
        return true;
    }

    private boolean put(ObservatoryPiece p, int room, int u, int v, int rise, Kind kind) {
        if (!fits(p, room, u, v, rise, kind)) return false;
        int x = p.xAt(u, v), y = p.floor(v) + rise, z = p.zAt(u, v);
        boolean shrine = roles[room] == Role.SANCTUARY;
        int facingU = shrine || kind == Kind.ENGINE ? u : u + (u > 0 ? -1 : 1);
        int facingV = shrine ? v - 1 : kind == Kind.ENGINE ? v + 1 : v;
        int dx = p.xAt(facingU, facingV) - x, dz = p.zAt(facingU, facingV) - z;
        int facing = dz < 0 ? 2 : dz > 0 ? 3 : dx < 0 ? 4 : 5;
        Cell cell = new Cell(kind, roles[room], x, y, z, facing, mix(LOOT_SALT, room, (u + 10) * 32 + v));
        geometry.put(plan.index(x, y, z), cell);
        if (kind.installation()) {
            long key = slice(x, z);
            List<Cell> cells = installations.get(key);
            if (cells == null) {
                cells = new ArrayList<Cell>();
                installations.put(key, cells);
            }
            cells.add(cell);
        }
        return true;
    }

    Cell at(int x, int y, int z) {
        if (x < plan.minX || x > plan.maxX || z < plan.minZ || z > plan.maxZ) return null;
        return geometry.get(plan.index(x, y, z));
    }

    List<Cell> inChunk(int cx, int cz) {
        List<Cell> cells = installations.get((long) cx << 32 | (cz & 0xffffffffL));
        return cells == null ? Collections.<Cell>emptyList() : cells;
    }

    String summary() {
        int machinery = 0;
        for (Cell cell : geometry.values())
            if (cell.kind == Kind.GENERATOR || cell.kind == Kind.ENGINE || cell.kind == Kind.TANK) machinery++;
        return treasure + " planned chests | " + machinery + " planned machines";
    }

    Role role(int room) { return roles[room]; }

    private long mix(long salt, int room, int value) { return TrenchRegion.hash(plan.id ^ salt, room, value); }

    private static long slice(int x, int z) { return (long) (x >> 4) << 32 | ((z >> 4) & 0xffffffffL); }
    private int side(int room) { return (mix(COMPOSITION_SALT, room, 1) & 1) == 0 ? 1 : -1; }
}
