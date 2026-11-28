package zed.tekkitoverhaul.exploration.abyssal.worldgen;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import net.minecraft.src.Block;
import net.minecraft.src.ChunkProviderGenerate;
import net.minecraft.src.MapGenCaves;
import net.minecraft.src.MapGenRavine;
import net.minecraft.src.World;
import static zed.tekkitoverhaul.exploration.abyssal.worldgen.ObservatoryPiece.*;
import static zed.tekkitoverhaul.exploration.abyssal.worldgen.ObservatoryPlanSix.*;

/** Evaluates a bounded connector frontier against the shaped native seabed. */
final class ObservatoryLayout {
    private static final long SALT = 0xc207e3085d6bc517L;
    private final World world;
    private final ChunkProviderGenerate sampler;
    private final Map<Long, Stratum> terrain = new HashMap<Long, Stratum>();
    private final MapGenCaves caves = new MapGenCaves();
    private final MapGenRavine ravines = new MapGenRavine();
    private final long id;
    private final int x, z;

    ObservatoryLayout(World world, ObservatoryPlan candidate) {
        this.world = world;
        sampler = new ChunkProviderGenerate(world, world.getSeed(), false);
        id = candidate.id;
        x = candidate.x;
        z = candidate.z;
    }

    ObservatoryPlanSix generate() {
        Random random = new Random(id ^ world.getSeed() ^ SALT);
        int first = random.nextInt(4);
        ObservatoryPlanSix fallback = null;
        for (int attempt = 0; attempt < 40; attempt++) {
            int direction = (first + attempt) & 3;
            int sill = 44;
            for (int l = -1; l <= 2; l++) for (int w = -1; w <= 1; w++)
                sill = Math.min(sill, floor(x + DX[direction] * l + DZ[direction] * w,
                        z + DZ[direction] * l - DX[direction] * w));
            if (sill < 17) continue;
            int interior = Math.max(FLOOR + 3, sill - 20);
            int variation = attempt < 4 ? 0 : random.nextInt(Math.max(1, sill - interior - 5));
            ObservatoryPiece portal = new ObservatoryPiece(Kind.PORTAL, x, sill, z, direction, sill - interior - variation);
            ObservatoryPiece vestibule = ObservatoryPiece.attach(Kind.VESTIBULE, portal.ports[1], 0);
            List<ObservatoryPiece> pieces = new ArrayList<ObservatoryPiece>();
            if (!fits(portal, pieces)) continue;
            pieces.add(portal);
            if (!fits(vestibule, pieces)) continue;
            pieces.add(vestibule);
            ObservatoryPlanSix layout = grow(pieces, random);
            if (layout == null) continue;
            if (layout.transitions <= 12 && layout.swimDistance <= 125) return layout;
            if (fallback == null || layout.swimDistance < fallback.swimDistance) fallback = layout;
        }
        return fallback;
    }

