package zed.tekkitoverhaul.exploration.abyssal.worldgen;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import zed.tekkitoverhaul.exploration.abyssal.MarineType;
import static zed.tekkitoverhaul.exploration.abyssal.worldgen.ObservatoryPiece.*;

/** An immutable admitted graph. Only its intersecting chunk slices may write blocks. */
final class ObservatoryPlanSix extends ObservatoryPlan {
    static final int REVISION = 6, FURNISHED = 7, RECLAIMED = 8, SANCTUARY = 9, RADIUS = 55, FLOOR = 11, CEILING = 52, MAX_PIECES = 30;
    private static final int[][] STEPS = {{1,0,0},{-1,0,0},{0,1,0},{0,-1,0},{0,0,1},{0,0,-1}};
    private final ObservatoryPiece[] pieces;
    private final int[] openings;
    private final int[][] links;
    private final int[][] columns;
    private final long slices;
    private final int[] patrols;
    private final int revision;
    final ObservatoryFurnishings furnishings;
    private final int[] shrine;
    private final int arenaIndex, antechamberIndex;
    final int transitions, swimDistance;

    ObservatoryPlanSix(long id, int x, int z, List<ObservatoryPiece> layout) {
        this(id, x, z, layout, REVISION);
    }

    private ObservatoryPlanSix(long id, int x, int z, List<ObservatoryPiece> layout, int revision) {
        super(id, x, z, FLOOR, layout.get(0).direction, edge(layout, 0), edge(layout, 1), edge(layout, 2), edge(layout, 3));
        this.revision = revision;
        pieces = layout.toArray(new ObservatoryPiece[layout.size()]);
        openings = new int[pieces.length];
        links = graph(layout);
        openings[0] = 1;
        int arena = -1, antechamber = -1;
        for (int i = 0; i < pieces.length; i++) {
            if (pieces[i].kind == Kind.ARENA) arena = i;
            if (pieces[i].kind == Kind.ANTECHAMBER) antechamber = i;
            for (int side = 0; side < 4; side++) if (links[i][side] >= 0) openings[i] |= 1 << side;
        }
        arenaIndex = arena;
        antechamberIndex = antechamber;
        long reserved = 0;
        int stride = maxX - minX + 1;
        columns = new int[stride * (maxZ - minZ + 1)][];
        for (int i = 0; i < pieces.length; i++) {
            ObservatoryPiece piece = pieces[i];
            for (int cz = piece.minZ >> 4; cz <= piece.maxZ >> 4; cz++)
                for (int cx = piece.minX >> 4; cx <= piece.maxX >> 4; cx++) reserved |= 1L << slice(cx, cz);
            for (int wz = piece.minZ; wz <= piece.maxZ; wz++) for (int wx = piece.minX; wx <= piece.maxX; wx++) {
                int index = column(wx, wz);
                int[] old = columns[index], next = old == null ? new int[1] : Arrays.copyOf(old, old.length + 1);
                next[next.length - 1] = i;
                columns[index] = next;
            }
        }
        slices = reserved;
        int[] depths = depths(links);
        transitions = arena < 0 ? -1 : depths[arena];
        shrine = shrineChest();
        furnishings = revision >= FURNISHED ? new ObservatoryFurnishings(this, pieces, depths) : null;
        patrols = furnishings == null ? patrols(depths) : distributedPatrols(depths);
        swimDistance = inspect(depths);
    }

    ObservatoryPlanSix furnished() {
        return new ObservatoryPlanSix(id, x, z, Arrays.asList(pieces), SANCTUARY);
    }

    private static int edge(List<ObservatoryPiece> pieces, int side) {
        int value = side % 2 == 0 ? Integer.MAX_VALUE : Integer.MIN_VALUE;
        for (ObservatoryPiece p : pieces) {
            switch (side) {
                case 0: value = Math.min(value, p.minX); break;
                case 1: value = Math.max(value, p.maxX); break;
                case 2: value = Math.min(value, p.minZ); break;
                default: value = Math.max(value, p.maxZ);
            }
        }
        return value;
    }

