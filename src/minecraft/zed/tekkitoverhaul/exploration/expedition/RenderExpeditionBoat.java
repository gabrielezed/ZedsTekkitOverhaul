package zed.tekkitoverhaul.exploration.expedition;

import net.minecraft.src.AxisAlignedBB;
import net.minecraft.src.Block;
import net.minecraft.src.Entity;
import net.minecraft.src.ModLoader;
import net.minecraft.src.ModelChest;
import net.minecraft.src.MovingObjectPosition;
import net.minecraft.src.OpenGlHelper;
import net.minecraft.src.Render;
import net.minecraft.src.RenderBlocks;
import net.minecraft.src.Tessellator;
import org.lwjgl.opengl.GL11;

public final class RenderExpeditionBoat extends Render {
    private static final String COMBUSTION_TEXTURE = "/net/minecraft/src/buildcraft/energy/gui/base_iron.png";
    private static final String IC2_TEXTURE = "/ic2/sprites/block_machine.png";
    private final ModelChest chest = new ModelChest();
    private final RenderBlocks blockFaces = new RenderBlocks();
    private static final int[][] FACES = {
        {0, 1, 5, 4}, {3, 7, 6, 2}, {0, 3, 2, 1}, {4, 5, 6, 7}, {0, 4, 7, 3}, {1, 2, 6, 5}
    };
    private static final float[] SHADE = {.52F, 1F, .8F, .8F, .66F, .66F};

