package zed.tekkitoverhaul.lunar.client;

import net.minecraft.src.GuiButton;
import net.minecraft.src.GuiScreen;
import net.minecraft.src.MathHelper;
import net.minecraft.src.World;
import org.lwjgl.input.Keyboard;
import zed.tekkitoverhaul.exploration.abyssal.guardian.AquaticDevelopment;
import zed.tekkitoverhaul.exploration.abyssal.guardian.AquaticDevelopment.Species;
import zed.tekkitoverhaul.exploration.abyssal.guardian.WildAquaticEncounters;
import zed.tekkitoverhaul.exploration.abyssal.worldgen.AbyssalWorldgen;
import zed.tekkitoverhaul.exploration.abyssal.worldgen.ObservatorySites;
import zed.tekkitoverhaul.exploration.abyssal.worldgen.TrenchRegion;
import zed.tekkitoverhaul.survival.aerial.EntityMagpie;
import zed.tekkitoverhaul.survival.aerial.ForestWildlife;
import zed.tekkitoverhaul.survival.tactical.BiomeEcology;
import zed.tekkitoverhaul.territory.NaturalSpawnPressure;

final class GuiBiomeEcology extends GuiScreen {
    private final LocalLunarCalendar local;
    private final World world;
    private final GuiScreen parent;
    private BiomeEcology.Profile habitat;
    private NaturalSpawnPressure.Snapshot spawn;
    private String magpie;
    private int refreshTicks;
    private String trench;
    private String observatory;
    private String observatoryDetails, custodianDetails, aquatic;
    private Species species = Species.FANGFISH;
    private boolean fixtureTools;
    private boolean wildDiagnostics;

    GuiBiomeEcology(LocalLunarCalendar local, World world, GuiScreen parent) {
        this.local = local;
        this.world = world;
        this.parent = parent;
    }

    @Override
    public void initGui() {
        if (Boolean.getBoolean("zto.dev")) {
            int buttonWidth = Math.min(105, (width - 24) / 4);
            int left = width / 2 - 2 * buttonWidth - 6;
            controlList.add(new GuiButton(1, left, height - 25, buttonWidth, 20, "Trench"));
            controlList.add(new GuiButton(2, left + buttonWidth + 4, height - 25, buttonWidth, 20, "Observatory"));
            controlList.add(new GuiButton(5, left + 2 * (buttonWidth + 4), height - 25, buttonWidth, 20, "Wild Spawns"));
            controlList.add(new GuiButton(0, left + 3 * (buttonWidth + 4), height - 25, buttonWidth, 20, "Debug Hub"));
        } else {
            controlList.add(new GuiButton(0, width / 2 - 50, height - 25, 100, 20, "Debug Hub"));
        }
        fixtureTools = AquaticDevelopment.disposable(world);
        if (fixtureTools) {
            controlList.add(new GuiButton(3, width / 2 - 111, height - 68, 118, 20, species.label));
            controlList.add(new GuiButton(4, width / 2 + 10, height - 68, 101, 20, "Spawn in fixture"));
        }
        refresh();
    }

    @Override
    public void updateScreen() {
        if (mc.theWorld != world || world.isRemote) mc.displayGuiScreen(null);
        else if (++refreshTicks >= 10) refresh();
    }

