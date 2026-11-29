package zed.tekkitoverhaul.exploration.abyssal.worldgen;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Random;
import net.minecraft.src.Chunk;
import net.minecraft.src.ExtendedBlockStorage;
import zed.tekkitoverhaul.exploration.abyssal.AbyssalRegistry.MaterialType;
import zed.tekkitoverhaul.exploration.abyssal.MarineType;

/** Plans in world space and writes only the current provider-owned slice. */
final class AbyssalLandscape {
    private static final int REACH = 15;
    private static final int[][] CARDINAL = {{1, 0}, {0, 1}, {-1, 0}, {0, -1}};

    private enum Grid {
        TREES(16, 3, 7739), LANDMARKS(36, 3, 19763), FOSSILS(80, 30, 41927);

        final int spacing, margin;
        final long salt;

        Grid(int spacing, int margin, long salt) {
            this.spacing = spacing;
            this.margin = margin;
            this.salt = salt;
        }
    }

    private AbyssalLandscape() {}

    static void decorate(Chunk chunk, AbyssalWorldgen.Plan plan) {
        scatter(chunk, plan, Grid.TREES);
        scatter(chunk, plan, Grid.LANDMARKS);
        scatter(chunk, plan, Grid.FOSSILS);
    }

    private static void scatter(Chunk chunk, AbyssalWorldgen.Plan plan, Grid grid) {
        int spacing = grid.spacing;
        int jitter = spacing - 2 * grid.margin;
        int startX = chunk.xPosition << 4, startZ = chunk.zPosition << 4;
        for (int gz = Math.floorDiv(startZ - REACH, spacing); gz <= Math.floorDiv(startZ + 15 + REACH, spacing); gz++) {
            for (int gx = Math.floorDiv(startX - REACH, spacing); gx <= Math.floorDiv(startX + 15 + REACH, spacing); gx++) {
                Random random = new Random(TrenchRegion.hash(plan.seed ^ grid.salt, gx, gz));
                int wx = gx * spacing + grid.margin + random.nextInt(jitter);
                int wz = gz * spacing + grid.margin + random.nextInt(jitter);
                int x = wx - startX, z = wz - startZ;
                if (x < -REACH || x > 15 + REACH || z < -REACH || z > 15 + REACH
                        || !plan.loweredAt(x, z) || ObservatorySites.reservesLandscape(plan.seed, wx, wz, REACH)) continue;
                int y = plan.seabedAt(x, z);
                if (y >= 48 || y < 12) continue;
                AbyssalHabitat habitat = AbyssalHabitat.at(plan.seed, wx, wz);
                if (grid == Grid.TREES) {
                    double stand = TrenchRegion.field(plan.seed ^ 2377, wx, wz, 54);
                    double channel = Math.abs(TrenchRegion.field(plan.seed ^ 6877, wx, wz, 37) - 0.5);
                    double chance = habitat == AbyssalHabitat.WOODLAND ? 0.31 + stand * 0.62 : 0.035;
                    if (channel < 0.07) chance *= 0.24;
                    if (random.nextDouble() >= chance) continue;
                } else if (grid == Grid.FOSSILS) {
                    if (habitat != AbyssalHabitat.FOSSIL_GRAVEYARD) continue;
                } else if (habitat == AbyssalHabitat.WOODLAND || habitat == AbyssalHabitat.FOSSIL_GRAVEYARD
                        || habitat == AbyssalHabitat.EXPANSE && random.nextInt(3) != 0) continue;

                Formation formation = new Formation(plan, x, z, grid == Grid.TREES ? AbyssalHabitat.WOODLAND : habitat);
                if (grid == Grid.TREES) tree(formation, y, random);
                else switch (habitat) {
                    case CORAL_FIELDS: coral(formation, random); break;
                    case FOSSIL_GRAVEYARD: fossil(formation, y, random); break;
                    case VENT_FIELDS: if (y <= 37) vents(formation, random); break;
                    default: arch(formation, y, random); break;
                }
                formation.write(chunk);
            }
        }
    }