    @Override
    public void doRender(Entity entity, double x, double y, double z, float yaw, float partialTick) {
        EntityExpeditionBoat boat = (EntityExpeditionBoat) entity;
        GL11.glPushMatrix();
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_CURRENT_BIT | GL11.GL_LINE_BIT | GL11.GL_COLOR_BUFFER_BIT);
        int nativeLight = boat.getBrightnessForRender(partialTick);
        try {
            GL11.glTranslated(x, y, z);
            GL11.glRotatef(-boat.pose(partialTick).yaw, 0, 1, 0);
            GL11.glDisable(GL11.GL_LIGHTING);
            bind("/item/boat.png");
            for (AxisAlignedBB hull : EntityExpeditionBoat.HULL) {
                // Reuse the floor planking from the stock boat UV sheet across the structural members.
                light(boat, nativeLight, (hull.minX + hull.maxX) / 2, 0, (hull.minZ + hull.maxZ) / 2);
                drawHullPart(hull);
            }
            bind("/terrain.png");
            drawMounts(boat);
            if (boat.deck.cells[DeckModule.ENGINE.mount] != null) drawUnderwaterDrive(boat, partialTick);
            for (int i = 0; i < DeckGrid.SIZE; i++) {
                DeckGrid.Cell cell = boat.deck.cells[i];
                if (cell == null) continue;
                light(boat, nativeLight, DeckGrid.x(i), DeckGrid.y(i), DeckGrid.z(i));
                if (cell.module != null && cell.module != DeckModule.COMPRESSOR && cell.module != DeckModule.BATBOX
                        && cell.module != DeckModule.IC2) {
                    renderModule(boat, i, cell, partialTick);
                    continue;
                }
                Block block = Block.blocksList[cell.id];
                bind(block.getTextureFile());
                if (cell.module == DeckModule.IC2 || cell.module == DeckModule.BATBOX) {
                    boolean active = cell.machine == null
                            ? boat.machinery.energy == ExpeditionMachinery.ENERGY_CAPACITY : cell.machine.active;
                    drawIc2Block(boat.deck.shape(i), block, cell, active);
                    continue;
                }
                boolean glass = block == Block.glass;
                if (glass) {
                    GL11.glEnable(GL11.GL_BLEND);
                    GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
                }
                draw(boat.deck.shape(i), block, cell.textureMeta(), Block.lightValue[cell.id] > 0);
                if (glass) GL11.glDisable(GL11.GL_BLEND);
            }
            drawSelection(boat);
        } finally {
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, nativeLight & 65535, nativeLight >>> 16);
            GL11.glPopAttrib();
            GL11.glPopMatrix();
        }
    }

    private static void bind(String texture) {
        net.minecraft.src.RenderEngine engine = ModLoader.getMinecraftInstance().renderEngine;
        engine.bindTexture(engine.getTexture(texture));
    }

    static void renderPortable(int part) {
        bind("/terrain.png");
        switch (part) {
            case 0:
                bind("/item/boat.png");
                for (AxisAlignedBB hull : EntityExpeditionBoat.HULL) drawHullPart(hull);
                break;
            case 1: engine(0, 0); break;
            case 2: helm(0); break;
            case 3: alternator(0); break;
            case 4: serviceBelt(0); break;
            default: throw new IllegalArgumentException("Invalid Expedition Boat part " + part);
        }
    }

    private static void light(EntityExpeditionBoat boat, int nativeLight, double x, double y, double z) {
        int level = nativeLight & 65535;
        for (int i = 0; i < DeckGrid.SIZE; i++) {
            DeckGrid.Cell cell = boat.deck.cells[i];
            if (cell == null || cell.module != null || Block.lightValue[cell.id] == 0) continue;
            int distance = (int) (Math.abs(x - DeckGrid.x(i)) + Math.abs(y - DeckGrid.y(i)) + Math.abs(z - DeckGrid.z(i)));
            level = Math.max(level, 16 * (Block.lightValue[cell.id] - 2 * distance));
        }
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, level, nativeLight >>> 16);
    }

    private static void drawMounts(EntityExpeditionBoat boat) {
        for (DeckModule module : DeckModule.values()) {
            if (module.mount < 0 || module == DeckModule.IC2 || boat.deck.cells[module.mount] != null) continue;
            double x = DeckGrid.x(module.mount), z = DeckGrid.z(module.mount);
            Block marker = module == DeckModule.HELM ? Block.planks : Block.blockSteel;
            for (int horizontal : new int[] {-1, 1}) {
                for (int vertical : new int[] {-1, 1}) {
                    double px = x + horizontal * .33, pz = z + vertical * .33;
                    draw(box(px - .06, 0, pz - .06, px + .06, .008, pz + .06), marker, 0, false);
                }
            }
        }
    }

    private static void drawUnderwaterDrive(EntityExpeditionBoat boat, float tick) {
        GL11.glPushMatrix();
        try {
            // Shaft and inboard screw extend under the transom guard.
            Block metal = Block.blockSteel;
            draw(box(-.07, -.42, -4.56, .07, -.31, -3.45), metal, 0, false);
            GL11.glTranslated(0, -.40, -4.42);
            GL11.glPushMatrix();
            GL11.glRotatef((boat.machinery.propellerTurns - (1F - tick) * boat.machinery.propellerStep) * 360F, 0, 0, 1);
            rotor(metal, .23, .07, .026, false);
            GL11.glPopMatrix();
            GL11.glTranslated(0, 0, -.13);
            GL11.glRotatef(boat.machinery.rudder, 0, 1, 0);
            draw(box(-.045, -.29, -.18, .045, .14, .03), metal, 0, false);
        } finally {
            GL11.glPopMatrix();
        }
    }

    private void drawSelection(EntityExpeditionBoat boat) {
        MovingObjectPosition hit = ModLoader.getMinecraftInstance().objectMouseOver;
        if (hit == null || hit.entityHit != boat || hit.subHit < 0 || hit.subHit >= DeckGrid.SIZE) return;
        AxisAlignedBB box = boat.deck.shape(hit.subHit).expand(.003, .003, .003);
        double[][] vertices = vertices(box);
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glLineWidth(2);
        Tessellator mesh = Tessellator.instance;
        mesh.startDrawing(GL11.GL_LINES);
        mesh.setColorOpaque_I(0x252525);
        for (int i = 0; i < 4; i++) {
            line(mesh, vertices[i], vertices[(i + 1) % 4]);
            line(mesh, vertices[i + 4], vertices[(i + 1) % 4 + 4]);
            line(mesh, vertices[i], vertices[i + 4]);
        }
        mesh.draw();
    }

    private void renderModule(EntityExpeditionBoat boat, int index, DeckGrid.Cell cell, float tick) {
        GL11.glPushMatrix();
        try {
            GL11.glTranslated(DeckGrid.x(index), DeckGrid.y(index), DeckGrid.z(index));
            bind("/terrain.png");
            switch (cell.module) {
                case CHEST:
                    bind("/item/chest.png");
                    GL11.glRotatef(-90F * cell.turnsFromSouth(), 0, 1, 0);
                    GL11.glTranslated(-.5, 1, .5);
                    GL11.glScalef(1, -1, -1);
                    float closed = 1F - (cell.previousLid + (cell.lid - cell.previousLid) * tick);
                    chest.chestLid.rotateAngleX = (closed * closed * closed - 1F) * (float) (Math.PI / 2);
                    chest.renderAll();
                    break;
                case HELM:
                    helm(boat.machinery.rudder * 3);
                    break;
                case ENGINE:
                    float turns = boat.machinery.pulleyTurns - (1 - tick) * boat.machinery.rpm * .23F;
                    double vibration = boat.machinery.running ? .009 * Math.sin(2 * Math.PI * turns) * boat.machinery.rpm : 0;
                    engine(turns, vibration);
                    if (boat.machinery.belt) serviceBelt((turns + 1) % 1);
                    break;
                case ALTERNATOR:
                    alternator(boat.machinery.belt
                            ? (boat.machinery.pulleyTurns - (1 - tick) * boat.machinery.rpm * .23F) * .19F / .14F : 0);
                    break;
                default: break;
            }
        } finally {
            GL11.glPopMatrix();
        }
    }

    private static void helm(float angle) {
        draw(box(-.28, 0, -.26, .28, .16, .26), Block.planks, 0, false);
        draw(box(-.095, .16, -.12, .095, .86, .12), Block.wood, 0, false);
        GL11.glTranslated(0, .80, -.17);
        GL11.glRotatef(angle, 0, 0, 1);
        rotor(Block.wood, .28, .04, .074, true);
    }

    private static void engine(float turns, double vibration) {
        draw(box(-.46, 0, -.46, .46, .16, .38), Block.blockSteel, 0, false);
        GL11.glPushMatrix();
        GL11.glTranslated(0, vibration, 0);
        bind(COMBUSTION_TEXTURE);
        drawSurface(box(-.35, .16, -.38, .35, .47, .26), 13D / 64, 12D / 32, 32D / 64, 24D / 32);
        bind("/terrain.png");
        for (int cylinder = -1; cylinder <= 1; cylinder++) {
            double x = cylinder * .23;
            draw(box(x - .09, .47, -.29, x + .09, .66, .19), Block.stone, 0, false);
        }
        draw(box(-.28, .60, -.28, -.16, .82, -.16), Block.blockSteel, 0, false);
        draw(box(-.072, .24, -.73, .072, .39, -.26), Block.stone, 0, false);
        pulley(0, .36, -.43, .19, turns);
        GL11.glPopMatrix();
    }

    private static void alternator(float turns) {
        draw(box(-.34, 0, -.35, .34, .12, .32), Block.blockSteel, 0, false);
        bind(IC2_TEXTURE);
        drawSurface(box(-.28, .12, -.28, .28, .60, .28), 80D / 256, 48D / 256, 95.95 / 256, 63.95 / 256);
        bind("/terrain.png");
        draw(box(-.17, .26, -.32, .17, .48, .31), Block.blockSteel, 0, false);
        pulley(0, .36, -.43, .14, turns);
    }

    private static AxisAlignedBB box(double a, double b, double c, double d, double e, double f) {
        return EntityExpeditionBoat.box(a, b, c, d, e, f);
    }

    private static void pulley(double x, double y, double z, double radius, float turns) {
        GL11.glPushMatrix();
        GL11.glTranslated(x, y, z);
        GL11.glRotatef(turns * 360, 0, 0, 1);
        rotor(Block.blockSteel, radius, .032, .06, true);
        GL11.glPopMatrix();
    }

    private static void rotor(Block texture, double radius, double width, double depth, boolean rim) {
        for (int i = 0; i < 8; i++) {
            GL11.glPushMatrix();
            GL11.glRotatef(i * 45, 0, 0, 1);
            if (i % 2 == 0) draw(box(-width, 0, -depth, width, radius, depth), texture, 0, false);
            if (rim) draw(box(-radius * .4, radius - width, -depth, radius * .4, radius + width, depth), texture, 0, false);
            GL11.glPopMatrix();
        }
    }

    private static void serviceBelt(double phase) {
        for (int direction : new int[] {-1, 1}) {
            double y = .36 + direction * .16;
            draw(box(0, y - .019, -.47, 1, y + .019, -.40), Block.obsidian, 0, false);
            double seam = phase;
            if (direction < 0) seam = 1 - seam;
            draw(box(seam - .015, y - .022, -.476, seam + .015, y + .022, -.398), Block.stone, 0, false);
        }
        // Join both runs around the drive ends so the detached model is the same continuous belt.
        for (double end : new double[] {-.07, 1.07}) {
            draw(box(end - .038, .24, -.47, end + .038, .48, -.40), Block.obsidian, 0, false);
            double outer = end < 0 ? end - .08 : end + .02;
            draw(box(outer, .29, -.47, outer + .06, .43, -.40), Block.obsidian, 0, false);
            double a = Math.min(end, end < 0 ? 0 : 1), b = Math.max(end, end < 0 ? 0 : 1);
            draw(box(a, .20, -.47, b, .26, -.40), Block.obsidian, 0, false);
            draw(box(a, .46, -.47, b, .52, -.40), Block.obsidian, 0, false);
        }
    }

    private static void line(Tessellator mesh, double[] a, double[] b) {
        mesh.addVertex(a[0], a[1], a[2]);
        mesh.addVertex(b[0], b[1], b[2]);
    }

    private static double[][] vertices(AxisAlignedBB b) {
        return new double[][] {
            {b.minX, b.minY, b.minZ}, {b.maxX, b.minY, b.minZ}, {b.maxX, b.maxY, b.minZ}, {b.minX, b.maxY, b.minZ},
            {b.minX, b.minY, b.maxZ}, {b.maxX, b.minY, b.maxZ}, {b.maxX, b.maxY, b.maxZ}, {b.minX, b.maxY, b.maxZ}
        };
    }

    private static void draw(AxisAlignedBB box, Block block, int meta, boolean luminous) {
        double[][] vertices = vertices(box);
        Tessellator mesh = Tessellator.instance;
        mesh.startDrawingQuads();
        if (luminous) mesh.setBrightness(0xF000F0);
        for (int side = 0; side < FACES.length; side++) {
            float shade = SHADE[side];
            mesh.setColorOpaque_F(shade, shade, shade);
            int icon = block.getBlockTextureFromSideAndMetadata(side, meta);
            double u0 = (icon % 16) / 16D;
            double v0 = (icon / 16) / 16D;
            double u1 = u0 + .06245;
            double v1 = v0 + .06245;
            face(mesh, vertices, side, u0, v0, u1, v1);
        }
        mesh.draw();
    }

    private void drawIc2Block(AxisAlignedBB box, Block block, DeckGrid.Cell cell, boolean active) {
        Tessellator mesh = Tessellator.instance;
        mesh.startDrawingQuads();
        emitIc2Faces(box, block, cell, active);
        mesh.draw();
    }

    private void emitIc2Faces(AxisAlignedBB box, Block block, DeckGrid.Cell cell, boolean active) {
        double x = box.minX, y = box.minY, z = box.minZ;
        for (int side = 0; side < 6; side++) {
            float shade = side == 0 ? .5F : side < 4 ? SHADE[side] : .6F;
            Tessellator.instance.setColorOpaque_F(shade, shade, shade);
            // IC2 1.97 places the six operating tiles six atlas rows below the idle tiles.
            int icon = block.getBlockTextureFromSideAndMetadata(cell.textureSide(side), cell.meta) + (active ? 96 : 0);
            switch (side) {
                case 0: blockFaces.renderBottomFace(block, x, y, z, icon); break;
                case 1: blockFaces.renderTopFace(block, x, y, z, icon); break;
                case 2: blockFaces.renderEastFace(block, x, y, z, icon); break;
                case 3: blockFaces.renderWestFace(block, x, y, z, icon); break;
                case 4: blockFaces.renderNorthFace(block, x, y, z, icon); break;
                case 5: blockFaces.renderSouthFace(block, x, y, z, icon); break;
            }
        }
    }

    private static void drawHullPart(AxisAlignedBB box) {
        double[][] vertices = vertices(box);
        Tessellator mesh = Tessellator.instance;
        mesh.startDrawingQuads();
        for (int side = 0; side < FACES.length; side++) {
            int[] face = FACES[side];
            double[] origin = vertices[face[0]], top = vertices[face[1]], right = vertices[face[3]];
            double uLength = axisLength(origin, right), vLength = axisLength(origin, top);
            float shade = SHADE[side];
            mesh.setColorOpaque_F(shade, shade, shade);
            for (double u = 0; u < uLength; u += 1) {
                for (double v = 0; v < vLength; v += 1) {
                    double width = Math.min(1, uLength - u), height = Math.min(1, vLength - v);
                    plankVertex(mesh, origin, right, top, u / uLength, v / vLength, 0, height);
                    plankVertex(mesh, origin, right, top, u / uLength, (v + height) / vLength, 0, 0);
                    plankVertex(mesh, origin, right, top, (u + width) / uLength, (v + height) / vLength, width, 0);
                    plankVertex(mesh, origin, right, top, (u + width) / uLength, v / vLength, width, height);
                }
            }
        }
        mesh.draw();
    }

    private static double axisLength(double[] start, double[] end) {
        return Math.abs(end[0] - start[0]) + Math.abs(end[1] - start[1]) + Math.abs(end[2] - start[2]);
    }

    private static void plankVertex(Tessellator mesh, double[] a, double[] u, double[] v,
                                    double x, double y, double texU, double texV) {
        mesh.addVertexWithUV(a[0] + (u[0] - a[0]) * x + (v[0] - a[0]) * y,
                a[1] + (u[1] - a[1]) * x + (v[1] - a[1]) * y,
                a[2] + (u[2] - a[2]) * x + (v[2] - a[2]) * y,
                (5 + 15.98 * texU) / 64, (12 + 15.98 * texV) / 32);
    }

    private static void drawSurface(AxisAlignedBB box, double u0, double v0, double u1, double v1) {
        double[][] vertices = vertices(box);
        Tessellator mesh = Tessellator.instance;
        mesh.startDrawingQuads();
        for (int side = 0; side < FACES.length; side++) {
            float shade = SHADE[side];
            mesh.setColorOpaque_F(shade, shade, shade);
            face(mesh, vertices, side, u0, v0, u1, v1);
        }
        mesh.draw();
    }

    private static void face(Tessellator mesh, double[][] vertices, int side, double u0, double v0, double u1, double v1) {
        for (int corner = 0; corner < 4; corner++) {
            double[] point = vertices[FACES[side][corner]];
            mesh.addVertexWithUV(point[0], point[1], point[2],
                    corner == 0 || corner == 1 ? u0 : u1, corner == 0 || corner == 3 ? v1 : v0);
        }
    }
}
