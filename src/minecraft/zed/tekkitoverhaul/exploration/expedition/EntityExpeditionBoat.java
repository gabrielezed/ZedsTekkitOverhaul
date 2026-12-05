package zed.tekkitoverhaul.exploration.expedition;

import java.util.List;
import java.util.UUID;
import net.minecraft.src.AxisAlignedBB;
import net.minecraft.src.Block;
import net.minecraft.src.DamageSource;
import net.minecraft.src.Entity;
import net.minecraft.src.EntityPlayer;
import net.minecraft.src.Facing;
import net.minecraft.src.ItemStack;
import net.minecraft.src.Material;
import net.minecraft.src.MathHelper;
import net.minecraft.src.MovingObjectPosition;
import net.minecraft.src.NBTBase;
import net.minecraft.src.NBTTagCompound;
import net.minecraft.src.NBTTagLong;
import net.minecraft.src.Vec3D;
import net.minecraft.src.World;

public final class EntityExpeditionBoat extends Entity {
    static final AxisAlignedBB[] HULL = {
        box(-2.25, -.55, -3.5, 2.25, 0, 3.5),
        box(-1.8, -.45, -4.5, 1.8, .2, -3.5),
        box(-1.8, -.45, 3.5, 1.8, .2, 4),
        box(-1.15, -.35, 4, 1.15, .25, 4.5),
        box(-2.5, -.35, -3.5, -2.25, .28, -.75),
        box(-2.5, -.35, .75, -2.25, .28, 3.5),
        box(2.25, -.35, -3.5, 2.5, .28, -.75),
        box(2.25, -.35, .75, 2.5, .28, 3.5),
        box(-2.5, -.46, -.75, -2.25, -.20, .75),
        box(2.25, -.46, -.75, 2.5, -.20, .75)
    };
    private static final double EPSILON = .00001;
    final DeckGrid deck = new DeckGrid();
    final ExpeditionMachinery machinery = new ExpeditionMachinery(this);
    private UUID identity = UUID.randomUUID();
    private NBTTagCompound unsupportedState;
    private double speed;
    private int soundClock;
    private EntityPlayer pilot;
    private HelmControl.Source helmInput;
    private EntityPlayer passenger;
    boolean transporting;
    private boolean moving;

    public EntityExpeditionBoat(World world) {
        super(world);
        setSize(10.4F, 4.55F);
        if (world != null) ExpeditionGeometry.noteVessel(world);
    }

    @Override
    protected void entityInit() {}

    static AxisAlignedBB box(double x0, double y0, double z0, double x1, double y1, double z1) {
        return AxisAlignedBB.getBoundingBox(x0, y0, z0, x1, y1, z1);
    }

    ShipPose pose() { return new ShipPose(posX, posY, posZ, rotationYaw); }

    ShipPose pose(float tick) {
        return new ShipPose(prevPosX + (posX - prevPosX) * tick, prevPosY + (posY - prevPosY) * tick,
                prevPosZ + (posZ - prevPosZ) * tick,
                prevRotationYaw + ((rotationYaw - prevRotationYaw + 540F) % 360F - 180F) * tick);
    }

    @Override
    public void setPosition(double x, double y, double z) {
        super.setPosition(x, y, z);
        boundingBox.minY = y - .65;
        boundingBox.maxY = y + 3;
    }

    @Override
    public void onUpdate() {
        float descent = fallDistance;
        double verticalSpeed = motionY;
        onEntityUpdate();
        if (worldObj.isRemote || isDead || unsupportedState != null) return;
        // Buoyancy is determined by the hull's water sample, independently of the entity's broad splash bounds.
        fallDistance = descent;
        motionY = verticalSpeed;
        for (DeckGrid.Cell cell : deck.cells) if (cell != null && cell.module == DeckModule.CHEST) cell.tickLid();
        updatePassenger();
        stepMovement(validatedControl());
    }

