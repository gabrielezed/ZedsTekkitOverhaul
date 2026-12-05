package zed.tekkitoverhaul.settlement;

import java.io.File;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.BiConsumer;
import net.minecraft.src.EntityPlayer;
import net.minecraft.src.ISaveHandler;
import net.minecraft.src.MathHelper;
import net.minecraft.src.TileEntity;
import net.minecraft.src.World;
import zed.tekkitoverhaul.settlement.SiteRegistry.Match;
import zed.tekkitoverhaul.settlement.SiteRegistry.Part;
import zed.tekkitoverhaul.settlement.SiteRegistry.Site;
import zed.tekkitoverhaul.settlement.SiteSnapshot.Bounds;
import zed.tekkitoverhaul.settlement.SiteSnapshot.Coverage;
import zed.tekkitoverhaul.settlement.SiteSurvey.Evidence;
import zed.tekkitoverhaul.territory.TerritorialActivityService;

/** Evaluates the current Survival player's work area independently of encounters. */
public final class SettlementRecognition implements SiteQueries {
    private static final String KEY = "zto_settlement_sites";
    private static final int INTERVAL = 100, USE_MEMORY = 1200, RECENT_LIMIT = 16;
    private static final int LINK_TIME = 400, MAX_GAP = 8, MAX_ROUTE = 24, DORMANT_AFTER = 24000;
    public static final int MAX_QUERY_RADIUS = 24, MAX_QUERY_SITES = 16;
    private final Thread owner = Thread.currentThread();
    private final TerritorialActivityService territory;
    private final WorldProvenance provenance;
    private final SiteSurvey survey = new SiteSurvey();
    private final ProtectedInterior interior = new ProtectedInterior();
    private final BiConsumer<Object[], int[]> useListener = new BiConsumer<Object[], int[]>() {
        @Override public void accept(Object[] context, int[] change) { recordUse(context, change); }
    };
    private final int[] walkedX = new int[RECENT_LIMIT], walkedY = new int[RECENT_LIMIT],
            walkedZ = new int[RECENT_LIMIT];
    private final Use[] recentUse = new Use[RECENT_LIMIT];
    private World world;
    private ISaveHandler handler;
    private EntityPlayer player;
    private SiteRegistry registry;
    private Method useHook;
    private long tick, worldSession, routeEpoch, routeLength, lastUse;
    private int routeX, routeY, routeZ;
    private boolean routeStarted;
    private int anchorX, anchorY, anchorZ, walked, walkIndex, useIndex, delay, peakReads;
    private int resultX, resultY, resultZ;
    private Decision latest;
    private ProtectedInterior.Assessment localProtection;
    private boolean protectionSlot;

    public SettlementRecognition(TerritorialActivityService territory, WorldProvenance provenance) {
        this.territory = territory;
        this.provenance = provenance;
        provenance.trackSurvey(survey);
    }

    public void register() {
        try {
            Class<?> agent = Class.forName("zed.tekkitoverhaul.agent.ZTOAgent", false,
                    ClassLoader.getSystemClassLoader());
            agent.getMethod("registerSiteUse", BiConsumer.class).invoke(null, useListener);
            useHook = agent.getMethod("siteUseActive", ClassLoader.class);
        } catch (ReflectiveOperationException unavailable) {
            useHook = null;
        } catch (LinkageError unavailable) {
            useHook = null;
        }
    }

    public void bind(World incoming) {
        if (Thread.currentThread() != owner) return;
        if (incoming != null && incoming.isRemote) incoming = null;
        if (incoming == world) return;
        world = incoming;
        worldSession++;
        ISaveHandler next = world == null ? null : world.getSaveHandler();
        if (next != handler) {
            handler = next;
            File file = handler == null ? null : handler.getMapFileFromName(KEY);
            registry = handler == null ? null : new SiteRegistry(file == null ? null : file.toPath());
            peakReads = 0;
        }
        resetPlayer(null);
    }

    private void resetPlayer(EntityPlayer next) {
        player = next;
        latest = null;
        survey.cancel();
        survey.reads = 0;
        walked = 0;
        walkIndex = 0;
        delay = 0;
        protectionSlot = false;
        localProtection = null;
        routeStarted = false;
        routeLength = 0;
        routeEpoch++;
        for (int i = 0; i < recentUse.length; i++) recentUse[i] = null;
        useIndex = 0;
        lastUse = -20;
    }

    public void save(World context) {
        if (Thread.currentThread() == owner && context != null && !context.isRemote && registry != null
                && handler == context.getSaveHandler()) registry.save();
    }

    private boolean eligible(EntityPlayer observer) {
        return world != null && world.worldProvider.worldType == 0 && observer != null && observer.worldObj == world
                && observer.isEntityAlive() && !observer.capabilities.isCreativeMode && !observer.isPlayerSleeping();
    }

