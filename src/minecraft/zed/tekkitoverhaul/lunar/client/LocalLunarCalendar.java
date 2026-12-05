package zed.tekkitoverhaul.lunar.client;

import java.util.EnumSet;
import java.util.function.Supplier;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.ITickHandler;
import cpw.mods.fml.common.TickType;
import net.minecraft.client.Minecraft;
import net.minecraft.src.BaseMod;
import net.minecraft.src.Chunk;
import net.minecraft.src.EntityPlayer;
import net.minecraft.src.KeyBinding;
import net.minecraft.src.ModLoader;
import net.minecraft.src.NBTTagCompound;
import net.minecraft.src.World;
import net.minecraft.src.WorldClient;
import net.minecraft.src.forge.ISaveEventHandler;
import net.minecraft.src.forge.MinecraftForge;
import org.lwjgl.input.Keyboard;
import zed.tekkitoverhaul.assault.AssaultDiagnostics;
import zed.tekkitoverhaul.assault.SiegeDirector;
import zed.tekkitoverhaul.assault.SiteSiege;
import zed.tekkitoverhaul.lunar.LunarCalendar;
import zed.tekkitoverhaul.lunar.LunarPhase;
import zed.tekkitoverhaul.lunar.LunarService;
import zed.tekkitoverhaul.lunar.LunarSnapshot;
import zed.tekkitoverhaul.survival.aerial.AerialEcology;
import zed.tekkitoverhaul.survival.aerial.ForestWildlife;
import zed.tekkitoverhaul.survival.weather.JetpackWeather;
import zed.tekkitoverhaul.territory.TerritorialActivityService;
import zed.tekkitoverhaul.settlement.WorldProvenance;
import zed.tekkitoverhaul.settlement.SettlementRecognition;
import zed.tekkitoverhaul.settlement.SiteQueries;
import zed.tekkitoverhaul.territory.NaturalSpawnPressure;

/** Adapts the pinned singleplayer callbacks and local UI to the survival world session. */
public final class LocalLunarCalendar implements ITickHandler, ISaveEventHandler {
    private Minecraft game;
    private Thread owner;
    private SiegeDirector assault;
    private SurvivalWorldSession session;
    private final TerritorialActivityService.Observer observation = new TerritorialActivityService.Observer();
    private boolean experimentalTerritorialThreat;
    private SurvivalDebugHud survivalHud;
    private int survivalLogCapacity;
    private boolean verbose;
    private KeyBinding key, hubKey;
    private long lastKeyEvent = Long.MIN_VALUE;
    private long polledKeyEvent = Long.MIN_VALUE;

    public void register(BaseMod mod, int keyCode, boolean verbose, SiegeDirector assault,
                         boolean siteSieges, boolean structuralBreaching, boolean survivalDebug,
                         int survivalKey, int logCapacity, boolean experimentalTerritorialThreat,
                         int territorialHostileCapBonusPercent, boolean naturalEnderkinSpawning,
                         boolean naturalAerialEncounters, int aerialEncounterCooldownSeconds,
                         boolean electricJetpackWeather, boolean lunarAerialEncounters, boolean forestMagpies) {
        game = ModLoader.getMinecraftInstance();
        owner = Thread.currentThread();
        this.verbose = verbose;
        this.assault = assault;
        this.experimentalTerritorialThreat = experimentalTerritorialThreat;
        survivalLogCapacity = logCapacity;
        session = new SurvivalWorldSession(assault, this.verbose, survivalLogCapacity, experimentalTerritorialThreat,
                siteSieges, structuralBreaching, territorialHostileCapBonusPercent, naturalEnderkinSpawning,
                naturalAerialEncounters, lunarAerialEncounters, aerialEncounterCooldownSeconds, forestMagpies);
        session.registerNativeHooks();
        JetpackWeather.LOCAL.configure(electricJetpackWeather, new Supplier<EntityPlayer>() {
            @Override public EntityPlayer get() { return game.thePlayer; }
        });
        hubKey = new KeyBinding("Open ZTO Debug Hub", Keyboard.KEY_NUMPAD1);
        ModLoader.registerKey(mod, hubKey, false);
        if (keyCode > 0 && keyCode < 256 && keyCode != hubKey.keyCode) {
            key = new KeyBinding("Open ZTO Lunar Debug", keyCode);
            ModLoader.registerKey(mod, key, false);
        }
        if (survivalDebug) {
            survivalHud = new SurvivalDebugHud(this, game, mod, survivalKey, key == null ? 0 : key.keyCode);
        }
        MinecraftForge.registerSaveHandler(this);
        FMLCommonHandler.instance().registerTickHandler(this);
        LunarMoonRenderer.register(this);
    }

    public void onKeyPressed(KeyBinding pressed) {
        if (survivalHud != null) survivalHud.onKeyPressed(pressed);
        if ((hubKey == pressed || key == pressed) && game.currentScreen == null && local(game.theWorld)
                && lastKeyEvent != Keyboard.getEventNanoseconds()) {
            lastKeyEvent = Keyboard.getEventNanoseconds();
            game.displayGuiScreen(pressed == hubKey ? new GuiZtoDebugHub(this, game.theWorld)
                    : new GuiLunarDebug(this, game.theWorld, null));
        }
    }

    AerialEcology.Snapshot aerialSnapshot() { return session.aerialEcology.snapshot(); }