    private static void tree(Formation f, int base, Random random) {
        int height = Math.min(57 - base, 7 + random.nextInt(12));
        int[] lean = CARDINAL[random.nextInt(4)];
        int dx = lean[0], dz = lean[1];
        int crown = base + height - 1;
        f.line(0, base + 1, 0, dx, base + height / 2, dz, MaterialType.ABYSSWOOD);
        f.line(dx, base + height / 2, dz, 2 * dx, crown, 2 * dz, MaterialType.ABYSSWOOD);
        f.block(-dx, base + 1, -dz, MaterialType.ABYSSWOOD);
        for (int root = 0; root < 4; root++) {
            int[] side = CARDINAL[root];
            int reach = 2 + random.nextInt(3);
            int rx = side[0] * reach + side[1] * (root % 2), rz = side[1] * reach + side[0] * (root % 2);
            int footing = f.floor(rx, rz);
            if (Math.abs(footing - base) > 5) continue;
            f.line(0, base + 2 + random.nextInt(2), 0, rx, footing + 1, rz, MaterialType.ABYSSWOOD);
        }
        int branchCount = 3 + random.nextInt(2);
        int rotation = random.nextInt(4);
        for (int branch = 0; branch < branchCount; branch++) {
            int[] side = CARDINAL[(branch + rotation) & 3];
            int length = 2 + random.nextInt(height > 12 ? 4 : 3);
            int bend = random.nextInt(3) - 1;
            int bx = dx + side[0] * length + side[1] * bend;
            int bz = dz + side[1] * length - side[0] * bend;
            int start = Math.max(base + height / 2, crown - 2 - branch);
            int end = Math.min(crown, start + 2 + random.nextInt(2));
            f.line(dx, start, dz, 2 * dx, start, 2 * dz, MaterialType.ABYSSWOOD);
            f.line(dx, start, dz, bx, end, bz, MaterialType.ABYSSWOOD);
            f.line(bx, end, bz, bx + side[0], end + 1, bz + side[1], MaterialType.ABYSSWOOD);
            tuft(f, bx + side[0], end + 1, bz + side[1], 2 + random.nextInt(2), random);
            if (branch == 1 && random.nextInt(3) == 0) f.marine(bx, end + 1, bz, MarineType.ANEMONE);
        }
        tuft(f, 2 * dx, crown, 2 * dz, 2, random);
    }

    private static void tuft(Formation f, int cx, int cy, int cz, int radius, Random random) {
        for (int z = -radius; z <= radius; z++) for (int x = -radius; x <= radius; x++) {
            int distance = x * x + z * z;
            if (distance > radius * radius || random.nextInt(9) < 1 + distance / 4) continue;
            f.block(cx + x, cy + 1, cz + z, MaterialType.CROWN);
            if (distance <= radius && random.nextBoolean()) f.block(cx + x, cy + 2, cz + z, MaterialType.CROWN);
            if (distance > radius && random.nextInt(4) == 0) f.block(cx + x, cy, cz + z, MaterialType.CROWN);
        }
    }

    private static void coral(Formation f, Random random) {
        int colonies = 4 + random.nextInt(3);
        for (int i = 0; i < colonies; i++) {
            int[] direction = CARDINAL[i & 3];
            int step = i == 0 ? 0 : 3 + random.nextInt(6);
            int drift = i == 0 ? 0 : random.nextInt(7) - 3;
            int x = direction[0] * step + direction[1] * drift;
            int z = direction[1] * step + direction[0] * drift;
            int floor = f.floor(x, z);
            int height = i == 0 ? 6 + random.nextInt(3) : 3 + random.nextInt(4);
            f.line(x, floor + 1, z, x, floor + height, z, MaterialType.PETRIFIED_CORAL);
            for (int j = 0; j < 3; j++) {
                int[] side = CARDINAL[(i + j) & 3];
                int tipX = x + side[0] * (2 + j % 2), tipZ = z + side[1] * (2 + j % 2);
                int tipY = floor + height - (j % 2);
                f.line(x, tipY - 2, z, tipX, tipY, tipZ, MaterialType.PETRIFIED_CORAL);
                f.block(tipX, tipY + 1, tipZ, MaterialType.PETRIFIED_CORAL);
                f.marine(tipX, tipY + 2, tipZ, j == 0 && i % 3 == 0 ? MarineType.ANEMONE : MarineType.FAN_CORAL);
            }
            colonies(f, x, z, random, 8);
        }
    }

    private static void vents(Formation f, Random random) {
        int stacks = 4 + random.nextInt(3);
        for (int i = 0; i < stacks; i++) {
            int x = i == 0 ? 0 : random.nextInt(17) - 8;
            int z = i == 0 ? 0 : random.nextInt(17) - 8;
            int base = f.floor(x, z);
            int height = i == 0 ? 7 + random.nextInt(4) : 3 + random.nextInt(5);
            f.line(x, base + 1, z, x, base + height - 1, z, MaterialType.STONE);
            f.block(x, base + height, z, MaterialType.VENT);
            for (int[] side : CARDINAL) {
                int xx = x + side[0], zz = z + side[1];
                int footing = f.floor(xx, zz), top = base + height - 2 - random.nextInt(3);
                if (top > footing) f.line(xx, footing + 1, zz, xx, top, zz, MaterialType.STONE);
                if (top >= footing && random.nextBoolean()) f.block(xx, top + 1, zz, MaterialType.SHELLSTONE);
            }
            colonies(f, x, z, random, 5);
        }
    }

