package zed.tekkitoverhaul.agent;

import java.lang.instrument.ClassFileTransformer;
import java.lang.instrument.Instrumentation;
import java.lang.ref.WeakReference;
import java.security.MessageDigest;
import java.security.ProtectionDomain;
import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Predicate;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.BiPredicate;
import java.util.function.ObjDoubleConsumer;
import java.util.function.Consumer;
import java.util.function.UnaryOperator;
import java.util.function.ToIntBiFunction;

/** Java startup entry point and bridge. Its signatures never link game classes. */
public final class ZTOAgent {
    static final String BRIDGE = "zed/tekkitoverhaul/agent/ZTOAgent";
    private static final Map<ClassLoader, Map<String, Boolean>> STATUS = new WeakHashMap<>();
    private static boolean started;
    private static volatile String titleBuild;

    public static void registerTitleBuild(String label) { titleBuild = label; }

    public static String[] titleBranding(String[] nativeLines) {
        String label = titleBuild;
        if (label == null || nativeLines.length == 0) return nativeLines;
        // The title draws the reversed FML array upward, starting at the mod count.
        String[] lines = new String[nativeLines.length + 1];
        lines[0] = nativeLines[0];
        lines[1] = label;
        System.arraycopy(nativeLines, 1, lines, 2, nativeLines.length - 1);
        return lines;
    }
    private static volatile WeakReference<Predicate<Object>> mouse = new WeakReference<>(null);
    private static volatile WeakReference<BiPredicate<Object, int[]>> furnaceFuel = new WeakReference<>(null);
    private static volatile WeakReference<ToIntBiFunction<Object, Integer>> moon = new WeakReference<>(null);
    private static volatile WeakReference<Predicate<Object>> industry = new WeakReference<>(null);
    private static volatile WeakReference<BiConsumer<Object, Boolean>> spawnStart = new WeakReference<>(null);
    private static volatile WeakReference<BiFunction<Object, int[], Boolean>> spawnCap = new WeakReference<>(null);
    private static volatile WeakReference<Predicate<Object>> spawnCandidate = new WeakReference<>(null);
    private static volatile WeakReference<Consumer<Object>> spawnInserted = new WeakReference<>(null);
    private static volatile WeakReference<UnaryOperator<Object>> spawnReplacement = new WeakReference<>(null);

    private static volatile WeakReference<ObjDoubleConsumer<Object>> jetpack = new WeakReference<>(null);
    private static volatile WeakReference<Predicate<Object>> jetpackGuard = new WeakReference<>(null);
    private static volatile WeakReference<BiConsumer<Object[], int[]>> provenance = new WeakReference<>(null);
    private static volatile WeakReference<BiConsumer<Object[], int[]>> siteUse = new WeakReference<>(null);
    private static volatile WeakReference<ToIntBiFunction<Object, Integer>> air = new WeakReference<>(null);
    private static volatile WeakReference<Predicate<Object>> swim = new WeakReference<>(null);
    private static volatile WeakReference<Predicate<Object>> entanglement = new WeakReference<>(null);
    private static volatile WeakReference<Predicate<Object>> fog = new WeakReference<>(null);
    private static volatile WeakReference<ToIntBiFunction<Object, Integer>> oxygenOverlay = new WeakReference<>(null);
    private static volatile WeakReference<BiConsumer<Object[], java.util.List<?>>> expeditionCollision = new WeakReference<>(null);
    private static volatile WeakReference<Consumer<Float>> expeditionPick = new WeakReference<>(null);
    private static volatile WeakReference<BiConsumer<Object, Boolean>> expeditionUpdates = new WeakReference<>(null);

    public static void registerExpedition(BiConsumer<Object[], java.util.List<?>> collision, Consumer<Float> pick,
                                          BiConsumer<Object, Boolean> updates) {
        expeditionCollision = new WeakReference<>(collision);
        expeditionPick = new WeakReference<>(pick);
        expeditionUpdates = new WeakReference<>(updates);
    }

    public static void expeditionEntityUpdates(Object world, boolean begin) {
        BiConsumer<Object, Boolean> updates = expeditionUpdates.get();
        if (updates != null) updates.accept(world, begin);
    }

    public static synchronized boolean expeditionActive(ClassLoader loader) {
        Map<String, Boolean> status = STATUS.get(loader);
        return status != null && Boolean.TRUE.equals(status.get(ExpeditionCollisionHook.TARGET));
    }