    ForestWildlife forestWildlife() { return session.forestWildlife; }

    SurvivalDebugHud survivalHud() { return survivalHud; }

    NaturalSpawnPressure.Snapshot naturalSpawnSnapshot(World context) { return session.naturalSpawning.snapshot(context); }

    boolean territorialAssaultsEnabled() { return experimentalTerritorialThreat; }

    public LunarService service(World context) {
        return session != null && context != null && context == session.world && context == game.theWorld && session.calendar != null
                ? session.calendar.view() : null;
    }

    public SiegeDirector.Snapshot assaultSnapshot(World context) {
        return context != null && context == game.theWorld ? assault.snapshot(context) : null;
    }

    public SiteSiege.Snapshot siteSiegeSnapshot(World context) {
        return Thread.currentThread() == owner && context != null && context == session.world && context == game.theWorld
                ? assault.siteSiegeSnapshot(context) : null;
    }

    void requestTestSiege(World context, SiteSiege.Profile profile, SiteSiege.Intensity intensity) {
        if (ownsDebugWorld(context)) assault.requestTestSiege(context, game.thePlayer, profile, intensity);
    }

    void cancelTestSiege(World context) {
        if (ownsDebugWorld(context)) assault.cancelTestSiege(context);
    }

    private boolean ownsDebugWorld(World context) {
        return Thread.currentThread() == owner && context == session.world && context == game.theWorld && local(context);
    }

    public TerritorialActivityService.Snapshot territorialSnapshot(World context) {
        return Thread.currentThread() == owner && context != null && context == game.theWorld
                ? session.territory.snapshot(context, game.thePlayer) : null;
    }

    AssaultDiagnostics survivalDiagnostics(World context) {
        return context != null && context == session.world && context == game.theWorld
                && context.worldProvider.worldType == 0 && local(context) ? session.survivalDiagnostics : null;
    }

    SiegeDirector.Eligibility assaultEligibility(World context) {
        return assault.eligibility(context, game.thePlayer);
    }

    /** Aligns a future night without touching vanilla time or replaying crossed boundaries. */
    public boolean alignBeforeNight(World context, LunarPhase phase, int latestTick) {
        LunarCalendar authority = authority(context);
        if (authority == null || !authority.view().snapshot().schedulingEligible
                || authority.view().snapshot().timeOfDay > latestTick) return false;
        authority.setPhase(phase);
        return true;
    }

    LunarSnapshot snapshot(World context) {
        LunarService service = service(context);
        return service == null ? null : service.snapshot();
    }

    LunarCalendar authority(World context) { return service(context) == null ? null : session.calendar; }
    LunarDiagnostics diagnostics() { return session.diagnostics; }
    String storageStatus() { return session.storageStatus; }

    private static boolean local(World world) {
        return world != null && !(world instanceof WorldClient) && !world.isRemote;
    }

    @Override
    public void onWorldLoad(World incoming) {
        if (Thread.currentThread() != owner || !local(incoming) || !incoming.isNewWorld) return;
        session.initializeSave(incoming);
    }

    private void bind(World incoming) {
        World active = local(incoming) ? incoming : null;
        if (active == session.world) return;
        observation.clear();
        session.bind(active, game.thePlayer);
    }

    @Override
    public void tickStart(EnumSet<TickType> ticks, Object... data) {
        if (ticks.contains(TickType.WORLDLOAD)) bind(game.theWorld);
        if (!ticks.contains(TickType.RENDER)) return;
        if (!local(game.theWorld)) bind(null);
        // FML polls the held state. A press and release can occur between polls.
        long event = Keyboard.getEventNanoseconds();
        if (event != polledKeyEvent) {
            polledKeyEvent = event;
            int code = Keyboard.getEventKey();
            if (hubKey.keyCode > 0 && code == hubKey.keyCode) onKeyPressed(hubKey);
            else if (key != null && key.keyCode > 0 && code == key.keyCode) onKeyPressed(key);
        }
        if (survivalHud != null) survivalHud.pollKey();
    }

    @Override
    public void tickEnd(EnumSet<TickType> ticks, Object... data) {
        if (survivalHud != null && ticks.contains(TickType.RENDER)) survivalHud.render();
        if (!ticks.contains(TickType.WORLD)) return;
        bind(game.theWorld);
        World world = session.world;
        if (world != null) session.tick(world, world.getWorldTime(), game.isGamePaused, observation, game.thePlayer);
    }

    @Override
    public EnumSet<TickType> ticks() { return EnumSet.of(TickType.WORLD, TickType.WORLDLOAD, TickType.RENDER); }

    @Override
    public String getLabel() { return "ZTO Lunar Calendar"; }

    WorldProvenance.Snapshot provenanceSnapshot(World context, int x, int y, int z) {
        return session.provenance.snapshot(context, x, y, z);
    }

    SettlementRecognition.Snapshot settlementSnapshot(World context, int x, int y, int z) {
        return session.settlements.snapshot(context, x, y, z);
    }

    SiteQueries siteQueries() { return session.settlements; }

    public void onWorldSave(World world) {
        if (session != null) session.save(world);
    }
    public void onChunkLoad(World world, Chunk chunk) { }
    public void onChunkUnload(World world, Chunk chunk) { }
    public void onChunkLoadData(World world, Chunk chunk, NBTTagCompound data) { }
    public void onChunkSaveData(World world, Chunk chunk, NBTTagCompound data) { }
}
