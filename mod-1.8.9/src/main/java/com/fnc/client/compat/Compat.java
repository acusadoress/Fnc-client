package com.fnc.client.compat;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.network.NetHandlerPlayClient;
import net.minecraft.client.network.NetworkPlayerInfo;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Vec3;
import net.minecraftforge.common.MinecraftForge;

/** Camada de compatibilidade - Minecraft 1.8.9 / Forge 11.15.1.2318 */
public final class Compat {
    public static final String MC_VERSION = "1.8.9";
    private static final Minecraft mc = Minecraft.getMinecraft();

    private Compat() {
    }

    public static void registerEvents(Object handler) {
        // Na 1.8.9 o barramento do FML e o do Forge sao o mesmo
        MinecraftForge.EVENT_BUS.register(handler);
    }

    public static FontRenderer font() {
        return mc.fontRendererObj;
    }

    /** {largura, altura} em coordenadas escaladas da GUI. */
    public static int[] scaledSize() {
        ScaledResolution sr = new ScaledResolution(mc);
        return new int[]{sr.getScaledWidth(), sr.getScaledHeight()};
    }

    public static void resetColor() {
        GlStateManager.color(1f, 1f, 1f, 1f);
    }

    public static boolean isKeyDown(KeyBinding kb) {
        return kb != null && kb.isKeyDown();
    }

    public static Vec3 eyes(EntityPlayer p, float pt) {
        return p.getPositionEyes(pt);
    }

    public static Entity viewEntity() {
        return mc.getRenderViewEntity();
    }

    public static int getPing() {
        if (mc.thePlayer == null) return -1;
        if (mc.isSingleplayer()) return 0;
        NetHandlerPlayClient nh = mc.getNetHandler();
        if (nh == null) return -1;
        NetworkPlayerInfo info = nh.getPlayerInfo(mc.thePlayer.getUniqueID());
        return info == null ? -1 : info.getResponseTime();
    }

    /** Desenha um item 16x16 na GUI (com contador/durabilidade). */
    public static void renderItem(ItemStack stack, int x, int y) {
        if (stack == null) return;
        GlStateManager.pushMatrix();
        GlStateManager.enableRescaleNormal();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        RenderHelper.enableGUIStandardItemLighting();
        mc.getRenderItem().renderItemAndEffectIntoGUI(stack, x, y);
        mc.getRenderItem().renderItemOverlays(mc.fontRendererObj, stack, x, y);
        RenderHelper.disableStandardItemLighting();
        GlStateManager.disableRescaleNormal();
        GlStateManager.disableLighting();
        GlStateManager.enableBlend();
        GlStateManager.enableAlpha();
        GlStateManager.popMatrix();
        resetColor();
    }

    /** Texto virado para a camera no mundo (x,y,z relativos a camera). Usado no timer de TNT. */
    public static void drawWorldText(String text, double x, double y, double z, int color) {
        RenderManager rm = mc.getRenderManager();
        FontRenderer fr = mc.fontRendererObj;
        float scale = 0.02666667F * 1.6F;
        GlStateManager.pushMatrix();
        GlStateManager.translate((float) x, (float) y, (float) z);
        org.lwjgl.opengl.GL11.glNormal3f(0.0F, 1.0F, 0.0F);
        GlStateManager.rotate(-rm.playerViewY, 0.0F, 1.0F, 0.0F);
        float pitch = mc.gameSettings.thirdPersonView == 2 ? -rm.playerViewX : rm.playerViewX;
        GlStateManager.rotate(pitch, 1.0F, 0.0F, 0.0F);
        GlStateManager.scale(-scale, -scale, scale);
        GlStateManager.disableLighting();
        GlStateManager.depthMask(false);
        GlStateManager.disableDepth();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        int w = fr.getStringWidth(text) / 2;
        Gui.drawRect(-w - 2, -2, w + 2, 9, 0x70000000);
        GlStateManager.enableTexture2D();
        GlStateManager.enableBlend();
        fr.drawString(text, -w, 0, color);
        GlStateManager.enableDepth();
        GlStateManager.depthMask(true);
        GlStateManager.disableBlend();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.popMatrix();
    }
}
