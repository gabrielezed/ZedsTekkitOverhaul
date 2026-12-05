import java.io.File;
import zed.tekkitoverhaul.assault.SiegeDirector;
import zed.tekkitoverhaul.assault.SiteSiege;
import zed.tekkitoverhaul.lunar.LunarCalendar;
import zed.tekkitoverhaul.settlement.SiteSnapshot;

/** Compares natural and manual admission on the same saved partial factory and exterior. */
public final class ManualPartialSiteSiegeProbe extends PartialSettlementProbe {
    private ManualPartialSiteSiegeProbe(File root) throws Exception { super(root); }

    public static void main(String[] args) {
        try {
            run(new ManualPartialSiteSiegeProbe(new File(args[0])), false);
        } catch (Throwable failure) {
            failure.printStackTrace();
            System.exit(1);
        }
        System.exit(0);
    }

    @SuppressWarnings("unchecked")
    @Override void onFactoryReopened(int id) throws Exception {
        // A deliberately verifiable loaded lane on the south side of the clipped factory.
        for (int x = FAR - 24; x <= FAR + 3; x++) {
            for (int z = AZ + 6; z <= AZ + 28; z++) world.g(x, AY - 1, z, 1);
        }
        save();
        position(FAR - 5, AY, AZ);
        world.d.add(player);
        world.auditChunks = true;
        long time = 6000;
        LunarCalendar calendar = siegeCalendar(86, time, Long.MIN_VALUE);
        SiegeDirector director = siegeDirector(false, calendar);
        director.requestTestSiege(world, player, SiteSiege.Profile.PERIMETER);
        siegeTicks(director, calendar, time, 75);
        SiteSiege.Snapshot active = director.siteSiegeSnapshot(world);
        SiteSnapshot site = settlements.resolve(world, id);
        check(site.perimeterUnresolved && active.site == id && "PARTIAL".equals(active.coverage)
                        && active.inserted > 0 && active.progress > 3 && world.chunkMisses == 0,
                "clipped compound admits a verified local exterior test: " + siegeDetails(active)
                        + " | " + active.requestReason, here());
        assertExterior(active, site);
        director.cancelTestSiege(world);
        siegeTicks(director, calendar, time + 75, 1);
        check(director.siteSiegeSnapshot(world).request == SiegeDirector.DebugState.CANCELLED
                        && settlements.resolve(world, id).id == id,
                "cancel leaves the clipped compound identity intact", here());
        director.bind(null, null);
        System.out.println("PASS clipped mixed factory manual perimeter from a verified exterior lane " + siegeDetails(active));

        open("partial-owner-factory", false);
        prepare(FAR - 5, AZ);
        prepare(FAR - 64, AZ);
        position(FAR - 5, AY, AZ);
        ticks(110);
        world.d.add(player);
        world.auditChunks = true;
        long dusk = siegeDusk(1); // The earlier unloaded control already consumed the first boundary.
        calendar = siegeCalendar(87, dusk - 1, Long.MIN_VALUE);
        director = siegeDirector(true, calendar);
        waitForSiege(director, calendar, dusk);
        active = director.siteSiegeSnapshot(world);
        site = settlements.resolve(world, id);
        check(site.perimeterUnresolved && active.site == id && active.origin == SiteSiege.Origin.NATURAL
                        && active.inserted > 0 && director.snapshot(world).starts == 0 && world.chunkMisses == 0,
                "natural dusk admits the same verified clipped site: " + siegeDetails(active), here());
        assertExterior(active, site);
        System.out.println("PASS clipped mixed factory natural perimeter from the same saved exterior " + siegeDetails(active));
        long deployed = world.w();
        position(FAR - 64, AY, AZ);
        check(site.contains(FAR - 64, AY - 1, AZ), "route crosses a corroborated factory part", here());
        siegeTicks(director, calendar, deployed, 6);
        active = director.siteSiegeSnapshot(world);
        check(active.kind == SiegeDirector.EncounterKind.SITE_SIEGE && active.site == id && world.chunkMisses == 0,
                "same-site activity survives departure from the original part's presence radius: " + siegeDetails(active), here());
        position(FAR - 64, AY, AZ + 30);
        siegeTicks(director, calendar, deployed + 6, 1);
        SiteSiege.Snapshot left = director.siteSiegeSnapshot(world);
        check(left.kind == SiegeDirector.EncounterKind.NONE && "PLAYER_ABSENT".equals(left.outcome)
                        && world.chunkMisses == 0,
                "departing related frontage releases the force: " + siegeDetails(left), here());
        System.out.println("PASS nearby corroborated factory part sustains defender control until departure");
        director.bind(null, null);
    }

    private void assertExterior(SiteSiege.Snapshot active, SiteSnapshot site) {
        String[] start = active.approach.split(" > ")[0].split(",");
        int x = Integer.parseInt(start[0]), z = Integer.parseInt(start[2]);
        boolean outside = x < site.envelope.minX - 2 || x > site.envelope.maxX + 2
                || z < site.envelope.minZ - 2 || z > site.envelope.maxZ + 2;
        check(outside && active.structuralChanges == 0 && active.entranceChanges == 0,
                "insertion remains outside the entire recognized envelope without breaching", here());
    }
}