    public static java.util.List<?> expeditionCollisions(java.util.List<?> result, Object world, Object mover, Object query) {
        BiConsumer<Object[], java.util.List<?>> collision = expeditionCollision.get();
        if (collision != null) collision.accept(new Object[] {world, mover, query}, result);
        return result;
    }

    public static void expeditionPick(float partialTick) {
        Consumer<Float> pick = expeditionPick.get();
        if (pick != null) pick.accept(partialTick);
    }

    public static void registerOxygenOverlay(ToIntBiFunction<Object, Integer> callback) {
        oxygenOverlay = new WeakReference<>(callback);
    }

    public static int oxygenOverlayValue(Object stack, int nativeValue, int field) {
        ToIntBiFunction<Object, Integer> callback = oxygenOverlay.get();
        int value = callback == null ? -1 : callback.applyAsInt(stack, field);
        return value == -1 ? nativeValue : value;
    }
    private static float swimThrust = 1F, fogDistance = 1F;

    private static volatile WeakReference<BiConsumer<Object[], int[]>> maskLight = new WeakReference<>(null);
    private static int nativeLightmapSerial;

    public static void registerMaskLightmap(BiConsumer<Object[], int[]> callback) {
        maskLight = new WeakReference<>(callback);
    }

    public static void underwaterNativeLightmapUploaded() {
        nativeLightmapSerial++;
    }

    public static void underwaterLightmap(int block, Object camera, Object engine, int[] nativeColors, int texture) {
        BiConsumer<Object[], int[]> callback = maskLight.get();
        if (callback != null)
            callback.accept(new Object[] {camera, engine, nativeColors}, new int[] {block, texture, nativeLightmapSerial});
    }

    private static volatile WeakReference<BiFunction<Object[], int[], Object>> trench = new WeakReference<>(null);

    public static void registerTrench(BiFunction<Object[], int[], Object> callback) {
        trench = new WeakReference<>(callback);
    }

    public static boolean trenchActive(ClassLoader loader) {
        return installed(loader, TrenchHook.TARGET);
    }

    public static Object shapeTrench(Object world, byte[] terrain, Object biomes, int x, int z) {
        BiFunction<Object[], int[], Object> callback = trench.get();
        return callback == null ? null : callback.apply(new Object[] {world, terrain, biomes}, new int[] {x, z});
    }

    public static void finishTrench(Object chunk, Object plan) {
        BiFunction<Object[], int[], Object> callback = trench.get();
        if (callback != null && plan != null) callback.apply(new Object[] {chunk, plan}, null);
    }

    private static volatile WeakReference<BiConsumer<Object, Object>> observatoryStamp = new WeakReference<>(null);
    private static volatile WeakReference<BiConsumer<Object, Object>> thiefRespawn = new WeakReference<>(null);

    public static boolean thiefRespawnActive(ClassLoader loader) {
        return installed(loader, ThiefRespawnHook.TARGET);
    }

    public static void registerThiefRespawn(BiConsumer<Object, Object> callback) {
        thiefRespawn = new WeakReference<>(callback);
    }

    public static void copyThiefReceipt(Object previous, Object replacement) {
        BiConsumer<Object, Object> callback = thiefRespawn.get();
        if (callback != null) callback.accept(previous, replacement);
    }

    public static boolean observatorySaveActive(ClassLoader loader) {
        return installed(loader, ObservatorySaveHook.TARGET);
    }

    public static void registerObservatoryStamp(BiConsumer<Object, Object> callback) {
        observatoryStamp = new WeakReference<>(callback);
    }

    public static void beforeAnvilQueue(Object tag, Object chunk) {
        BiConsumer<Object, Object> callback = observatoryStamp.get();
        if (callback != null) callback.accept(tag, chunk);
    }

    private static volatile Object stillWater, movingWater;
    private static volatile WeakReference<BiPredicate<Object, int[]>> waterFace = new WeakReference<>(null);

    public static void registerWaterFaces(Object still, Object moving, BiPredicate<Object, int[]> callback) {
        stillWater = still;
        movingWater = moving;
        waterFace = new WeakReference<>(callback);
    }

    public static boolean waterVisibleFace(boolean nativeFace, Object fluid, Object access, int x, int y, int z, int side) {
        if (!nativeFace || fluid != stillWater && fluid != movingWater) return nativeFace;
        BiPredicate<Object, int[]> callback = waterFace.get();
        return callback == null || callback.test(access, new int[] {x, y, z, side});
    }

