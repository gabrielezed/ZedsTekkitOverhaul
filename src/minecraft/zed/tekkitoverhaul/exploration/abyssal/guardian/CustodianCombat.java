package zed.tekkitoverhaul.exploration.abyssal.guardian;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.src.AxisAlignedBB;
import net.minecraft.src.DamageSource;
import net.minecraft.src.Entity;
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
    private int meleeHits, projectileHits, lastMelee, lastProjectile, nextEvasion, maneuverEnd;
    private boolean evading;
    private boolean expansionCue;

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
        EntityPlayer nearby = boss.worldObj.getClosestVulnerablePlayerToEntity(boss, DETECTION);
        if (!valid(nearby) || !boss.isInWater()) {
            disengage();
            moveHome();
            return;
        }
        if (target == null) startIntroduction(EntityAbyssalCustodian.AWAKEN, AWAKEN, "awaken");
        target = nearby;
        if (attack != null) {
            advance();
        } else if (introductionLength > 0) {
            boss.brake(0.65);
            face();
            boss.pose(introduction, tick++);
            if (tick >= introductionLength) introductionLength = 0;
        } else if (!boss.secondPhase() && boss.getHealth() <= SECOND_PHASE) {
            boss.enterSecondPhase();
            startIntroduction(EntityAbyssalCustodian.TRANSITION, TRANSITION, "phase");
        } else {
            select();
        }
        boss.lookAt(target);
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

    boolean compressing() { return attack == Attack.COMPRESSION; }

    int pressureOn(EntityPlayer diver) {
        if (target != diver) return 0;
        return attack == Attack.STRIKE || attack == Attack.PRESSURE ? 2 : 1;
    }

    void disengage() {
        if (attack != null) cooldown[attack.ordinal()] = Math.max(30, cooldown[attack.ordinal()]);
        attack = null;
        destination = null;
        maneuver = null;
        aggressor = null;
        meleeHits = projectileHits = 0;
        introductionLength = 0;
        target = null;
        boss.lookAt(null);
        boss.pose(EntityAbyssalCustodian.DORMANT, 0);
    }

    private void moveHome() {
        CustodianArena arena = boss.arena();
        double offset = Math.sin(boss.ticksExisted * 0.027);
        boss.steer(arena.x + offset * 1.7, arena.y + offset * 0.65, arena.z, PATROL);
    }

    private void face() {
        Vec3D center = CustodianGeometry.center(target);
        SwimRoute.face(boss, center.xCoord - boss.posX, center.yCoord - boss.boundingBox.minY - SHOULDER_Y,
                center.zCoord - boss.posZ);
    }

    private void select() {
        CustodianArena arena = boss.arena();
        if (!arena.contains(boss.posX, boss.boundingBox.minY, boss.posZ, HEIGHT)) {
            moveHome();
            return;
        }
        Vec3D center = CustodianGeometry.center(target);
        double distance = boss.getDistance(center.xCoord, center.yCoord - SHOULDER_Y, center.zCoord);
        boolean visible = CustodianGeometry.visible(boss.worldObj, center(), center);
        int now = boss.ticksExisted;
        if (maneuver != null && now < maneuverEnd) {
            swimManeuver();
            return;
        }
        maneuver = null;
        boolean melee = underMeleePressure();
        boolean ranged = underProjectilePressure();
        if (now >= nextEvasion && (melee || ranged)) {
            spendEvasion();
            if (melee && visible && distance < 4 && ready(Attack.PRESSURE)) {
                begin(Attack.PRESSURE);
                return;
            }
            if (ranged && prefersCompression()) {
                begin(Attack.COMPRESSION);
                return;
            }
            if (ranged && ready(Attack.BLINK) && boss.worldObj.rand.nextBoolean()) {
                destination = landing();
                if (destination != null) {
                    begin(Attack.BLINK);
                    return;
                }
            }
            if (ready(Attack.COMPRESSION) && (boss.secondPhase() || boss.worldObj.rand.nextBoolean())) {
                begin(Attack.COMPRESSION);
                return;
            }
            startManeuver(melee, true);
            if (maneuver != null) {
                swimManeuver();
                return;
            }
        }
        int[] weights = new int[Attack.values().length];
        if (visible && distance < STRIKE_REACH + 0.35) {
            aim(-side);
            if (CustodianGeometry.clearReach(boss.worldObj, CustodianGeometry.shoulder(boss, -side, yaw), yaw, pitch)
                    >= Math.max(0.15, distance - 0.55)) weights[Attack.STRIKE.ordinal()] = distance < 4 ? 9 : 6;
        }
        if (visible && distance < PRESSURE_RADIUS && cooldown[Attack.PRESSURE.ordinal()] == 0)
            weights[Attack.PRESSURE.ordinal()] = distance < 3.2 ? 7 : 2;
        if (ready(Attack.BLINK) && (distance > 5 || boss.secondPhase()) && (now & 7) == 0)
            weights[Attack.BLINK.ordinal()] = boss.secondPhase() ? 7 : 4;
        if (visible && distance > 3 && cooldown[Attack.RESONANCE.ordinal()] == 0
                && GuardianEncounters.casters(target, true) == 0 && !responders().isEmpty())
            weights[Attack.RESONANCE.ordinal()] = 3;
        if (visible && ready(Attack.COMPRESSION) && distance > 2.5 && distance < 7 && (now & 7) == 0)
            weights[Attack.COMPRESSION.ordinal()] = boss.secondPhase() ? 5 : 2;
        int total = 0;
        for (Attack candidate : Attack.values()) {
            if (candidate == previous) weights[candidate.ordinal()] /= 3;
            if (cooldown[candidate.ordinal()] > 0) weights[candidate.ordinal()] = 0;
            total += weights[candidate.ordinal()];
        }
        if (total > 0) {
            int draw = boss.worldObj.rand.nextInt(total);
            for (Attack candidate : Attack.values()) {
                draw -= weights[candidate.ordinal()];
                if (draw < 0) {
                    if (candidate == Attack.BLINK) {
                        destination = landing();
                        if (destination == null) {
                            cooldown[candidate.ordinal()] = 20;
                            break;
                        }
                    }
                    begin(candidate);
                    return;
                }
            }
        }
        boss.pose(EntityAbyssalCustodian.SWIM, 0);
        if ((!visible || distance < 2.6 || boss.secondPhase() && distance > 5) && (now & 7) == 0) {
            startManeuver(distance < 2.6, false);
            if (maneuver != null) {
                swimManeuver();
                return;
            }
        }
        pursue(center, boss.secondPhase() ? REPOSITION : CRUISE);
    }

    private boolean ready(Attack move) { return cooldown[move.ordinal()] == 0; }

    private boolean prefersCompression() {
        return boss.secondPhase() && ready(Attack.COMPRESSION);
    }

    private boolean underMeleePressure() {
        return aggressor == target && meleeHits >= 2 && boss.ticksExisted - lastMelee <= 75;
    }

    private boolean underProjectilePressure() {
        return aggressor == target && projectileHits >= 2 && boss.ticksExisted - lastProjectile <= 90;
    }

    private void spendEvasion() {
        nextEvasion = boss.ticksExisted + (boss.secondPhase() ? 78 : 96);
        meleeHits = projectileHits = 0;
    }

    private void pursue(Vec3D player, double speed) {
        double dx = boss.posX - player.xCoord, dz = boss.posZ - player.zCoord;
        double range = Math.hypot(dx, dz);
        double offset = Math.min(range, 2.4) / Math.max(0.01, range);
        boss.steer(player.xCoord + dx * offset, player.yCoord - SHOULDER_Y, player.zCoord + dz * offset, speed);
    }

    private void startManeuver(boolean retreat, boolean reactive) {
        CustodianArena arena = boss.arena();
        double away = Math.atan2(boss.posZ - target.posZ, boss.posX - target.posX);
        int side = boss.worldObj.rand.nextBoolean() ? 1 : -1;
        int rise = boss.worldObj.rand.nextBoolean() ? 1 : -1;
        for (int attempt = 0; attempt < 6; attempt++) {
            double angle = away + side * (attempt % 2 == 0 ? 1 : -1) * (retreat ? 0.58 : 1.46);
            double span = reactive ? 4.0 : 2.8;
            double x = arena.xWithin(boss.posX + Math.cos(angle) * span, boss.width);
            double z = arena.zWithin(boss.posZ + Math.sin(angle) * span, boss.width);
            double y = arena.yWithin(boss.boundingBox.minY + rise * (attempt < 2 ? 2.4 : attempt < 4 ? -1.8 : 0.4),
                    boss.height);
            if (boss.getDistanceSq(x, y, z) < 2.25
                    || !SwimRoute.swept(boss, boss.posX, boss.boundingBox.minY, boss.posZ,
                            x - boss.posX, y - boss.boundingBox.minY, z - boss.posZ)) continue;
            maneuver = Vec3D.createVectorHelper(x, y, z);
            maneuverEnd = boss.ticksExisted + (reactive ? 23 : 13) + boss.worldObj.rand.nextInt(8);
            evading = reactive;
            return;
        }
    }

    private void swimManeuver() {
        boss.pose(EntityAbyssalCustodian.SWIM, 0);
        boss.steer(maneuver.xCoord, maneuver.yCoord, maneuver.zCoord, evading ? EVADE : REPOSITION);
    }

    private void begin(Attack selected) {
        attack = selected;
        previous = selected;
        tick = 0;
        struck = false;
        maneuver = null;
        if (selected == Attack.COMPRESSION) {
            expansionCue = false;
        }
        if (selected == Attack.STRIKE) {
            side = -side;
            aim(side);
            boss.strikePose(side, 0, yaw, pitch);
        }
        boss.pose(EntityAbyssalCustodian.ATTACK + selected.ordinal(), 0);
        sound(cue(selected) + "_charge");
    }

    private void advance() {
        if (attack == Attack.COMPRESSION) {
            compression();
            return;
        }
        if (attack != Attack.STRIKE) {
            boss.brake(0.55);
            face();
        }
        boss.pose(EntityAbyssalCustodian.ATTACK + attack.ordinal(), tick);
        if (attack == Attack.BLINK && destination != null && tick >= attack.windup - 6
                && tick < attack.windup && tick % 3 == 0)
            boss.riftParticles(destination.xCoord, destination.yCoord, destination.zCoord, 3);
        if (attack == Attack.STRIKE) {
            if (tick < attack.windup - STRIKE_LOCK) {
                Vec3D player = CustodianGeometry.center(target);
                if (center().distanceTo(player) > 3.4
                        && CustodianGeometry.visible(boss.worldObj, center(), player)) pursue(player, CRUISE);
                else boss.brake(0.6);
                aim(side);
                boss.rotationYaw += Math.max(-13, Math.min(13, EntityAbyssalCustodian.wrap(yaw - boss.rotationYaw)));
            } else if (tick <= attack.windup + attack.active + 14) {
                boss.halt();
                boss.rotationYaw = yaw;
            }
            strike();
        }
        if (tick == attack.windup) {
            sound(cue(attack) + "_release");
            if (attack == Attack.PRESSURE) pressure();
            if (attack == Attack.BLINK) teleport();
            if (attack == Attack.RESONANCE) resonance();
        }
        int recovery = tick - attack.windup - attack.active;
        if (attack == Attack.PRESSURE && recovery == 3 && nearTarget(4)) startManeuver(true, true);
        if (recovery >= (attack == Attack.STRIKE ? 14 : 8) && boss.ticksExisted >= nextEvasion
                && (underMeleePressure() || underProjectilePressure() && !prefersCompression())) {
            startManeuver(underMeleePressure(), true);
            spendEvasion();
        }
        if (recovery >= 3 && maneuver != null && boss.ticksExisted < maneuverEnd) {
            boss.steer(maneuver.xCoord, maneuver.yCoord, maneuver.zCoord, EVADE);
        } else if (recovery >= (attack == Attack.STRIKE ? 14 : 8)
                && (attack != Attack.PRESSURE || recovery >= 18)) {
            pursue(CustodianGeometry.center(target), attack == Attack.BLINK ? CRUISE : PATROL);
        }
        if (++tick >= attack.end()) finish();
    }

    private boolean nearTarget(double radius) {
        return center().distanceTo(CustodianGeometry.center(target)) < radius;
    }

    private void finish() {
        int delay = 12;
        if (attack == Attack.BLINK) delay = boss.secondPhase() ? BLINK_COOLDOWN_TWO : BLINK_COOLDOWN;
        if (attack == Attack.PRESSURE) delay = PRESSURE_COOLDOWN;
        if (attack == Attack.RESONANCE) delay = RESONANCE_COOLDOWN;
        if (attack == Attack.COMPRESSION) delay = boss.secondPhase() ? COMPRESSION_COOLDOWN_TWO : COMPRESSION_COOLDOWN;
        cooldown[attack.ordinal()] = delay;
        attack = null;
    }

    private void compression() {
        Attack move = Attack.COMPRESSION;
        boss.pose(EntityAbyssalCustodian.ATTACK + move.ordinal(), tick);
        if (tick < move.windup) {
            boss.brake(0.55);
            boss.resize(1 - (1 - COMPRESSED_SCALE) * ease((tick + 1F) / move.windup));
        } else if (tick < move.windup + move.active) {
            if (maneuver == null || boss.ticksExisted >= maneuverEnd) {
                maneuver = null;
                startManeuver(tick == move.windup, true);
            }
            if (maneuver != null) boss.steer(maneuver.xCoord, maneuver.yCoord, maneuver.zCoord, EVADE);
            else pursue(CustodianGeometry.center(target), REPOSITION);
        } else {
            maneuver = null;
            float next = Math.min(1, boss.bodyScale() + (1 - COMPRESSED_SCALE) / COMPRESSION_EXPAND);
            if (boss.bodyScale() < 1 && !boss.resize(next)) {
                moveHome();
                return;
            }
            if (!expansionCue) {
                sound("compression_release");
                expansionCue = true;
            }
            boss.brake(0.6);
            if (boss.bodyScale() >= 1 && tick > move.end() - 12) {
                pursue(CustodianGeometry.center(target), PATROL);
            }
        }
        if (++tick >= move.end() && boss.bodyScale() >= 1) finish();
    }

    private void aim(int arm) {
        Vec3D center = CustodianGeometry.center(target);
        double x = center.xCoord - boss.posX, z = center.zCoord - boss.posZ;
        double horizontal = Math.hypot(x, z);
        yaw = (float) Math.toDegrees(Math.atan2(-x, z)
                - Math.asin(Math.max(-0.9, Math.min(0.9, arm * SHOULDER / Math.max(0.01, horizontal)))));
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
            else length = clear * (1 - ease((activeTick - attack.active) / 12F));
        }
        boss.strikePose(side, length, yaw, pitch);
        if (activeTick < 0 || activeTick >= attack.active || struck || length <= 0) return;
        Vec3D end = CustodianGeometry.point(origin, yaw, pitch, length);
        EntityPlayer victim = null;
        double nearest = Double.POSITIVE_INFINITY;
        for (Object object : boss.worldObj.getEntitiesWithinAABB(EntityPlayer.class,
                boss.boundingBox.expand(STRIKE_REACH, STRIKE_REACH, STRIKE_REACH))) {
            EntityPlayer player = (EntityPlayer) object;
            if (!vulnerable(player)) continue;
            double hit = CustodianGeometry.hitDistance(player, origin, end);
            if (hit < nearest) {
                nearest = hit;
                victim = player;
            }
        }
        if (victim != null) {
            struck = true;
            victim.attackEntityFrom(DamageSource.causeMobDamage(boss), STRIKE_DAMAGE);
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
            double y = arena.yWithin(boss.boundingBox.minY + boss.worldObj.rand.nextInt(7) - 3, HEIGHT + 0.3);
            double span = boss.getDistance(x, y, z);
            if (span < BLINK_MIN || span > BLINK_MAX || target.getDistanceSq(x, y, z) < 3 * 3
                    || !arena.landing(boss, x, y, z)) continue;
            Vec3D arrival = Vec3D.createVector(x, y + SHOULDER_Y, z);
            double candidate = -Math.abs(arrival.distanceTo(diver) - 4.8) + Math.abs(y - boss.posY) * 0.45;
            if (CustodianGeometry.visible(boss.worldObj, arrival, diver)) candidate += 2;
            if (candidate <= score) continue;
            score = candidate;
            // The destination must survive the legacy vector pool's per-frame reset.
            best = Vec3D.createVectorHelper(x, y, z);
        }
        return best;
    }

    private void teleport() {
        if (destination == null || target.getDistanceSq(destination.xCoord, destination.yCoord, destination.zCoord) < 9
                || !boss.arena().landing(boss, destination.xCoord, destination.yCoord, destination.zCoord))
            return;
        boss.blink(destination);
        destination = null;
        sound("arrival");
    }

    private List<EntityAbyssalEnderkin> responders() {
        List<EntityAbyssalEnderkin> result = new ArrayList<EntityAbyssalEnderkin>(RESONANCE_LIMIT);
        if (!boss.siteOwned() && !AquaticDevelopment.manual(boss)) return result;
        for (Object object : boss.worldObj.getEntitiesWithinAABB(EntityAbyssalEnderkin.class,
                boss.boundingBox.expand(22, 13, 22))) {
            EntityAbyssalEnderkin minion = (EntityAbyssalEnderkin) object;
            if (!minion.canResonate(boss.siteIdentity(), target, !boss.siteOwned())) continue;
            result.add(minion);
            if (result.size() >= RESONANCE_LIMIT) break;
        }
        return result;
    }

    private void resonance() {
        for (EntityAbyssalEnderkin minion : responders()) minion.resonate(target);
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
            default: throw new AssertionError(value);
        }
    }
}