    public void tick(EntityPlayer observer, boolean paused) {
        if (Thread.currentThread() != owner || paused || registry == null) return;
        if (!eligible(observer)) observer = null;
        if (observer != player) resetPlayer(observer);
        protectionSlot = true;
        localProtection = null;
        survey.reads = 0;
        if (player == null) return;
        tick++;
        int x = MathHelper.floor_double(player.posX), y = MathHelper.floor_double(player.boundingBox.minY);
        int z = MathHelper.floor_double(player.posZ);
        rememberRoute(x, y, z);
        if (!ProvenanceStore.valid(x - SiteSurvey.RADIUS, y, z - SiteSurvey.RADIUS)
                || !ProvenanceStore.valid(x + SiteSurvey.RADIUS, y, z + SiteSurvey.RADIUS)) {
            survey.active = false;
            return;
        }
        rememberWalk(x, y, z);
        if (delay > 0) delay--;
        if (survey.active && !survey.near(x, y, z, 3, 2)) survey.active = false;
        if (!survey.active) {
            if (delay > 0 && !movingAlongFragment(x, y, z)) return;
            survey.start(x, y, z);
            delay = INTERVAL;
        }
        // Keep the original cycle deadline after an edit. A busy build cannot force extra slices.
        if (survey.changed || !survey.sample(world, provenance)) {
            survey.active = false;
            Decision unavailable = new Decision(survey, tick, null, -1, -1);
            unavailable.reason = survey.changed ? "Terrain changed" : "Terrain unavailable";
            // A doorway can be outside the stored bounds even when the last window matched the site.
            Match match = registry.match(null, survey.focusX, survey.focusY, survey.focusZ);
            if (!match.ambiguous) {
                unavailable.site = match.site;
                unavailable.part = match.part;
            }
            if (unavailable.site == null && !match.ambiguous && latest != null
                    && resultX == survey.focusX && resultY == survey.focusY && resultZ == survey.focusZ) {
                unavailable.site = latest.site;
                unavailable.part = latest.part;
            }
            publish(unavailable);
            return;
        }
        peakReads = Math.max(peakReads, survey.reads);
        if (survey.layer == SiteSurvey.LAYERS) evaluate(survey.finish());
    }

    private void rememberRoute(int x, int y, int z) {
        if (routeStarted) {
            int dx = Math.abs(x - routeX), dy = Math.abs(y - routeY), dz = Math.abs(z - routeZ);
            if (dx > 1 || dy > 1 || dz > 1) {
                routeEpoch++;
                routeLength = 0;
            } else {
                routeLength += dx + dy + dz;
            }
        }
        routeStarted = true;
        routeX = x;
        routeY = y;
        routeZ = z;
    }

    private boolean movingAlongFragment(int x, int y, int z) {
        return latest != null && latest.part != null && latest.site.fragmented && latest.evidence != null
                && latest.route == routeEpoch && tick - latest.tick >= 12 && latest.evidence.bounds != null
                && latest.evidence.bounds.contains(x, y, z, 2)
                && Math.max(Math.abs(x - resultX), Math.abs(z - resultZ)) >= 5;
    }

    private void rememberWalk(int x, int y, int z) {
        if (walked == 0 || Math.abs(anchorX - x) > 6 || Math.abs(anchorY - y) > 2 || Math.abs(anchorZ - z) > 6) {
            walked = 0;
            walkIndex = 0;
            anchorX = x;
            anchorY = y;
            anchorZ = z;
        }
        for (int i = 0; i < walked; i++) if (walkedX[i] == x && walkedZ[i] == z) return;
        walkedX[walkIndex] = x;
        walkedY[walkIndex] = y;
        walkedZ[walkIndex] = z;
        walkIndex = (walkIndex + 1) % RECENT_LIMIT;
        walked = Math.min(RECENT_LIMIT, walked + 1);
    }

    private void recordUse(Object[] context, int[] target) {
        if (Thread.currentThread() != owner || context[0] != world || context[1] != player || !eligible(player)) return;
        if (tick - lastUse < 20) return;
        boolean nearby = routeStarted && Math.abs(target[0] - routeX) + Math.abs(target[2] - routeZ) <= 4
                && Math.abs(target[1] - routeY) <= 1;
        int type = SiteSurvey.utilityType(target[3]);
        TileEntity tile = null;
        int index = useIndex;
        boolean append = true;
        if (type == 0) {
            if (!nearby || context.length < 3 || !world.blockExists(target[0], target[1], target[2])) return;
            if (world.getBlockId(target[0], target[1], target[2]) != target[3]) return;
            int flags = BlockEvidence.flags(target[3]);
            if ((flags & BlockEvidence.TILE) != 0 && ((flags & BlockEvidence.TILE_VARIANT) == 0
                    || BlockEvidence.hasTile(target[3], world.getBlockMetadata(target[0], target[1], target[2])))) {
                tile = BlockEvidence.loadedTile(world, target[0], target[1], target[2]);
                if (tile == null) return;
            }
            type = tile != null && Ic2SiteAdapter.get().openedTile(target[3], context[2]) == tile
                    ? SiteSurvey.IC2 : SiteSurvey.GENERIC;
            // Keep one recent use per modded coordinate, including repeated openings and replacements.
            for (int i = 0; i < recentUse.length; i++) {
                Use use = recentUse[i];
                if (use != null && use.x == target[0] && use.y == target[1] && use.z == target[2]) {
                    index = i;
                    append = false;
                    break;
                }
            }
        }
        recentUse[index] = new Use(target[0], target[1], target[2], type, target[3], tile, tick,
                nearby ? routeEpoch : -1, routeLength);
        if (append) useIndex = (useIndex + 1) % RECENT_LIMIT;
        lastUse = tick;
    }