    private ObservatoryPlanSix grow(List<ObservatoryPiece> pieces, Random random) {
        int[] counts = new int[Kind.values().length];
        List<Port> blocked = new ArrayList<Port>();
        int target = 21 + random.nextInt(6);
        for (int round = 0; round < 95 && pieces.size() < target; round++) {
            int[][] graph = graph(pieces);
            int[] depth = depths(graph);
            Port chosen = null;
            int score = Integer.MIN_VALUE;
            boolean seekDepth = round % 3 != 2;
            for (int i = 1; i < pieces.size(); i++) {
                if (depth[i] >= 15) continue;
                for (int side = 1; side < 4; side++) {
                    Port port = pieces.get(i).ports[side];
                    if (port == null || graph[i][side] >= 0 || blocked.contains(port)) continue;
                    int priority = random.nextInt(22) + (seekDepth ? Math.min(depth[i], 10) * 3 : 12 - depth[i]);
                    if (priority > score) {
                        chosen = port;
                        score = priority;
                    }
                }
            }
            if (chosen == null) break;
            ObservatoryPiece proposed = pick(chosen, pieces, counts, random);
            if (proposed == null) blocked.add(chosen);
            else {
                pieces.add(proposed);
                counts[proposed.kind.ordinal()]++;
            }
        }
        if (pieces.size() < 16) return null;
        int chambers = 0;
        for (ObservatoryPiece piece : pieces) if (piece.kind.chamber()) chambers++;
        if (chambers < 4) return null;
        closeLoop(pieces, random);
        int[][] graph = graph(pieces);
        int[] distance = depths(graph);
        int branches = 0;
        for (int[] links : graph) {
            int degree = 0;
            for (int link : links) if (link >= 0) degree++;
            if (degree >= 3) branches++;
        }
        if (branches < 2) return null;
        ObservatoryPlanSix best = null;
        for (int depth : new int[] {9, 8, 10, 7, 6, 11, 12, 13, 14, 15}) {
            List<Port> exits = new ArrayList<Port>();
            for (int i = 2; i < pieces.size(); i++) {
                if (distance[i] != depth) continue;
                for (int side = 1; side < 4; side++) {
                    Port port = pieces.get(i).ports[side];
                    if (port != null && graph[i][side] < 0) exits.add(port);
                }
            }
            while (!exits.isEmpty()) {
                Port port = exits.remove(random.nextInt(exits.size()));
                int handedness = random.nextInt(2);
                for (int turn = 0; turn < 2; turn++) {
                    ObservatoryPiece ante = ObservatoryPiece.attach(Kind.ANTECHAMBER, port, turn ^ handedness);
                    if (!fits(ante, pieces)) continue;
                    pieces.add(ante);
                    ObservatoryPiece arena = ObservatoryPiece.attach(Kind.ARENA, ante.ports[2 + (turn ^ handedness)], 0);
                    if (fits(arena, pieces)) {
                        pieces.add(arena);
                        ObservatoryPlanSix accepted = contained(pieces) ? new ObservatoryPlanSix(id, x, z, pieces) : null;
                        if (accepted != null && accepted.connected(false)) {
                            if (accepted.swimDistance <= 120) return accepted;
                            if (best == null || accepted.swimDistance < best.swimDistance) best = accepted;
                        }
                        pieces.remove(pieces.size() - 1);
                    }
                    pieces.remove(pieces.size() - 1);
                }
            }
        }
        return best;
    }

    private void closeLoop(List<ObservatoryPiece> pieces, Random random) {
        int[][] graph = graph(pieces);
        List<Port> frontier = new ArrayList<Port>();
        for (int i = 2; i < pieces.size(); i++) for (int side = 1; side < 4; side++)
            if (graph[i][side] < 0 && pieces.get(i).ports[side] != null) frontier.add(pieces.get(i).ports[side]);
        Collections.shuffle(frontier, random);
        for (Port a : frontier) for (Port b : frontier) {
            if (a.piece == b.piece || a.y != b.y) continue;
            ObservatoryPiece direct = connect(a, b, pieces);
            if (direct != null) {
                pieces.add(direct);
                return;
            }
            int relative = (b.direction + 2 - a.direction) & 3;
            if (relative != 1 && relative != 3) continue;
            int ahead = (b.x - a.x) * DX[a.direction] + (b.z - a.z) * DZ[a.direction];
            int len = ahead + 2;
            if (len < 6 || len > 19) continue;
            int turn = relative == 1 ? 1 : 2;
            ObservatoryPiece corner = ObservatoryPiece.attach(Kind.LINK, a, (turn << 4) | (len - 4));
            if (!fits(corner, pieces)) continue;
            pieces.add(corner);
            Port exit = corner.ports[turn + 1];
            if (exit.joins(b)) return;
            ObservatoryPiece other = connect(exit, b, pieces);
            if (other != null) {
                pieces.add(other);
                return;
            }
            pieces.remove(pieces.size() - 1);
        }
    }

    private ObservatoryPiece connect(Port a, Port b, List<ObservatoryPiece> pieces) {
        if (((a.direction + 2) & 3) != b.direction) return null;
        int length = (b.x - a.x) * DX[a.direction] + (b.z - a.z) * DZ[a.direction] - 1;
        if (length < 4 || length > 19) return null;
        ObservatoryPiece bridge = ObservatoryPiece.attach(Kind.LINK, a, length - 4);
        return bridge.ports[1].joins(b) && fits(bridge, pieces) ? bridge : null;
    }

