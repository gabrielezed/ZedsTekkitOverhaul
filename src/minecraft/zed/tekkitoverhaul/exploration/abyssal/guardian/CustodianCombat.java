package zed.tekkitoverhaul.exploration.abyssal.guardian;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.src.AxisAlignedBB;
import net.minecraft.src.DamageSource;
import net.minecraft.src.Entity;
import net.minecraft.src.EntityArrow;
import net.minecraft.src.EntityPlayer;
import net.minecraft.src.Vec3D;
import zed.tekkitoverhaul.exploration.abyssal.guardian.CustodianBalance.Attack;
import static zed.tekkitoverhaul.exploration.abyssal.guardian.CustodianBalance.*;

final class CustodianCombat {
    private final EntityAbyssalCustodian boss;
    private final int[] cooldown = new int[Attack.values().length];
    private EntityPlayer target;
    private Attack attack, previous;
    private int tick, introduction, introductionLength, side = -1;
    private float yaw, pitch;
    private boolean struck;
    private Vec3D destination;
    private Vec3D maneuver;
    private EntityPlayer aggressor;
    private int meleeHits, projectileHits, lastMelee, lastProjectile, nextEvasion, nextSidestep, maneuverEnd;
    private int compressedUntil, incomingUntil, lastAction, nextDecision, nextManeuver;
    private boolean arrowThreat, followUp, charging, lungeBlocked;
    private boolean strafeRight;
    private int sweepDirection;

    CustodianCombat(EntityAbyssalCustodian boss) { this.boss = boss; }

    void hurt(DamageSource source) {
        Entity attacker = source.getEntity();
        if (!(attacker instanceof EntityPlayer) || attacker != target && target != null) return;
        if (aggressor != attacker) meleeHits = projectileHits = 0;
        aggressor = (EntityPlayer) attacker;
        int now = boss.ticksExisted;
        if (source.isProjectile()) {
            projectileHits = now - lastProjectile <= 90 ? projectileHits + 1 : 1;
            lastProjectile = now;
        } else if (source.getSourceOfDamage() == attacker && boss.getDistanceSqToEntity(attacker) < 25) {
            meleeHits = now - lastMelee <= 75 ? meleeHits + 1 : 1;
            lastMelee = now;
        }
    }

    void tick() {
        for (int i = 0; i < cooldown.length; i++) if (cooldown[i] > 0) cooldown[i]--;
        charging = false;
        EntityPlayer nearby = valid(target) && boss.getDistanceSqToEntity(target) < DETECTION * DETECTION ? target
                : boss.worldObj.getClosestVulnerablePlayerToEntity(boss, DETECTION);
        if (!valid(nearby) || !boss.isInWater()) {
            if (target != null) disengage();
            boss.pose(EntityAbyssalCustodian.DORMANT, 0);
            expand();
            moveHome();
            return;
        }
        if (target == null) startIntroduction(EntityAbyssalCustodian.AWAKEN, AWAKEN, "awaken");
        target = nearby;
        int now = boss.ticksExisted;
        if ((now % 3) == 0 && incomingArrow()) incomingUntil = now + 12;
        arrowThreat = incomingUntil > now || underProjectilePressure();
        if (attack != null) {
            advance();
        } else if (!boss.secondPhase() && boss.getHealth() <= SECOND_PHASE) {
            boss.enterSecondPhase();
            cooldown[Attack.BLINK.ordinal()] = Math.min(cooldown[Attack.BLINK.ordinal()], 24);
            cooldown[Attack.COMPRESSION.ordinal()] = Math.min(cooldown[Attack.COMPRESSION.ordinal()], 20);
            startIntroduction(EntityAbyssalCustodian.TRANSITION, TRANSITION, "phase");
        } else if (introductionLength > 0) {
            move(0, PATROL);
            face();
            boss.pose(introduction, tick++);
            if (tick >= introductionLength) introductionLength = 0;
        } else if (expand()) {
            select();
        } else {
            boss.pose(EntityAbyssalCustodian.SWIM, 0);
            seekExpansion();
        }
        boss.lookAt(target);
    }