    private ZTOAgent() {}

    public static synchronized void premain(String args, Instrumentation instrumentation) {
        if (started) return;
        instrumentation.addTransformer(new ClassFileTransformer() {
            @Override
            public byte[] transform(ClassLoader loader, String name, Class<?> previous,
                                    ProtectionDomain protection, byte[] bytes) {
                if (loader == null || previous != null || name == null) return null;
                try {
                    return patch(loader, name, bytes);
                } catch (Exception | LinkageError unsupported) {
                    record(loader, name, false);
                    System.err.println("[ZTO] Compatibility hook inactive for " + name + ": " + unsupported);
                    return null;
                }
            }
        });
        started = true;
    }

    private static byte[] patch(ClassLoader loader, String name, byte[] bytes) throws Exception {
        IndustrialHooks.Hook industrial = IndustrialHooks.find(name);
        boolean inventory = InventoryHook.TARGET.equals(name);
        boolean lunar = LunarHook.matches(name);
        if (!inventory && !lunar && industrial == null && !NaturalSpawnHook.TARGET.equals(name)
                && !TitleBrandingHook.TARGET.equals(name) && !JetpackHook.TARGET.equals(name) && !FurnaceTransferHook.TARGET.equals(name)
                && ProvenanceHook.find(name) == null && !UnderwaterHook.matches(name) && !OxygenOverlayHook.TARGET.equals(name)
                && !ExpeditionCollisionHook.TARGET.equals(name)
                && !TrenchHook.TARGET.equals(name) && !ThiefRespawnHook.TARGET.equals(name)
                && !ObservatorySaveHook.TARGET.equals(name) && !AbyssalCeilingHook.TARGET.equals(name)) return null;
        byte[] transformed = patchKnownClass(name, bytes, industrial, inventory, lunar);
        record(loader, name, true);
        return transformed;
    }

    static byte[] patchKnownClass(String name, byte[] bytes, IndustrialHooks.Hook industrial,
                                  boolean inventory, boolean lunar) throws Exception {
        StringBuilder hex = new StringBuilder();
        for (byte part : MessageDigest.getInstance("SHA-256").digest(bytes))
            hex.append(Integer.toHexString((part & 255) | 256).substring(1));
        String hash = hex.toString();
        ProvenanceHook mutation = ProvenanceHook.find(name);
        if (mutation != null && mutation.hash.equals(hash)) {
            byte[] observed = mutation.patch(bytes);
            return mutation == ProvenanceHook.REMOVE ? FurnaceTransferHook.patch(observed) : observed;
        }
        if (JetpackHook.TARGET.equals(name) && JetpackHook.SHA256.equals(hash)) return JetpackHook.patch(bytes);
        if (NaturalSpawnHook.TARGET.equals(name) && NaturalSpawnHook.SHA256.equals(hash))
            return NaturalSpawnHook.patch(bytes);
        if (inventory && InventoryHook.SHA256.equals(hash)) return InventoryHook.patch(bytes);
        if (FurnaceTransferHook.TARGET.equals(name) && FurnaceTransferHook.SHA256.equals(hash))
            return FurnaceTransferHook.patch(bytes);
        if (TitleBrandingHook.TARGET.equals(name) && TitleBrandingHook.SHA256.equals(hash))
            return TitleBrandingHook.patch(bytes);
        if (lunar && LunarHook.accepts(name, hash)) return LunarHook.patch(bytes, LunarHook.MCP_RENDERER.equals(name));
        if (TrenchHook.TARGET.equals(name) && TrenchHook.SHA256.equals(hash)) return TrenchHook.patch(bytes);
        if (ThiefRespawnHook.TARGET.equals(name) && ThiefRespawnHook.SHA256.equals(hash))
            return ThiefRespawnHook.patch(bytes);
        if (ObservatorySaveHook.TARGET.equals(name) && ObservatorySaveHook.SHA256.equals(hash))
            return ObservatorySaveHook.patch(bytes);
        if (AbyssalCeilingHook.TARGET.equals(name) && AbyssalCeilingHook.SHA256.equals(hash))
            return AbyssalCeilingHook.patch(bytes);
        if (UnderwaterHook.accepts(name, hash)) return UnderwaterHook.patch(name, bytes);
        if (OxygenOverlayHook.TARGET.equals(name) && OxygenOverlayHook.SHA256.equals(hash))
            return OxygenOverlayHook.patch(bytes);
        if (ExpeditionCollisionHook.TARGET.equals(name) && ExpeditionCollisionHook.SHA256.equals(hash))
            return ExpeditionCollisionHook.patch(bytes);
        if (industrial != null && industrial.hash.equals(hash)) return IndustrialHooks.patch(industrial, bytes);
        throw new IllegalArgumentException("unsupported class fingerprint");
    }

