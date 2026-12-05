package zed.tekkitoverhaul.territory;

import java.util.LinkedHashMap;
import java.util.Map;

/** Overworld cell history. Iteration order is oldest observation first. */
final class TerritorialActivity {
    static final int CELL_SIZE = 64;
    static final int CAPACITY = 512;
    static final int SAMPLE_TICKS = 100;
    static final int PRESENCE_MAX = 33;
    static final int SAMPLES_PER_POINT = 12;
    static final int PRESENCE_CAPACITY = PRESENCE_MAX * SAMPLES_PER_POINT;
    static final int LEGACY_PRESENCE_MAX = 24;
    static final int LEGACY_SAMPLES_PER_POINT = 2;
    static final int RETURN_MAX = 8;
    static final int RETURN_AFTER = 3600;
    static final int RETURN_SAMPLES = 4;
    static final int PRESENCE_IDLE = 3600;
    static final int PRESENCE_DECAY = 3600;
    static final int RETURN_DECAY = 6000;
    static final int WORLD_LIMIT = 30000000;

    final Map<Long, Record> records = new LinkedHashMap<Long, Record>();
    long clock;
    boolean evicted;
    static boolean inBounds(double position) {
        return position >= -WORLD_LIMIT && position < WORLD_LIMIT;
    }

    static int cell(int block) { return Math.floorDiv(block, CELL_SIZE); }

    static long key(int x, int z) { return ((long) x << 32) | (z & 0xffffffffL); }
    static int x(long key) { return (int) (key >> 32); }
    static int z(long key) { return (int) key; }

    void advance() {
        if (clock < Long.MAX_VALUE) clock++;
    }

    boolean observe(Visit visit, int blockX, int blockZ) {
        Long position = key(cell(blockX), cell(blockZ));
        if (!position.equals(visit.cell)) {
            visit.cell = position;
            visit.samples = 0;
            Record record = records.get(position);
            visit.spacedReturn = record != null && clock - record.seen >= RETURN_AFTER
                    && record.presenceAt(clock) >= LEGACY_SAMPLES_PER_POINT;
        }
        if (visit.samples < RETURN_SAMPLES) visit.samples++;
        Record record = records.remove(position);
        int previousPresence = record == null ? 0 : record.presence;
        int previousReturns = record == null ? 0 : record.returns;
        if (record == null) {
            if (records.size() == CAPACITY) {
                evictLeastActive();
            }
            record = new Record();
        }
        record.presence = Math.min(PRESENCE_CAPACITY, record.presenceAt(clock) + 1);
        record.returns = record.returnsAt(clock);
        if (visit.spacedReturn && visit.samples == RETURN_SAMPLES) {
            record.returns = Math.min(RETURN_MAX, record.returns + 2);
            visit.spacedReturn = false;
        }
        record.seen = clock;
        records.put(position, record);
        return record.presence != previousPresence || record.returns != previousReturns;
    }

    private void evictLeastActive() {
        Long victim = null;
        int lowest = Integer.MAX_VALUE;
        for (Map.Entry<Long, Record> entry : records.entrySet()) {
            Record record = entry.getValue();
            int score = record.presenceAt(clock) + SAMPLES_PER_POINT * record.returnsAt(clock);
            if (score >= lowest) continue;
            victim = entry.getKey();
            lowest = score;
            if (score == 0) break;
        }
        records.remove(victim);
        evicted = true;
    }

    int score(int x, int z) {
        Record record = records.get(key(x, z));
        return record == null ? 0 : record.presenceAt(clock) / SAMPLES_PER_POINT + record.returnsAt(clock);
    }

    /** Each sample belongs to one cell. Its contribution is full inside that cell and tapers outside it. */
    int blended(int blockX, int blockZ) {
        return blended(blockX, blockZ, SAMPLES_PER_POINT, PRESENCE_MAX);
    }

    int recognitionAt(int blockX, int blockZ) {
        return blended(blockX, blockZ, LEGACY_SAMPLES_PER_POINT, LEGACY_PRESENCE_MAX);
    }

    private int blended(int blockX, int blockZ, int samplesPerPoint, int presenceMax) {
        int half = CELL_SIZE / 2;
        int cx = cell(blockX), cz = cell(blockZ);
        int nx = blockX - cx * CELL_SIZE, nz = blockZ - cz * CELL_SIZE;
        // At a block center at most one neighboring cell contributes per axis.
        int dx = nx < half ? -1 : 1, dz = nz < half ? -1 : 1;
        int wx = nx < half ? CELL_SIZE - 2 * nx - 1 : 2 * nx + 1 - CELL_SIZE;
        int wz = nz < half ? CELL_SIZE - 2 * nz - 1 : 2 * nz + 1 - CELL_SIZE;
        int area = CELL_SIZE * CELL_SIZE;
        return weighted(cx, cz, cx + dx, cz + dz, wx, wz, area, samplesPerPoint, presenceMax, false)
                + weighted(cx, cz, cx + dx, cz + dz, wx, wz, area, 1, RETURN_MAX, true);
    }

    private int weighted(int x, int z, int nx, int nz, int wx, int wz, int area,
            int units, int maximum, boolean returns) {
        int weighted = value(x, z, returns) * area
                + value(nx, z, returns) * wx * CELL_SIZE
                + value(x, nz, returns) * wz * CELL_SIZE
                + value(nx, nz, returns) * wx * wz;
        int scale = area * units;
        return Math.min(maximum, (weighted + scale / 2) / scale);
    }

    private int value(int x, int z, boolean returns) {
        Record record = records.get(key(x, z));
        if (record == null) return 0;
        return returns ? record.returnsAt(clock) : record.presenceAt(clock);
    }

    static final class Visit {
        private Long cell;
        private int samples;
        private boolean spacedReturn;

        void clear() {
            cell = null;
            samples = 0;
            spacedReturn = false;
        }
    }

    static final class Record {
        int presence, returns;
        long seen;

        int presenceAt(long tick) {
            long elapsed = tick >= seen ? tick - seen : 0;
            long idle = Math.max(0, elapsed - PRESENCE_IDLE);
            return (int) Math.max(0L, presence - idle / (PRESENCE_DECAY / SAMPLES_PER_POINT));
        }
        int returnsAt(long tick) { return decayed(returns, tick, RETURN_DECAY); }

        private int decayed(int value, long tick, int period) {
            long elapsed = tick >= seen ? tick - seen : 0;
            return (int) Math.max(0L, value - elapsed / period);
        }
    }
}
