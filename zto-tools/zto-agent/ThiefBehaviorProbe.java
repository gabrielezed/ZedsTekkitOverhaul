import cpw.mods.fml.client.FMLClientHandler;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Loader;
import java.io.File;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.client.Minecraft;
import zed.tekkitoverhaul.agent.ZTOAgent;
import zed.tekkitoverhaul.survival.tactical.EntityThief;
import zed.tekkitoverhaul.survival.tactical.ThiefTrail;

/** Real inventory, navigating entities and save files in the pinned client, with audio muted. */
public final class ThiefBehaviorProbe {
    public static void main(String[] args) {
        try {
            run(new File(args[0]));
        } catch (Throwable failure) {
            failure.printStackTrace();
            System.exit(1);
        }
        System.exit(0); // Anvil's native IO thread lives as long as the Java process.
    }

    private static void run(File root) throws Exception {
        Method register = aao.class.getDeclaredMethod("a", Class.class, String.class, int.class);
        register.setAccessible(true);
        register.invoke(null, EntityThief.class, "ZTO.Thief", 210);
        Method fight = EntityThief.class.getDeclaredMethod("fight", double.class, boolean.class);
        fight.setAccessible(true);
        SilentWorld world = new SilentWorld(root, "thief");
        FMLCommonHandler.instance().beginLoading(FMLClientHandler.instance());
        Field registeredMods = Loader.class.getDeclaredField("mods");
        registeredMods.setAccessible(true);
        registeredMods.set(Loader.instance(), Collections.emptyList());
        ProbePlayer player = new ProbePlayer(world);
        EntityThief interrupted = atContact(world, player);
        aan source = new aan(35, 3, 14);
        ady payload = new ady();
        ady capacitor = new ady();
        capacitor.a("Energy", 7654321);
        payload.a("Fixture", capacitor);
        source.d = payload;
        player.ap.a[20] = source;
        reach(fight, interrupted, 35);
        check(interrupted.theftPose(0.5F) > 0 && source.a == 3, "readable windup precedes transfer");
        check(interrupted.a(md.a(player), 2), "player can hit during windup");
        reach(fight, interrupted, 51);
        check(source.a == 3 && !interrupted.carryingLoot() && interrupted.theftPose(0) == 0, "interruption keeps inventory");

        EntityThief thief = atContact(world, player);
        reach(fight, thief, 35);
        reach(fight, thief, 50);
        check(source.a == 3 && !thief.carryingLoot(), "last windup tick keeps inventory");
        reach(fight, thief, 51);
        check(source.a == 2 && thief.carryingLoot() && thief.theftPose(0) == 1, "one item changes custody at contact");
        check(world.sounds.contains("random.pop") && player.lastMessage.contains("stole"), "ordinary theft cue");
        check(world.a(thief), "spawn the acting Thief");
        uh lastSeen = ThiefTrail.inspect(world, player);
        check(lastSeen != null && lastSeen.a == (int) thief.o && lastSeen.c == (int) thief.q
                && player.lastMessage.contains("last seen") && world.b(fq.class) == 0,
                "compass directs the trail to the live carrier's saved position without releasing loot");

        double startX = thief.o, startZ = thief.q;
        for (int z : new int[] {285, 288, 291}) {
            for (int y = 4; y <= 7; y++) world.g(305, y, z, 17);
            world.g(304, 4, z, 3);
            world.g(304, 4, z + 1, 3);
        }
        int beforeChase = player.bb();
        for (int tick = 0; tick < 270; tick++) {
            double dx = thief.o - player.o, dz = thief.q - player.q;
            double distance = Math.sqrt(dx * dx + dz * dz);
            if (distance > 12) player.c(player.o + dx * 0.24 / distance, 4, player.q + dz * 0.24 / distance, 0, 0);
            world.n();
        }
        double travelled = Math.hypot(thief.o - startX, thief.q - startZ);
        check(travelled >= 32 && thief.carryingLoot() && player.bb() == beforeChase,
                "native navigation sustains the chase across chunks: " + travelled);
        player.c(600, 4, 288, 0, 0);
        world.n();
        check(thief.carryingLoot(), "distance despawn leaves carrier alive");
        uh distant = ThiefTrail.inspect(world, player);
        check(distant != null && Math.abs(distant.a - thief.o) <= 8 && Math.abs(distant.c - thief.q) <= 8
                && world.b(fq.class) == 0, "distant compass reading returns the stored vicinity without releasing loot");
        player.c(thief.o - 2, 4, thief.q, 0, 0);
        world.a(true, null);
        ce.a.a();
        agp.a();

        SilentWorld reopened = new SilentWorld(root, "thief");
        ProbePlayer returned = new ProbePlayer(reopened);
        returned.e(reopened.B().h());
        EntityThief restored = null;
        for (Object candidate : reopened.b)
            if (candidate instanceof EntityThief) restored = (EntityThief) candidate;
        check(restored != null && returned.ap.a[20].a == 2, "native Anvil reload restores entity and debited inventory");
        reopened.n();
        check(restored.carryingLoot(), "restored entity owns the saved cargo");
        check(restored.a(md.a(returned), 20), "player can kill the reloaded carrier");
        restored.A();
        check(reopened.b(fq.class) == 1, "death and removal release exactly one drop");
        fq drop = null;
        for (Object entity : reopened.b) if (entity instanceof fq) drop = (fq) entity;
        check(drop != null && drop.a.a == 1 && drop.a.c == 35 && drop.a.i() == 14
                && drop.a.d.equals(payload), "native drop preserves count, id, metadata and nested NBT");

        SilentWorld hazard = new SilentWorld(root, "thief-cache");
        ProbePlayer survivor = new ProbePlayer(hazard);
        EntityThief hotbar = atContact(hazard, survivor);
        survivor.ap.a[1] = new aan(276, 1, 17);
        survivor.ap.b[0] = new aan(313, 1, 4);
        reach(fight, hotbar, 35);
        reach(fight, hotbar, 51);
        check(survivor.ap.a[1] == null && survivor.ap.b[0] != null && hotbar.carryingLoot()
                && survivor.lastMessage.contains("hotbar") && hazard.sounds.contains("mob.endermen.portal"), "hotbar cue and armor exclusion");
        hotbar.c(310.5, 120, 288.5, 0, 0);
        hotbar.A(); // Simulate forced removal with no safe surface near the carrier.
        check(hazard.b(fq.class) == 0, "unsafe removal retains a cache");
        hazard.a(true, null);
        ce.a.a();
        agp.a();
        SilentWorld cached = new SilentWorld(root, "thief-cache");
        ProbePlayer recovering = new ProbePlayer(cached);
        recovering.e(cached.B().h());
        recovering.c(270.5, 4, 288.5, 0, 0);
        uh cache = ThiefTrail.inspect(cached, recovering);
        check(cache != null && cache.a == 288 && cache.c == 288 && cached.b(fq.class) == 0,
                "compass directs the trail to the recovery cache from outside recovery range");
        recovering.c(288.5, 4, 288.5, 0, 0);
        check(ThiefTrail.inspect(cached, recovering) == null && ThiefTrail.inspect(cached, recovering) == null,
                "the trail clears when the cache is recovered");
        check(cached.b(fq.class) == 1, "cache survives save and can be recovered exactly once");
        System.out.printf("PASS Thief theft, interruption, hotbar cue, Anvil reload and one-shot recovery; chased %.1f blocks%n", travelled);
        inspectSplitSaves(root, fight, payload);
    }