    private void refresh() {
        refreshTicks = 0;
        habitat = mc.thePlayer == null ? null : BiomeEcology.sample(world, MathHelper.floor_double(mc.thePlayer.posX),
                MathHelper.floor_double(mc.thePlayer.posZ));
        spawn = local.naturalSpawnSnapshot(world);
        magpie = null;
        if (mc.thePlayer == null) return;
        double nearest = 64;
        for (Object entry : world.getEntitiesWithinAABB(EntityMagpie.class, mc.thePlayer.boundingBox.expand(8, 8, 8))) {
            EntityMagpie bird = (EntityMagpie) entry;
            double distance = bird.getDistanceSqToEntity(mc.thePlayer);
            if (bird.isEntityAlive() && distance < nearest) {
                nearest = distance;
                magpie = bird.ecologyStatus();
            }
        }
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        if (button.id == 0) {
            mc.displayGuiScreen(parent);
        } else if (mc.thePlayer != null && mc.theWorld == world && !world.isRemote) {
            if (button.id == 5) {
                wildDiagnostics = !wildDiagnostics;
                return;
            }
            wildDiagnostics = false;
            int x = MathHelper.floor_double(mc.thePlayer.posX), z = MathHelper.floor_double(mc.thePlayer.posZ);
            if (button.id == 3) {
                species = species.next();
                button.displayString = species.label;
                return;
            }
            if (button.id == 4) {
                aquatic = AquaticDevelopment.spawn(world, mc.thePlayer, species);
                observatory = observatoryDetails = custodianDetails = null;
                trench = null;
                return;
            }
            if (button.id == 2) {
                aquatic = AquaticDevelopment.inspect(world, mc.thePlayer);
                ObservatorySites.Site site = ObservatorySites.nearby(world, x, z);
                observatory = site == null ? ObservatorySites.locate(world, x, z) : site.description(x, z);
                observatoryDetails = site == null ? null : site.status();
                custodianDetails = site == null ? null : "Custodian: " + site.custodian().status();
                trench = null;
                return;
            }
            observatory = null;
            observatoryDetails = custodianDetails = null;
            aquatic = null;
            TrenchRegion region = AbyssalWorldgen.locate(world, x, z);
            trench = region == null ? "No planned Trench in search area"
                    : "Planned Trench: " + region.x + ", " + region.z + "  (" + Math.round(Math.hypot(
                            (double) region.x - x, (double) region.z - z)) + " blocks)";
        }
    }

    @Override
    protected void keyTyped(char character, int key) {
        if (key == Keyboard.KEY_ESCAPE) mc.displayGuiScreen(parent);
        else super.keyTyped(character, key);
    }

    @Override
    public boolean doesGuiPauseGame() { return false; }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTick) {
        drawDefaultBackground();
        drawCenteredString(fontRenderer, "Biome Ecology", width / 2, 8, 0xFFFFFF);
        drawRect(6, 21, width - 6, height - 29, 0xB0121212);
        if (wildDiagnostics) {
            int y = 28;
            for (String row : WildAquaticEncounters.diagnostics(world, mc.thePlayer)) {
                line(row, y);
                y += 12;
            }
            if (mc.thePlayer != null) {
                int x = MathHelper.floor_double(mc.thePlayer.posX), z = MathHelper.floor_double(mc.thePlayer.posZ);
                int depth = MathHelper.floor_double(mc.thePlayer.posY);
                ObservatorySites.Site site = ObservatorySites.nearby(world, x, z);
                if (site != null) {
                    line(site.furnishingStatus(), y + 8);
                    String room = site.furnishedRoom(x, depth, z);
                    if (room != null) line(room, y + 20);
                }
            }
            super.drawScreen(mouseX, mouseY, partialTick);
            return;
        }
        if (habitat == null) line("Biome unavailable", 28);
        else {
            line(habitat.biomeName + " (" + habitat.biomeId + ") | " + habitat.family.label, 28);
            line("Skirmisher / Breacher / Thief / Tank", 44);
            line(habitat.allowsEnderkin() ? habitat.weights() : "Protected habitat", 56);
        }
        if (spawn != null) {
            line(spawn.ecologyEnabled ? spawn.status : "Natural Enderkin disabled in settings", 76);
            line("Pass activity " + (spawn.passActivity < 0 ? "-" : spawn.passActivity)
                    + " | Hostile cap " + (spawn.vanillaCap < 0 ? "-" : spawn.vanillaCap + " -> " + spawn.effectiveCap), 88);
            line("Selected: " + spawn.lastEcologySelection, 108);
            line("Rejected: " + spawn.lastEcologyRejection, 120);
        }
        ForestWildlife wildlife = local.forestWildlife();
        line("Magpies " + wildlife.loaded() + "/" + ForestWildlife.LOADED_CAP + " loaded at last check", 140);
        line(wildlife.status(), 152);
        line(local.aerialSnapshot().preyStatus, 164);
        if (trench != null) line(trench, height - 42);
        int footer = fixtureTools ? height - 75 : height - 32;
        if (aquatic != null) line(aquatic, footer - 10);
        if (custodianDetails != null) line(custodianDetails, footer - 22);
        if (observatoryDetails != null) line(observatoryDetails, footer - 34);
        if (observatory != null) line(observatory, footer - (observatoryDetails == null ? 22 : 46));
        if (magpie != null && height >= 236) line("Nearby magpie: " + magpie, 176);
        super.drawScreen(mouseX, mouseY, partialTick);
    }

    private void line(String text, int y) { drawString(fontRenderer, fontRenderer.trimStringToWidth(text, width - 24), 12, y, 0xDDDDDD); }
}