    private static synchronized void record(ClassLoader loader, String name, boolean applied) {
        STATUS.computeIfAbsent(loader, ignored -> new HashMap<>()).put(name, applied);
    }

    private static synchronized boolean installed(ClassLoader loader, String name) {
        Map<String, Boolean> hooks = STATUS.get(loader);
        return hooks != null && Boolean.TRUE.equals(hooks.get(name));
    }

    public static void registerUnderwater(ToIntBiFunction<Object, Integer> holdAir, Predicate<Object> flippers,
                                          Predicate<Object> mask, float thrust, float visibility) {
        swimThrust = thrust;
        fogDistance = visibility;
        air = new WeakReference<>(holdAir);
        swim = new WeakReference<>(flippers);
        fog = new WeakReference<>(mask);
    }

    public static int underwaterAir(Object entity, int before, int nativeAir) {
        ToIntBiFunction<Object, Integer> hook = air.get();
        int held = hook == null ? -1 : hook.applyAsInt(entity, before);
        return held < 0 ? nativeAir : held;
    }

    public static float underwaterThrust(float thrust, Object entity) {
        Predicate<Object> hook = swim.get();
        return hook != null && hook.test(entity) ? thrust * swimThrust : thrust;
    }

    public static void registerSwimEntanglement(Predicate<Object> callback) {
        entanglement = new WeakReference<>(callback);
    }

    public static double underwaterDisplacement(Object entity) {
        Predicate<Object> hook = entanglement.get();
        return hook != null && hook.test(entity) ? 0.55 : 1.0;
    }

    public static float underwaterFog(float density, Object camera) {
        Predicate<Object> hook = fog.get();
        return hook != null && hook.test(camera) ? density / fogDistance : density;
    }

    public static void registerProvenance(BiConsumer<Object[], int[]> callback) {
        provenance = new WeakReference<>(callback);
    }

    public static int provenanceHooks(ClassLoader loader) {
        int active = 0;
        if (provenance.get() != null) {
            for (ProvenanceHook hook : ProvenanceHook.values()) {
                if (hook != ProvenanceHook.USE && installed(loader, hook.target)) active |= 1 << hook.ordinal();
            }
        }
        return active;
    }

    public static void registerSiteUse(BiConsumer<Object[], int[]> callback) {
        siteUse = new WeakReference<>(callback);
    }

    public static boolean siteUseActive(ClassLoader loader) {
        return siteUse.get() != null && installed(loader, ProvenanceHook.USE.target);
    }

    public static void observeSiteUse(boolean success, Object world, Object actor, int x, int y, int z,
                                      int block, Object previous, Object opened, Object previousScreen, Object screen) {
        BiConsumer<Object[], int[]> callback = siteUse.get();
        boolean changedContainer = opened != null && opened != previous;
        boolean changedScreen = screen != null && screen != previousScreen;
        if (success && (changedContainer || changedScreen) && callback != null)
            callback.accept(new Object[] {world, actor, changedContainer ? opened : null}, new int[] {x, y, z, block});
    }

    public static void observeMutation(boolean success, Object world, Object actor, int x, int y, int z,
                                       int block, int source) {
        BiConsumer<Object[], int[]> callback = provenance.get();
        if (success && callback != null) callback.accept(new Object[] {world, actor}, new int[] {x, y, z, block, source});
    }

    public static void registerJetpack(ObjDoubleConsumer<Object> callback, Predicate<Object> guard) {
        jetpack = new WeakReference<>(callback);
        jetpackGuard = new WeakReference<>(guard);
    }

    public static boolean jetpackActive(ClassLoader loader) {
        return jetpack.get() != null && jetpackGuard.get() != null && installed(loader, JetpackHook.TARGET);
    }

    public static boolean jetpackBlocked(Object item, Object player) {
        Predicate<Object> guard = jetpackGuard.get();
        return guard != null && electricJetpack(item) && guard.test(player);
    }

