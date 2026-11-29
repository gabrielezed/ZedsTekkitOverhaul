package zed.tekkitoverhaul.exploration.abyssal.guardian.client;

import net.minecraft.src.Entity;
import net.minecraft.src.ModelBase;
import net.minecraft.src.ModelRenderer;
import org.lwjgl.opengl.GL11;
import zed.tekkitoverhaul.exploration.abyssal.guardian.CustodianBalance;
import zed.tekkitoverhaul.exploration.abyssal.guardian.CustodianBalance.Attack;
import zed.tekkitoverhaul.exploration.abyssal.guardian.EntityAbyssalCustodian;
import zed.tekkitoverhaul.exploration.abyssal.guardian.SwimAnimation;

final class CustodianModel extends ModelBase {
    private final boolean eyes;
    private final ModelRenderer head, neck, torso, hips;
    private final ModelRenderer[] mantle = new ModelRenderer[2];
    private final ModelRenderer[] upper = new ModelRenderer[2], fore = new ModelRenderer[2], hands = new ModelRenderer[2];
    private final ModelRenderer[] tentacle = new ModelRenderer[4], joint = new ModelRenderer[4],
            taper = new ModelRenderer[4], tip = new ModelRenderer[4];
    private float partial;

    CustodianModel(boolean eyes) {
        this.eyes = eyes;
        textureWidth = textureHeight = 128;
        head = box(0, 0, -8, -13, -8, 16, 13, 14);
        neck = box(102, 0, -3, -7, -3, 6, 8, 6);
        torso = box(0, 29, -7, 0, -5, 14, 22, 10);
        hips = box(58, 29, -6, 0, -5, 12, 7, 10);
        for (int i = 0; i < 2; i++) {
            mantle[i] = box(103, 30, -2, 0, -4, 4, 12, 8);
            upper[i] = box(0, 65, -2.5F, 0, -2.5F, 5, 13, 5);
            fore[i] = box(22, 65, -2, 0, -2, 4, 12, 4);
            hands[i] = box(40, 65, -1.5F, 0, -1.5F, 3, 5, 3);
        }
        for (int i = 0; i < 4; i++) {
            tentacle[i] = box(0, 90, -3, 0, -2.5F, 6, 12, 5);
            joint[i] = box(23, 90, -2, 0, -2, 4, 11, 4);
            taper[i] = box(41, 90, -1.5F, 0, -1.5F, 3, 10, 3);
            tip[i] = box(55, 90, -1, 0, -1, 2, 9, 2);
            tentacle[i].addChild(joint[i]);
            joint[i].addChild(taper[i]);
            taper[i].addChild(tip[i]);
            tentacle[i].setRotationPoint(CustodianBalance.tentacleX(i), CustodianBalance.SWEEP_ROOT_Y - 22,
                    CustodianBalance.tentacleZ(i));
            joint[i].setRotationPoint(0, 11.3F, 0);
            taper[i].setRotationPoint(0, 10.5F, 0);
            tip[i].setRotationPoint(0, 9.5F, 0);
        }
    }

    private ModelRenderer box(int u, int v, float x, float y, float z, int width, int height, int depth) {
        return new ModelRenderer(this, u, v).addBox(x, y, z, width, height, depth);
    }

    @Override public void setLivingAnimations(net.minecraft.src.EntityLiving actor, float stride, float swing, float partial) {
        this.partial = partial;
    }

