package zed.tekkitoverhaul.exploration.abyssal.worldgen;

import static zed.tekkitoverhaul.exploration.abyssal.worldgen.ObservatoryPlan.*;

/** Oriented masonry with its own shell, floor, water, and paired face apertures. */
final class ObservatoryPiece {
    // The revision-six record uses this declaration order as its piece-type IDs.
    enum Kind {
        PORTAL(4, 0, 6, 2, 0, 1),
        VESTIBULE(4, 8, 5, 12, 0, 1),
        PASSAGE(3, 8, 4, 2, 9, 4),
        TURN(3, 7, 4, 4, 15, 7),
        TEE(3, 7, 5, 12, 13, 5),
        CROSSING(4, 9, 5, 14, 8, 3),
        FLIGHT(3, 9, 4, 2, 16, 4),
        GALLERY(5, 12, 6, 2, 13, 4),
        OBSERVATION(5, 11, 6, 6, 14, 3),
        ARCHIVE(4, 10, 5, 10, 13, 3),
        CISTERN(6, 12, 7, 14, 12, 2),
        RUIN(4, 9, 5, 0, 5, 3),
        ANTECHAMBER(4, 10, 7, 4, 0, 1),
        ARENA(9, 19, 9, 0, 0, 1),
        LINK(2, 0, 4, 0, 0, 2);

        final int half, length, height, exits, weight, limit;

        Kind(int half, int length, int height, int exits, int weight, int limit) {
            this.half = half;
            this.length = length;
            this.height = height;
            this.exits = exits;
            this.weight = weight;
            this.limit = limit;
        }

        boolean chamber() { return ordinal() >= GALLERY.ordinal() && ordinal() <= ARENA.ordinal(); }
    }

    static final int[] DX = {0, -1, 0, 1}, DZ = {1, 0, -1, 0};
    final Kind kind;
    final int x, z, y, direction, variant, length;
    final int minX, maxX, minZ, maxZ, minY, maxY;
    final Port[] ports = new Port[4];

    ObservatoryPiece(Kind kind, int x, int y, int z, int direction, int variant) {
        this.kind = kind;
        this.x = x;
        this.y = y;
        this.z = z;
        this.direction = direction;
        this.variant = variant;
        length = kind == Kind.PORTAL ? variant + (variant >= 8 ? 10 : 8)
                : kind == Kind.LINK ? (variant & 15) + 4 : kind.length;
        int a = xAt(-kind.half, 0), b = xAt(kind.half, length - 1);
        int c = zAt(-kind.half, 0), d = zAt(kind.half, length - 1);
        minX = Math.min(a, b);
        maxX = Math.max(a, b);
        minZ = Math.min(c, d);
        maxZ = Math.max(c, d);
        minY = Math.min(y, floor(length - 1)) - (kind == Kind.CISTERN ? 2 : 0);
        maxY = Math.max(y, floor(length - 1)) + kind.height;
        int exits = kind.exits;
        if ((variant & 1) != 0) exits = (exits & 2) | ((exits & 4) << 1) | ((exits & 8) >> 1);
        if (kind == Kind.LINK) exits = 2 << (variant >> 4);
        int sideRow = kind == Kind.LINK ? length - 3 : length / 2;
        ports[0] = new Port(this, 0, 0, 0, (direction + 2) & 3);
        if ((exits & 2) != 0) ports[1] = new Port(this, 1, 0, length - 1, direction);
        if ((exits & 4) != 0) ports[2] = new Port(this, 2, -kind.half, sideRow, (direction + 1) & 3);
        if ((exits & 8) != 0) ports[3] = new Port(this, 3, kind.half, sideRow, (direction + 3) & 3);
    }

    static ObservatoryPiece attach(Kind kind, Port port, int variant) {
        return new ObservatoryPiece(kind, port.x + DX[port.direction], port.y,
                port.z + DZ[port.direction], port.direction, variant);
    }

    int xAt(int u, int v) { return x + DZ[direction] * u + DX[direction] * v; }
    int zAt(int u, int v) { return z - DX[direction] * u + DZ[direction] * v; }
    int across(int wx, int wz) { return DZ[direction] * (wx - x) - DX[direction] * (wz - z); }
    int along(int wx, int wz) { return DX[direction] * (wx - x) + DZ[direction] * (wz - z); }

    boolean contains(int wx, int wz) {
        return wx >= minX && wx <= maxX && wz >= minZ && wz <= maxZ;
    }

    boolean intersects(ObservatoryPiece other) {
        return minX <= other.maxX && other.minX <= maxX && minZ <= other.maxZ && other.minZ <= maxZ
                && minY <= other.maxY && other.minY <= maxY;
    }

