import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;
import javax.imageio.ImageIO;
import zed.tekkitoverhaul.exploration.abyssal.guardian.GuardianEncounters;
import zed.tekkitoverhaul.exploration.abyssal.guardian.WildAquaticEncounters;
import zed.tekkitoverhaul.exploration.abyssal.worldgen.AbyssalHabitat;
import zed.tekkitoverhaul.exploration.abyssal.worldgen.AbyssalWorldgen;

/** Finds owner waypoints from native provider output and records their actual voxel volumes. */
final class LivingAbyssSurvey {
    private static final int SURVEY = 18;
    private static final int[] COLORS = {0x507766, 0xa76969, 0xc4b398, 0x656877, 0x345d73};
    private static final String[] LABELS = {
        "Abyssal Woodland", "Coral Fields", "Fossil Graveyard", "Deep Vent Fields", "Abyssal Expanse"
    };
    private static final int[][] CAMERAS = {{3, -18}, {-3, 18}, {-17, -3}, {17, 3}, {14, -13}, {-14, 13},
        {5, -26}, {-5, 26}, {-25, -5}, {25, 5}};

    private LivingAbyssSurvey() {}

    static void export(xd world, int x, int z, File previews, File locations) throws Exception {
        long seed = world.v();
        aly nativeProvider = new aly(world, seed, true);
        Map<Long, ack> chunks = new HashMap<>();
        BiFunction<Integer, Integer, ack> provider = (cx, cz) -> chunks.computeIfAbsent(key(cx, cz),
                ignored -> nativeProvider.b(cx, cz));
        int[][] targets = new int[LABELS.length][];
        int[] best = new int[LABELS.length];
        int originX = ((x >> 4) - SURVEY) << 4, originZ = ((z >> 4) - SURVEY) << 4;
        int side = (SURVEY * 2 + 1) * 16;
        BufferedImage map = new BufferedImage(side + 232, side, BufferedImage.TYPE_INT_RGB);
        for (int cz = (z >> 4) - SURVEY; cz <= (z >> 4) + SURVEY; cz++) {
            for (int cx = (x >> 4) - SURVEY; cx <= (x >> 4) + SURVEY; cx++) {
                int wx = (cx << 4) + 8, wz = (cz << 4) + 8;
                AbyssalHabitat habitat = AbyssalHabitat.at(seed, wx, wz);
                int index = habitat.ordinal();
                ack chunk = provider.apply(cx, cz);
                int score = 0;
                int tx = 0, ty = 0, tz = 0, highest = 0;
                for (int v = 0; v < 16; v++) for (int u = 0; u < 16; u++) {
                    int columnX = (cx << 4) + u, columnZ = (cz << 4) + v;
                    int biome = chunk.m()[u + v * 16] & 255;
                    if (!AbyssalWorldgen.isTrench(biome)) {
                        map.setRGB(columnX - originX, columnZ - originZ, biome == 0 ? 0x183644 : 0x474e45);
                        continue;
                    }
                    int color = COLORS[AbyssalHabitat.at(seed, columnX, columnZ).ordinal()];
                    map.setRGB(columnX - originX, columnZ - originZ, color);
                    for (int y = 16; y < 60; y++) {
                        int block = chunk.a(u, y, v);
                        boolean matches;
                        switch (habitat) {
                            case WOODLAND: matches = block == 3053; break;
                            case VENT_FIELDS: matches = block == 3055; break;
                            case CORAL_FIELDS:
                                matches = block == 3035 && chunk.c(u, y, v) == 1;
                                break;
                            case FOSSIL_GRAVEYARD:
                                matches = block == 3034 && chunk.c(u, y, v) == 1;
                                break;
                            default:
                                matches = u >= 3 && u < 13 && v >= 3 && v < 13
                                        && y >= 24 && y <= 53 && overhang(chunk, u, y, v);
                        }
                        if (!matches) continue;
                        score++;
                        tx += (cx << 4) + u;
                        ty += y;
                        tz += (cz << 4) + v;
                        highest = Math.max(highest, y);
                    }
                }
                if (score == 0) continue;
                int penalty = (Math.abs(x - wx) + Math.abs(z - wz)) / 24;
                int rank = Math.min(135, score * (habitat == AbyssalHabitat.WOODLAND ? 1 : 6)) - penalty;
                if (rank > best[index]) {
                    best[index] = rank;
                    targets[index] = new int[] {tx / score, index == 0 ? (ty / score + highest) / 2 : ty / score,
                            tz / score};
                }
            }
            // Retain a small working set and leave the fixture provider in charge of actual saves.
            chunks.clear();
        }

        List<String> itinerary = new ArrayList<>();
        Graphics2D draw = map.createGraphics();
        draw.setColor(new Color(0x182c34));
        draw.fillRect(side, 0, 232, side);
        draw.setColor(new Color(0xd6e1dd));
        draw.drawString("THE LIVING ABYSS", side + 16, 29);
        draw.drawString("Seed " + seed + "    North is up", side + 16, 50);
        draw.drawString("Platform  " + x + ", 65, " + z, side + 16, 70);
        draw.fillOval(x - originX - 4, z - originZ - 4, 8, 8);
        for (int i = 0; i < targets.length; i++) {
            int[] target = targets[i];
            if (target == null) throw new AssertionError("No natural waypoint for " + LABELS[i]);
            int[] approach = approach(provider, target);
            int cx = approach[0] >> 4, cz = approach[2] >> 4;
            for (int dz = -3; dz <= 3; dz++) for (int dx = -3; dx <= 3; dx++) world.d(cx + dx, cz + dz);
            if (!water(world.a(approach[0], approach[1], approach[2]))) {
                throw new AssertionError("Waypoint is obstructed after native population: " + LABELS[i]);
            }
            String line = LABELS[i] + " | swim to " + Arrays.toString(approach) + ", look toward " + Arrays.toString(target);
            itinerary.add(line);
            System.out.println("Living Abyss | " + line);
            draw.setColor(new Color(COLORS[i]));
            draw.fillRect(side + 16, 94 + i * 54, 9, 9);
            draw.setColor(new Color(0xd6e1dd));
            draw.drawString((i + 1) + "  " + LABELS[i], side + 32, 103 + i * 54);
            draw.drawString(Arrays.toString(approach), side + 32, 122 + i * 54);
            draw.fillOval(approach[0] - originX - 5, approach[2] - originZ - 5, 10, 10);
            draw.setColor(new Color(0x172d35));
            draw.drawString(Integer.toString(i + 1), approach[0] - originX + 7, approach[2] - originZ + 4);
            AbyssalSceneSnapshot.write(world::d, new File(previews, AbyssalHabitat.values()[i].name().toLowerCase(
                    java.util.Locale.ROOT) + ".zvox"), approach.clone(), target);
            populateWithNativeAdmissions(world, approach, target);
        }
        draw.dispose();
        ImageIO.write(map, "png", new File(previews, "owner-route.png"));
        Files.write(locations.toPath(), itinerary, StandardCharsets.UTF_8, java.nio.file.StandardOpenOption.APPEND);
        world.a(true, null);
        ce.a.a();
        agp.a();
    }

