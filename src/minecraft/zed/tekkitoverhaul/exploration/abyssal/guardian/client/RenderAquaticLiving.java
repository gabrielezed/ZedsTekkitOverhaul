package zed.tekkitoverhaul.exploration.abyssal.guardian.client;

import net.minecraft.src.EntityLiving;
import net.minecraft.src.ModelBase;
import net.minecraft.src.RenderLiving;

/** Keeps the native depth-tested hit tint readable in low underwater light. */
abstract class RenderAquaticLiving extends RenderLiving {
    RenderAquaticLiving(ModelBase model, float shadow) {
        super(model, shadow);
    }

    @Override protected int getColorMultiplier(EntityLiving actor, float brightness, float partial) {
        if ((actor.hurtTime > 0 || actor.deathTime > 0) && brightness < 0.6F) {
            int opacity = (int) ((0.6F - brightness) * 128);
            return opacity << 24 | 0xA81818;
        }
        return super.getColorMultiplier(actor, brightness, partial);
    }
}
