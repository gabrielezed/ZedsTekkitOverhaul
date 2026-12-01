package zed.tekkitoverhaul.exploration.expedition;

import java.util.Locale;
import net.minecraft.src.EntityPlayer;
import net.minecraft.src.GuiButton;
import net.minecraft.src.GuiContainer;
import net.minecraft.src.ItemStack;
import net.minecraft.src.Slot;
import org.lwjgl.opengl.GL11;
import zed.tekkitoverhaul.exploration.underwater.AirCompression;

final class GuiExpeditionModule extends GuiContainer {
    private static final int TEXT = 0x404040;
    private static final int FUEL_X = 57, FUEL_Y = 39, FUEL_WIDTH = 111, FUEL_HEIGHT = 7;
    private final EntityPlayer player;
    private final EntityExpeditionBoat boat;
    private final DeckGrid.Cell cell;
    private final ContainerExpeditionModule panel;
    private GuiButton engine, anchor, drain;

    GuiExpeditionModule(EntityPlayer player, EntityExpeditionBoat boat, int index, DeckGrid.Cell cell) {
        super(new ContainerExpeditionModule(player, boat, index, cell));
        this.player = player;
        this.boat = boat;
        this.cell = cell;
        this.panel = (ContainerExpeditionModule) inventorySlots;
        ySize = ContainerExpeditionModule.playerInventoryTop(cell.module) + (cell.module == DeckModule.CHEST ? 81 : 82);
    }

    @Override
    @SuppressWarnings("unchecked")
    public void initGui() {
        super.initGui();
        if (cell.module == DeckModule.ENGINE) {
            engine = button(0, 8, 93, 48);
            anchor = button(1, 59, 93, 58);
            drain = button(2, 120, 93, 48);
        } else if (cell.module == DeckModule.BATBOX) {
            drain = button(3, 8, 63, 160);
        }
        refreshButtons();
    }

    @SuppressWarnings("unchecked")
    private GuiButton button(int id, int x, int y, int width) {
        GuiButton button = new GuiButton(id, guiLeft + x, guiTop + y, width, 20, "");
        controlList.add(button);
        return button;
    }

    @Override
    public void updateScreen() {
        super.updateScreen();
        refreshButtons();
    }

    private void refreshButtons() {
        ExpeditionMachinery m = boat.machinery;
        boolean usable = panel.canInteractWith(player);
        if (engine != null) {
            engine.displayString = m.running ? "Stop" : "Start";
            engine.enabled = usable && (m.running || m.fuel >= 2);
            anchor.displayString = m.anchored ? "Raise" : "Anchor";
            anchor.enabled = usable && (m.anchored || boat.isStationary() && m.gear == 0);
            drain.displayString = "Discard";
            drain.drawButton = m.fuel > 0 && m.fuel < ExpeditionMachinery.BUCKET;
            drain.enabled = usable && !m.running && m.fuel > 0 && m.fuel < ExpeditionMachinery.BUCKET;
        } else if (drain != null) {
            drain.displayString = "Discharge " + m.energy + " EU";
            drain.enabled = usable && !m.running && m.energy > 0;
        }
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        if (!panel.canInteractWith(player) || !button.enabled) return;
        ExpeditionMachinery m = boat.machinery;
        if (button == engine && (m.fuel >= 2 || m.running)) m.running = !m.running;
        if (button == anchor && (m.anchored || boat.isStationary() && m.gear == 0)) m.anchored = !m.anchored;
        if (button == drain && !m.running) {
            if (cell.module == DeckModule.BATBOX) m.energy = 0;
            else if (m.fuel < ExpeditionMachinery.BUCKET) m.fuel = 0;
        }
        refreshButtons();
    }