    static int[][] graph(List<ObservatoryPiece> pieces) {
        int[][] graph = new int[pieces.size()][4];
        for (int[] row : graph) Arrays.fill(row, -1);
        for (int i = 0; i < pieces.size(); i++) for (int j = i + 1; j < pieces.size(); j++) {
            for (Port a : pieces.get(i).ports) for (Port b : pieces.get(j).ports) {
                if (a != null && (i != 0 || a.index != 0) && a.joins(b)) {
                    graph[i][a.index] = j;
                    graph[j][b.index] = i;
                }
            }
        }
        return graph;
    }

    static int[] depths(int[][] graph) {
        int[] distances = new int[graph.length];
        Arrays.fill(distances, -1);
        ArrayDeque<Integer> queue = new ArrayDeque<Integer>();
        distances[0] = 0;
        queue.add(0);
        while (!queue.isEmpty()) {
            int i = queue.removeFirst();
            for (int j : graph[i]) if (j >= 0 && distances[j] < 0) {
                distances[j] = distances[i] + 1;
                queue.add(j);
            }
        }
        return distances;
    }

    private int[] patrols(int[] depths) {
        int[] result = new int[Math.min(10 + (int) (id & 1), pieces.length - 3)];
        int next = 0;
        for (int priority = 0; priority < 3 && next < result.length; priority++) {
            for (int i = 1; i < pieces.length && next < result.length; i++) {
                Kind kind = pieces[i].kind;
                if (kind == Kind.ARENA || kind == Kind.FLIGHT || kind == Kind.VESTIBULE || kind == Kind.LINK) continue;
                int rank = kind.chamber() || kind == Kind.CROSSING || depths[i] == 2 ? 0 : kind == Kind.TEE ? 1 : 2;
                if (rank == priority) result[next++] = i;
            }
        }
        return Arrays.copyOf(result, next);
    }

    private int[] distributedPatrols(int[] depths) {
        int[] selected = new int[Math.min(10 + (int) (id & 1), pieces.length - 3)];
        boolean[] used = new boolean[pieces.length];
        int count = 0;
        while (count < selected.length) {
            int best = -1, bestScore = Integer.MIN_VALUE;
            for (int i = 2; i < pieces.length; i++) {
                Kind kind = pieces[i].kind;
                if (used[i] || kind == Kind.ARENA || kind == Kind.FLIGHT || kind == Kind.LINK) continue;
                int[] home = center(pieces[i], 1);
                if (!water(home[0], home[1], home[2])) continue;
                int separation = 24;
                for (int j = 0; j < count; j++) {
                    int[] other = center(pieces[selected[j]], 1);
                    separation = Math.min(separation, Math.abs(home[0] - other[0]) + Math.abs(home[1] - other[1])
                            + Math.abs(home[2] - other[2]));
                }
                int score = 3 * separation + (kind.chamber() || kind == Kind.CROSSING ? 18 : 0)
                        + (kind == Kind.ANTECHAMBER ? 18 : 0)
                        + (depths[i] <= 3 && count > 0 ? 9 : 0)
                        + (int) (TrenchRegion.hash(id ^ 0xEC429D95L, i, depths[i]) & 7);
                if (score > bestScore) {
                    bestScore = score;
                    best = i;
                }
            }
            if (best < 0) break;
            used[best] = true;
            selected[count++] = best;
        }
        return Arrays.copyOf(selected, count);
    }

    ObservatoryPiece patrolRoom(int slot) { return pieces[patrols[slot]]; }
    boolean portOpen(int room, int port) { return (openings[room] & 1 << port) != 0; }