    private void evaluate(Evidence evidence) {
        int activity = territory.activityAt(world, survey.focusX, survey.focusZ);
        long clock = territory.observationClock(world);
        Bounds bounds = evidence.bounds;
        Decision result = new Decision(survey, tick, evidence, activity, clock);
        result.route = routeEpoch;
        result.cover = evidence.anchorCover;
        if (bounds != null) {
            for (int i = 0; i < walked; i++) {
                int x = walkedX[i], y = walkedY[i], z = walkedZ[i];
                if (!bounds.contains(x, y, z, 0) || Math.abs(y - survey.focusY) > 1) continue;
                result.walked++;
                if (survey.walkable(x, y, z)) {
                    if (survey.walkedOn(evidence, x, y, z)) result.supportedWalk++;
                    if (result.cover < 9) result.cover = Math.max(result.cover, survey.cover(evidence, x, y, z));
                }
            }
            for (Use use : recentUse) {
                if (use == null) continue;
                if (!associated(evidence, use)) result.outside[use.type]++;
                else if (tick - use.when > USE_MEMORY) result.expired[use.type]++;
                else {
                    result.opened[use.type]++;
                    result.uses++;
                    if (use.epoch == routeEpoch && tick - use.when <= LINK_TIME) {
                        if (result.firstUse == null || use.when < result.firstUse.when) result.firstUse = use;
                        result.localOpenings++;
                    }
                }
            }
        }
        classify(result);
        publish(result);
    }