    private HelmControl validatedControl() {
        if (pilot == null) return HelmControl.NEUTRAL;
        HelmControl request = pilot == passenger ? helmInput.sample() : null;
        if (request != null) return request;
        releaseHelm();
        return HelmControl.NEUTRAL;
    }

    private void stepMovement(HelmControl control) {
        int x = MathHelper.floor_double(posX), y = MathHelper.floor_double(posY - .1), z = MathHelper.floor_double(posZ);
        boolean afloat = worldObj.blockExists(x, y, z) && (surfaceWater(x, y, z) || surfaceWater(x, y + 1, z));
        float throttle = afloat ? control.throttle : 0;
        float steering = afloat ? control.steering : 0;
        machinery.tick(throttle, steering);
        double target = machinery.gear > 0 ? .65 : machinery.gear < 0 ? -.20 : 0;
        double acceleration = target == 0 ? .022 : .035;
        speed += Math.max(-acceleration, Math.min(acceleration, target - speed));
        float turn = Math.abs(speed) < .001 ? 0 : (float) (-steering * Math.min(3.2, Math.abs(speed) * 8) * Math.signum(speed));
        if (machinery.anchored) {
            speed = 0;
            turn = 0;
        }
        ShipPose before = pose(), heading = new ShipPose(0, 0, 0, rotationYaw + turn * .5F);
        moving = advance(-heading.s * speed, 0, heading.c * speed, turn);
        moving = verticalMotion() || moving;
        motionX = posX - before.x;
        motionZ = posZ - before.z;
        if (Math.hypot(motionX, motionZ) < Math.abs(speed) * .5) speed = 0;
        if (!isDead) operatingCues();
    }

    private void operatingCues() {
        if (!machinery.running) {
            soundClock = 0;
            return;
        }
        ShipPose pose = pose();
        if (soundClock-- <= 0) {
            soundClock = 14;
            worldObj.playSoundEffect(pose.worldX(0, -3), posY + .4, pose.worldZ(0, -3),
                    "zto.motorboat.running", .24F + .30F * machinery.rpm, .57F + .28F * machinery.rpm);
        }
        if (ticksExisted % 5 == 0) {
            worldObj.spawnParticle("smoke", pose.worldX(-.22, -3.22), posY + .85, pose.worldZ(-.22, -3.22), 0, .045, 0);
        }
        if (moving && Math.abs(speed) > .12 && ticksExisted % 2 == 0) {
            for (int side : new int[] {-1, 1}) {
                worldObj.spawnParticle("splash", pose.worldX(side * .95, -4.3), posY - .14,
                        pose.worldZ(side * .95, -4.3), -motionX * .3, .02, -motionZ * .3);
            }
        }
    }

    private boolean verticalMotion() {
        int x = MathHelper.floor_double(posX), z = MathHelper.floor_double(posZ);
        int y = MathHelper.floor_double(posY - .1);
        if (!loaded(pose().bounds(box(-2.5, -.55, -4.5, 2.5, 3, 4.5)))) return false;
        if (surfaceWater(x, y + 1, z) || surfaceWater(x, y, z)) {
            double rise = surfaceWater(x, y + 1, z) ? .10 : y + 1.03 - posY;
            motionY = 0;
            fallDistance = 0;
            return advance(0, Math.max(-.10, Math.min(.10, rise)), 0, 0);
        }

        double velocity = Math.max(-1.8, (motionY - .08) * .98);
        double oldY = posY;
        double descent = velocity;
        double waterY = Double.NaN;
        for (int level = y - 1; level >= MathHelper.floor_double(posY + velocity - .55); level--) {
            if (surfaceWater(x, level, z)) {
                waterY = level + 1.03;
                descent = Math.max(velocity, waterY - posY);
                break;
            }
        }
        boolean moved = advance(0, descent, 0, 0);
        double actual = posY - oldY;
        if (!Double.isNaN(waterY) && posY <= waterY + EPSILON) {
            motionY = 0;
            fallDistance = 0;
        } else if (actual > descent + EPSILON) {
            float distance = fallDistance - (float) actual;
            motionY = 0;
            fallDistance = 0;
            land(distance, velocity);
        } else {
            motionY = velocity;
            fallDistance -= (float) actual;
        }
        return moved;
    }