    String pieceAt(int wx, int wy, int wz) {
        if (!coversColumn(wx, wz)) return null;
        for (int i : columns[column(wx, wz)]) {
            ObservatoryPiece p = pieces[i];
            if (wy >= p.minY && wy <= p.maxY) return p.kind + " | " + furnishings.role(i);
        }
        return null;
    }

    @Override int revision() { return revision; }
    @Override int population() { return patrols.length; }
    @Override int stationRoom(int slot) { return patrols[slot]; }
    @Override int[] station(int slot) { return center(pieces[patrols[slot]], 1); }
    @Override int across(int wx, int wz) { return wx - x; }
    @Override int along(int wx, int wz) { return wz - z; }
    @Override int[] position(int u, int h, int v) { return new int[] {x + u, y + h, z + v}; }

    @Override int[] entrance() { return at(pieces[0], 0, 1, 0); }
    @Override int[] arenaCenter() { return center(pieces[arenaIndex], 2); }
    int[] shrineChest() {
        if (revision < SANCTUARY || arenaIndex < 0) return null;
        ObservatoryPiece p = pieces[arenaIndex];
        // Select a central pedestal whose chest and front water are owned by the same chunk.
        for (int v = p.length - 3; v >= p.length - 5; v--) for (int u : new int[] {0, -1, 1}) {
            int[] chest = at(p, u, 2, v);
            int lx = chest[0] & 15, lz = chest[2] & 15;
            if (lx > 0 && lx < 15 && lz > 0 && lz < 15) return chest;
        }
        throw new IllegalStateException("No interior sanctuary chest cell");
    }

    @Override int[] arenaCorner(boolean far) { return corner(pieces[arenaIndex], far); }
    @Override int[] antechamberCorner(boolean far) { return corner(pieces[antechamberIndex], far); }

    @Override int[] arenaEntry(boolean side) {
        ObservatoryPiece piece = pieces[arenaIndex];
        return at(piece, 0, 1, side ? 1 : 0);
    }

    private static int[] center(ObservatoryPiece p, int rise) {
        return at(p, 0, rise, p.length / 2);
    }

    private static int[] at(ObservatoryPiece p, int u, int rise, int v) {
        return new int[] {p.xAt(u, v), p.floor(v) + rise, p.zAt(u, v)};
    }

    private static int[] corner(ObservatoryPiece p, boolean far) {
        return far ? new int[] {p.maxX - 1, p.maxY - 1, p.maxZ - 1} : new int[] {p.minX + 1, p.minY + 1, p.minZ + 1};
    }

    @Override long allSlices() { return slices; }

    @Override boolean intersects(int cx, int cz) {
        return super.intersects(cx, cz) && (slices & 1L << slice(cx, cz)) != 0;
    }

    @Override boolean coversColumn(int wx, int wz) {
        return wx >= minX && wx <= maxX && wz >= minZ && wz <= maxZ && columns[column(wx, wz)] != null;
    }

    private int column(int wx, int wz) { return wx - minX + (wz - minZ) * (maxX - minX + 1); }

    @Override int voxel(int u, int h, int v, int seabed) {
        int wx = x + u, wz = z + v;
        if (furnishings != null && coversColumn(wx, wz) && FLOOR + h > FLOOR && FLOOR + h < CEILING) {
            ObservatoryFurnishings.Cell cell = furnishings.at(wx, FLOOR + h, wz);
            if (cell != null) return cell.kind == ObservatoryFurnishings.Kind.TANGLEWEED
                    ? cell.kind.code | MarineType.TANGLEWEED.occupiedWaterMetadata() << 8
                    : cell.kind.code;
        }
        return masonry(wx, FLOOR + h, wz);
    }

    int masonry(int wx, int wy, int wz) {
        if (!coversColumn(wx, wz)) return UNTOUCHED;
        for (int i : columns[column(wx, wz)]) {
            ObservatoryPiece piece = pieces[i];
            if (wy < piece.minY || wy > piece.maxY) continue;
            int cell = piece.voxel(wx, wy, wz, openings[i], id);
            if (cell == WATER && i == arenaIndex && shrine != null) {
                int accent = sanctuary(piece, wx, wy, wz);
                if (accent != WATER) return accent;
            }
            if (cell != UNTOUCHED) return cell;
        }
        return UNTOUCHED;
    }

