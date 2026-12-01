package zed.tekkitoverhaul.exploration.expedition;

import net.minecraft.src.Item;
import net.minecraft.src.ItemStack;
import net.minecraft.src.NBTTagCompound;
import zed.tekkitoverhaul.distillation.DistillateType;
import zed.tekkitoverhaul.distillation.DistillationRegistry;
import zed.tekkitoverhaul.exploration.underwater.AirCompression;

final class ExpeditionMachinery {
    static final int UNITS_PER_MB = 8;
    static final int BUCKET = 1000 * UNITS_PER_MB;
    static final int FUEL_CAPACITY = 16000 * UNITS_PER_MB;
    static final int ENERGY_CAPACITY = 40000;
    private static final int MAX_OUTPUT = 8;

    private final EntityExpeditionBoat boat;
    int fuel, energy, output, burn;
    boolean running, belt, anchored;
    float rpm, pulleyTurns, propellerTurns, propellerStep, rudder;
    int gear;

    ExpeditionMachinery(EntityExpeditionBoat boat) { this.boat = boat; }

    private DeckGrid.Cell installed(DeckModule module) {
        DeckGrid.Cell cell = boat.deck.cells[module.mount];
        return cell != null && cell.module == module ? cell : null;
    }

    boolean linked() {
        return belt && installed(DeckModule.ENGINE) != null && installed(DeckModule.ALTERNATOR) != null
                && installed(DeckModule.BATBOX) != null;
    }

    void tick(float throttle, float steering) {
        DeckGrid.Cell engine = installed(DeckModule.ENGINE);
        DeckGrid.Cell battery = installed(DeckModule.BATBOX);
        DeckGrid.Cell compressor = installed(DeckModule.COMPRESSOR);
        DeckGrid.Cell machine = installed(DeckModule.IC2);
        if (engine != null) transferBuckets(engine);
        int requested = throttle > .01F ? 1 : throttle < -.01F ? -1 : 0;
        int base = requested == 0 ? 2 : UNITS_PER_MB;
        if (engine == null || fuel < base) running = false;
        gear = running ? requested : 0;
        if (gear != 0) anchored = false;
        output = burn = 0;
        if (running) {
            boolean load = linked() && energy < ENERGY_CAPACITY;
            float target = gear != 0 || load ? 1F : .38F;
            rpm += Math.max(-.1F, Math.min(.1F, target - rpm));
            if (load) {
                // One eighth of a mB per accepted EU, in addition to the engine's base draw.
                output = Math.min(Math.min(ENERGY_CAPACITY - energy, fuel - base), (int) (MAX_OUTPUT * rpm + .0001F));
            }
            burn = base + output;
            fuel -= burn;
            energy += output;
            pulleyTurns = (pulleyTurns + rpm * .23F) % 1F;
        } else {
            rpm = 0;
        }
        rudder += (steering * 24F - rudder) * .3F;
        propellerStep = gear * rpm * .26F;
        propellerTurns = (propellerTurns + propellerStep) % 1F;
        if (battery == null) {
            if (machine != null) {
                machine.machine.active = false;
                machine.machine.updateScreenState(0);
            }
            return;
        }
        // IC2's own adapter enforces transfer limits and accounts for exact accepted charge.
        energy -= ElectricCharging.charge(battery.inventory.getStackInSlot(0), Math.min(32, energy));
        if (compressor != null) {
            ItemStack tank = compressor.inventory.getStackInSlot(0);
            if (AirCompression.canCharge(tank, energy, boat.compressorIntake())) energy -= AirCompression.charge(tank);
        }
        if (machine != null) {
            energy = machine.machine.update(energy, boat.worldObj);
            machine.machine.updateScreenState(energy);
        }
    }

    private void transferBuckets(DeckGrid.Cell engine) {
        ItemStack input = engine.inventory.getStackInSlot(0);
        if (input == null || engine.inventory.getStackInSlot(1) != null) return;
        ItemStack result;
        if (DeckModule.isDiesel(input) && FUEL_CAPACITY - fuel >= BUCKET) {
            result = new ItemStack(Item.bucketEmpty);
            fuel += BUCKET;
        } else if (DeckModule.emptyBucket(input) && !running && fuel >= BUCKET) {
            Item bucket = DistillationRegistry.bucketFor(DistillateType.DIESEL.id);
            if (bucket == null) return;
            result = new ItemStack(bucket);
            fuel -= BUCKET;
        } else return;
        engine.inventory.setInventorySlotContents(0, null);
        engine.inventory.setInventorySlotContents(1, result);
    }

    void read(NBTTagCompound tag) {
        fuel = installed(DeckModule.ENGINE) == null ? 0 : bounded(DeckGrid.integer(tag, "FuelEighths", 0), FUEL_CAPACITY);
        energy = installed(DeckModule.BATBOX) == null ? 0 : bounded(DeckGrid.integer(tag, "StoredEU", 0), ENERGY_CAPACITY);
        running = fuel >= 2 && DeckGrid.flag(tag, "EngineRunning");
        belt = installed(DeckModule.ENGINE) != null && installed(DeckModule.ALTERNATOR) != null && DeckGrid.flag(tag, "DriveBelt");
        anchored = DeckGrid.flag(tag, "Anchored");
    }

    void write(NBTTagCompound tag) {
        tag.setInteger("FuelEighths", fuel);
        tag.setInteger("StoredEU", energy);
        tag.setBoolean("EngineRunning", running);
        tag.setBoolean("DriveBelt", belt);
        tag.setBoolean("Anchored", anchored);
    }

    private static int bounded(int value, int max) { return Math.max(0, Math.min(max, value)); }
}
