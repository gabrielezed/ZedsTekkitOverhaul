package zed.tekkitoverhaul.exploration.abyssal.guardian;

/** Shared server and model dimensions and timing, in blocks and ticks. */
public final class CustodianBalance {
    public static final int HEALTH = 150, SECOND_PHASE = 75;
    public static final float WIDTH = 1.55F, HEIGHT = 4.45F;
    public static final double SHOULDER = 0.6875, SHOULDER_Y = 3.375;
    public static final double DETECTION = 17, STRIKE_REACH = 4.85, STRIKE_THICKNESS = 0.17, PRESSURE_RADIUS = 5.2;
    public static final int STRIKE_DAMAGE = 5, PRESSURE_DAMAGE = 2, SWEEP_DAMAGE = 3, LUNGE_DAMAGE = 4;
    public static final double PATROL = 0.10, CRUISE = 0.19, REPOSITION = 0.23, EVADE = 0.29, PRESSURE_FORCE = 0.46;
    public static final int STRIKE_LOCK = 5;
    public static final int BLINK_MIN = 4, BLINK_MAX = 9, BLINK_CANDIDATES = 16;
    public static final int BLINK_COOLDOWN = 76, BLINK_COOLDOWN_TWO = 50, PRESSURE_COOLDOWN = 86;
    public static final int RESONANCE_COOLDOWN = 220, RESONANCE_LIMIT = 2, RESONANCE_SIGNAL = 48;
    public static final int AWAKEN = 16, TRANSITION = 21;
    public static final float COMPRESSED_SCALE = 0.38F;
    public static final int COMPRESSION_EXPAND = 16, COMPRESSION_COOLDOWN = 120, COMPRESSION_COOLDOWN_TWO = 80;

    public enum Attack {
        STRIKE(14, 4, 13), PRESSURE(17, 1, 13), BLINK(13, 1, 10), RESONANCE(16, 1, 11),
        COMPRESSION(14, 1, 4), SWEEP(17, 9, 15), LUNGE(15, 10, 15);

        public final int windup, active, recover;

        Attack(int windup, int active, int recover) {
            this.windup = windup;
            this.active = active;
            this.recover = recover;
        }

        public int end() { return windup + active + recover; }
    }

    public static final double LUNGE_SPEED = 0.47, LUNGE_REACH = 2.55;
    public static final float LUNGE_ARM_ANGLE = 16;
    public static final float SWEEP_ROOT_Y = 26, SWEEP_LENGTH = 40.3F;

    public static float tentacleX(int limb) { return (limb % 2 == 0 ? -1 : 1) * (limb < 2 ? 3 : 5.6F); }
    public static float tentacleZ(int limb) { return (limb < 2 ? -1 : 1) * 4.2F; }
    public static float sweepYaw(float tick, int direction, int limb) {
        float arc = -67 + 134 * ease((tick - Attack.SWEEP.windup) / (Attack.SWEEP.active - 1));
        return arc * direction + (limb % 2 == 0 ? 1 : -1) * (limb < 2 ? 8 : 19);
    }
    public static float sweepPitch(int limb) { return limb < 2 ? 0.08F : -0.19F; }

    public static float physicalAlignment(Attack attack, float tick) {
        if (attack != Attack.STRIKE && attack != Attack.SWEEP && attack != Attack.LUNGE) return 0;
        return ease((tick - attack.windup + STRIKE_LOCK + 4) / 4)
                * (1 - ease((tick - attack.windup - attack.active + 1) / 7));
    }

    public static float ease(float t) {
        t = Math.max(0, Math.min(1, t));
        return t * t * (3 - 2 * t);
    }

    private CustodianBalance() {}
}