    private int sanctuary(ObservatoryPiece arena, int x, int y, int z) {
        int u = arena.across(x, z), v = arena.along(x, z), rise = y - arena.floor(v);
        int altarV = arena.along(shrine[0], shrine[2]);
        int altarU = arena.across(shrine[0], shrine[2]);
        if (v == altarV && rise == 1 && Math.abs(u - altarU) <= 1)
            return u == altarU ? PEDESTAL : SLAB;
        if (v == arena.length - 2 && Math.abs(u) <= 4 && rise == 1) return FRIEZE;
        if (v == arena.length - 2 && Math.abs(u) == 3 && rise >= 2 && rise <= 6)
            return rise == 4 ? LAMP : rise == 6 ? CARVED : PILLAR;
        if (v == arena.length - 2 && Math.abs(u) < 3 && rise == 6) return CARVED;
        if (Math.abs(u) == 7 && (v == 6 || v == 12) && rise <= 3 && rise >= 1)
            return rise == 3 ? CARVED : PILLAR;
        return WATER;
    }

    @Override int cell(int u, int h, int v, int seabed) { return voxel(u, h, v, seabed) & 255; }
    @Override boolean connected(boolean bypass) { return swimDistance >= 0; }

    private int inspect(int[] depths) {
        if (arenaIndex < 0 || antechamberIndex < 0 || transitions < 8 || population() < 8
                || links[arenaIndex][0] != antechamberIndex) return -1;
        for (int depth : depths) if (depth < 0) return -1;
        int layer = columns.length, stride = maxX - minX + 1;
        int[] distance = new int[layer * (CEILING - FLOOR)];
        Arrays.fill(distance, -1);
        int[] start = entrance();
        int index = index(start[0], start[1], start[2]);
        if (!water(start[0], start[1], start[2])) return -1;
        int[] queue = new int[distance.length];
        int head = 0, size = 1;
        queue[0] = index;
        distance[index] = 0;
        while (head < size) {
            int cell = queue[head++];
            int wx = minX + cell % layer % stride, h = FLOOR + cell / layer, wz = minZ + cell % layer / stride;
            for (int[] step : STEPS) {
                int xx = wx + step[0], yy = h + step[1], zz = wz + step[2];
                if (!water(xx, yy, zz)) continue;
                int next = index(xx, yy, zz);
                if (distance[next] >= 0) continue;
                distance[next] = distance[cell] + 1;
                queue[size++] = next;
            }
        }
        for (int i = 0; i < pieces.length; i++) {
            ObservatoryPiece piece = pieces[i];
            int[] middle = center(piece, 1);
            if (distance[index(middle[0], middle[1], middle[2])] < 0) return -1;
            for (Port port : piece.ports) {
                if (port != null && (openings[i] & 1 << port.index) != 0
                        && distance[index(port.x, port.y + 1, port.z)] < 0) return -1;
            }
        }
        int[] boss = arenaCenter();
        for (int i = 0; i < pieces.length; i++) {
            if (depths[i] > 2) continue;
            int[] middle = center(pieces[i], 2);
            if (!screened(middle, boss)) return -1;
            for (Port port : pieces[i].ports)
                if (port != null && (openings[i] & 1 << port.index) != 0
                        && !screened(new int[] {port.x, port.y + 2, port.z}, boss)) return -1;
        }
        ObservatoryPiece arena = pieces[arenaIndex];
        for (int v = 3; v < arena.length - (shrine == null ? 3 : 5); v++) for (int u = -6; u <= 6; u++)
            for (int h = 1; h <= 7; h++)
                if (cell(arena.xAt(u, v) - x, arena.y + h - y, arena.zAt(u, v) - z, 0) != WATER) return -1;
        int swim = distance[index(boss[0], boss[1], boss[2])];
        return swim >= 60 ? swim : -1;
    }

