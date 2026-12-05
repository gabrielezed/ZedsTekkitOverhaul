package zed.tekkitoverhaul.exploration.expedition;

/** Control requested by the current helm session, in native movement-input units. */
final class HelmControl {
    static final HelmControl NEUTRAL = new HelmControl(0, 0);
    final float throttle, steering;

    HelmControl(float throttle, float steering) {
        this.throttle = throttle;
        this.steering = steering;
    }

    interface Source {
        /** Returns null when the input session has ended. */
        HelmControl sample();
        void detach();
    }
}