    private boolean incomingArrow() {
        for (Object object : boss.worldObj.getEntitiesWithinAABB(EntityArrow.class, boss.boundingBox.expand(8, 6, 8))) {
            EntityArrow arrow = (EntityArrow) object;
            if (!(arrow.shootingEntity instanceof EntityPlayer) || arrow.isDead) continue;
            double vx = arrow.motionX, vy = arrow.motionY, vz = arrow.motionZ;
            double speed = vx * vx + vy * vy + vz * vz;
            Vec3D at = center();
            double t = ((at.xCoord - arrow.posX) * vx + (at.yCoord - arrow.posY) * vy
                    + (at.zCoord - arrow.posZ) * vz) / Math.max(0.01, speed);
            if (speed < 0.025 || t < 0 || t > 8) continue;
            Vec3D from = Vec3D.createVector(arrow.posX, arrow.posY, arrow.posZ);
            Vec3D to = from.addVector(vx * (t + 1), vy * (t + 1), vz * (t + 1));
            if (boss.boundingBox.expand(0.32, 0.32, 0.32).calculateIntercept(from, to) != null
                    && CustodianGeometry.visible(boss.worldObj, from, to)) return true;
        }
        return false;
    }

    private boolean expand() {
        if (boss.bodyScale() >= 1 || target != null && boss.ticksExisted < compressedUntil) return true;
        float next = Math.min(1, boss.bodyScale() + (1 - COMPRESSED_SCALE) / COMPRESSION_EXPAND);
        if (!boss.resize(next)) return false;
        if (boss.bodyScale() == 1)
            sound("compression_release");
        return boss.bodyScale() == 1;
    }

    private void seekExpansion() {
        CustodianArena arena = boss.arena();
        if (arena.free(boss, boss.posX, boss.boundingBox.minY, boss.posZ, WIDTH, HEIGHT)) {
            boss.brake(0.65);
            return;
        }
        boss.steer(arena.x, arena.y, arena.z, REPOSITION);
    }

    private boolean valid(EntityPlayer player) {
        if (!vulnerable(player)) return false;
        CustodianArena arena = boss.arena();
        if (arena.antechamber != null) {
            if (!arena.encounterSpace(player)) return false;
            return target == player && arena.bounds.intersectsWith(player.boundingBox)
                    || CustodianGeometry.visible(boss.worldObj, center(), CustodianGeometry.center(player));
        }
        AxisAlignedBB territory = arena.bounds.expand(4, 3, 4);
        return territory.intersectsWith(player.boundingBox);
    }

    private boolean vulnerable(EntityPlayer player) {
        return player != null && player.isEntityAlive() && player.isInWater()
                && !player.capabilities.disableDamage && !player.capabilities.isCreativeMode;
    }

    private void startIntroduction(int pose, int length, String cue) {
        introduction = pose;
        introductionLength = length;
        tick = 0;
        sound(cue);
    }

    int pressureOn(EntityPlayer diver) {
        if (target != diver) return 0;
        return attack == Attack.STRIKE || attack == Attack.PRESSURE || attack == Attack.SWEEP || attack == Attack.LUNGE ? 2 : 1;
    }

    void disengage() {
        if (attack != null) cooldown[attack.ordinal()] = Math.max(30, cooldown[attack.ordinal()]);
        attack = null;
        destination = null;
        maneuver = null;
        aggressor = null;
        meleeHits = projectileHits = 0;
        introductionLength = 0;
        compressedUntil = incomingUntil = 0;
        charging = arrowThreat = followUp = false;
        target = null;
        boss.lookAt(null);
        boss.pose(EntityAbyssalCustodian.DORMANT, 0);
    }

    private void moveHome() {
        CustodianArena arena = boss.arena();
        double offset = Math.sin(boss.ticksExisted * 0.035);
        double x = arena.x, z = arena.z;
        if (arena.shrine != null) {
            x += (arena.shrine[0] + 0.5 - x) * 0.42;
            z += (arena.shrine[2] + 0.5 - z) * 0.42;
        }
        boss.steer(x + offset * 2.1, arena.y + offset * 0.52, z, PATROL);
    }

    private void face() {
        Vec3D diver = CustodianGeometry.center(target);
        float oldYaw = boss.rotationYaw;
        SwimRoute.face(boss, diver.xCoord - boss.posX, diver.yCoord - center().yCoord, diver.zCoord - boss.posZ);
        boss.rotationYaw = oldYaw + Math.max(-11, Math.min(11, EntityAbyssalCustodian.wrap(boss.rotationYaw - oldYaw)));
    }

