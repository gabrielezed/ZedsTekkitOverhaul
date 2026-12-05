package zed.tekkitoverhaul.assault;

import zed.tekkitoverhaul.lunar.LunarSnapshot;
import zed.tekkitoverhaul.lunar.LunarPhase;

final class SiteSiegePolicy {
    static final long COOLDOWN = 8L * LunarSnapshot.DAY;

    private SiteSiegePolicy() { }

    static long nextOpportunity(LunarSnapshot lunar) {
        long first = lunar.cycleIndex;
        if (lunar.dayInCycle > LunarPhase.FULL_MOON.id
                || (lunar.isFullMoon() && lunar.timeOfDay >= LunarSnapshot.NIGHT_START)) first++;
        return first;
    }

    static long cooldownUntil(long boundary) {
        return boundary > Long.MAX_VALUE - COOLDOWN ? Long.MAX_VALUE : boundary + COOLDOWN;
    }
}