    private void classify(Decision result) {
        Evidence evidence = result.evidence;
        Bounds bounds = evidence.bounds;
        int activity = result.activity, steps = result.walked, uses = result.uses;
        long clock = result.clock;
        boolean observed = evidence.manual >= 8;
        int functionalUses = result.opened[SiteSurvey.IC2] + result.opened[SiteSurvey.GENERIC];
        boolean contextual = evidence.contextual > 0;
        boolean familiar = evidence.inferred >= 16 && uses >= 2
                && (!contextual || (functionalUses >= 2 && evidence.genericTypes >= 2 && activity >= 2));
        boolean shelter = result.cover >= 4;
        int machineOpens = result.opened[SiteSurvey.IC2];
        boolean diverse = Integer.bitCount(evidence.machineTypes) >= 2;
        boolean connectedWorkshop = diverse && evidence.connections > 0;
        boolean industrialGrowth = diverse && (machineOpens >= 2 || (connectedWorkshop && machineOpens >= 1));
        boolean industrialOpenAir = observed && connectedWorkshop && activity >= 2;
        boolean genericGrowth = evidence.genericTypes >= 2 && functionalUses >= 2;
        boolean genericOpenAir = observed && activity >= 2 && evidence.endpointTypes >= 2
                && evidence.associated[SiteSurvey.GENERIC] >= 3 && evidence.localAssociations >= 2;
        Match match = registry.match(bounds, survey.focusX, survey.focusY, survey.focusZ);
        if (match.ambiguous) {
            result.state = "Ambiguous";
            result.reason = "Survey overlaps multiple known sites";
            survey.recenter(evidence);
            return;
        }
        Site known = match.site;
        result.site = known;
        result.part = match.part;
        if (bounds != null && (evidence.faces != 0 || registry.fragmentOverlap(bounds)) && classifyFragment(result)) return;
        if (survey.recenter(evidence)) {
            result.state = known == null ? "Candidate" : "Recognized";
            result.reason = "Partial footprint. Sampling closer to the clipped edge.";
            return;
        }
        if (known != null) {
            result.state = "Recognized";
            Part part = result.part;
            boolean fullPart = survey.completelyCovers(part.bounds);
            if (evidence.faces == 0 && evidence.spread() && (evidence.manual >= 4 || evidence.inferred >= 8)
                    && (!contextual || familiar)
                    && (steps >= 2 || uses > 0) && clock >= 0 && match.overlap > 0) {
                registry.reobserve(known, part, clock, evidence.manual, evidence.inferred, uses);
                confirmUses(result);
                result.confirmed = true;
                boolean ordinaryGrowth = observed && (shelter || uses > 0);
                boolean workshopGrowth = (industrialGrowth || genericGrowth) && evidence.inferred >= 16 && steps >= 4
                        && usedOutside(part.bounds, evidence);
                if ((ordinaryGrowth || workshopGrowth)
                        && registry.expand(known, part, bounds)) {
                    result.networkUsed = !ordinaryGrowth && !genericGrowth && connectedWorkshop && machineOpens == 1;
                    result.reason = "Existing site footprint expanded";
                } else if (fullPart && observed && part.bounds.covers(bounds) && part.bounds.volume() > bounds.volume()
                        && !survey.legacyConstructionOutside(part.bounds, bounds)) {
                    if (registry.contract(known, part, bounds)) result.reason = "Existing site footprint narrowed";
                    else {
                        result.confirmed = false;
                        result.reason = "Smaller footprint awaiting repeated confirmation";
                    }
                } else {
                    if (fullPart) part.resetContraction();
                    result.reason = "Existing site re-observed";
                }
            } else if (part.construction == null && evidence.faces == 0 && fullPart && !survey.constructionRemains(part.bounds)) {
                result.reason = registry.contract(known, part, null)
                        ? "Removed annex retired from footprint" : "Missing part awaiting repeated confirmation";
                if (!known.parts.contains(part)) result.part = null;
            } else {
                if (evidence.faces == 0 && fullPart) part.resetContraction();
                result.reason = "Identity retained. Current footprint is partial or evidence is weak.";
            }
        } else if (!registry.writable()) {
            result.reason = "Registry unavailable";
        } else if (!evidence.spread() || (evidence.manual < 6 && evidence.inferred < 12)) {
            result.reason = "Insufficient connected construction";
        } else if (evidence.faces != 0) {
            result.state = "Candidate";
            result.reason = "Construction reaches the survey edge";
        } else if (!shelter && uses == 0 && !industrialOpenAir && !genericOpenAir) {
            result.reason = "Little cover. Open a local utility or group nearby devices.";
        } else if (activity < 1 && uses < 2) {
            result.reason = "Insufficient local activity";
        } else {
            result.state = "Candidate";
            if (!observed && !familiar) {
                result.reason = contextual ? "Unlogged platform needs local use of distinct devices."
                        : "Unknown authorship. Needs repeated utility use.";
            } else if (steps < 4 || (activity < 2 && uses < 2) || clock < 0) {
                result.reason = "Structure found. Needs corroborating local use.";
            } else {
                Match link = observed ? relatedPart(result) : new Match();
                if (link.ambiguous) {
                    result.state = "Ambiguous";
                    result.reason = "Local use connects more than one known site";
                    return;
                }
                if (link.site != null) {
                    if (result.localOpenings < 2) {
                        result.reason = "Related work area needs another utility opening";
                        return;
                    }
                    result.part = registry.attach(link.site, bounds, clock, evidence.manual, evidence.inferred, uses);
                    if (result.part == null) {
                        result.reason = "Related part overlaps known construction or reaches capacity";
                        return;
                    }
                    result.site = link.site;
                    result.reason = "Work area linked by observed construction and utility use";
                } else {
                    result.site = registry.promote(bounds, clock, evidence.manual, evidence.inferred, uses);
                    result.networkUsed = result.site != null && !shelter && uses == 0 && industrialOpenAir;
                    if (result.site == null) result.reason = promotionRefusal();
                    else if (result.networkUsed) result.reason = "Construction and local wiring corroborated";
                    else if (!shelter && uses == 0 && genericOpenAir) result.reason = "Construction and local equipment corroborated";
                    else if (functionalUses > 0) result.reason = "Construction and device use corroborated";
                    else result.reason = observed ? "Construction and local use corroborated"
                            : "Structure and repeated utility use corroborated";
                    if (result.site != null) result.part = result.site.parts.get(0);
                }
                result.state = result.site == null ? "Candidate" : "Recognized";
                result.confirmed = result.part != null;
                if (result.confirmed) confirmUses(result);
            }
        }
    }

