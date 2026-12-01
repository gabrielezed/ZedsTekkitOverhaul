package zed.tekkitoverhaul.exploration.expedition;

import net.minecraft.client.Minecraft;
import net.minecraft.src.EntityPlayer;
import net.minecraft.src.ModLoader;
import net.minecraft.src.MovementInput;

final class ExpeditionClient {
    private static HelmInput helm;

    private ExpeditionClient() {}

    static boolean takeHelm(EntityExpeditionBoat boat, EntityPlayer player) {
        Minecraft client = ModLoader.getMinecraftInstance();
        if (client == null || player != client.thePlayer || client.thePlayer.movementInput == null) return false;
        if (helm != null) helm.boat.releaseHelm();
        helm = new HelmInput(client, boat);
        client.thePlayer.movementInput = helm;
        player.addChatMessage("Helm engaged. Use movement keys to navigate. Sneak to leave the helm.");
        return true;
    }

    static boolean controlling(EntityExpeditionBoat boat, EntityPlayer player) {
        return helm != null && helm.boat == boat && helm.client.thePlayer == player && helm.attached() && !helm.leave;
    }

    static float throttle(EntityExpeditionBoat boat) { return inputActive(boat) ? helm.throttle : 0; }
    static float steering(EntityExpeditionBoat boat) { return inputActive(boat) ? helm.steering : 0; }

    private static boolean inputActive(EntityExpeditionBoat boat) {
        return helm != null && controlling(boat, boat.pilot) && helm.client.currentScreen == null;
    }

    static void release(EntityExpeditionBoat boat) {
        if (helm != null && helm.boat == boat) {
            helm.detach();
            helm = null;
        }
    }

    static void open(EntityExpeditionBoat boat, EntityPlayer player, int index, DeckGrid.Cell cell) {
        Minecraft client = ModLoader.getMinecraftInstance();
        if (client != null && client.thePlayer == player && boat.canUse(player, index, cell)) {
            release(boat);
            if (cell.machine != null || cell.module == DeckModule.BATBOX) {
                ExpeditionIc2Screens.open(boat, player, index, cell);
            } else {
                ModLoader.openGUI(player, new GuiExpeditionModule(player, boat, index, cell));
            }
        }
    }

    static void openBatteryService(EntityExpeditionBoat boat, EntityPlayer player, int index, DeckGrid.Cell cell) {
        Minecraft client = ModLoader.getMinecraftInstance();
        if (client != null && client.thePlayer == player && boat.canUse(player, index, cell)) {
            release(boat);
            ModLoader.openGUI(player, new GuiExpeditionModule(player, boat, index, cell));
        }
    }

    private static final class HelmInput extends MovementInput {
        final Minecraft client;
        final EntityExpeditionBoat boat;
        final EntityPlayer player;
        final MovementInput delegate;
        float throttle, steering;
        boolean leave;

        HelmInput(Minecraft client, EntityExpeditionBoat boat) {
            this.client = client;
            this.boat = boat;
            this.player = client.thePlayer;
            this.delegate = client.thePlayer.movementInput;
        }

        boolean attached() {
            return client.thePlayer == player && client.theWorld == boat.worldObj && client.thePlayer.movementInput == this;
        }

        void detach() {
            if (client.thePlayer == player && client.thePlayer.movementInput == this) {
                client.thePlayer.movementInput = delegate;
            }
        }

        @Override
        public void updatePlayerMoveState() {
            delegate.updatePlayerMoveState();
            if (!attached() || boat.isDead || delegate.sneak) {
                leave = true;
                boat.releaseHelm();
                moveForward = delegate.moveForward;
                moveStrafe = delegate.moveStrafe;
                jump = delegate.jump;
                sneak = delegate.sneak;
                return;
            }
            throttle = delegate.moveForward;
            steering = delegate.moveStrafe;
            moveForward = moveStrafe = 0;
            jump = sneak = false;
        }
    }
}