    private boolean surfaceWater(int x, int y, int z) {
        return surfaceWater(worldObj, x, y, z);
    }

    static boolean surfaceWater(World world, int x, int y, int z) {
        return world.getBlockMaterial(x, y, z) == Material.water && world.getBlockMetadata(x, y, z) < 8;
    }

    private void land(float distance, double velocity) {
        if (passenger != null && distance > 3) {
            passenger.attackEntityFrom(DamageSource.fall, (int) Math.ceil(distance - 3));
            passenger.fallDistance = 0;
        }
        if (distance < 5 || velocity > -.65) return;
        releaseHelm();
        setDead();
        worldObj.playSoundEffect(posX, posY, posZ, "random.break", 1F, .75F);
        entityDropItem(new ItemStack(Block.planks, 4, 0), .25F);
        for (int i = 0; i < DeckGrid.SIZE; i++) {
            DeckGrid.Cell cell = deck.cells[i];
            if (cell == null) continue;
            deck.cells[i] = null;
            entityDropItem(cell.drop(), .25F);
            if (cell.inventory == null) continue;
            for (int slot = 0; slot < cell.size(); slot++) {
                ItemStack cargo = cell.inventory.getStackInSlot(cell.slot(slot));
                cell.inventory.setInventorySlotContents(cell.slot(slot), null);
                if (cargo != null) entityDropItem(cargo, .25F);
            }
        }
        if (machinery.belt) entityDropItem(new ItemStack(ExpeditionRegistry.belt), .25F);
    }

    private void updatePassenger() {
        ShipPose pose = pose();
        EntityPlayer previous = passenger;
        passenger = null;
        for (Object value : worldObj.playerEntities) {
            EntityPlayer player = (EntityPlayer) value;
            if (player.isDead || player.ridingEntity != null || player.capabilities.isFlying) continue;
            double foot = player.boundingBox.minY - posY;
            Vec3D local = pose.local(Vec3D.createVector(player.posX, player.boundingBox.minY, player.posZ));
            if (Math.abs(local.xCoord) > 2.4 || Math.abs(local.zCoord) > 4.4 || foot < -.06
                    || foot > 4.3 || player.isInWater()) continue;
            if (supportedByShip(player, pose) || player == previous && !player.onGround) {
                passenger = player;
                return;
            }
        }
    }

    private boolean supportedByShip(EntityPlayer player, ShipPose pose) {
        AxisAlignedBB feet = player.boundingBox.copy();
        feet.maxY = feet.minY + .001;
        feet.minY -= .06;
        for (AxisAlignedBB part : HULL) if (pose.intersects(part, feet, 0)) return true;
        for (int i = 0; i < DeckGrid.SIZE; i++) {
            if (deck.cells[i] != null && pose.intersects(deck.shape(i), feet, 0)) return true;
        }
        return false;
    }

