package zed.tekkitoverhaul.lunar.client;

import java.io.File;
import java.util.function.Consumer;
import java.util.logging.Level;
import net.minecraft.src.EntityPlayer;
import net.minecraft.src.ISaveHandler;
import net.minecraft.src.ModLoader;
import net.minecraft.src.World;
import zed.tekkitoverhaul.assault.AssaultDiagnostics;
import zed.tekkitoverhaul.assault.SiegeDirector;
import zed.tekkitoverhaul.lunar.LunarCalendar;
import zed.tekkitoverhaul.lunar.LunarEvent;
import zed.tekkitoverhaul.lunar.LunarSnapshot;
import zed.tekkitoverhaul.survival.aerial.AerialEcology;
import zed.tekkitoverhaul.survival.aerial.ForestWildlife;
import zed.tekkitoverhaul.survival.weather.JetpackWeather;
import zed.tekkitoverhaul.territory.TerritorialActivityService;
import zed.tekkitoverhaul.settlement.WorldProvenance;
import zed.tekkitoverhaul.settlement.SettlementRecognition;
import zed.tekkitoverhaul.territory.NaturalSpawnPressure;

/** Save lifecycle and the existing survival simulation, driven by an explicit native world tick. */
final class SurvivalWorldSession {
    World world;
    private ISaveHandler save;
    private LunarWorldState state;
    LunarCalendar calendar;
    LunarDiagnostics diagnostics;
    AssaultDiagnostics survivalDiagnostics;
    String storageStatus = "No active local save";
    private long sessionId;
    private final SiegeDirector assault;
    private final boolean verbose, experimentalTerritorialThreat;
    private final int survivalLogCapacity;
    final TerritorialActivityService territory = new TerritorialActivityService();
    final WorldProvenance provenance = new WorldProvenance();
    final SettlementRecognition settlements = new SettlementRecognition(territory, provenance);
    final NaturalSpawnPressure naturalSpawning;
    final AerialEcology aerialEcology;
    final ForestWildlife forestWildlife;

    SurvivalWorldSession(SiegeDirector assault, boolean verbose, int survivalLogCapacity,
                         boolean experimentalTerritorialThreat, boolean siteSieges, boolean structuralBreaching,
                         int capBonus, boolean naturalEnderkin, boolean naturalAerial, boolean lunarAerial,
                         int aerialCooldown, boolean forestMagpies) {
        this.assault = assault;
        this.verbose = verbose;
        this.survivalLogCapacity = survivalLogCapacity;
        this.experimentalTerritorialThreat = experimentalTerritorialThreat;
        assault.attachSites(siteSieges, structuralBreaching, settlements);
        naturalSpawning = new NaturalSpawnPressure(territory, capBonus, naturalEnderkin);
        aerialEcology = new AerialEcology(naturalAerial, lunarAerial, aerialCooldown, territory, naturalSpawning);
        assault.attachAerialEcology(aerialEcology);
        forestWildlife = new ForestWildlife(forestMagpies);
    }

    void registerNativeHooks() {
        naturalSpawning.register();
        provenance.register();
        settlements.register();
    }

    void initializeSave(World incoming) {
        File file = incoming.getSaveHandler().getMapFileFromName(LunarWorldState.KEY);
        if (file != null && !file.exists()) {
            long rawTime = incoming.getWorldTime();
            long alignment = -Math.floorDiv(rawTime, (long) LunarSnapshot.DAY);
            incoming.setItemData(LunarWorldState.KEY, LunarWorldState.create(alignment, rawTime, "New save alignment"));
        }
    }