    @Override
    protected void drawGuiContainerForegroundLayer() {
        ExpeditionMachinery m = boat.machinery;
        if (cell.module == DeckModule.ENGINE) {
            label(cell.module.label, (xSize - fontRenderer.getStringWidth(cell.module.label)) / 2, 6);
        } else {
            label(cell.machine == null ? cell.module.label : cell.machine.kind.name, 8, 6);
        }
        label("Inventory", 8, ContainerExpeditionModule.playerInventoryTop(cell.module) - 10);
        if (cell.module == DeckModule.ENGINE) {
            int captionY = ContainerExpeditionModule.ENGINE_BUCKET_Y - 12;
            bucketLabel("In", ContainerExpeditionModule.ENGINE_INPUT_X, captionY);
            bucketLabel("Out", ContainerExpeditionModule.ENGINE_RETURN_X, captionY);
            label("Diesel", FUEL_X, captionY);
            label(formatFuel(m.fuel) + "/" + formatFuel(ExpeditionMachinery.FUEL_CAPACITY) + " mB", FUEL_X, 28);
            label((m.running ? "Running" : "Stopped") + "   " + (m.gear > 0 ? "Forward" : m.gear < 0 ? "Reverse" : "Neutral"), 8, 50);
            label("RPM " + Math.round(m.rpm * 100) + "%    Output " + m.output + " EU/t", 8, 60);
            label("Endurance " + (m.burn == 0 ? "-" : m.fuel / (20 * m.burn) + " s")
                    + "    " + (m.anchored ? "Anchored" : "Anchor up"), 8, 70);
            label(fuelStatus(), 8, 80);
        } else if (cell.module == DeckModule.BATBOX) {
            label(m.energy + " / 40000 EU", 34, 23);
            label("LV charging slot", 8, 49);
        } else if (cell.module == DeckModule.COMPRESSOR) {
            ItemStack tank = cell.inventory.getStackInSlot(0);
            label(AirCompression.display(tank), 42, 21);
            label("BatBox " + m.energy + " EU", 42, 44);
            label(!boat.compressorIntake() ? "Give the grille open air" : tank == null ? "Insert an Oxygen Tank"
                    : AirCompression.full(tank) ? "Tank full" : m.energy > 0 ? "Charging" : "Supply LV power from the BatBox", 8, 59);
        } else if (cell.machine != null) {
            label(cell.machine.kind.electrolyzer ? "Water" : "Input", 16, 15);
            label(cell.machine.kind.electrolyzer ? "Cells" : "Output", 134, 15);
            label("BatBox " + m.energy + " EU", 47, 21);
            label(cell.machine.status(m.energy), cell.machine.kind.canner ? 42 : 8, 56);
        }
    }

    private void bucketLabel(String text, int x, int y) {
        label(text, x + (16 - fontRenderer.getStringWidth(text)) / 2, y);
    }

    private String fuelStatus() {
        ExpeditionMachinery m = boat.machinery;
        ItemStack input = cell.inventory.getStackInSlot(0);
        if (cell.inventory.getStackInSlot(1) != null) return "Collect the bucket from Out";
        if (DeckModule.emptyBucket(input)) {
            if (m.running) return "Stop the engine to drain Diesel";
            if (m.fuel < ExpeditionMachinery.BUCKET) return "Less than a full Diesel Bucket";
        }
        if (DeckModule.isDiesel(input) && ExpeditionMachinery.FUEL_CAPACITY - m.fuel < ExpeditionMachinery.BUCKET) {
            return "Needs room for 1000 mB";
        }
        if (m.fuel < 2) return "Insert a Diesel Bucket";
        if (!m.running && m.fuel < ExpeditionMachinery.BUCKET) return "Discard clears remaining Diesel";
        if (boat.deck.cells[DeckModule.ALTERNATOR.mount] != null) {
            if (!m.belt) return "Install the Drive Belt";
            if (!m.linked()) return "Install an onboard BatBox";
            if (m.energy == ExpeditionMachinery.ENERGY_CAPACITY) return "BatBox full";
        }
        return "Use empty buckets to drain";
    }

    private void label(String text, int x, int y) {
        fontRenderer.drawString(fontRenderer.trimStringToWidth(text, xSize - x - 7), x, y, TEXT);
    }

