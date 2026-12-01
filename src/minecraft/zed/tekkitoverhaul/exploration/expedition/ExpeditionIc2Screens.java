package zed.tekkitoverhaul.exploration.expedition;

import java.lang.reflect.Field;
import java.util.List;
import net.minecraft.src.Container;
import net.minecraft.src.EntityPlayer;
import net.minecraft.src.GuiButton;
import net.minecraft.src.GuiContainer;
import net.minecraft.src.GuiScreen;
import net.minecraft.src.ModLoader;

/** Reuses the actual IC2 1.97 screens over the guarded ship inventory. */
public final class ExpeditionIc2Screens {
    private static GuiContainer batteryScreen;
    private static Field controls;
    private static Field storedEU;
    private static Object batteryDisplay;

    private ExpeditionIc2Screens() {}

    static void open(EntityExpeditionBoat boat, EntityPlayer player, int index, DeckGrid.Cell cell) {
        try {
            Object tile;
            if (cell.module == DeckModule.BATBOX) {
                tile = Class.forName("ic2.common.TileEntityElectricBatBox").newInstance();
                storedEU = tile.getClass().getField("energy");
                if (controls == null) controls = buttonList();
                storedEU.setInt(tile, boat.machinery.energy);
            } else {
                cell.machine.updateScreenState(boat.machinery.energy);
                tile = cell.machine.inventory;
            }
            Class<?> type = tile.getClass();
            Container stock = (Container) type.getMethod("getGuiContainer", EntityPlayer.class).invoke(tile, player);
            String name = (String) type.getMethod("getGuiClassName", EntityPlayer.class).invoke(tile, player);
            Class<?> view = Class.forName("ic2.platform." + name);
            GuiContainer screen = (GuiContainer) view.getConstructor(stock.getClass()).newInstance(stock);
            // The screen retains its original IC2 container for drawing. Its player clicks go through the ship guard.
            screen.inventorySlots = new ContainerExpeditionModule(player, boat, index, cell, stock);
            ModLoader.openGUI(player, screen);
            if (cell.module == DeckModule.BATBOX) {
                batteryDisplay = tile;
                batteryScreen = screen;
                disableRedstone();
            }
        } catch (ReflectiveOperationException failure) {
            ModLoader.getLogger().warning("[ZTO] Cannot open the pinned IC2 screen: " + failure);
            player.addChatMessage("The onboard IC2 screen is unavailable.");
        }
    }

    public static void tick(GuiScreen screen) {
        if (batteryScreen == null) return;
        if (screen != batteryScreen) {
            batteryScreen = null;
            batteryDisplay = null;
            return;
        }
        ContainerExpeditionModule panel = (ContainerExpeditionModule) batteryScreen.inventorySlots;
        try {
            storedEU.setInt(batteryDisplay, panel.boatEnergy());
            disableRedstone();
        } catch (IllegalAccessException failure) {
            throw new IllegalStateException("Cannot refresh the native IC2 BatBox screen", failure);
        }
    }

    private static void disableRedstone() throws IllegalAccessException {
        for (Object control : (List<?>) controls.get(batteryScreen)) {
            if (!(control instanceof GuiButton)) continue;
            GuiButton button = (GuiButton) control;
            if (button.id == 0) {
                button.enabled = false;
                button.drawButton = false;
            }
        }
    }

    private static Field buttonList() throws NoSuchFieldException {
        for (Field field : GuiScreen.class.getDeclaredFields()) {
            if (field.getType() != List.class) continue;
            field.setAccessible(true);
            return field;
        }
        throw new NoSuchFieldException("Legacy GuiScreen control list");
    }
}
