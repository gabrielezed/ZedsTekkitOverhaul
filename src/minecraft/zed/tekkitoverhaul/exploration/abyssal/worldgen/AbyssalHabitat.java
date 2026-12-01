package zed.tekkitoverhaul.exploration.abyssal.worldgen;

/** Continuous landscape preferences. The strongest field supplies a name for diagnostics. */
public enum AbyssalHabitat {
    WOODLAND(3907, 139), CORAL_FIELDS(4919, 121), FOSSIL_GRAVEYARD(5281, 147),
    VENT_FIELDS(6971, 151), EXPANSE(7979, 133);

    private final long salt;
    private final int scale;

    AbyssalHabitat(long salt, int scale) {
        this.salt = salt;
        this.scale = scale;
    }

    public double strength(long seed, int x, int z) {
        double bendX = (TrenchRegion.field(seed ^ 6449, x, z, 89) - 0.5) * 57;
        double bendZ = (TrenchRegion.field(seed ^ 8867, x, z, 113) - 0.5) * 57;
        double value = 0.8 * TrenchRegion.field(seed ^ salt, x + bendX, z + bendZ, scale)
                + 0.2 * TrenchRegion.field(seed ^ (salt * 7), x, z, 43);
        if (this == VENT_FIELDS) value += (31 - TrenchRegion.relief(seed, x, z)) * 0.018;
        return value;
    }

    public static AbyssalHabitat at(long seed, int x, int z) {
        AbyssalHabitat best = EXPANSE;
        double peak = best.strength(seed, x, z);
        for (AbyssalHabitat habitat : values()) {
            double strength = habitat.strength(seed, x, z);
            if (strength > peak) {
                best = habitat;
                peak = strength;
            }
        }
        return best;
    }
}
