package zed.tekkitoverhaul.exploration.expedition;

import net.minecraft.src.Item;
import net.minecraft.src.ItemStack;
import net.minecraft.src.forge.IItemRenderer;
import net.minecraft.src.forge.MinecraftForgeClient;
import org.lwjgl.opengl.GL11;

/** Renders the actual hull and equipment meshes as miniature items in native Forge render paths. */
public final class ExpeditionItemModels implements IItemRenderer {
    private static final double[] SCALE = {.136, .95, .95, 1.18, .86};
    private static final double[] CENTER_Y = {-.14, .40, .52, .33, .36};
    private static final double[] CENTER_Z = {0, -.10, 0, -.09, -.435};
    private final int part;

    private ExpeditionItemModels(int part) { this.part = part; }

    public static void register() {
        Item[] items = {ExpeditionRegistry.hull, ExpeditionRegistry.engine, ExpeditionRegistry.helm,
                ExpeditionRegistry.alternator, ExpeditionRegistry.belt};
        for (int i = 0; i < items.length; i++) {
            MinecraftForgeClient.registerItemRenderer(items[i].shiftedIndex, new ExpeditionItemModels(i));
        }
    }

    @Override
    public boolean handleRenderType(ItemStack stack, ItemRenderType type) {
        return type == ItemRenderType.INVENTORY || type == ItemRenderType.ENTITY || type == ItemRenderType.EQUIPPED;
    }

    @Override
    public boolean shouldUseRenderHelper(ItemRenderType type, ItemStack stack, ItemRendererHelper helper) {
        return helper == ItemRendererHelper.INVENTORY_BLOCK || helper == ItemRendererHelper.EQUIPPED_BLOCK
                || helper == ItemRendererHelper.ENTITY_BOBBING || helper == ItemRendererHelper.ENTITY_ROTATION;
    }

    @Override
    public void renderItem(ItemRenderType type, ItemStack stack, Object... data) {
        GL11.glPushMatrix();
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_CURRENT_BIT | GL11.GL_TEXTURE_BIT);
        try {
            GL11.glDisable(GL11.GL_LIGHTING);
            if (type == ItemRenderType.EQUIPPED) GL11.glTranslated(.5, .5, .5);
            double scale = SCALE[part] * (type == ItemRenderType.ENTITY ? .78 : 1);
            GL11.glScaled(scale, scale, scale);
            if (part != 0) GL11.glRotatef(180, 0, 1, 0);
            GL11.glTranslated(part == 4 ? -.5 : 0, -CENTER_Y[part], -CENTER_Z[part]);
            RenderExpeditionBoat.renderPortable(part);
        } finally {
            GL11.glPopAttrib();
            GL11.glPopMatrix();
        }
    }
}