    private void select() {
        boss.pose(EntityAbyssalCustodian.SWIM, 0);
        CustodianArena arena = boss.arena();
        if (!arena.contains(boss.posX, boss.boundingBox.minY, boss.posZ, boss.width, boss.height)) {
            moveHome();
            return;
        }
        int now = boss.ticksExisted;
        Vec3D diver = CustodianGeometry.center(target);
        double range = center().distanceTo(diver);
        boolean visible = CustodianGeometry.visible(boss.worldObj, center(), diver);
        boolean hunter = boss.secondPhase(), melee = underMeleePressure();
        boolean compressed = boss.bodyScale() < 0.99;
        boolean theft = shrineThreat(diver);
        int movement = melee && range < 4.1 ? -1 : arrowThreat ? 0 : range > 5 || theft || !visible ? 1 : 0;
        double speed = compressed || hunter && arrowThreat ? EVADE : hunter ? REPOSITION : CRUISE;

        if (now >= nextDecision) {
            nextDecision = now + 5;
            int[] utility = new int[Attack.values().length];
            if (visible && !compressed && range < STRIKE_REACH + 0.4) {
                aim(-side);
                Vec3D origin = CustodianGeometry.shoulder(boss, -side, yaw);
                if (origin.distanceTo(diver) <= STRIKE_REACH + 0.35
                        && CustodianGeometry.visible(boss.worldObj, origin, diver))
                    utility[Attack.STRIKE.ordinal()] = 48 + (theft ? 14 : 0)
                            + (previous == Attack.BLINK || previous == Attack.PRESSURE ? 12 : 0)
                            + (followUp && now - lastAction < 13 ? 26 : 0);
            }
            if (visible && range < 4.4 && !compressed)
                utility[Attack.PRESSURE.ordinal()] = melee ? 91 : range < 2.8 ? (hunter ? 43 : 63) : 0;
            double vertical = diver.yCoord - center().yCoord;
            double aboveHips = diver.yCoord - (boss.boundingBox.minY + SHOULDER_Y - SWEEP_ROOT_Y / 16);
            if (visible && !compressed && range < 3.6 && Math.abs(aboveHips) < 1.05)
                utility[Attack.SWEEP.ordinal()] = 54 + (theft ? 13 : 0) + (range < 2.6 ? 12 : 0);
            if (visible && range >= 3.0 && range <= (compressed ? 6.1 : 6.9) && Math.abs(vertical) < 4
                    && (hunter || compressed || theft) && clearLunge(diver))
                utility[Attack.LUNGE.ordinal()] = 53 + (compressed ? 21 : 0) + (theft ? 10 : 0)
                        + (Math.abs(vertical) > 1.2 ? 5 : 0) - (arrowThreat && !compressed ? 13 : 0);
            if (ready(Attack.BLINK) && (range > 5 || hunter || !visible || arrowThreat) && now >= nextEvasion)
                utility[Attack.BLINK.ordinal()] = (hunter ? 37 : 21) + (arrowThreat ? 31 : 0)
                        + (!visible ? 24 : 0) + (compressed ? 12 : 0) + (theft ? 12 : 0);
            if (!compressed && range > 2.6 && now >= nextEvasion)
                utility[Attack.COMPRESSION.ordinal()] = (hunter ? 48 : 23) + (arrowThreat ? 42 : 0)
                        + (!visible ? 21 : 0) + (Math.abs(vertical) > 1.6 ? 7 : 0) - (range > 11 ? 12 : 0);
            if (visible && range > 4 && !compressed && ready(Attack.RESONANCE)
                    && GuardianEncounters.casters(target, true) == 0 && !responders().isEmpty())
                utility[Attack.RESONANCE.ordinal()] = 58 + (range > 6 ? 13 : 0) - (arrowThreat ? 19 : 0);

            if (arrowThreat && hunter && !theft) {
                utility[Attack.STRIKE.ordinal()] -= 13;
                utility[Attack.LUNGE.ordinal()] -= compressed && previous == Attack.BLINK ? 8 : 25;
            }

            Attack best = null;
            int score = range > 6.4 && visible && !arrowThreat ? 42 : 30;
            for (Attack candidate : Attack.values()) {
                int value = utility[candidate.ordinal()];
                if (candidate == previous && !(candidate == Attack.STRIKE && followUp)) value -= 22;
                if (!ready(candidate) || value <= score) continue;
                best = candidate;
                score = value;
            }
            if (best == Attack.BLINK) {
                destination = landing();
                if (destination == null) {
                    cooldown[best.ordinal()] = 14;
                    best = null;
                }
            }
            if (best != null) {
                begin(best);
                return;
            }
        }
        if (arrowThreat && now >= nextSidestep && movement == 0) {
            nextSidestep = now + (hunter ? 20 : 29);
            maneuver = null;
        }
        move(movement, speed);
        if (range <= 7 && visible) face();
    }

    private boolean ready(Attack move) { return cooldown[move.ordinal()] == 0; }

    private boolean underMeleePressure() {
        return aggressor == target && meleeHits >= 2 && boss.ticksExisted - lastMelee <= 75;
    }