    private static void colonies(Formation f, int x, int z, Random random, int count) {
        for (int i = 0; i < count; i++) {
            int xx = x + random.nextInt(7) - 3, zz = z + random.nextInt(7) - 3;
            MarineType type = i == 0 ? MarineType.ANEMONE : i % 2 == 0 ? MarineType.SPONGE : MarineType.ALGAE;
            f.marine(xx, f.floor(xx, zz) + 1, zz, type);
        }
    }

    private static void fossil(Formation f, int base, Random random) {
        int turn = random.nextInt(4);
        int length = 9 + random.nextInt(4);
        int tilt = random.nextInt(3) - 1;
        int spine = base + 3;
        for (int a = -length; a <= length; a++) {
            int width = Math.max(2, 7 - Math.abs(a) / 3);
            int y = spine + a * tilt / 7;
            int bend = a * a / 57;
            if (a > -length) f.axialLine(turn, a - 1, spine + (a - 1) * tilt / 7,
                    (a - 1) * (a - 1) / 57, a, y, bend, MaterialType.SHELLSTONE);
            if (a % 3 != 0) continue;
            if (Math.abs(a) <= 3) {
                int footing = f.floor(ax(turn, a, bend), az(turn, a, bend));
                for (int layer = footing + 1; layer < y; layer++)
                    f.axial(turn, a, layer, bend, MaterialType.SHELLSTONE);
            }
            f.axial(turn, a, y + 1, bend, MaterialType.SHELLSTONE);
            f.axial(turn, a, y, bend - 1, MaterialType.SHELLSTONE);
            f.axial(turn, a, y, bend + 1, MaterialType.SHELLSTONE);
            for (int sign = -1; sign <= 1; sign += 2) {
                int arch = y + Math.min(4, width - 1);
                f.axialLine(turn, a, y, bend, a, arch, bend + sign * (width - 2), MaterialType.SHELLSTONE);
                f.axialLine(turn, a, arch, bend + sign * (width - 2), a + 1, arch - 1,
                        bend + sign * (width - 1), MaterialType.SHELLSTONE);
                f.axialLine(turn, a + 1, arch - 1, bend + sign * (width - 1), a + 1, y + 1,
                        bend + sign * width, MaterialType.SHELLSTONE);
                if (random.nextInt(5) != 0) f.axialLine(turn, a + 1, y + 1, bend + sign * width, a + 2,
                        y - 2, bend + sign * (width - 1), MaterialType.SHELLSTONE);
            }
        }
    }

    private static void arch(Formation f, int base, Random random) {
        int turn = random.nextInt(4), span = 7 + random.nextInt(5);
        int spring = base + 4;
        for (int a = -span; a <= span; a++) {
            for (int depth = -2; depth <= 2; depth++) {
                spring = Math.max(spring, f.floor(ax(turn, a, depth), az(turn, a, depth)) + 4);
            }
        }
        int rise = 4 + random.nextInt(4);
        if (spring + rise + 2 >= 60 || spring > base + 11) return;
        f.archTurn = turn;
        f.archSpan = span;
        for (int a = -span - 2; a <= span + 2; a++) for (int depth = -2; depth <= 2; depth++) {
            int xx = ax(turn, a, depth), zz = az(turn, a, depth);
            double arch = Math.max(0, 1 - ((double) a * a) / (span * span));
            int underside = spring + (int) (rise * arch) - Math.abs(depth) / 2;
            int top = underside + 2 - Math.abs(depth) / 2 + random.nextInt(2);
            boolean pier = Math.abs(a) >= span - 1 - (depth == 0 ? 1 : 0);
            if (pier) underside = f.floor(xx, zz) + 1;
            for (int y = underside; y <= top; y++) {
                MaterialType rock = Math.floorMod(y + a / 3, 6) == 0 ? MaterialType.SHELLSTONE : MaterialType.STONE;
                f.block(xx, y, zz, rock);
            }
        }
    }

    private static int ax(int turn, int along, int width) {
        return along * CARDINAL[turn][0] + width * CARDINAL[turn][1];
    }

    private static int az(int turn, int along, int width) {
        return along * CARDINAL[turn][1] - width * CARDINAL[turn][0];
    }