    private boolean classifyFragment(Decision result) {
        Evidence evidence = result.evidence;
        Bounds box = evidence.bounds;
        if (!evidence.spread() || result.clock < 0) return false;
        boolean equipment = evidence.associated[1] + evidence.associated[2] + evidence.associated[3] >= 2
                || evidence.inventories >= 2 || evidence.endpointTypes >= 2 || result.uses >= 2;
        boolean strong = evidence.manual >= 48 && evidence.manual + evidence.inferred >= 80
                && box.maxX - box.minX >= 5 && box.maxZ - box.minZ >= 5
                && result.supportedWalk >= 8 && result.activity >= 6 && (equipment || result.cover >= 4);
        if (!strong && result.site == null && !registry.fragmentOverlap(box)) return false;
        Match anchor = registry.connected(survey, evidence);
        if (anchor.ambiguous || (anchor.site != null && result.site != null && anchor.site != result.site)) {
            result.site = null;
            result.part = null;
            result.state = "Ambiguous";
            result.reason = "Construction crosses multiple known sites";
            return true;
        }
        if (anchor.site != null) {
            if (evidence.faces == 0 && !anchor.site.fragmented) return false;
            if (!anchor.site.fragmented && !strong) return false;
            result.site = anchor.site;
            result.part = anchor.part;
            result.state = "Recognized";
            result.reason = "Local construction confirms the existing partial footprint";
            if (result.supportedWalk > 0) {
                if (result.supportedWalk >= 4 && evidence.faces == 0 && anchor.part.construction != null
                        && anchor.overlap == anchor.part.construction.cardinality()
                        && registry.completeFragment(anchor.site, anchor.part, box, result.clock,
                        evidence.manual, evidence.inferred, result.uses)) {
                    result.confirmed = true;
                    result.reason = "Complete construction confirmed under the existing site ID";
                    return true;
                }
                registry.reobserve(anchor.site, anchor.part, result.clock, anchor.part.manual, anchor.part.inferred, anchor.part.uses);
                if (survey.extend(registry, anchor.site, anchor.part, evidence, result.clock, result.uses))
                    result.reason = "Connected construction added under the existing site ID";
            }
            return true;
        }
        if (result.site != null || registry.fragmentOverlap(box)) {
            if (result.site == null || result.site.fragmented) {
                result.state = result.site == null ? "Candidate" : "Recognized";
                result.reason = "Known footprint nearby. Awaiting shared construction.";
                return true;
            }
            return false;
        }
        if (!strong || evidence.faces == 0) return false;
        result.partialQualified = true;
        result.state = "Candidate";
        if (latest == null || !latest.partialQualified || latest.route != result.route || tick - latest.tick < 50
                || tick - latest.tick > INTERVAL * 2 || latest.evidence.bounds.overlap(box) * 2
                < Math.min(latest.evidence.bounds.volume(), box.volume())) {
            result.reason = survey.recenter(evidence) ? "Partial footprint. Sampling closer to the clipped edge."
                    : "Strong partial construction. Awaiting repeat observation.";
            return true;
        }
        Part fragment = survey.fragment(evidence, box, result.clock, result.uses);
        result.site = registry.promoteFragment(fragment);
        if (result.site != null) {
            result.part = fragment;
            result.state = "Recognized";
            result.reason = "Strong construction and activity confirmed. Footprint partial.";
        } else result.reason = promotionRefusal();
        return true;
    }

    private String promotionRefusal() {
        if (!registry.writable()) return "Registry unavailable";
        if (registry.full()) return "Registry capacity reached. Existing IDs retained.";
        return "Observed footprint overlaps registered construction";
    }

    private boolean usedOutside(Bounds known, Evidence evidence) {
        for (Use use : recentUse) {
            if (use != null && (use.type == SiteSurvey.IC2 || use.type == SiteSurvey.GENERIC) && tick - use.when <= USE_MEMORY
                    && !known.contains(use.x, use.y, use.z)
                    && associated(evidence, use)) return true;
        }
        return false;
    }

    private boolean associated(Evidence evidence, Use use) {
        return survey.associatedUtility(evidence, use.x, use.y, use.z, use.type, use.id, use.tile)
                || use.type == SiteSurvey.IC2
                && survey.associatedUtility(evidence, use.x, use.y, use.z, SiteSurvey.GENERIC, use.id, use.tile);
    }

    private void confirmUses(Decision result) {
        for (Use use : recentUse) {
            if (use != null && use.epoch == routeEpoch && tick - use.when <= LINK_TIME
                    && associated(result.evidence, use)) {
                use.site = result.site;
                use.part = result.part;
            }
        }
    }

    private Match relatedPart(Decision result) {
        Match match = new Match();
        Use first = result.firstUse;
        if (first == null || tick - first.when > LINK_TIME) return match;
        Bounds target = result.evidence.bounds;
        for (Use use : recentUse) {
            if (use == null || use.site == null || !use.current() || use.epoch != first.epoch || use.when >= first.when
                    || first.when - use.when > LINK_TIME || first.distance - use.distance < 3
                    || first.distance - use.distance > MAX_ROUTE || !use.site.parts.contains(use.part)) continue;
            Part part = use.part;
            Bounds origin = part.bounds;
            if (!part.observed || origin.horizontalGap(target) > MAX_GAP || origin.overlap(target) != 0
                    || Math.abs(origin.minY - target.minY) > 2 || Math.abs(use.y - first.y) > 2) continue;
            int corroboration = 0;
            for (Use earlier : recentUse) {
                if (earlier != null && earlier.part == part && earlier.current() && earlier.epoch == first.epoch
                        && earlier.when <= use.when && first.when - earlier.when <= LINK_TIME) corroboration++;
            }
            if (corroboration < 2) continue;
            if (match.site != null && match.site != use.site) {
                match.ambiguous = true;
                return match;
            }
            match.site = use.site;
        }
        return match;
    }