    @Override public void render(Entity actor, float stride, float swing, float age, float yaw, float pitch, float scale) {
        EntityAbyssalCustodian boss = (EntityAbyssalCustodian) actor;
        int state = boss.pose();
        float tick = boss.animationTick(partial);
        float wave = (float) Math.sin(age * 0.095);
        float contraction = state == EntityAbyssalCustodian.DORMANT ? 0.24F + 0.08F * wave : 0;
        float spread = 0, lift = 0, lunge = 0, posture = 0;
        float compressed = (1 - boss.animatedScale(partial)) / (1 - CustodianBalance.COMPRESSED_SCALE);
        contraction += compressed * 0.65F;
        float torsoTop = (float) (24 - CustodianBalance.SHOULDER_Y * 16);
        float pelvis = torsoTop + 22;
        Attack attack = state >= EntityAbyssalCustodian.ATTACK ? Attack.values()[state - EntityAbyssalCustodian.ATTACK] : null;
        if (state == EntityAbyssalCustodian.AWAKEN || state == EntityAbyssalCustodian.TRANSITION) {
            int length = state == EntityAbyssalCustodian.AWAKEN ? CustodianBalance.AWAKEN : CustodianBalance.TRANSITION;
            float opening = CustodianBalance.ease(tick / 8) * CustodianBalance.ease((length - tick) / 8);
            if (state == EntityAbyssalCustodian.AWAKEN)
                contraction = (0.24F + 0.08F * wave) * (1 - CustodianBalance.ease(tick / 12));
            if (state == EntityAbyssalCustodian.TRANSITION) {
                contraction += opening * 0.93F;
                lift = opening * 0.48F;
                posture = opening * 0.22F;
            } else {
                spread = opening;
                lift = opening * 0.6F;
                posture = -opening * 0.17F;
            }
        }
        if (attack != null) {
            float windup = CustodianBalance.ease(tick / attack.windup);
            float recovery = 1 - CustodianBalance.ease((tick - attack.windup - attack.active + 1) / attack.recover);
            if (attack == Attack.STRIKE || attack == Attack.LUNGE) {
                lunge = windup * recovery;
            } else if (attack == Attack.PRESSURE) {
                float discharge = CustodianBalance.ease((tick - attack.windup + 1) / 4);
                contraction = windup * (1 - discharge);
                spread = discharge * recovery;
            } else if (attack == Attack.BLINK) {
                float arrival = CustodianBalance.ease((tick - attack.windup) / 7);
                contraction = windup * (1 - arrival);
                spread = arrival * CustodianBalance.ease((attack.end() - tick) / 9);
                posture = -0.20F * spread;
            } else if (attack == Attack.SWEEP) {
                contraction += windup * recovery * 0.66F;
                posture = windup * recovery * 0.12F;
            } else if (attack == Attack.RESONANCE) {
                lift = spread = windup * recovery;
                posture = 0.13F * lift;
            }
        }
        float collapse = CustodianBalance.ease(boss.deathTime / 17F);
        if (boss.deathTime > 0) {
            contraction = collapse;
            spread = lift = lunge = posture = 0;
        }
        float flinch = AquaticHurtPose.recoil(boss, partial, 0);
        float trailFlinch = AquaticHurtPose.recoil(boss, partial, 2);
        float lateral = AquaticHurtPose.lateral(boss);
        float backward = AquaticHurtPose.backward(boss);
        float alignment = CustodianBalance.physicalAlignment(attack, tick) * (1 - collapse);
        SwimAnimation swim = boss.swimAnimation();
        float rhythm = swim == null ? age * 0.115F : swim.phase(partial);
        float thrust = swim == null ? (float) Math.min(1, Math.hypot(boss.motionX, boss.motionZ) * 4) : swim.effort(partial);
        float vertical = swim == null ? 0 : -swim.climb(partial) * 1.25F;
        float bank = swim == null ? 0 : swim.bank(partial);
        float forward = swim == null ? 0 : swim.forward(partial);
        float sideSlip = swim == null ? 0 : swim.slip(partial);
        float chargeLean = attack == Attack.LUNGE ? alignment : 0;
        float pivot = mix(pelvis, torsoTop, chargeLean);
        float lean = (vertical - forward * 0.95F + posture + 0.20F * contraction) * (1 - alignment) - 0.36F * chargeLean;
        GL11.glPushMatrix();
        float size = boss.animatedScale(partial);
        GL11.glTranslatef(0, 24 * scale, 0);
        GL11.glScalef(size, size, size);
        GL11.glTranslatef(0, -24 * scale, 0);
        GL11.glTranslatef(0, pivot * scale, 0);
        // Preserve the world-aligned strike rig from commitment through recoil.
        GL11.glRotatef((float) Math.toDegrees(lean) + 12 * backward * flinch * (1 - alignment), 1, 0, 0);
        GL11.glRotatef((bank * 57.29578F + sideSlip * 35 - 12 * lateral * flinch) * (1 - alignment), 0, 0, 1);
        GL11.glTranslatef(0, -pivot * scale, 0);
        head.setRotationPoint(0, torsoTop - 5, 0);
        head.rotateAngleY = boss.animatedGaze(partial) * 0.017453292F;
        head.rotateAngleX = Math.max(-0.60F, Math.min(0.60F, boss.animatedGazePitch(partial) * 0.017453292F - lean))
                - (0.14F + 0.32F * backward) * flinch;
        head.rotateAngleZ = -0.24F * lateral * flinch;
        head.render(scale);
        if (!eyes) {
            neck.setRotationPoint(0, torsoTop - 1, 0);
            torso.setRotationPoint(0, torsoTop, 0);
            neck.render(scale);
            torso.render(scale);
            for (int i = 0; i < 2; i++) {
                float sign = i == 0 ? -1 : 1;
                mantle[i].setRotationPoint(sign * 6.2F, torsoTop + 1, 1.5F);
                mantle[i].rotateAngleZ = -sign * (0.18F + 0.18F * spread - 0.13F * contraction);
                mantle[i].rotateAngleX = 0.13F + 0.1F * wave + 0.16F * thrust;
                mantle[i].render(scale);
            }
            hips.setRotationPoint(0, pelvis, 0);
            float sweep = attack == Attack.SWEEP ? CustodianBalance.ease((tick - attack.windup + 7) / 7)
                    * (1 - CustodianBalance.ease((tick - attack.windup - attack.active + 1) / 10)) * (1 - collapse) : 0;
            for (int i = 0; i < 4; i++) {
                float sign = i % 2 == 0 ? -1 : 1;
                float end = i < 2 ? -1 : 1;
                // Each limb receives the stroke at a different phase, with the tips trailing the roots.
                float phase = rhythm + i * 1.31F;
                float rootPulse = (float) Math.sin(phase);
                float midPulse = (float) Math.sin(phase - 0.60F);
                float latePulse = (float) Math.sin(phase - 1.35F);
                float tipPulse = (float) Math.sin(phase - 2.15F);
                float trailing = forward * 1.85F - vertical * 0.22F;
                float stroke = (0.15F + 0.09F * thrust + 0.07F * spread) * (1 - collapse);
                float curl = contraction * (i < 2 ? 1.00F : 0.76F);
                tentacle[i].rotateAngleX = end * (-0.42F - 0.35F * spread) + rootPulse * stroke + trailing;
                tentacle[i].rotateAngleZ = sign * ((i < 2 ? -0.42F : -0.83F) + curl * 0.48F - spread * 0.48F) - bank * 0.32F;
                joint[i].rotateAngleX = end * (0.16F - curl * 0.74F) + midPulse * stroke * 1.45F
                        + trailing * 0.46F + (0.32F * backward - 0.15F * end) * flinch;
                joint[i].rotateAngleZ = sign * (0.10F + curl * 0.79F) - bank * 0.56F - sideSlip * 1.15F;
                taper[i].rotateAngleX = end * (0.34F - curl * 0.86F) + latePulse * stroke * 1.7F;
                taper[i].rotateAngleZ = sign * (0.29F + curl * 0.52F + 0.48F * trailFlinch) - bank * 0.76F;
                tip[i].rotateAngleX = end * 0.38F + tipPulse * stroke * 1.96F + (end * 0.24F + 0.32F * backward) * trailFlinch;
                tip[i].rotateAngleZ = sign * (0.15F - 0.15F * latePulse) - bank - sideSlip * 1.45F;
                tentacle[i].rotateAngleY = 0;
                if (sweep > 0) {
                    float yawSweep = CustodianBalance.sweepYaw(tick, boss.strikingArm(), i) * 0.017453292F;
                    tentacle[i].rotateAngleX = mix(tentacle[i].rotateAngleX, -1.5707963F + CustodianBalance.sweepPitch(i), sweep);
                    tentacle[i].rotateAngleY = yawSweep * sweep;
                    tentacle[i].rotateAngleZ *= 1 - sweep;
                    joint[i].rotateAngleX *= 1 - sweep;
                    joint[i].rotateAngleZ *= 1 - sweep;
                    taper[i].rotateAngleX *= 1 - sweep;
                    taper[i].rotateAngleZ *= 1 - sweep;
                    tip[i].rotateAngleX *= 1 - sweep;
                    tip[i].rotateAngleZ *= 1 - sweep;
                }
            }
            hips.render(scale);
            renderTentacles(boss, sweep > 0, tick, scale, pelvis);
            // The charge banks the body around its shoulders while the arms keep the native rig.
            GL11.glTranslatef(0, pivot * scale, 0);
            GL11.glRotatef(0.36F * chargeLean * 57.29578F, 1, 0, 0);
            GL11.glTranslatef(0, -pivot * scale, 0);
            for (int index = 0; index < 2; index++) {
                int side = index == 0 ? -1 : 1;
                boolean chosen = (attack == Attack.LUNGE || attack == Attack.STRIKE && side == boss.strikingArm())
                        && boss.deathTime == 0;
                float reach = !chosen ? 0 : attack == Attack.LUNGE ? boss.lungeReach(side, partial) : boss.animatedReach(partial);
                float armX = -side * (float) CustodianBalance.SHOULDER * 16;
                float angle = -0.15F + wave * 0.10F - lift * 2.45F - contraction * 0.65F;
                float out = side * (0.36F + 0.44F * spread - 0.20F * contraction);
                float bend = -0.28F - 0.58F * contraction;
                if (chosen) {
                    angle += lunge * 1.24F;
                    bend -= lunge * 0.8F;
                }
                float units = 30;
                float commit = chosen ? CustodianBalance.ease((tick - attack.windup + 2) / 2)
                        * (1 - CustodianBalance.ease((tick - attack.windup - attack.active + 1) / 9)) : 0;
                angle -= (0.28F + side * 0.25F * lateral) * flinch;
                bend -= 0.73F * flinch;
                if (commit > 0) {
                    float locked = -1.5707963F + boss.animatedPitch(partial) * 0.017453292F;
                    angle = mix(angle, locked, commit);
                    out *= 1 - commit;
                    bend *= 1 - commit;
                    units = mix(30, Math.max(0.05F, reach > 0 ? reach * 16 : 30), commit);
                }
                float armYaw = attack == Attack.LUNGE ? -side * CustodianBalance.LUNGE_ARM_ANGLE * commit : 0;
                arm(index, scale, armX, torsoTop, angle, out, bend, units, armYaw);
            }
        }
        GL11.glPopMatrix();
    }

