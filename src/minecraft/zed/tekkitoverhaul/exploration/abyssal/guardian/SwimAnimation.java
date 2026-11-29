package zed.tekkitoverhaul.exploration.abyssal.guardian;

import net.minecraft.src.EntityLiving;

/** Per-actor locomotion samples shared by the body and its render passes. */
public final class SwimAnimation {
    private float phase, effort, climb, bank, slip, forward;
    private float oldPhase, oldEffort, oldClimb, oldBank, oldSlip, oldForward;

    void tick(EntityLiving actor, float rate) {
        oldPhase = phase;
        oldEffort = effort;
        oldClimb = climb;
        oldBank = bank;
        oldSlip = slip;
        oldForward = forward;

        double dx = actor.posX - actor.prevPosX, dy = actor.posY - actor.prevPosY, dz = actor.posZ - actor.prevPosZ;
        if (dx * dx + dy * dy + dz * dz > 2.25) dx = dy = dz = 0;
        double yaw = Math.toRadians(actor.rotationYaw);
        float turn = EntityAbyssalCustodian.wrap(actor.rotationYaw - actor.prevRotationYaw);
        effort += (Math.min(1, (float) Math.sqrt(dx * dx + dy * dy + dz * dz) * 5.2F) - effort) * 0.24F;
        climb = approach(climb, (float) dy, 0.24F);
        slip = approach(slip, (float) (Math.cos(yaw) * dx + Math.sin(yaw) * dz), 0.21F);
        forward = approach(forward, (float) (-Math.sin(yaw) * dx + Math.cos(yaw) * dz), 0.23F);
        bank = approach(bank, Math.max(-0.32F, Math.min(0.32F, turn * 0.026F + slip * 0.6F)), 0.23F);
        phase += rate * (0.56F + effort * 1.55F);
        if (phase > 64 * Math.PI) {
            phase -= (float) (64 * Math.PI);
            oldPhase -= (float) (64 * Math.PI);
        }
    }

    private static float approach(float from, float to, float weight) { return from + (to - from) * weight; }
    public float phase(float partial) { return approach(oldPhase, phase, partial); }
    public float effort(float partial) { return approach(oldEffort, effort, partial); }
    public float climb(float partial) { return approach(oldClimb, climb, partial); }
    public float bank(float partial) { return approach(oldBank, bank, partial); }
    public float slip(float partial) { return approach(oldSlip, slip, partial); }
    public float forward(float partial) { return approach(oldForward, forward, partial); }
}