    /** Motion is accepted in bounded substeps, with the rider and hull sharing the same transaction. */
    boolean advance(double dx, double dy, double dz, float turn) {
        if (isDead || worldObj.isRemote) return false;
        ShipPose old = pose();
        if (Math.abs(dx) + Math.abs(dy) + Math.abs(dz) + Math.abs(turn) < EPSILON) return false;
        double travel = Math.sqrt(dx * dx + dy * dy + dz * dz) + Math.abs(Math.toRadians(turn)) * 5;
        int steps = Math.max(1, (int) Math.ceil(travel / .05));
        if (steps > 64) return false;
        Vec3D rider = passenger == null ? null
                : old.local(Vec3D.createVector(passenger.posX, passenger.posY, passenger.posZ));
        int accepted = 0;
        transporting = true;
        try {
            for (int step = 1; step <= steps; step++) {
                double t = (double) step / steps;
                ShipPose next = new ShipPose(old.x + dx * t, old.y + dy * t, old.z + dz * t, old.yaw + turn * (float) t);
                ShipPose middle = new ShipPose((posX + next.x) * .5, (posY + next.y) * .5, (posZ + next.z) * .5,
                        old.yaw + turn * (float) ((step - .5) / steps));
                double padding = 10.4 * Math.abs(Math.sin(Math.toRadians(turn / steps) / 4));
                if (!fits(middle, dx / steps, dy / steps, dz / steps, padding)) break;
                if (rider != null && !passengerFits(next, rider)) break;
                accepted++;
                setPosition(next.x, next.y, next.z);
                rotationYaw = (next.yaw + 360F) % 360F;
                if (rider != null) {
                    if (accepted == 1) ExpeditionHooks.beforeCarry(passenger);
                    Vec3D target = next.world(rider);
                    passenger.boundingBox.offset(target.xCoord - passenger.posX,
                            target.yCoord - passenger.posY, target.zCoord - passenger.posZ);
                    passenger.posX = target.xCoord;
                    passenger.posY = target.yCoord;
                    passenger.posZ = target.zCoord;
                }
            }
        } finally {
            transporting = false;
        }
        return accepted != 0;
    }

    private boolean passengerFits(ShipPose next, Vec3D local) {
        Vec3D p = next.world(local);
        double dx = p.xCoord - passenger.posX, dy = p.yCoord - passenger.posY, dz = p.zCoord - passenger.posZ;
        AxisAlignedBB sweep = passenger.boundingBox.addCoord(dx, dy, dz).contract(EPSILON, EPSILON, EPSILON);
        if (!worldObj.getCollidingBoundingBoxes(passenger, sweep).isEmpty()) return false;
        AxisAlignedBB target = passenger.boundingBox.getOffsetBoundingBox(dx, dy, dz);
        for (AxisAlignedBB part : HULL) if (next.intersects(part, target, -.002)) return false;
        for (int i = 0; i < DeckGrid.SIZE; i++) {
            if (deck.cells[i] != null && next.intersects(deck.shape(i), target, -.002)) return false;
        }
        return true;
    }

    boolean fits(ShipPose target) {
        return fits(target, 0, 0, 0, 0);
    }

    private boolean fits(ShipPose target, double dx, double dy, double dz, double padding) {
        AxisAlignedBB bounds = target.bounds(box(-2.5, -.55, -4.5, 2.5, 3, 4.5))
                .expand(Math.abs(dx) / 2 + padding, Math.abs(dy) / 2, Math.abs(dz) / 2 + padding);
        if (!loaded(bounds)) return false;
        List obstacles = worldObj.getCollidingBoundingBoxes(this, bounds);
        for (Object candidate : obstacles) {
            AxisAlignedBB obstacle = (AxisAlignedBB) candidate;
            for (AxisAlignedBB part : HULL) if (target.sweptIntersects(part, obstacle, dx, dy, dz, padding - EPSILON)) return false;
            for (int i = 0; i < DeckGrid.SIZE; i++) {
                if (deck.cells[i] != null && target.sweptIntersects(deck.shape(i), obstacle, dx, dy, dz, padding - EPSILON)) return false;
            }
        }
        return true;
    }

    private boolean loaded(AxisAlignedBB bounds) {
        return worldObj.checkChunksExist(MathHelper.floor_double(bounds.minX), 1, MathHelper.floor_double(bounds.minZ),
                MathHelper.floor_double(bounds.maxX), 1, MathHelper.floor_double(bounds.maxZ));
    }

    boolean overlapsPlayer(EntityPlayer player) {
        ShipPose pose = pose();
        for (AxisAlignedBB part : HULL) if (pose.intersects(part, player.boundingBox, 0)) return true;
        return false;
    }

    void addCollisions(AxisAlignedBB query, List<AxisAlignedBB> out) {
        ShipPose pose = pose();
        for (AxisAlignedBB part : HULL) pose.appendCollision(part, query, out);
        for (int i = 0; i < DeckGrid.SIZE; i++) {
            if (deck.cells[i] != null) pose.appendCollision(deck.shape(i), query, out);
        }
    }