    private void renderTentacles(EntityAbyssalCustodian boss, boolean sweep, float tick, float pixel, float pelvis) {
        for (int i = 0; i < 4; i++) {
            ModelRenderer limb = tentacle[i];
            float shorten = !sweep ? 0 : CustodianBalance.ease((tick - Attack.SWEEP.windup + 1) / 2)
                    * (1 - CustodianBalance.ease((tick - Attack.SWEEP.windup - Attack.SWEEP.active + 1) / 5));
            float reach = mix(1, boss.sweepLength(i, partial), shorten);
            GL11.glPushMatrix();
            GL11.glTranslatef(limb.rotationPointX * pixel, (pelvis + limb.rotationPointY) * pixel,
                    limb.rotationPointZ * pixel);
            GL11.glScalef(Math.max(0.01F, reach), Math.max(0.01F, reach), Math.max(0.01F, reach));
            GL11.glTranslatef(-limb.rotationPointX * pixel, -limb.rotationPointY * pixel, -limb.rotationPointZ * pixel);
            limb.render(pixel);
            GL11.glPopMatrix();
        }
    }

    private static float mix(float from, float to, float t) { return from + (to - from) * t; }

    private void scaled(ModelRenderer part, float pixel, float y, float stretch) {
        GL11.glPushMatrix();
        GL11.glTranslatef(0, y * pixel, 0);
        GL11.glScalef(1, stretch, 1);
        part.render(pixel);
        GL11.glPopMatrix();
    }

    private void arm(int index, float pixel, float x, float y, float pitch, float flare, float bend, float length, float yaw) {
        float first = length * (0.42F - 0.06F * Math.max(0, Math.min(1, (length - 30) / 48)));
        float second = length - first - Math.min(5, length * 0.16F);
        GL11.glPushMatrix();
        GL11.glTranslatef(x * pixel, y * pixel, 0);
        GL11.glRotatef((float) Math.toDegrees(flare), 0, 0, 1);
        GL11.glRotatef(yaw, 0, 1, 0);
        GL11.glRotatef((float) Math.toDegrees(pitch), 1, 0, 0);
        scaled(upper[index], pixel, 0, first / 13);
        GL11.glTranslatef(0, first * pixel, 0);
        GL11.glRotatef((float) Math.toDegrees(bend), 1, 0, 0);
        scaled(fore[index], pixel, 0, second / 12);
        scaled(hands[index], pixel, second, (length - first - second) / 5);
        GL11.glPopMatrix();
    }
}