    private static void inspectSplitSaves(File root, Method fight, ady payload) throws Exception {
        SilentWorld initial = new SilentWorld(root, "thief-split");
        ProbePlayer victim = new ProbePlayer(initial);
        EntityThief carrier = atContact(initial, victim);
        aan original = new aan(35, 3, 14);
        original.d = payload;
        victim.ap.a[20] = original;
        ady playerBeforeTheft = new ady();
        victim.d(playerBeforeTheft);
        reach(fight, carrier, 35);
        reach(fight, carrier, 51);
        check(original.a == 2 && carrier.carryingLoot(), "mixed-save fixture commits a real one-item theft");
        ady playerAfterTheft = new ady();
        victim.d(playerAfterTheft);
        // The newer carrier and map save must confer no custody on a player snapshot without the debit.
        check(initial.a(carrier), "split fixture spawns the carrier");
        initial.z.a();
        initial.z().a(true, null);
        ce.a.a();
        agp.a();

        SilentWorld mapOnly = new SilentWorld(root, "thief-split");
        ProbePlayer staleInventory = new ProbePlayer(mapOnly);
        staleInventory.e(playerBeforeTheft);
        EntityThief orphan = null;
        for (Object candidate : mapOnly.b)
            if (candidate instanceof EntityThief) orphan = (EntityThief) candidate;
        check(orphan != null && orphan.a(md.a(staleInventory), 20), "newer carrier is loaded and can die");
        orphan.A();
        ThiefTrail.inspect(mapOnly, staleInventory);
        long recovered = matchingDrops(mapOnly, payload);
        check(staleInventory.ap.a[20].a == 3 && recovered == 0
                && ThiefTrail.inspect(mapOnly, staleInventory) == null, "pre-debit inventory cannot redeem a newer carrier");
        System.out.printf("F11 interrupted save, newer carrier/map: original=3 inventory=%d tagged drops=%d total=%d%n",
                staleInventory.ap.a[20].a, recovered, staleInventory.ap.a[20].a + recovered);

        SilentWorld playerOnly = new SilentWorld(root, "thief-player-only");
        ProbePlayer debitedInventory = new ProbePlayer(playerOnly);
        debitedInventory.e((ady) playerAfterTheft.b());
        ThiefTrail.inspect(playerOnly, debitedInventory);
        recovered = matchingDrops(playerOnly, payload);
        check(debitedInventory.ap.a[20].a == 2 && recovered == 1
                && ThiefTrail.inspect(playerOnly, debitedInventory) == null, "debited player redeems once without the map or carrier");
        System.out.printf("F11 interrupted save, newer player: original=3 inventory=%d tagged drops=%d total=%d%n",
                debitedInventory.ap.a[20].a, recovered, debitedInventory.ap.a[20].a + recovered);

        SilentWorld release = new SilentWorld(root, "thief-chunk-only");
        ProbePlayer defender = new ProbePlayer(release);
        EntityThief doomed = atContact(release, defender);
        aan second = new aan(35, 3, 14);
        second.d = payload;
        defender.ap.a[20] = second;
        reach(fight, doomed, 35);
        reach(fight, doomed, 51);
        release.a(true, null); // Save debited player and receipt, then advance only the release chunk.
        ce.a.a();
        agp.a();
        check(doomed.a(md.a(defender), 20), "mixed-save drop fixture defeats the carrier");
        doomed.A();
        check(matchingDrops(release, payload) == 1, "the native release has a single exact item before save");
        release.a(release.w() + 1); // Native chunk saves use a different world tick after the previous full save.
        release.z().a(true, null);
        ce.a.a();
        agp.a();

        SilentWorld chunkOnly = new SilentWorld(root, "thief-chunk-only");
        ProbePlayer afterDrop = new ProbePlayer(chunkOnly);
        afterDrop.e(chunkOnly.B().h());
        check(matchingDrops(chunkOnly, payload) == 1, "the native chunk restores the released item");
        ThiefTrail.inspect(chunkOnly, afterDrop);
        recovered = matchingDrops(chunkOnly, payload);
        check(recovered == 1 && ThiefTrail.inspect(chunkOnly, afterDrop) == null,
                "a native drop bearing the persisted claim token prevents a second release");
        System.out.printf("F11 interrupted save, newer drop: original=3 inventory=%d tagged drops=%d total=%d%n",
                afterDrop.ap.a[20].a, recovered, afterDrop.ap.a[20].a + recovered);
        fq recoveredItem = null;
        for (Object entity : chunkOnly.b) if (entity instanceof fq) recoveredItem = (fq) entity;
        check(recoveredItem != null, "tagged release entity still exists");
        recoveredItem.b = 0;
        recoveredItem.a(afterDrop);
        check(afterDrop.ap.a[20].a == 3 && recoveredItem.G && ThiefTrail.inspect(chunkOnly, afterDrop) == null,
                "ordinary pickup redeems exactly one stack item");
        chunkOnly.a(chunkOnly.w() + 1);
        chunkOnly.a(true, null);
        ce.a.a();
        agp.a();
        SilentWorld redeemed = new SilentWorld(root, "thief-chunk-only");
        ProbePlayer afterPickup = new ProbePlayer(redeemed);
        afterPickup.e(redeemed.B().h());
        check(afterPickup.ap.a[20].a == 3 && matchingDrops(redeemed, payload) == 0
                && ThiefTrail.inspect(redeemed, afterPickup) == null, "saved redemption cannot replay after reopen");

        SilentWorld death = new SilentWorld(root, "thief-respawn") {
            @Override public void a(yw replacement) {
                super.a(replacement);
                throw new Respawned(); // Stop after native insertion, before client input and rendering.
            }
        };
        Minecraft game = new Minecraft(null, null, null, 320, 240, false) {
            @Override public void a(ja failure) { throw new AssertionError(failure); }
        };
        game.f = death;
        game.c = new aes(game) {
            @Override public yw b(xd world) { return new vq(game, world, new fc("ThiefProbe", "0"), 0); }
        };
        game.h = (vq) game.c.b(death);
        game.h.e(playerAfterTheft);
        check(death.a((nn) game.h), "insert the old player before native respawn");
        check(ZTOAgent.thiefRespawnActive(ThiefBehaviorProbe.class.getClassLoader()), "pinned native respawn patch installed");
        yw previous = game.h;
        try {
            game.a(true, 0, false);
            throw new AssertionError("native respawn did not insert the replacement");
        } catch (Respawned expected) {
            check(game.h != previous && game.h.ap.a[20] == null, "native respawn does not copy the debited inventory");
        }
        game.h.c(288.5, 4, 288.5, 0, 0);
        death.a(true, null);
        ce.a.a();
        agp.a();
        SilentWorld respawned = new SilentWorld(root, "thief-respawn");
        ProbePlayer afterRespawn = new ProbePlayer(respawned);
        afterRespawn.e(respawned.B().h());
        ThiefTrail.inspect(respawned, afterRespawn);
        check(matchingDrops(respawned, payload) == 1 && ThiefTrail.inspect(respawned, afterRespawn) == null,
                "replacement player saves and redeems the copied receipt exactly once");
        verifyHistoricalClaim(root, payload);
        System.out.println("PASS Thief native pickup, saved redemption, native respawn and historical map custody");
    }