    private void publish(Decision decision) {
        latest = decision;
        resultX = survey.focusX;
        resultY = survey.focusY;
        resultZ = survey.focusZ;
        if (decision.part != null) {
            decision.part.session = worldSession;
            decision.part.checkedAt = tick;
            decision.part.coverage = decision.evidence == null && "Terrain unavailable".equals(decision.reason)
                    ? Coverage.UNAVAILABLE : decision.confirmed ? Coverage.COMPLETE : Coverage.PARTIAL;
        }
    }

    private boolean available(World context) {
        return Thread.currentThread() == owner && context != null && context == world && registry != null
                && context.worldProvider.worldType == 0;
    }

    /** Resolve a persisted identity, including when the last confirmed parts are unavailable. */
    @Override public SiteSnapshot resolve(World context, int id) {
        if (!available(context)) return null;
        Site site = registry.byId(id);
        return site == null ? null : describe(site);
    }

    @Override public boolean insertionExterior(World context, int x, int z, int margin) {
        if (!available(context) || !registry.writable() || margin < 0 || margin > MAX_QUERY_RADIUS) return false;
        for (Site site : registry.sites) {
            Bounds b = site.bounds;
            if (x >= b.minX - margin && x <= b.maxX + margin && z >= b.minZ - margin && z <= b.maxZ + margin)
                return false;
        }
        return true;
    }

    /** Up to sixteen recognized sites in ID order. At least one intersecting part must be loaded. */
    @Override public List<SiteSnapshot> nearby(World context, int x, int y, int z, int radius) {
        if (!available(context) || !ProvenanceStore.valid(x, y, z) || radius < 0 || radius > MAX_QUERY_RADIUS)
            return Collections.emptyList();
        Bounds area = new Bounds(x - radius, y - radius, z - radius, x + radius, y + radius, z + radius);
        List<SiteSnapshot> result = new ArrayList<SiteSnapshot>();
        for (Site site : registry.sites) {
            if (site.bounds.overlap(area) == 0) continue;
            for (Part part : site.parts) {
                if (part.bounds.overlap(area) > 0 && loaded(part.bounds)) {
                    result.add(describe(site));
                    break;
                }
            }
            if (result.size() == MAX_QUERY_SITES) break;
        }
        return Collections.unmodifiableList(result);
    }

    @Override public Point locate(World context, int x, int y, int z) {
        if (!available(context) || !ProvenanceStore.valid(x, y, z))
            return new Point(Recognition.UNKNOWN, null, "World or position unavailable");
        Match match = registry.match(null, x, y, z);
        boolean local = latest != null && tick - latest.tick <= INTERVAL * 2 && latest.evidence != null
                && latest.evidence.bounds != null && latest.evidence.bounds.contains(x, y, z);
        if (match.ambiguous || (local && "Ambiguous".equals(latest.state)))
            return new Point(Recognition.AMBIGUOUS, null, "Observation has competing site evidence");
        if (match.site != null) return new Point(Recognition.RECOGNIZED, describe(match.site), "Within a known part");
        if (local && "Candidate".equals(latest.state))
            return new Point(Recognition.CANDIDATE, null, latest.reason);
        return new Point(Recognition.UNKNOWN, null, "No known part at this point");
    }

    private SiteSnapshot describe(Site site) {
        long clock = territory.observationClock(world);
        boolean staleSite = stale(clock, site.lastSeen);
        boolean dormant = clock >= site.lastSeen && staleSite;
        int unavailable = 0, complete = 0;
        List<SiteSnapshot.Part> parts = new ArrayList<SiteSnapshot.Part>(site.parts.size());
        for (Part part : site.parts) {
            Coverage coverage;
            boolean recent = part.session == worldSession && tick - part.checkedAt <= INTERVAL * 2;
            if (!loaded(part.bounds) || (recent && part.coverage == Coverage.UNAVAILABLE)) {
                coverage = Coverage.UNAVAILABLE;
                unavailable++;
            } else if (stale(clock, part.lastSeen)) {
                coverage = Coverage.STALE;
            } else {
                coverage = recent && part.construction == null ? part.coverage : Coverage.PARTIAL;
                if (coverage == Coverage.COMPLETE) complete++;
            }
            parts.add(new SiteSnapshot.Part(part, coverage));
        }
        Coverage overall = unavailable == parts.size() ? Coverage.UNAVAILABLE : staleSite ? Coverage.STALE
                : complete == parts.size() ? Coverage.COMPLETE : Coverage.PARTIAL;
        return new SiteSnapshot(worldSession, world.worldProvider.worldType, site, parts, overall, dormant);
    }

    private boolean loaded(Bounds bounds) {
        for (int x = bounds.minX >> 4; x <= bounds.maxX >> 4; x++) {
            for (int z = bounds.minZ >> 4; z <= bounds.maxZ >> 4; z++) {
                if (!world.blockExists(x << 4, bounds.minY, z << 4)) return false;
            }
        }
        return true;
    }