    Hit hit(Vec3D eye, Vec3D end, ShipPose pose) {
        Vec3D a = pose.local(eye), b = pose.local(end);
        Hit best = null;
        for (int i = -HULL.length; i < DeckGrid.SIZE; i++) {
            AxisAlignedBB part = i < 0 ? HULL[-i - 1] : deck.cells[i] == null ? null : deck.shape(i);
            if (part == null) continue;
            MovingObjectPosition intercept = part.calculateIntercept(a, b);
            if (intercept == null) continue;
            double distance = a.squareDistanceTo(intercept.hitVec);
            if (best == null || distance < best.distance) {
                best = new Hit(i, intercept.sideHit, intercept.hitVec, distance);
            }
        }
        return best;
    }

    private Hit reachable(EntityPlayer player) {
        if (player.worldObj != worldObj || worldObj.isRemote || isDead) return null;
        Vec3D eye = player.getPosition(1F), look = player.getLook(1F);
        Vec3D end = eye.addVector(look.xCoord * 5, look.yCoord * 5, look.zCoord * 5);
        Hit hit = hit(eye, end, pose());
        MovingObjectPosition obstruction = worldObj.rayTraceBlocks(eye.addVector(0, 0, 0), end);
        return hit != null && (obstruction == null || eye.squareDistanceTo(obstruction.hitVec) >= hit.distance)
                ? hit : null;
    }

    @Override
    public boolean interact(EntityPlayer player) {
        if (unsupportedState != null) {
            player.addChatMessage("This Expedition Boat needs a compatible save version.");
            return true;
        }
        Hit hit = reachable(player);
        ItemStack stack = player.inventory.getCurrentItem();
        if (hit == null) return true;
        DeckGrid.Cell selected = hit.index < 0 ? null : deck.cells[hit.index];
        if (selected != null && selected.module == DeckModule.BATBOX && player.isSneaking()
                && stack != null && ExpeditionRegistry.wrench != null && stack.itemID == ExpeditionRegistry.wrench.itemID) {
            ExpeditionClient.openBatteryService(this, player, hit.index, selected);
            return true;
        }
        if (selected != null && selected.module != null && !player.isSneaking()) {
            if (stack != null && stack.getItem() == ExpeditionRegistry.belt) {
                installBelt(player, stack, selected.module);
            } else if (selected.module == DeckModule.HELM) {
                if (pilot == player) releaseHelm();
                else if (supportedByShip(player, pose())) {
                    HelmControl.Source input = ExpeditionClient.takeHelm(this, player);
                    if (input != null) {
                        releaseHelm();
                        pilot = player;
                        helmInput = input;
                    }
                } else player.addChatMessage("Board the deck to use the helm.");
            } else if (selected.inventory != null) {
                ExpeditionClient.open(this, player, hit.index, selected);
            }
            return true;
        }
        if (stack == null) {
            if (selected != null && selected.hasFront() && player.isSneaking() && isStationary() && !selected.open) {
                selected.facePlacer(player.rotationYaw - rotationYaw);
            } else if (hit.index < 0 && player.isSneaking() && (machinery.anchored || isStationary() && machinery.gear == 0)) {
                machinery.anchored = !machinery.anchored;
                player.addChatMessage(machinery.anchored ? "Anchor lowered." : "Anchor raised.");
            }
            return true;
        }
        if (!isStationary()) {
            player.addChatMessage("Stop the Expedition Boat to build on deck.");
            return true;
        }
        DeckGrid.Cell block = DeckGrid.fromStack(stack);
        if (block == null) {
            player.addChatMessage("Use a supported building block or a self-contained IC2 LV machine.");
            return true;
        }
        int index = hit.placement();
        if (index < 0 || deck.cells[index] != null || !DeckGrid.validPosition(block, index)) {
            player.addChatMessage(block.module != null && block.module.mount >= 0
                    ? "Use the marked " + block.module.label + " mounting position."
                    : "This position is outside the build area or reserved for equipment.");
            return true;
        }
        ShipPose pose = pose();
        block.facePlacer(player.rotationYaw - rotationYaw);
        deck.cells[index] = block;
        AxisAlignedBB part = deck.shape(index);
        for (Object value : worldObj.getEntitiesWithinAABBExcludingEntity(this, pose.bounds(part))) {
            Entity occupant = (Entity) value;
            if (!occupant.isDead && occupant.preventEntitySpawning && pose.intersects(part, occupant.boundingBox, 0)) {
                deck.cells[index] = null;
                player.addChatMessage("The deck position is occupied.");
                return true;
            }
        }
        if (pose.intersects(part, player.boundingBox, 0) || !fits(pose)) {
            deck.cells[index] = null;
            player.addChatMessage("The deck position is blocked by terrain.");
        } else consume(player, stack);
        return true;
    }