    private ObservatoryPiece pick(Port port, List<ObservatoryPiece> pieces, int[] counts, Random random) {
        List<ObservatoryPiece> options = new ArrayList<ObservatoryPiece>();
        List<Integer> weights = new ArrayList<Integer>();
        int total = 0;
        for (Kind kind : Kind.values()) {
            int count = counts[kind.ordinal()];
            if (kind.weight == 0 || count >= kind.limit || kind == port.piece.kind && kind != Kind.TURN) continue;
            int variant = random.nextInt(4);
            int variations = kind == Kind.FLIGHT || kind == Kind.TURN || kind == Kind.OBSERVATION
                    || kind == Kind.ARCHIVE ? 2 : 1;
            for (int i = 0; i < variations; i++) {
                ObservatoryPiece proposed = ObservatoryPiece.attach(kind, port, variant ^ i);
                if (!fits(proposed, pieces)) continue;
                int weight = Math.max(1, kind.weight / variations - count);
                options.add(proposed);
                weights.add(weight);
                total += weight;
            }
        }
        if (total == 0) return null;
        int ticket = random.nextInt(total);
        for (int i = 0; i < options.size(); i++) {
            ticket -= weights.get(i);
            if (ticket < 0) return options.get(i);
        }
        throw new AssertionError("Invalid Observatory weights");
    }

    static boolean inside(ObservatoryPiece piece, int x, int z) {
        return piece.minX >= x - RADIUS && piece.maxX <= x + RADIUS && piece.minZ >= z - RADIUS
                && piece.maxZ <= z + RADIUS && piece.minY >= FLOOR && piece.maxY <= CEILING;
    }

    private boolean fits(ObservatoryPiece piece, List<ObservatoryPiece> pieces) {
        if (!inside(piece, x, z)) return false;
        for (ObservatoryPiece accepted : pieces) if (accepted.intersects(piece)) return false;
        int sampled = 0, hollow = 0;
        for (int wz = piece.minZ; wz <= piece.maxZ; wz++) for (int wx = piece.minX; wx <= piece.maxX; wx++) {
            Stratum stratum = sample(wx, wz);
            AbyssalWorldgen.Plan sample = stratum == null ? null : stratum.plan;
            int column = (wx & 15) + (wz & 15) * 16;
            if (sample == null || sample.floor[column] == 0 || sample.influence[column] < 0.42) return false;
            int v = piece.along(wx, wz), u = piece.across(wx, wz);
            if (piece.kind == Kind.PORTAL && v < piece.length - 4) continue;
            int roof = piece.roof(u, v);
            if (roof + (piece.kind == Kind.ARENA ? 3 : 2) > sample.floor[column]) return false;
            sampled++;
            if (!AbyssalWorldgen.geology(stratum.block(wx, roof + 1, wz))
                    || !AbyssalWorldgen.geology(stratum.block(wx, roof + 2, wz))) hollow++;
            for (int y = piece.minY; y <= roof; y++) {
                int block = stratum.block(wx, y, wz);
                if (block == Block.lavaStill.blockID || block == Block.lavaMoving.blockID) return false;
            }
        }
        return hollow * 100 <= sampled * (piece.kind == Kind.ARENA ? 11 : 27);
    }

    private boolean contained(List<ObservatoryPiece> pieces) {
        int covered = 0, total = 0;
        for (int i = 1; i < pieces.size(); i++) {
            ObservatoryPiece piece = pieces.get(i);
            for (int wz = piece.minZ; wz <= piece.maxZ; wz++) for (int wx = piece.minX; wx <= piece.maxX; wx++) {
                int roof = piece.roof(piece.across(wx, wz), piece.along(wx, wz));
                if (AbyssalWorldgen.geology(sample(wx, wz).block(wx, roof + 1, wz))) covered++;
                total++;
            }
        }
        return covered * 100 >= total * 93;
    }

    private int floor(int wx, int wz) {
        Stratum stratum = sample(wx, wz);
        return stratum == null ? 0 : stratum.plan.floor[(wx & 15) + (wz & 15) * 16];
    }

    private Stratum sample(int wx, int wz) {
        int cx = wx >> 4, cz = wz >> 4;
        long key = ((long) cx << 32) | (cz & 0xffffffffL);
        if (!terrain.containsKey(key)) {
            byte[] raw = new byte[32768];
            AbyssalWorldgen.Plan plan = AbyssalWorldgen.sample(world, sampler, cx, cz, raw);
            if (plan != null) {
                caves.generate(sampler, world, cx, cz, raw);
                ravines.generate(sampler, world, cx, cz, raw);
            }
            terrain.put(key, plan == null ? null : new Stratum(plan, raw));
        }
        return terrain.get(key);
    }

    private static final class Stratum {
        final AbyssalWorldgen.Plan plan;
        final byte[] blocks;

        Stratum(AbyssalWorldgen.Plan plan, byte[] blocks) {
            this.plan = plan;
            this.blocks = blocks;
        }

        int block(int x, int y, int z) { return blocks[((x & 15) << 11) | ((z & 15) << 7) | y] & 255; }
    }
}
