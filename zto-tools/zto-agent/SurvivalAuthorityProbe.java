import java.io.File;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import zed.tekkitoverhaul.assault.SiegeDirector;
import zed.tekkitoverhaul.lunar.LunarCalendar;
import zed.tekkitoverhaul.lunar.LunarEvent;
import zed.tekkitoverhaul.lunar.LunarPhase;
import zed.tekkitoverhaul.lunar.LunarSnapshot;
import zed.tekkitoverhaul.territory.TerritorialActivityService;

/** Drives the production world session on the pinned native save and dimension path. */
public final class SurvivalAuthorityProbe {
    public static void main(String[] args) throws Exception {
        File root = new File(args[0]);
        Class<?> type = Class.forName("zed.tekkitoverhaul.lunar.client.SurvivalWorldSession");
        Constructor<?> create = type.getDeclaredConstructors()[0];
        create.setAccessible(true);
        SiegeDirector director = new SiegeDirector(false, 12, 400, 6, 18, false, false, false);
        Object session = create.newInstance(director, false, 24, false, false, false, 0, false, false, false, 60, false);
        Method initialize = method(type, "initializeSave", xd.class);
        Method bind = method(type, "bind", xd.class, yw.class);
        Method tick = method(type, "tick", xd.class, long.class, boolean.class,
                TerritorialActivityService.Observer.class, yw.class);
        Field calendarField = field(type, "calendar");
        TerritorialActivityService territory = (TerritorialActivityService) field(type, "territory").get(session);
        TerritorialActivityService.Observer primary = new TerritorialActivityService.Observer();
        TerritorialActivityService.Observer secondary = new TerritorialActivityService.Observer();

        xd first = NaturalSpawnProbe.open(root, "authority-home", 0);
        Files.createFile(new File(root, "authority-home/.zto-disposable").toPath());
        initialize.invoke(session, first);
        yw resident = NaturalSpawnProbe.join(first);
        yw visitor = NaturalSpawnProbe.join(first);
        visitor.c(480, 4, 288, 0, 0);
        bind.invoke(session, first, resident);
        LunarCalendar calendar = (LunarCalendar) calendarField.get(session);
        check(calendar.view().snapshot().phase == LunarPhase.NEW_MOON, "new save starts at New Moon");
        int[] naturalDusk = {0};
        calendar.view().subscribe(event -> {
            if (event.kind == LunarEvent.Kind.NIGHT_STARTED && event.cause == LunarEvent.Cause.NATURAL)
                naturalDusk[0]++;
        });
        long dusk = 4L * LunarSnapshot.DAY + LunarSnapshot.NIGHT_START;
        step(first, session, tick, primary, resident, dusk - 1, false);
        step(first, session, tick, primary, resident, dusk, false);
        for (int i = 0; i < 10; i++) step(first, session, tick, primary, resident, dusk, true);
        check(naturalDusk[0] == 1 && territory.observationClock(first) == 2L,
                "one natural dusk and no territorial advancement while paused");

        for (int frame = 2; frame <= 4800; frame++) {
            if (frame > 2) step(first, session, tick, primary, resident, dusk + frame - 2, false);
            territory.observe(first, primary, resident);
            territory.observe(first, secondary, visitor);
            territory.observe(first, secondary, visitor);
            territory.snapshot(first, resident);
        }
        check(territory.observationClock(first) == 4800 && territory.snapshot(first, resident).presence == 4
                        && territory.snapshot(first, visitor).presence == 3,
                "distinct observers share one clock and duplicate samples and queries leave cadence intact");

        resident.c(800, 4, 288, 0, 0);
        for (int frame = 0; frame < 3600; frame++) {
            step(first, session, tick, primary, resident, dusk + 4800 + frame, false);
            territory.observe(first, secondary, visitor);
        }
        resident.c(288, 4, 288, 0, 0);
        for (int frame = 0; frame < 400; frame++) {
            step(first, session, tick, primary, resident, dusk + 8400 + frame, false);
            territory.observe(first, secondary, visitor);
        }
        check(territory.snapshot(first, resident).returns == 2, "other observers preserve a qualifying return");
        long clock = territory.observationClock(first);
        first.z.a();

        xd nether = new xd(first, new akf());
        bind.invoke(session, nether, null);
        primary.clear();
        step(nether, session, tick, primary, null, dusk + 9000, false);
        check(calendarField.get(session) == calendar && calendar.view().snapshot().dimension == -1
                && territory.observationClock(nether) == -1L, "dimension change retains alignment and suspends territory");
        bind.invoke(session, first, resident);
        check(calendarField.get(session) == calendar && territory.observationClock(first) == clock,
                "return to overworld keeps saved session and active clock");
        step(first, session, tick, primary, resident, dusk - 1, false);
        step(first, session, tick, primary, resident, dusk, false);
        check(naturalDusk[0] == 1, "rewinding the native world cannot replay consumed dusk");

        bind.invoke(session, null, null);
        primary.clear();
        secondary.clear();
        check(calendarField.get(session) == null && territory.snapshot(first, resident) == null,
                "detach clears world and observer bindings");
        xd other = NaturalSpawnProbe.open(root, "authority-other", 20L * LunarSnapshot.DAY);
        Files.createFile(new File(root, "authority-other/.zto-disposable").toPath());
        initialize.invoke(session, other);
        bind.invoke(session, other, null);
        check(((LunarCalendar) calendarField.get(session)).view().snapshot().phase == LunarPhase.NEW_MOON
                && territory.observationClock(other) == 0L && territory.observationClock(first) == -1L,
                "another save starts with its own alignment and no territorial history");

        xd reopened = NaturalSpawnProbe.open(root, "authority-home", dusk - 1);
        yw returning = NaturalSpawnProbe.join(reopened);
        bind.invoke(session, reopened, returning);
        LunarCalendar reopenedCalendar = (LunarCalendar) calendarField.get(session);
        int[] replay = {0};
        reopenedCalendar.view().subscribe(event -> { if (event.kind == LunarEvent.Kind.NIGHT_STARTED) replay[0]++; });
        check(reopenedCalendar.view().snapshot().phase == LunarPhase.FULL_MOON
                        && territory.observationClock(reopened) == clock,
                "native reopen restores alignment and territory without offline advancement");
        step(reopened, session, tick, primary, returning, dusk, false);
        check(replay[0] == 0, "persisted watermark suppresses a replay after another save");
        bind.invoke(session, null, null);
        System.out.println("PASS world clock, distinct observers, pause, dimension return, save switch and native reopen");
    }

    private static void step(xd world, Object session, Method tick, TerritorialActivityService.Observer observation,
                             yw observer, long time, boolean paused) throws Exception {
        world.a(time);
        tick.invoke(session, world, time, paused, observation, observer);
    }

    private static Method method(Class<?> type, String name, Class<?>... arguments) throws Exception {
        Method method = type.getDeclaredMethod(name, arguments);
        method.setAccessible(true);
        return method;
    }

    private static Field field(Class<?> type, String name) throws Exception {
        Field field = type.getDeclaredField(name);
        field.setAccessible(true);
        return field;
    }

    private static void check(boolean condition, String label) {
        if (!condition) throw new AssertionError(label);
    }
}