    private void installBelt(EntityPlayer player, ItemStack stack, DeckModule target) {
        if (stack.stackSize <= 0 || stack.hasTagCompound() || stack.getItemDamage() != 0 || machinery.belt
                || (target != DeckModule.ENGINE && target != DeckModule.ALTERNATOR)
                || !isStationary() || machinery.running || deck.cells[DeckModule.ENGINE.mount] == null
                || deck.cells[DeckModule.ALTERNATOR.mount] == null) {
            player.addChatMessage("Fit the belt to a stopped engine and its adjacent alternator.");
            return;
        }
        machinery.belt = true;
        consume(player, stack);
    }

    private static void consume(EntityPlayer player, ItemStack stack) {
        if (!player.capabilities.isCreativeMode && --stack.stackSize == 0) {
            player.inventory.setInventorySlotContents(player.inventory.currentItem, null);
        }
    }

    void releaseHelm(HelmControl.Source source) {
        if (helmInput == source) releaseHelm();
    }

    void releaseHelm() {
        pilot = null;
        if (helmInput != null) helmInput.detach();
        helmInput = null;
    }

    boolean isStationary() { return !moving && Math.abs(speed) < .001; }

    boolean canUse(EntityPlayer player, int index, DeckGrid.Cell cell) {
        return !isDead && !worldObj.isRemote && player.isEntityAlive() && player.worldObj == worldObj
                && deck.cells[index] == cell && player.getDistanceSq(pose().worldX(DeckGrid.x(index), DeckGrid.z(index)),
                posY + DeckGrid.y(index) + .5, pose().worldZ(DeckGrid.x(index), DeckGrid.z(index))) < 36;
    }

    void chestSound(int index, boolean open) {
        ShipPose pose = pose();
        worldObj.playSoundEffect(pose.worldX(DeckGrid.x(index), DeckGrid.z(index)), posY + DeckGrid.y(index) + .5,
                pose.worldZ(DeckGrid.x(index), DeckGrid.z(index)), open ? "random.chestopen" : "random.chestclosed", .5F, .95F);
    }

    boolean compressorIntake() {
        int i = DeckModule.COMPRESSOR.mount;
        DeckGrid.Cell compressor = deck.cells[i];
        if (compressor == null || compressor.module != DeckModule.COMPRESSOR) return false;
        int x = DeckGrid.x(i) + Facing.offsetsXForSide[compressor.front];
        int z = DeckGrid.z(i) + Facing.offsetsZForSide[compressor.front];
        int neighbor = DeckGrid.index(x, 0, z);
        if (neighbor >= 0 && deck.cells[neighbor] != null) return false;
        ShipPose pose = pose();
        int wx = MathHelper.floor_double(pose.worldX(x, z)), wy = MathHelper.floor_double(posY + .5),
                wz = MathHelper.floor_double(pose.worldZ(x, z));
        return worldObj.blockExists(wx, wy, wz) && worldObj.getBlockMaterial(wx, wy, wz) == Material.air;
    }