    private static void populateWithNativeAdmissions(xd world, int[] approach, int[] target) {
        yw diver = NaturalSpawnProbe.join(world);
        // Face toward the landmark and let the same Survival opportunities fill the nearby water.
        float yaw = (float) Math.toDegrees(Math.atan2(approach[0] - target[0], target[2] - approach[2]));
        diver.c(approach[0] + 0.5, approach[1] + 0.2, approach[2] + 0.5, yaw, 0);
        diver.B();
        long time = world.w();
        long aligned = (time / 20 + 1) * 20;
        for (long tick = aligned; tick < aligned + 840; tick += 20) {
            world.a(tick);
            GuardianEncounters.tick(world, diver);
        }
        System.out.println("Owner waypoint wildlife | " + WildAquaticEncounters.diagnostics(world, diver)[0]);
        world.d.remove(diver);
        world.a(time);
    }

    private static boolean overhang(ack chunk, int x, int y, int z) {
        if (!water(chunk.a(x, y, z)) || !water(chunk.a(x, y + 1, z))
                || chunk.a(x, y + 4, z) != 3032 || !water(chunk.a(x, y + 2, z))) return false;
        boolean openX = true, openZ = true;
        for (int step = -3; step <= 3; step++) {
            openX &= water(chunk.a(x + step, y, z)) && water(chunk.a(x + step, y + 1, z));
            openZ &= water(chunk.a(x, y, z + step)) && water(chunk.a(x, y + 1, z + step));
        }
        return openX || openZ;
    }

    private static int[] approach(BiFunction<Integer, Integer, ack> provider, int[] target) {
        int[] best = null;
        int bestScore = Integer.MIN_VALUE;
        for (int[] offset : CAMERAS) for (int altitude = -4; altitude <= 4; altitude += 2) {
            int x = target[0] + offset[0], z = target[2] + offset[1];
            int y = target[1] + altitude;
            if (!water(at(provider, x, y, z)) || !water(at(provider, x, y + 1, z))) continue;
            int obstruction = 0;
            for (int step = 1; step < 10; step++) {
                int bx = x - offset[0] * step / 10, bz = z - offset[1] * step / 10, by = y - altitude * step / 10;
                if (!water(at(provider, bx, by, bz))) obstruction++;
            }
            int score = -10 * obstruction - Math.abs(altitude);
            if (score > bestScore) {
                bestScore = score;
                best = new int[] {x, y, z};
            }
        }
        if (best == null) throw new AssertionError("No underwater approach for " + Arrays.toString(target));
        return best;
    }

    private static int at(BiFunction<Integer, Integer, ack> provider, int x, int y, int z) {
        return provider.apply(x >> 4, z >> 4).a(x & 15, y, z & 15);
    }

    private static boolean water(int id) {
        return id == 8 || id == 9 || id >= 3039 && id <= 3043 || id == 3052 || id == 3054;
    }

    private static long key(int x, int z) { return ((long) x << 32) ^ (z & 0xffffffffL); }
}