    private boolean underProjectilePressure() {
        return aggressor == target && projectileHits >= 2 && boss.ticksExisted - lastProjectile <= 90;
    }

    private boolean shrineThreat(Vec3D diver) {
        int[] at = boss.arena().shrine;
        if (at == null) return false;
        double x = at[0] + 0.5 - diver.xCoord, y = at[1] + 0.5 - diver.yCoord, z = at[2] + 0.5 - diver.zCoord;
        double distance = x * x + y * y + z * z;
        return distance < 22 || distance < 64 && x * target.motionX + y * target.motionY + z * target.motionZ > 0.17;
    }

    private void move(int intent, double speed) {
        CustodianArena arena = boss.arena();
        Vec3D diver = CustodianGeometry.center(target);
        if (intent == 1) {
            double x = diver.xCoord, z = diver.zCoord;
            if (arena.shrine != null && !boss.secondPhase() && shrineThreat(diver)) {
                x += (arena.shrine[0] + 0.5 - x) * 0.35;
                z += (arena.shrine[2] + 0.5 - z) * 0.35;
            }
            double dx = boss.posX - x, dz = boss.posZ - z;
            double gap = Math.min(0.72, 2.7 / Math.max(0.01, Math.hypot(dx, dz)));
            boss.steer(x + dx * gap, diver.yCoord - SHOULDER_Y * boss.bodyScale(), z + dz * gap, speed);
            return;
        }
        int now = boss.ticksExisted;
        if (maneuver == null || now >= maneuverEnd || boss.getDistanceSq(maneuver.xCoord, maneuver.yCoord, maneuver.zCoord) < 0.40) {
            if (now >= nextManeuver) {
                maneuver = maneuver(intent, diver);
                maneuverEnd = now + (boss.secondPhase() ? 16 : 22);
                nextManeuver = now + 6;
                if (maneuver == null) strafeRight = !strafeRight;
            }
        }
        if (maneuver != null) boss.steer(maneuver.xCoord, maneuver.yCoord, maneuver.zCoord, speed);
        else if (intent == 0) move(1, speed * 0.8);
        else moveHome();
    }

    private Vec3D maneuver(int intent, Vec3D diver) {
        CustodianArena arena = boss.arena();
        double feet = boss.boundingBox.minY;
        double away = Math.atan2(boss.posZ - diver.zCoord, boss.posX - diver.xCoord);
        double score = Double.NEGATIVE_INFINITY;
        Vec3D best = null;
        boolean kite = intent == 0 && arrowThreat && boss.secondPhase();
        double rangeNow = center().distanceTo(diver);
        double turn = intent < 0 ? 0.55 : kite ? rangeNow < 6.5 ? 0.91 : 1.93 : 1.52;
        double gap = intent < 0 ? 5.3 : kite ? 7.4 : 4.6;
        for (int i = 0; i < 8; i++) {
            int sign = ((i & 1) == 0) == strafeRight ? 1 : -1;
            double angle = away + sign * turn;
            double height = i < 2 ? 0.35 : i < 4 ? 2.2 : i < 6 ? -1.9 : 0;
            double span = kite ? 4.1 : arrowThreat || intent < 0 ? 3.5 : 2.8;
            double x = arena.xWithin(boss.posX + Math.cos(angle) * span, boss.width);
            double y = arena.yWithin(feet + height, boss.height);
            double z = arena.zWithin(boss.posZ + Math.sin(angle) * span, boss.width);
            if (boss.getDistanceSq(x, y, z) < 1
                    || !SwimRoute.swept(boss, boss.posX, feet, boss.posZ, x - boss.posX, y - feet, z - boss.posZ)) continue;
            Vec3D at = Vec3D.createVector(x, y + boss.height * 0.5, z);
            double range = at.distanceTo(diver);
            boolean cover = !CustodianGeometry.visible(boss.worldObj, at, diver);
            double value = -Math.abs(range - gap)
                    + Math.abs(y - feet) * (arrowThreat || boss.secondPhase() ? 0.95 : 0.14)
                    + (cover ? arrowThreat || intent < 0 ? 1.5 : -1.1 : 0.35)
                    + (sign == (strafeRight ? 1 : -1) ? 0.45 : 0);
            if (!boss.secondPhase() && arena.shrine != null && shrineThreat(diver))
                value -= Math.hypot(x - arena.shrine[0] - 0.5, z - arena.shrine[2] - 0.5) * 0.19;
            if (value > score) {
                score = value;
                best = Vec3D.createVectorHelper(x, y, z);
            }
        }
        return best;
    }