    public static void jetpackThrust(Object item, Object player, double previousY) {
        ObjDoubleConsumer<Object> callback = jetpack.get();
        if (callback != null && electricJetpack(item)) callback.accept(player, previousY);
    }

    private static boolean electricJetpack(Object item) {
        return "ic2.common.ItemArmorJetpackElectric".equals(item.getClass().getName());
    }

    public static void registerMouse(Predicate<Object> callback) { mouse = new WeakReference<>(callback); }
    public static void registerFurnaceFuel(BiPredicate<Object, int[]> callback) { furnaceFuel = new WeakReference<>(callback); }

    public static boolean transferFurnaceFuel(Object player, int window, int slot) {
        BiPredicate<Object, int[]> callback = furnaceFuel.get();
        return callback != null && callback.test(player, new int[] {window, slot});
    }

    public static void registerMoon(ToIntBiFunction<Object, Integer> callback) { moon = new WeakReference<>(callback); }
    public static void registerIndustry(Predicate<Object> callback) { industry = new WeakReference<>(callback); }

    public static void registerNaturalSpawning(BiConsumer<Object, Boolean> start,
            BiFunction<Object, int[], Boolean> cap, Predicate<Object> candidate, Consumer<Object> inserted) {
        spawnStart = new WeakReference<>(start);
        spawnCap = new WeakReference<>(cap);
        spawnCandidate = new WeakReference<>(candidate);
        spawnInserted = new WeakReference<>(inserted);
    }

    public static boolean naturalSpawningActive(ClassLoader loader) {
        return spawnCap.get() != null && installed(loader, NaturalSpawnHook.TARGET);
    }

    public static void registerNaturalSpawnReplacement(UnaryOperator<Object> callback) {
        spawnReplacement = new WeakReference<>(callback);
    }

    public static Object naturalSpawnReplacement(Object entity, Object type) {
        UnaryOperator<Object> callback = spawnReplacement.get();
        return callback != null && hostile(type) ? callback.apply(entity) : entity;
    }

    public static void beginNaturalSpawning(Object world, boolean hostileEnabled) {
        BiConsumer<Object, Boolean> callback = spawnStart.get();
        if (callback != null) callback.accept(world, hostileEnabled);
    }

    public static boolean aboveNaturalCap(int count, int cap, Object world, Object type) {
        BiFunction<Object, int[], Boolean> callback = spawnCap.get();
        return callback != null && hostile(type) ? callback.apply(world, new int[] {count, cap}) : count > cap;
    }

    public static boolean allowNaturalCandidate(boolean vanilla, Object world, Object type) {
        if (!vanilla || !hostile(type)) return vanilla;
        Predicate<Object> callback = spawnCandidate.get();
        return callback == null || callback.test(world);
    }

    public static void recordNaturalSpawn(boolean inserted, Object world, Object type) {
        if (!inserted || !hostile(type)) return;
        Consumer<Object> callback = spawnInserted.get();
        if (callback != null) callback.accept(world);
    }

    private static boolean hostile(Object type) {
        // Pinned acf declares monster as its first constant.
        return ((Enum<?>) type).ordinal() == 0;
    }

    public static boolean mouseActive(Class<?> type) {
        return mouse.get() != null && installed(type.getClassLoader(), InventoryHook.TARGET);
    }

    public static synchronized String moonStatus(ClassLoader loader) {
        if (moon.get() == null) return "Moon callback unavailable; vanilla phase";
        if (installed(loader, "l") || installed(loader, LunarHook.MCP_RENDERER)) return "Native moon phase hook active";
        Map<String, Boolean> hooks = STATUS.get(loader);
        return hooks != null && (hooks.containsKey("l") || hooks.containsKey(LunarHook.MCP_RENDERER))
                ? "Unsupported renderer; vanilla phase" : "Waiting for RenderGlobal";
    }

    public static boolean industrialActive(Class<?> type) {
        return industry.get() != null && installed(type.getClassLoader(), type.getName().replace('.', '/'));
    }

    public static boolean handleMouse(Object screen) {
        Predicate<Object> callback = mouse.get();
        return callback != null && callback.test(screen);
    }

    public static int selectMoon(Object world, float partialTick, int original) {
        ToIntBiFunction<Object, Integer> callback = moon.get();
        return callback == null ? original : callback.applyAsInt(world, original);
    }

    public static boolean paused(Object target) {
        Predicate<Object> callback = industry.get();
        return callback != null && callback.test(target);
    }
}