    private static void verifyHistoricalClaim(File root, ady payload) throws Exception {
        SilentWorld old = new SilentWorld(root, "thief-v1");
        String key = "zto_thief_trail";
        ady data = new ady();
        data.a("Version", 1);
        data.a("Token", "d472c96e-8927-40d1-ae64-b89cbd8f007c");
        data.a("Victim", "ThiefProbe");
        data.a("X", 288);
        data.a("Y", 4);
        data.a("Z", 288);
        data.a("Cached", true);
        aan item = new aan(35, 1, 14);
        item.d = payload;
        data.a("Loot", item.b(new ady()));
        ThiefTrail historical = new ThiefTrail(key);
        zk.class.getMethod("a", ady.class).invoke(historical, data);
        old.a(key, historical);
        ((zk) historical).a();
        old.z.a();
        SilentWorld restored = new SilentWorld(root, "thief-v1");
        ProbePlayer player = new ProbePlayer(restored);
        player.c(288.5, 4, 288.5, 0, 0);
        check(ThiefTrail.inspect(restored, player) == null && matchingDrops(restored, payload) == 1
                && ThiefTrail.inspect(restored, player) == null, "historical map custody still redeems once without a receipt");
    }

    private static long matchingDrops(SilentWorld world, ady payload) {
        int count = 0;
        for (Object entity : world.b) {
            if (!(entity instanceof fq)) continue;
            aan stack = ((fq) entity).a;
            if (stack.c == 35 && stack.i() == 14 && payload.equals(stack.d)) count += stack.a;
        }
        return count;
    }