    private boolean clearLunge(Vec3D diver) {
        Vec3D origin = CustodianGeometry.shoulder(boss, 0, boss.rotationYaw);
        double range = origin.distanceTo(diver);
        double step = Math.min(0.78, 2.8 / range);
        return SwimRoute.swept(boss, boss.posX, boss.boundingBox.minY, boss.posZ,
                (diver.xCoord - origin.xCoord) * step, (diver.yCoord - origin.yCoord) * step,
                (diver.zCoord - origin.zCoord) * step);
    }

    private void begin(Attack selected) {
        followUp = selected == Attack.STRIKE && previous != Attack.STRIKE
                && (boss.secondPhase() || previous == Attack.BLINK) && boss.worldObj.rand.nextInt(3) == 0;
        attack = selected;
        previous = selected;
        tick = 0;
        struck = lungeBlocked = false;
        maneuver = null;
        nextManeuver = 0;
        if (selected == Attack.BLINK || selected == Attack.COMPRESSION)
            nextEvasion = boss.ticksExisted + (boss.secondPhase() ? 19 : 30);
        if (selected == Attack.STRIKE) side = -side;
        if (selected == Attack.SWEEP) {
            sweepDirection = strafeRight ? 1 : -1;
            boss.sweepPose(-1);
        }
        if (selected == Attack.LUNGE) boss.lungePose(0, 0, yaw, pitch);
        aim(selected == Attack.STRIKE ? side : 0);
        boss.strikePose(selected == Attack.SWEEP ? sweepDirection : side, 0, yaw, pitch);
        boss.pose(EntityAbyssalCustodian.ATTACK + selected.ordinal(), 0);
        sound(cue(selected) + "_charge");
    }

    private void advance() {
        boss.pose(EntityAbyssalCustodian.ATTACK + attack.ordinal(), tick);
        int active = tick - attack.windup;
        boolean recovery = active >= attack.active;
        if (attack == Attack.COMPRESSION) {
            if (active < 0) boss.resize(1 - (1 - COMPRESSED_SCALE) * ease((tick + 1F) / attack.windup));
            else if (active == 0) compressedUntil = boss.ticksExisted + (boss.secondPhase() ? 61 : 49);
            move(arrowThreat ? 0 : 1, EVADE);
        } else if (attack == Attack.STRIKE || attack == Attack.SWEEP || attack == Attack.LUNGE) {
            physical(active, recovery);
        } else {
            if (attack == Attack.BLINK && destination != null && active >= -7 && active < 0 && tick % 2 == 0)
                boss.riftParticles(destination.xCoord, destination.yCoord, destination.zCoord, 3);
            if (active == 0) {
                if (attack == Attack.PRESSURE) {
                    pressure();
                    maneuver = null;
                    nextManeuver = 0;
                }
                if (attack == Attack.BLINK) teleport();
                if (attack == Attack.RESONANCE) resonance();
            }
            move(attack == Attack.PRESSURE && active >= 0 ? -1 : 0, attack == Attack.RESONANCE ? CRUISE : REPOSITION);
            face();
        }
        if (active == 0 && attack != Attack.COMPRESSION) sound(cue(attack) + "_release");
        if (++tick >= attack.end()) finish();
    }

    private void physical(int active, boolean recovery) {
        if (active < -STRIKE_LOCK) {
            aim(attack == Attack.STRIKE ? side : 0);
            if (arrowThreat) move(0, boss.secondPhase() ? EVADE : REPOSITION);
            else if (attack == Attack.STRIKE && center().distanceTo(CustodianGeometry.center(target)) > 3.4) move(1, CRUISE * 0.68);
            else if (attack == Attack.LUNGE) move(0, CRUISE);
            else boss.brake(0.76);
            boss.rotationYaw += Math.max(-14, Math.min(14, EntityAbyssalCustodian.wrap(yaw - boss.rotationYaw)));
        } else if (!recovery) {
            boss.rotationYaw = yaw;
            boss.brake(active < 0 && arrowThreat ? 0.82 : 0.44);
        } else {
            move(attack == Attack.LUNGE ? -1 : 0, boss.secondPhase() ? REPOSITION : CRUISE);
            face();
        }
        if (attack == Attack.STRIKE) strike();
        if (attack == Attack.SWEEP) {
            boss.strikePose(sweepDirection, 0, yaw, pitch);
            if (active >= 0 && !recovery) sweep();
        }
        if (attack == Attack.LUNGE) {
            if (active >= 0 && !recovery && !lungeBlocked) charging = true;
            double reach = LUNGE_REACH * (1 - ease((active - attack.active + 1) / 8F));
            if (active < 0) boss.lungePose(0, 0, yaw, pitch);
            else if (lungeBlocked && !recovery) boss.lungePose(0.9, 0.9, yaw, pitch);
            else boss.lungePose(reach, reach, yaw, pitch);
        }
    }