    int index(int wx, int h, int wz) { return column(wx, wz) + (h - FLOOR) * columns.length; }

    private boolean water(int wx, int h, int wz) {
        return h > FLOOR && h < CEILING - 1 && cell(wx - x, h - FLOOR, wz - z, 0) == WATER
                && cell(wx - x, h + 1 - FLOOR, wz - z, 0) == WATER;
    }

    private boolean screened(int[] from, int[] to) {
        for (int eye = 0; eye <= 2; eye++) {
            for (int silhouette = 0; silhouette <= 4; silhouette++) {
                if (!hitsMasonry(from, from[1] + eye, to, to[1] + silhouette)) return false;
            }
        }
        return true;
    }

    private boolean hitsMasonry(int[] from, int startY, int[] to, int endY) {
        int steps = 4 * (Math.abs(to[0] - from[0]) + Math.abs(endY - startY) + Math.abs(to[2] - from[2]));
        for (int i = 1; i < steps; i++) {
            double t = i / (double) steps;
            int wx = (int) Math.floor(from[0] + (to[0] - from[0]) * t + .5);
            int h = (int) Math.floor(startY + (endY - startY) * t + .5);
            int wz = (int) Math.floor(from[2] + (to[2] - from[2]) * t + .5);
            int material = cell(wx - x, h - FLOOR, wz - z, 0);
            if (material == BRICK || material == ERODED || material == FRIEZE || material == CARVED) return true;
        }
        return false;
    }

    void write(DataOutputStream out) throws IOException {
        out.writeByte(pieces.length);
        for (ObservatoryPiece p : pieces) {
            out.writeByte(p.kind.ordinal());
            out.writeByte(p.x - x);
            out.writeByte(p.y);
            out.writeByte(p.z - z);
            out.writeByte(p.direction);
            out.writeByte(p.variant);
        }
    }

    static ObservatoryPlanSix read(DataInputStream in, long id, int x, int z) throws IOException {
        return read(in, id, x, z, REVISION);
    }

    static ObservatoryPlanSix read(DataInputStream in, long id, int x, int z, int revision) throws IOException {
        int count = in.readUnsignedByte();
        if (count < 12 || count > MAX_PIECES) throw new IOException("Invalid Observatory piece count");
        List<ObservatoryPiece> pieces = new ArrayList<ObservatoryPiece>(count);
        int[] counts = new int[Kind.values().length];
        for (int i = 0; i < count; i++) {
            int kind = in.readUnsignedByte(), px = x + in.readByte(), py = in.readUnsignedByte(),
                    pz = z + in.readByte(), dir = in.readUnsignedByte(), variant = in.readUnsignedByte();
            if (kind >= counts.length || dir > 3) throw new IOException("Invalid Observatory piece");
            Kind type = Kind.values()[kind];
            if (++counts[kind] > type.limit || (i == 0) != (type == Kind.PORTAL)
                    || (i == 1) != (type == Kind.VESTIBULE)
                    || (type == Kind.PORTAL ? px != x || pz != z || variant > 20 : variant > (type == Kind.LINK ? 47 : 3)))
                throw new IOException("Invalid Observatory component parameters");
            ObservatoryPiece piece = new ObservatoryPiece(type, px, py, pz, dir, variant);
            if (!ObservatoryLayout.inside(piece, x, z)) throw new IOException("Invalid Observatory volume");
            for (ObservatoryPiece p : pieces) if (p.intersects(piece)) throw new IOException("Overlapping Observatory pieces");
            pieces.add(piece);
        }
        ObservatoryPlanSix restored = new ObservatoryPlanSix(id, x, z, pieces, revision);
        if (!restored.connected(false)) throw new IOException("Disconnected Observatory structure");
        return restored;
    }
}