    private static EntityThief atContact(SilentWorld world, ProbePlayer player) {
        EntityThief thief = new EntityThief(world);
        thief.c(290.0, 4, 288.5, 0, 0);
        player.c(288.5, 4, 288.5, 0, 0);
        thief.z = player.z = true;
        thief.engageEncounterPlayer(player);
        return thief;
    }

    private static void reach(Method fight, EntityThief thief, int tick) throws Exception {
        thief.V = tick;
        fight.invoke(thief, 5.0, true);
    }

    private static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }

    private static final class Respawned extends RuntimeException {}

    private static class SilentWorld extends xd {
        final List<String> sounds = new ArrayList<>();

        SilentWorld(File root, String name) {
            super(new aia(root, name, false), name, NaturalSpawnProbe.SETTINGS);
            q = 2;
            for (int x = 13; x <= 32; x++)
                for (int z = 14; z <= 22; z++) d(x, z);
        }

        @Override public void a(nn entity, String sound, float volume, float pitch) { sounds.add(sound); }
        @Override public void a(double x, double y, double z, String sound, float volume, float pitch) {}
    }

    private static final class ProbePlayer extends yw {
        String lastMessage = "";

        @SuppressWarnings("unchecked")
        ProbePlayer(xd world) {
            super(world);
            aA = "ThiefProbe";
            world.d.add(this);
        }

        @Override public void ab() {}
        @Override public void b(String message) { lastMessage = message; }
    }
}