    private void finish() {
        int delay = 15;
        if (attack == Attack.STRIKE && followUp) delay = 3;
        if (attack == Attack.SWEEP) delay = 47;
        if (attack == Attack.LUNGE) delay = boss.secondPhase() ? 42 : 66;
        if (attack == Attack.BLINK) delay = boss.secondPhase() ? BLINK_COOLDOWN_TWO : BLINK_COOLDOWN;
        if (attack == Attack.PRESSURE) delay = PRESSURE_COOLDOWN;
        if (attack == Attack.RESONANCE) delay = RESONANCE_COOLDOWN;
        if (attack == Attack.COMPRESSION) delay = boss.secondPhase() ? COMPRESSION_COOLDOWN_TWO : COMPRESSION_COOLDOWN;
        cooldown[attack.ordinal()] = delay;
        attack = null;
        lastAction = boss.ticksExisted;
        nextDecision = lastAction + 2;
    }

    private void aim(int arm) {
        Vec3D center = CustodianGeometry.center(target);
        double x = center.xCoord - boss.posX, z = center.zCoord - boss.posZ;
        double horizontal = Math.hypot(x, z);
        yaw = (float) Math.toDegrees(Math.atan2(-x, z)
                - Math.asin(Math.max(-0.9, Math.min(0.9, arm * SHOULDER * boss.bodyScale() / Math.max(0.01, horizontal)))));
        Vec3D origin = CustodianGeometry.shoulder(boss, arm, yaw);
        pitch = (float) -Math.toDegrees(Math.atan2(center.yCoord - origin.yCoord,
                Math.hypot(center.xCoord - origin.xCoord, center.zCoord - origin.zCoord)));
    }

    private void strike() {
        Vec3D origin = CustodianGeometry.shoulder(boss, side, yaw);
        double length = 0;
        int activeTick = tick - attack.windup;
        if (activeTick >= 0) {
            double clear = CustodianGeometry.clearReach(boss.worldObj, origin, yaw, pitch);
            if (activeTick < attack.active) {
                double arm = Math.min(clear, 30 / 16.0);
                length = arm + (clear - arm) * ease((activeTick + 1F) / attack.active);
            }
            else length = clear * (1 - ease((activeTick - attack.active + 1) / 9F));
        }
        boss.strikePose(side, length, yaw, pitch);
        if (activeTick < 0 || activeTick >= attack.active || struck || length <= 0) return;
        hitLimb(origin, yaw, pitch, length, STRIKE_THICKNESS, STRIKE_DAMAGE);
    }

    private void sweep() {
        int lengths = 0;
        for (int limb = 0; limb < 4; limb++) {
            Vec3D root = CustodianGeometry.tentacleRoot(boss, limb, yaw);
            float rotation = yaw + sweepYaw(tick, sweepDirection, limb);
            float inclination = (float) Math.toDegrees(sweepPitch(limb));
            double reach = CustodianGeometry.clearReach(boss.worldObj, root, rotation, inclination, SWEEP_LENGTH / 16, 0.15);
            if (!struck) hitLimb(root, rotation, inclination, reach, 0.15, SWEEP_DAMAGE);
            lengths |= (int) (reach * 16 / SWEEP_LENGTH * 255) << (limb * 8);
        }
        boss.sweepPose(lengths);
    }

    boolean moveLunge() {
        if (!charging) return false;
        charging = false;
        Vec3D step = CustodianGeometry.point(Vec3D.createVector(0, 0, 0), yaw, pitch,
                LUNGE_SPEED * (boss.bodyScale() < 0.99 ? 1.12 : 1));
        double x = boss.posX, y = boss.boundingBox.minY, z = boss.posZ;
        if (!boss.arena().contains(x + step.xCoord, y + step.yCoord, z + step.zCoord, boss.width, boss.height)
                || !SwimRoute.swept(boss, x, y, z, step.xCoord, step.yCoord, step.zCoord)) {
            lungeBlocked = true;
            boss.halt();
            return true;
        }
        if (!struck) lungeArms(false);
        boss.moveEntity(step.xCoord, step.yCoord, step.zCoord);
        lungeArms(true);
        if (boss.getDistanceSq(x + step.xCoord, y + step.yCoord, z + step.zCoord) > 0.0025)
            lungeBlocked = true;
        boss.motionX = (boss.posX - x) * 0.72;
        boss.motionY = (boss.boundingBox.minY - y) * 0.72;
        boss.motionZ = (boss.posZ - z) * 0.72;
        return true;
    }