    void bind(World active, EntityPlayer player) {
        if (active == world) return;
        if (active == null) {
            detach();
            return;
        }
        ISaveHandler handler = active.getSaveHandler();
        boolean sameSave = save == handler;
        if (!sameSave) detach();
        world = active;
        save = handler;
        territory.bind(active);
        provenance.bind(active);
        settlements.bind(active);
        provenance.bindPlayer(player);
        naturalSpawning.bind(active);
        aerialEcology.bind(active);
        forestWildlife.bind(active);
        if (sameSave) {
            if (calendar != null) {
                assault.bind(active, null);
                if (survivalDiagnostics != null) survivalDiagnostics.record(active.getWorldTime(), "WORLD",
                        "Entered dimension " + active.worldProvider.worldType);
                active.setItemData(LunarWorldState.KEY, state);
                calendar.rebaseline(active.worldProvider.worldType, active.getWorldTime(), LunarEvent.Cause.DIMENSION_CHANGED);
                assault.bind(active, calendar.view());
            }
            return;
        }

        File file = handler.getMapFileFromName(LunarWorldState.KEY);
        state = (LunarWorldState) active.loadItemData(LunarWorldState.class, LunarWorldState.KEY);
        if (state == null && file != null && !file.exists()) {
            long time = active.getWorldTime();
            // Vanilla may return a negative atlas index for signed or overflowing raw days.
            int cell = (int) (time / LunarSnapshot.DAY) % 8;
            boolean standard = time >= 0 && cell >= 0;
            state = LunarWorldState.create(standard ? 4 : 0, time,
                    standard ? "Aligned legacy save" : "Fallback alignment for unusual legacy time");
            active.setItemData(LunarWorldState.KEY, state);
        }
        storageStatus = state == null ? "Lunar data missing or unreadable" : state.status;
        if (verbose) ModLoader.getLogger().info("[ZTO lunar] " + storageStatus);
        if (state == null || !state.valid) return;

        calendar = new LunarCalendar(++sessionId, state.baseline, state.adjustment, state.watermark, new Runnable() {
            public void run() {
                state.adjustment = calendar.adjustment();
                state.watermark = calendar.watermark();
                state.markDirty();
            }
        }, new Consumer<RuntimeException>() {
            public void accept(RuntimeException failure) {
                storageStatus = state.status + " | listener failure: " + failure.getClass().getSimpleName();
                if (verbose) ModLoader.getLogger().log(Level.WARNING, "[ZTO lunar] Listener failed", failure);
            }
        });
        diagnostics = new LunarDiagnostics(verbose);
        calendar.view().subscribe(diagnostics);
        survivalDiagnostics = new AssaultDiagnostics(survivalLogCapacity);
        survivalDiagnostics.record(active.getWorldTime(), "WORLD", "Loaded dimension " + active.worldProvider.worldType);
        calendar.view().subscribe(survivalDiagnostics);
        assault.setDiagnostics(survivalDiagnostics);
        LunarEvent.Cause cause = state.initializedHere ? LunarEvent.Cause.INITIALIZED : LunarEvent.Cause.LOADED;
        calendar.rebaseline(active.worldProvider.worldType, active.getWorldTime(), cause);
        assault.bind(active, calendar.view());
    }

    private void detach() {
        territory.bind(null);
        provenance.bind(null);
        settlements.bind(null);
        naturalSpawning.bind(null);
        aerialEcology.bind(null);
        forestWildlife.bind(null);
        JetpackWeather.LOCAL.tick(null, null, true);
        assault.bind(null, null);
        assault.setDiagnostics(null);
        survivalDiagnostics = null;
        if (calendar != null) calendar.detach();
        calendar = null;
        diagnostics = null;
        state = null;
        save = null;
        world = null;
        storageStatus = "No active local save";
    }

    void tick(World context, long rawTime, boolean paused,
              TerritorialActivityService.Observer observation, EntityPlayer player) {
        if (context == null || context != world) return;
        JetpackWeather.LOCAL.tick(context, player, paused);
        if (territory.advance(context, paused)) territory.observe(context, observation, player);
        provenance.bindPlayer(player);
        settlements.tick(player, paused);
        aerialEcology.tick(player, paused);
        forestWildlife.tick(player, paused);
        if (calendar != null) {
            // Keep sampling native time during the paused callback. The calendar ignores a repeated value
            // and classifies any native clock edit with the existing skip/rewind and watermark rules.
            calendar.observe(rawTime);
            assault.tick(player, paused, territory, experimentalTerritorialThreat);
        }
    }

    void save(World context) {
        provenance.save(context);
        settlements.save(context);
    }
}