    int floor(int v) {
        if (kind == Kind.PORTAL) {
            int steps = Math.max(0, v - 3);
            if (variant >= 8) steps -= Math.min(2, Math.max(0, steps - variant / 2));
            return y - Math.min(variant, steps);
        }
        if (kind != Kind.FLIGHT) return y;
        int rise = Math.min(3, Math.max(0, v - 2));
        return y + ((variant & 1) == 0 ? -rise : rise);
    }

    int roof(int u, int v) {
        if (kind == Kind.PORTAL && v < 3) return floor(v) + 4;
        int cap = kind == Kind.ARENA && Math.abs(u) >= 7 ? 8 : kind.height;
        return floor(v) + cap;
    }

    int voxel(int wx, int h, int wz, int openings, long id) {
        int u = across(wx, wz), v = along(wx, wz), s = Math.abs(u);
        int base = floor(v), ceiling = roof(u, v), rise = h - base;
        boolean basin = kind == Kind.CISTERN && s >= 2 && s <= kind.half - 2 && v >= 3 && v < length - 3;
        if (h > ceiling || h < base - (basin ? 2 : 0)) return UNTOUCHED;
        if (basin && h <= base) return h == base - 2 ? SILT : WATER;
        for (Port port : ports) {
            if (port == null || (openings & 1 << port.index) == 0 || h <= port.y || h > port.y + 3) continue;
            if (port.index < 2 ? v == port.v && s <= 1 : u == port.u && Math.abs(v - port.v) <= 1) return WATER;
        }
        boolean weathered = (TrenchRegion.hash(id + (h >> 1), wx >> 1, wz >> 1) & 7) < 2;
        if (h == base) {
            boolean descends = v > 0 && floor(v - 1) == base + 1;
            boolean ascends = v + 1 < length && floor(v + 1) == base + 1;
            if (s <= kind.half - 1 && (descends || ascends)) {
                int uphill = descends ? (direction + 2) & 3 : direction;
                return (kind == Kind.PORTAL || weathered ? ERODED_STAIRS : STAIRS) | stair(uphill) << 8;
            }
            return weathered ? ERODED : BRICK;
        }
        if (kind == Kind.PORTAL && v < 3) {
            if (s < kind.half) return WATER;
            if (v == 1 && rise <= (u > 0 ? 3 : 2)) return rise == 1 ? PEDESTAL : PILLAR;
            return UNTOUCHED;
        }
        boolean end = v == 0 || v == length - 1, side = s == kind.half;
        if (end || side || h == ceiling) {
            if (side && !end && rise == 2 && (v == 2 || kind.chamber() && v == length - 3))
                return LAMP | face((direction + (u < 0 ? 3 : 1)) & 3) << 8;
            if (side && rise == 4 && (kind.chamber() || kind == Kind.PORTAL)) return FRIEZE;
            if (end && kind == Kind.ARENA && v > 0 && s <= 3 && rise >= 2 && rise <= 6) return CARVED;
            return weathered ? ERODED : BRICK;
        }
        if (kind == Kind.PORTAL && v == 3 && s >= 2)
            return rise == 1 ? PEDESTAL : rise == 4 ? FRIEZE : PILLAR;
        if (kind.chamber() && s == kind.half - 1 && v != length / 2 && (v == 2 || v == length - 3)
                && kind != Kind.RUIN) {
            if (kind == Kind.ARENA && rise > 4) return WATER;
            return rise == 1 ? PEDESTAL : h == ceiling - 1 ? CARVED : PILLAR;
        }
        if (kind == Kind.OBSERVATION && v >= length - 3 && s >= 2 && rise == 1) return SLAB;
        if (kind == Kind.ARCHIVE && v >= 3 && v < length - 2 && s == kind.half - 1 && (rise == 1 || rise == 3))
            return GRATE;
        if (kind == Kind.RUIN && v >= length - 4 && s >= 2 && rise <= 2)
            return (s + v + variant) % 3 == 0 ? SILT : ERODED;
        return WATER;
    }

    private static int stair(int direction) {
        switch (direction) {
            case 0: return 2;
            case 1: return 1;
            case 2: return 3;
            default: return 0;
        }
    }

    private static int face(int direction) {
        switch (direction) {
            case 0: return 3;
            case 1: return 4;
            case 2: return 2;
            default: return 5;
        }
    }

    static final class Port {
        final ObservatoryPiece piece;
        final int index, u, v, direction, x, y, z;

        Port(ObservatoryPiece piece, int index, int u, int v, int direction) {
            this.piece = piece;
            this.index = index;
            this.u = u;
            this.v = v;
            this.direction = direction;
            x = piece.xAt(u, v);
            z = piece.zAt(u, v);
            y = piece.floor(v);
        }

        boolean joins(Port other) {
            return other != null && piece != other.piece && y == other.y && ((direction + 2) & 3) == other.direction
                    && x + DX[direction] == other.x && z + DZ[direction] == other.z;
        }
    }
}