    @Override
    public boolean attackEntityFrom(DamageSource cause, int damage) {
        if (unsupportedState != null || !isStationary() || !(cause.getEntity() instanceof EntityPlayer)) return false;
        EntityPlayer player = (EntityPlayer) cause.getEntity();
        Hit hit = reachable(player);
        if (hit == null) return false;
        if (hit.index >= 0 && deck.cells[hit.index] != null) {
            DeckGrid.Cell removed = deck.cells[hit.index];
            if (removed.module != null) {
                if (removed.machine != null && removed.machine.movingCharge()) {
                    player.addChatMessage("Discharge the electrolyzer into the BatBox before removal.");
                    return false;
                }
                if ((removed.module == DeckModule.ENGINE || removed.module == DeckModule.ALTERNATOR) && machinery.belt) {
                    if (!player.isSneaking() || machinery.running) return false;
                    machinery.belt = false;
                    if (!player.capabilities.isCreativeMode) entityDropItem(new ItemStack(ExpeditionRegistry.belt), .2F);
                    return true;
                }
                if (removed.open || !removed.empty() || removed.module == DeckModule.ENGINE && (machinery.running || machinery.fuel > 0)
                        || removed.module == DeckModule.BATBOX && machinery.energy > 0) {
                    player.addChatMessage("Stop the equipment and recover its contents before removal.");
                    return false;
                }
                if (removed.module == DeckModule.HELM) releaseHelm();
            }
            deck.cells[hit.index] = null;
            if (!player.capabilities.isCreativeMode) entityDropItem(removed.drop(), .2F);
            return true;
        }
        if (player.isSneaking()) {
            for (DeckGrid.Cell cell : deck.cells) if (cell != null) return false;
            setDead();
            if (!player.capabilities.isCreativeMode) entityDropItem(new ItemStack(ExpeditionRegistry.hull), .2F);
            return true;
        }
        return false;
    }

    @Override
    protected void readEntityFromNBT(NBTTagCompound tag) {
        int version = DeckGrid.integer(tag, "DeckVersion", -1);
        if (tag.hasKey("DeckVersion") && (version != DeckGrid.LEGACY_VERSION && version != DeckGrid.LV_VERSION
                || version == DeckGrid.LV_VERSION && DeckGrid.hasUnavailableMachine(tag))) {
            unsupportedState = (NBTTagCompound) tag.copy();
            motionX = motionY = motionZ = 0;
            return;
        }
        if (tag.getTag("VesselMost") instanceof NBTTagLong && tag.getTag("VesselLeast") instanceof NBTTagLong) {
            identity = new UUID(tag.getLong("VesselMost"), tag.getLong("VesselLeast"));
        }
        deck.read(tag);
        machinery.read(tag);
        motionX = motionY = motionZ = 0;
    }

    @Override
    protected void writeEntityToNBT(NBTTagCompound tag) {
        if (unsupportedState != null) {
            for (Object value : unsupportedState.getTags()) {
                NBTBase entry = (NBTBase) value;
                if (!tag.hasKey(entry.getName())) tag.setTag(entry.getName(), entry.copy());
            }
            return;
        }
        tag.setLong("VesselMost", identity.getMostSignificantBits());
        tag.setLong("VesselLeast", identity.getLeastSignificantBits());
        deck.write(tag);
        machinery.write(tag);
    }

    static final class Hit {
        final int index, side;
        final Vec3D point;
        final double distance;

        Hit(int index, int side, Vec3D point, double distance) {
            this.index = index;
            this.side = side;
            this.point = point;
            this.distance = distance;
        }

        int placement() {
            if (index == -1 && side == 1) {
                return DeckGrid.index(MathHelper.floor_double(point.xCoord + .5), 0,
                        MathHelper.floor_double(point.zCoord + .5));
            }
            return index < 0 ? -1 : DeckGrid.index(DeckGrid.x(index) + Facing.offsetsXForSide[side],
                    DeckGrid.y(index) + Facing.offsetsYForSide[side],
                    DeckGrid.z(index) + Facing.offsetsZForSide[side]);
        }
    }
}