    private static boolean stale(long current, long confirmed) {
        return current < confirmed || current - confirmed > DORMANT_AFTER;
    }

    /**
     * Query after the recognition tick. One independent geometry computation can use the idle
     * tick's read budget. The same point can reuse that tick's immutable result.
     */
    @Override public ProtectedInterior.Assessment protection(World context, int x, int y, int z) {
        if (!available(context) || !ProvenanceStore.valid(x, y, z))
            return ProtectedInterior.unknown(x, y, z, ProtectedInterior.Reason.UNAVAILABLE);
        if (localProtection != null && localProtection.x == x && localProtection.y == y && localProtection.z == z)
            return localProtection;
        if (!protectionSlot || survey.reads != 0)
            return ProtectedInterior.unknown(x, y, z, ProtectedInterior.Reason.DEFERRED);
        protectionSlot = false;
        localProtection = interior.assess(world, x, y, z);
        return localProtection;
    }

    public Snapshot snapshot(World context, int x, int y, int z) {
        if (Thread.currentThread() != owner || context == null || context != world || registry == null) return null;
        boolean overworld = context.worldProvider.worldType == 0;
        boolean nearResult = Math.abs(x - resultX) <= 3 && Math.abs(y - resultY) <= 2 && Math.abs(z - resultZ) <= 3;
        Decision local = overworld && latest != null && (nearResult || latest.evidence != null
                && latest.evidence.bounds != null && latest.evidence.bounds.contains(x, y, z, 0)) ? latest : null;
        Match atPoint = overworld ? registry.match(null, x, y, z) : new Match();
        Site site = atPoint.site;
        if (atPoint.ambiguous || (local != null && "Ambiguous".equals(local.state))) site = null;
        if (site == null && local != null) site = local.site;
        boolean useActive = false;
        try {
            if (useHook != null) useActive = (Boolean) useHook.invoke(null, World.class.getClassLoader());
        } catch (ReflectiveOperationException unavailable) {
            useHook = null;
        }
        boolean pending = overworld && survey.active && survey.near(x, y, z, 3, 2);
        return new Snapshot(overworld ? registry.status : "OUTSIDE_OVERWORLD", registry.size(), site, local,
                useActive, pending, survey.reads, peakReads, tick, pending ? survey.extent() : null, atPoint.ambiguous,
                Ic2SiteAdapter.get().available());
    }

    private static final class Use {
        final int x, y, z, type, id;
        final TileEntity tile;
        final long when, epoch, distance;
        Site site;
        Part part;

        Use(int x, int y, int z, int type, int id, TileEntity tile, long when, long epoch, long distance) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.type = type;
            this.id = id;
            this.tile = tile;
            this.when = when;
            this.epoch = epoch;
            this.distance = distance;
        }