    private void lungeArms(boolean render) {
        double scale = boss.bodyScale(), reach = LUNGE_REACH * scale;
        double radius = 0.16 * scale;
        Vec3D left = CustodianGeometry.shoulder(boss, -1, yaw), right = CustodianGeometry.shoulder(boss, 1, yaw);
        float leftYaw = yaw + LUNGE_ARM_ANGLE, rightYaw = yaw - LUNGE_ARM_ANGLE;
        double first = CustodianGeometry.clearReach(boss.worldObj, left, leftYaw, pitch, reach, radius);
        double second = CustodianGeometry.clearReach(boss.worldObj, right, rightYaw, pitch, reach, radius);
        if (!struck) hitLimb(left, leftYaw, pitch, first, radius, LUNGE_DAMAGE);
        if (!struck) hitLimb(right, rightYaw, pitch, second, radius, LUNGE_DAMAGE);
        if (render) boss.lungePose(first / scale, second / scale, yaw, pitch);
    }

    private void hitLimb(Vec3D origin, float direction, float inclination, double length, double radius, int damage) {
        if (length < 0.05) return;
        Vec3D end = CustodianGeometry.point(origin, direction, inclination, length);
        EntityPlayer victim = null;
        double nearest = Double.POSITIVE_INFINITY;
        for (Object object : boss.worldObj.getEntitiesWithinAABB(EntityPlayer.class,
                boss.boundingBox.expand(length + 0.5, length, length + 0.5))) {
            EntityPlayer player = (EntityPlayer) object;
            if (!vulnerable(player)) continue;
            double hit = CustodianGeometry.hitDistance(player, origin, end, radius);
            if (hit < nearest) {
                nearest = hit;
                victim = player;
            }
        }
        if (victim != null) {
            struck = true;
            victim.attackEntityFrom(DamageSource.causeMobDamage(boss), damage);
        }
    }

    private void pressure() {
        Vec3D origin = center();
        for (Object object : boss.worldObj.getEntitiesWithinAABB(EntityPlayer.class,
                boss.boundingBox.expand(PRESSURE_RADIUS, PRESSURE_RADIUS, PRESSURE_RADIUS))) {
            EntityPlayer player = (EntityPlayer) object;
            if (!vulnerable(player)) continue;
            Vec3D at = CustodianGeometry.center(player);
            double distance = origin.distanceTo(at);
            if (distance >= PRESSURE_RADIUS || !CustodianGeometry.visible(boss.worldObj, origin, at)) continue;
            double vx = player.motionX, vy = player.motionY, vz = player.motionZ;
            player.attackEntityFrom(DamageSource.causeMobDamage(boss), PRESSURE_DAMAGE);
            if (!player.isEntityAlive()) continue;
            double force = PRESSURE_FORCE * (1 - distance / PRESSURE_RADIUS);
            double dx = at.xCoord - origin.xCoord, dz = at.zCoord - origin.zCoord;
            double horizontal = Math.max(0.2, Math.hypot(dx, dz));
            player.motionX = Math.max(-0.8, Math.min(0.8, vx + dx / horizontal * force));
            player.motionY = Math.max(-0.4, Math.min(0.4, vy + 0.22 * force));
            player.motionZ = Math.max(-0.8, Math.min(0.8, vz + dz / horizontal * force));
            player.velocityChanged = true;
        }
    }