    private static String formatFuel(int units) {
        if (units % ExpeditionMachinery.UNITS_PER_MB == 0) return Integer.toString(units / ExpeditionMachinery.UNITS_PER_MB);
        return String.format(Locale.ROOT, "%.3f", (double) units / ExpeditionMachinery.UNITS_PER_MB);
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partialTick, int mouseX, int mouseY) {
        if (cell.module == DeckModule.COMPRESSOR) {
            GL11.glColor4f(1, 1, 1, 1);
            mc.renderEngine.bindTexture(mc.renderEngine.getTexture("/zed/gui/air_compressor.png"));
            drawTexturedModalRect(guiLeft, guiTop, 0, 0, xSize, ySize);
            int fill = AirCompression.gauge(cell.inventory.getStackInSlot(0), 120);
            if (fill > 0) drawTexturedModalRect(guiLeft + 42, guiTop + 33, 0, 176, fill, 6);
            return;
        }
        if (cell.module == DeckModule.CHEST) {
            GL11.glColor4f(1, 1, 1, 1);
            mc.renderEngine.bindTexture(mc.renderEngine.getTexture("/gui/container.png"));
            drawTexturedModalRect(guiLeft, guiTop, 0, 0, xSize, 71);
            drawTexturedModalRect(guiLeft, guiTop + 71, 0, 126, xSize, 96);
            return;
        }
        drawRect(guiLeft, guiTop, guiLeft + xSize, guiTop + ySize, 0xff262626);
        drawRect(guiLeft + 1, guiTop + 1, guiLeft + xSize - 2, guiTop + ySize - 2, 0xffeeeeee);
        drawRect(guiLeft + 3, guiTop + 3, guiLeft + xSize - 3, guiTop + ySize - 3, 0xffc6c6c6);
        for (Object value : panel.inventorySlots) {
            Slot slot = (Slot) value;
            int x = guiLeft + slot.xDisplayPosition, y = guiTop + slot.yDisplayPosition;
            drawRect(x - 1, y - 1, x + 17, y + 17, 0xffeeeeee);
            drawRect(x - 1, y - 1, x + 16, y + 16, 0xff383838);
            drawRect(x, y, x + 16, y + 16, 0xff8b8b8b);
        }
        ExpeditionMachinery m = boat.machinery;
        if (cell.module == DeckModule.ENGINE) dieselGauge(m.fuel);
        if (cell.module == DeckModule.BATBOX) gauge(34, 35, 134, 134 * m.energy / ExpeditionMachinery.ENERGY_CAPACITY, 0xffb54332);
        if (cell.machine != null) gauge(42, 33, 88, cell.machine.progress(88), 0xff6b9953);
    }

    private void dieselGauge(int fuel) {
        int x = guiLeft + FUEL_X, y = guiTop + FUEL_Y;
        drawRect(x, y, x + FUEL_WIDTH, y + FUEL_HEIGHT, 0xffeeeeee);
        drawRect(x, y, x + FUEL_WIDTH - 1, y + FUEL_HEIGHT - 1, 0xff373737);
        drawRect(x + 1, y + 1, x + FUEL_WIDTH - 1, y + FUEL_HEIGHT - 1, 0xff656565);
        int fill = dieselGaugeFill(fuel);
        if (fill > 0) drawRect(x + 1, y + 1, x + 1 + fill, y + FUEL_HEIGHT - 1, 0xffc39531);
    }

    private static int dieselGaugeFill(int fuel) {
        // Keep a visible mark for residual fuel and reserve a full bar for a full tank.
        int width = FUEL_WIDTH - 2;
        if (fuel <= 0) return 0;
        if (fuel >= ExpeditionMachinery.FUEL_CAPACITY) return width;
        return Math.max(1, width * fuel / ExpeditionMachinery.FUEL_CAPACITY);
    }

    private void gauge(int x, int y, int width, int fill, int color) {
        drawRect(guiLeft + x, guiTop + y, guiLeft + x + width, guiTop + y + 6, 0xff393939);
        if (fill > 0) drawRect(guiLeft + x, guiTop + y + 1, guiLeft + x + fill, guiTop + y + 5, color);
    }
}