    private static final class Formation {
        final AbyssalWorldgen.Plan plan;
        final int anchorX, anchorZ;
        final AbyssalHabitat habitat;
        final Map<Integer, MaterialType> structure = new LinkedHashMap<Integer, MaterialType>();
        final Map<Integer, MarineType> colonies = new LinkedHashMap<Integer, MarineType>();
        boolean outside;
        int archTurn, archSpan;

        Formation(AbyssalWorldgen.Plan plan, int anchorX, int anchorZ, AbyssalHabitat habitat) {
            this.plan = plan;
            this.anchorX = anchorX;
            this.anchorZ = anchorZ;
            this.habitat = habitat;
        }

        int floor(int x, int z) { return plan.seabedAt(anchorX + x, anchorZ + z); }

        private int key(int x, int y, int z) { return (x + 16) << 11 | (z + 16) << 6 | y; }

        void block(int x, int y, int z, MaterialType material) {
            if (Math.abs(x) > REACH || Math.abs(z) > REACH) throw new IllegalArgumentException("Landscape reach");
            if (y <= floor(x, z)) return;
            if (y >= 60 || !plan.loweredAt(anchorX + x, anchorZ + z)) {
                outside = true;
                return;
            }
            int key = key(x, y, z);
            if (material == MaterialType.CROWN) structure.putIfAbsent(key, material);
            else structure.put(key, material);
        }

        void marine(int x, int y, int z, MarineType type) {
            if (y > 0 && y < 60 && Math.abs(x) <= REACH && Math.abs(z) <= REACH)
                colonies.putIfAbsent(key(x, y, z), type);
        }

        void axial(int turn, int a, int y, int w, MaterialType material) {
            block(ax(turn, a, w), y, az(turn, a, w), material);
        }

        void axialLine(int turn, int a, int y, int w, int b, int dy, int dw, MaterialType material) {
            line(ax(turn, a, w), y, az(turn, a, w), ax(turn, b, dw), dy, az(turn, b, dw), material);
        }

        void line(int x, int y, int z, int endX, int endY, int endZ, MaterialType material) {
            int n = Math.max(1, Math.max(Math.abs(endX - x), Math.max(Math.abs(endY - y), Math.abs(endZ - z))));
            int cx = x, cy = y, cz = z;
            block(cx, cy, cz, material);
            for (int i = 1; i <= n; i++) {
                float t = (float) i / n;
                int nx = Math.round(x + (endX - x) * t);
                int ny = Math.round(y + (endY - y) * t);
                int nz = Math.round(z + (endZ - z) * t);
                if (nx != cx) block(cx = nx, cy, cz, material);
                if (nz != cz) block(cx, cy, cz = nz, material);
                if (ny != cy) block(cx, cy = ny, cz, material);
            }
        }

        void write(Chunk chunk) {
            if (outside) return;
            if (archSpan > 0) {
                for (int a = -archSpan; a <= archSpan; a++) for (int d = -4; d <= 4; d++) {
                    int x = anchorX + ax(archTurn, a, d), z = anchorZ + az(archTurn, a, d);
                    if (owns(x, z)) plan.openArch[x + z * 16] = true;
                }
            }
            for (Map.Entry<Integer, MaterialType> cell : structure.entrySet()) {
                int key = cell.getKey(), x = anchorX + (key >> 11) - 16, z = anchorZ + ((key >> 6) & 31) - 16;
                int y = key & 63;
                if (!owns(x, z) || !AbyssalDecoration.water(chunk, x, y, z)) continue;
                MaterialType type = cell.getValue();
                int metadata = 0;
                if (type == MaterialType.CROWN || type == MaterialType.ABYSSWOOD || type == MaterialType.VENT)
                    metadata = 8;
                else if (habitat == AbyssalHabitat.FOSSIL_GRAVEYARD || habitat == AbyssalHabitat.CORAL_FIELDS)
                    metadata = 1;
                ExtendedBlockStorage section = chunk.getBlockStorageArray()[y >> 4];
                section.setExtBlockID(x, y & 15, z, type.block().blockID);
                section.setExtBlockMetadata(x, y & 15, z, metadata);
            }
            for (Map.Entry<Integer, MarineType> cell : colonies.entrySet()) {
                int key = cell.getKey(), x = anchorX + (key >> 11) - 16, z = anchorZ + ((key >> 6) & 31) - 16;
                int y = key & 63;
                if (owns(x, z) && cell.getValue().placeInNewChunk(chunk, x, y, z, 1, key >> 6)
                        && cell.getValue() == MarineType.ANEMONE) AbyssalDecoration.light(chunk, x, y, z, 3);
            }
        }

        private boolean owns(int x, int z) {
            return x >= 0 && x < 16 && z >= 0 && z < 16 && plan.floor[x + z * 16] > 0;
        }
    }
}