    private Vec3D landing() {
        CustodianArena arena = boss.arena();
        Vec3D best = null;
        double score = Double.NEGATIVE_INFINITY;
        Vec3D diver = CustodianGeometry.center(target);
        for (int i = 0; i < BLINK_CANDIDATES; i++) {
            double angle = boss.worldObj.rand.nextDouble() * Math.PI * 2;
            double radius = BLINK_MIN + boss.worldObj.rand.nextDouble() * (BLINK_MAX - BLINK_MIN);
            double x = boss.posX + Math.cos(angle) * radius, z = boss.posZ + Math.sin(angle) * radius;
            double y = arena.yWithin(boss.boundingBox.minY + boss.worldObj.rand.nextInt(9) - 4, boss.height + 0.08);
            double span = boss.getDistance(x, y, z);
            if (span < BLINK_MIN || span > BLINK_MAX || target.getDistanceSq(x, y, z) < 3 * 3
                    || !arena.landing(boss, x, y, z)) continue;
            Vec3D arrival = Vec3D.createVector(x, y + boss.height * 0.5, z);
            double range = arrival.distanceTo(diver);
            double opposite = (x - diver.xCoord) * (boss.posX - diver.xCoord)
                    + (z - diver.zCoord) * (boss.posZ - diver.zCoord);
            boolean exposed = CustodianGeometry.visible(boss.worldObj, arrival, diver);
            double idealRange = !arrowThreat ? 4.2 : boss.secondPhase() && boss.bodyScale() >= 0.99 ? 6.4 : 5.1;
            double candidate = -Math.abs(range - idealRange)
                    + Math.abs(y - boss.boundingBox.minY) * (boss.secondPhase() || arrowThreat ? 0.85 : 0.35)
                    + (opposite < 0 ? 1.65 : 0) + (exposed ? 1.7 : arrowThreat ? 2.0 : -1.1);
            if (arena.shrine != null && !boss.secondPhase() && shrineThreat(diver))
                candidate -= Math.hypot(x - arena.shrine[0] - 0.5, z - arena.shrine[2] - 0.5) * 0.25;
            if (candidate <= score) continue;
            score = candidate;
            // The destination must survive the legacy vector pool's per-frame reset.
            best = Vec3D.createVectorHelper(x, y, z);
        }
        return best;
    }

    private void teleport() {
        if (destination == null || target.getDistanceSq(destination.xCoord, destination.yCoord, destination.zCoord) < 9
                || boss.getDistanceSq(destination.xCoord, destination.yCoord, destination.zCoord) > (BLINK_MAX + 0.75) * (BLINK_MAX + 0.75)
                || !boss.arena().landing(boss, destination.xCoord, destination.yCoord, destination.zCoord))
            return;
        boss.blink(destination);
        maneuver = destination = null;
        nextManeuver = 0;
        sound("arrival");
    }

    private List<EntityAbyssalEnderkin> responders() {
        List<EntityAbyssalEnderkin> result = new ArrayList<EntityAbyssalEnderkin>(RESONANCE_LIMIT);
        if (!boss.siteOwned() && !AquaticDevelopment.manual(boss)) return result;
        List<?> available = boss.worldObj.getEntitiesWithinAABB(EntityAbyssalEnderkin.class,
                boss.boundingBox.expand(22, 13, 22));
        EntityAbyssalEnderkin first = null, second = null;
        double firstScore = Double.NEGATIVE_INFINITY, secondScore = Double.NEGATIVE_INFINITY;
        for (Object object : available) {
            EntityAbyssalEnderkin minion = (EntityAbyssalEnderkin) object;
            if (!minion.canResonate(boss.siteIdentity(), target, !boss.siteOwned())) continue;
            double utility = -Math.abs(7 - minion.getDistanceToEntity(target));
            if (utility > firstScore) {
                firstScore = utility;
                first = minion;
            }
        }
        if (first == null) return result;
        result.add(first);
        double firstAngle = Math.atan2(first.posZ - target.posZ, first.posX - target.posX);
        for (Object object : available) {
            EntityAbyssalEnderkin minion = (EntityAbyssalEnderkin) object;
            if (minion == first || !minion.canResonate(boss.siteIdentity(), target, !boss.siteOwned())) continue;
            double angle = Math.atan2(minion.posZ - target.posZ, minion.posX - target.posX);
            double utility = -Math.abs(7 - minion.getDistanceToEntity(target)) - 5 * Math.cos(angle - firstAngle);
            if (utility > secondScore) {
                secondScore = utility;
                second = minion;
            }
        }
        if (second != null) result.add(second);
        return result;
    }

    private void resonance() {
        double axis = Math.atan2(boss.posZ - target.posZ, boss.posX - target.posX);
        int side = 1;
        for (EntityAbyssalEnderkin minion : responders()) {
            minion.resonate(target, axis + side * 1.65, side * 1.15);
            side = -side;
        }
    }

    private Vec3D center() {
        return Vec3D.createVector(boss.posX, (boss.boundingBox.minY + boss.boundingBox.maxY) * 0.5, boss.posZ);
    }

    private void sound(String cue) { boss.worldObj.playSoundAtEntity(boss, EntityAbyssalCustodian.SOUND + cue, 0.82F, 1); }

    private static String cue(Attack value) {
        switch (value) {
            case STRIKE: return "strike";
            case PRESSURE: return "pressure";
            case BLINK: return "blink";
            case RESONANCE: return "resonance";
            case COMPRESSION: return "compression";
            case SWEEP: return "sweep";
            case LUNGE: return "lunge";
            default: throw new AssertionError(value);
        }
    }
}