        boolean current() { return tile == null || !tile.isInvalid(); }
    }

    private static final class Decision {
        final Evidence evidence;
        final int activity, anchorX, anchorY, anchorZ, footY, layers;
        final long clock, tick;
        final Bounds extent;
        final int[] opened = new int[SiteSurvey.UTILITY_TYPES], expired = new int[SiteSurvey.UTILITY_TYPES],
                outside = new int[SiteSurvey.UTILITY_TYPES];
        int walked, supportedWalk, uses, cover;
        String state = "No site", reason;
        Site site;
        Part part;
        Use firstUse;
        int localOpenings;
        boolean confirmed, networkUsed, partialQualified;
        long route;

        Decision(SiteSurvey survey, long tick, Evidence evidence, int activity, long clock) {
            anchorX = survey.x;
            anchorY = survey.y;
            anchorZ = survey.z;
            footY = survey.focusY;
            layers = survey.layer;
            extent = survey.extent();
            this.tick = tick;
            this.evidence = evidence;
            this.activity = activity;
            this.clock = clock;
        }
    }

    public static final class Snapshot {
        public final String registry, state, confidence, reason, boundary, component, assessment, extent, pendingExtent, clipping;
        public final int id, siteCount, placed, inferred, utilities, cover, anchorCover, clipFaces, activity, walked, uses, reads, peakReads;
        public final int anchorX, anchorY, anchorZ, footY, sampledLayers, knownParts;
        public final long observedTick, assessedTick, assessmentAge;
        public final int registryCapacity = SiteRegistry.CAPACITY;
        public final boolean useHook, queued;
        public final UtilitySnapshot workbench, furnace, chest;
        public final UtilitySnapshot ic2, generic;
        public final boolean ic2Available, networkUsed;
        public final int machineTypes, placedMachines, cables, unsupportedIndustrial, connections, clusters, limitedNetworks;
        public final int verified, contextual, unattributed, genericTypes, inventories, supports, localAssociations;
        public final int genericReads, ic2Reads;

        private Snapshot(String registry, int count, Site site, Decision decision, boolean useHook, boolean queued,
                         int reads, int peakReads, long tick, Bounds pendingExtent, boolean ambiguous, boolean ic2Available) {
            this.registry = registry;
            this.useHook = useHook;
            this.queued = queued;
            this.reads = reads;
            this.peakReads = peakReads;
            this.pendingExtent = pendingExtent == null ? "-" : pendingExtent.toString();
            // A cached re-evaluation may belong to a different nearby site.
            if (site != null && decision != null && decision.site != null && decision.site != site) decision = null;
            Evidence evidence = decision == null ? null : decision.evidence;
            Bounds box = site != null ? site.bounds : evidence == null ? null : evidence.bounds;
            siteCount = count;
            id = site == null ? 0 : site.id;
            knownParts = site == null ? 0 : site.parts.size();
            state = ambiguous ? "Ambiguous" : site != null ? "Recognized" : evidence == null ? "Unknown" : decision.state;
            confidence = site != null ? (site.fragmented ? "Observed construction | High confidence"
                    : site.observed ? "Observed construction" : "Inferred. Authorship unknown.")
                    : "Insufficient for recognition";
            reason = ambiguous ? "Point overlaps multiple known parts" : decision == null ? "Awaiting local survey" : decision.reason;
            boundary = box == null ? "-" : box.toString();
            component = evidence == null || evidence.bounds == null ? "-" : evidence.bounds.toString();
            assessment = decision == null ? "Awaiting survey" : evidence == null ? decision.reason
                    : evidence.faces != 0 || site != null && site.fragmented ? "Partial footprint" : "Complete";
            extent = decision == null ? "-" : decision.extent.toString();
            anchorX = decision == null ? 0 : decision.anchorX;
            anchorY = decision == null ? 0 : decision.anchorY;
            anchorZ = decision == null ? 0 : decision.anchorZ;
            footY = decision == null ? 0 : decision.footY;
            sampledLayers = decision == null ? 0 : decision.layers;
            assessedTick = decision == null ? -1 : decision.tick;
            assessmentAge = decision == null ? -1 : tick - decision.tick;
            placed = evidence == null ? -1 : evidence.manual;
            inferred = evidence == null ? -1 : evidence.inferred;
            workbench = new UtilitySnapshot(decision, 1);
            furnace = new UtilitySnapshot(decision, 2);
            chest = new UtilitySnapshot(decision, 3);
            ic2 = new UtilitySnapshot(decision, SiteSurvey.IC2);
            generic = new UtilitySnapshot(decision, SiteSurvey.GENERIC);
            verified = evidence == null ? -1 : evidence.verified;
            contextual = evidence == null ? -1 : evidence.contextual;
            unattributed = evidence == null ? -1 : evidence.unattributed;
            genericTypes = evidence == null ? -1 : evidence.genericTypes;
            inventories = evidence == null ? -1 : evidence.inventories;
            supports = evidence == null ? -1 : evidence.supports;
            localAssociations = evidence == null ? -1 : evidence.localAssociations;
            genericReads = evidence == null ? -1 : evidence.genericReads;
            ic2Reads = evidence == null ? -1 : evidence.ic2Reads;
            this.ic2Available = ic2Available;
            networkUsed = decision != null && decision.networkUsed;
            machineTypes = evidence == null ? -1 : Integer.bitCount(evidence.machineTypes);
            placedMachines = evidence == null ? -1 : evidence.placedMachines;
            cables = evidence == null ? -1 : evidence.cables;
            unsupportedIndustrial = evidence == null ? -1 : evidence.unsupported;
            connections = evidence == null ? -1 : evidence.connections;
            clusters = evidence == null ? -1 : evidence.clusters;
            limitedNetworks = evidence == null ? -1 : evidence.limitedNetworks;
            utilities = evidence == null ? -1 : workbench.associated + furnace.associated + chest.associated + generic.associated;
            cover = evidence == null ? -1 : decision.cover;
            anchorCover = evidence == null ? -1 : evidence.anchorCover;
            clipFaces = evidence == null ? 0 : evidence.faces;
            clipping = SiteSurvey.clipping(clipFaces);
            activity = decision == null ? -1 : decision.activity;
            walked = decision == null ? -1 : decision.walked;
            uses = decision == null ? -1 : decision.uses;
            observedTick = site == null ? -1 : site.lastSeen;
        }
    }

    public static final class UtilitySnapshot {
        public final int found, associated, opened, expired, outside;

        private UtilitySnapshot(Decision decision, int type) {
            Evidence evidence = decision == null ? null : decision.evidence;
            found = evidence == null ? -1 : evidence.found[type];
            associated = evidence == null ? -1 : evidence.associated[type];
            opened = evidence == null ? -1 : decision.opened[type];
            expired = evidence == null ? -1 : decision.expired[type];
            outside = evidence == null ? -1 : decision.outside[type];
        }
    }
}
