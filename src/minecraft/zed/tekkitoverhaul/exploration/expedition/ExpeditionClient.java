package zed.tekkitoverhaul.exploration.expedition;

import net.minecraft.client.Minecraft;
import net.minecraft.src.EntityPlayer;
import net.minecraft.src.EntityPlayerSP;
import net.minecraft.src.ModLoader;
import net.minecraft.src.MovementInput;

final class ExpeditionClient {
    private ExpeditionClient() {}

    static HelmControl.Source takeHelm(EntityExpeditionBoat boat, EntityPlayer player) {
        Minecraft client = ModLoader.getMinecraftInstance();
        if (client == null || player != client.thePlayer || client.thePlayer.movementInput == null) return null;
        if (client.thePlayer.movementInput instanceof HelmInput) {
            ((HelmInput) client.thePlayer.movementInput).leaveHelm();
        }
        HelmInput input = new HelmInput(client, boat);
        client.thePlayer.movementInput = input;
        player.addChatMessage("Helm engaged. Use movement keys to navigate. Sneak to leave the helm.");
        return input;
    }

    static void open(EntityExpeditionBoat boat, EntityPlayer player, int index, DeckGrid.Cell cell) {
        Minecraft client = ModLoader.getMinecraftInstance();
        if (client != null && client.thePlayer == player && boat.canUse(player, index, cell)) {
            boat.releaseHelm();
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
            boat.releaseHelm();
            ModLoader.openGUI(player, new GuiExpeditionModule(player, boat, index, cell));
        }
    }

    private static final class HelmInput extends MovementInput implements HelmControl.Source {
        final Minecraft client;
        final EntityExpeditionBoat boat;
        final EntityPlayerSP player;
        final MovementInput delegate;
        private HelmControl input = HelmControl.NEUTRAL;

        HelmInput(Minecraft client, EntityExpeditionBoat boat) {
            this.client = client;
            this.boat = boat;
            this.player = client.thePlayer;
            this.delegate = client.thePlayer.movementInput;
        }

        boolean attached() {
            return client.thePlayer == player && client.theWorld == boat.worldObj && client.thePlayer.movementInput == this;
        }

        void leaveHelm() { boat.releaseHelm(this); }

        @Override
        public HelmControl sample() {
            if (!attached()) return null;
            return client.currentScreen == null ? input : HelmControl.NEUTRAL;
        }

        @Override
        public void detach() {
            if (player.movementInput == this) {
                player.movementInput = delegate;
            }
        }

        @Override
        public void updatePlayerMoveState() {
            delegate.updatePlayerMoveState();
            if (!attached() || boat.isDead || delegate.sneak) {
                leaveHelm();
                moveForward = delegate.moveForward;
                moveStrafe = delegate.moveStrafe;
                jump = delegate.jump;
                sneak = delegate.sneak;
                return;
            }
            if (input.throttle != delegate.moveForward || input.steering != delegate.moveStrafe) {
                input = new HelmControl(delegate.moveForward, delegate.moveStrafe);
            }
            moveForward = moveStrafe = 0;
            jump = sneak = false;
        }
    }
}
