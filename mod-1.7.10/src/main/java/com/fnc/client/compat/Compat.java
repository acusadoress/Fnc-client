package com.fnc.client.compat;

import cpw.mods.fml.common.FMLCommonHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiPlayerInfo;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.network.NetHandlerPlayClient;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.entity.RenderItem;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Vec3;
import net.minecraftforge.common.MinecraftForge;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

/** Camada de compatibilidade - Minecraft 1.7.10 / Forge 10.13.4.1614 */
public final class Compat {
    public static final String MC_VERSION = "1.7.10";
    private static final Minecraft mc = Minecraft.getMinecraft();
    private static RenderItem itemRenderer;

    private Compat() {
    }

    public static void registerEvents(Object handler) {
        // Na 1.7.10 ticks/teclado ficam no barramento do FML e o resto no do Forge
        FMLCommonHandler.instance().bus().register(handler);
        MinecraftForge.EVENT_BUS.register(handler);
    }

    public static FontRenderer font() {
        return mc.fontRenderer;
    }

    /** {largura, altura} em coordenadas escaladas da GUI. */
    public static int[] scaledSize() {
        ScaledResolution sr = new ScaledResolution(mc, mc.displayWidth, mc.displayHeight);
        return new int[]{sr.getScaledWidth(), sr.getScaledHeight()};
    }

    public static void resetColor() {
        GL11.glColor4f(1f, 1f, 1f, 1f);
    }

    public static boolean isKeyDown(KeyBinding kb) {
        return kb != null && kb.getIsKeyPressed();
    }

    public static Vec3 eyes(EntityPlayer p, float pt) {
        return p.getPosition(pt);
    }

    public static Entity viewEntity() {
        return mc.renderViewEntity;
    }

    public static int getPing() {
        if (mc.thePlayer == null) return -1;
        if (mc.isSingleplayer()) return 0;
        NetHandlerPlayClient nh = mc.getNetHandler();
        if (nh == null || nh.playerInfoList == null) return -1;
        String name = mc.thePlayer.getCommandSenderName();
        for (Object o : nh.playerInfoList) {
            GuiPlayerInfo info = (GuiPlayerInfo) o;
            if (info.name != null && info.name.equals(name)) return info.responseTime;
        }
        return -1;
    }

    /** Desenha um item 16x16 na GUI (com contador/durabilidade). */
    public static void renderItem(ItemStack stack, int x, int y) {
        if (stack == null) return;
        if (itemRenderer == null) itemRenderer = new RenderItem();
        GL11.glPushMatrix();
        GL11.glEnable(GL12.GL_RESCALE_NORMAL);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        RenderHelper.enableGUIStandardItemLighting();
        itemRenderer.renderItemAndEffectIntoGUI(mc.fontRenderer, mc.getTextureManager(), stack, x, y);
        itemRenderer.renderItemOverlayIntoGUI(mc.fontRenderer, mc.getTextureManager(), stack, x, y);
        RenderHelper.disableStandardItemLighting();
        GL11.glDisable(GL12.GL_RESCALE_NORMAL);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glEnable(GL11.GL_ALPHA_TEST);
        GL11.glPopMatrix();
        resetColor();
    }

    /** Texto virado para a camera no mundo (x,y,z relativos a camera). Usado no timer de TNT. */
    public static void drawWorldText(String text, double x, double y, double z, int color) {
        RenderManager rm = RenderManager.instance;
        FontRenderer fr = mc.fontRenderer;
        float scale = 0.02666667F * 1.6F;
        GL11.glPushMatrix();
        GL11.glTranslatef((float) x, (float) y, (float) z);
        GL11.glNormal3f(0.0F, 1.0F, 0.0F);
        GL11.glRotatef(-rm.playerViewY, 0.0F, 1.0F, 0.0F);
        float pitch = mc.gameSettings.thirdPersonView == 2 ? -rm.playerViewX : rm.playerViewX;
        GL11.glRotatef(pitch, 1.0F, 0.0F, 0.0F);
        GL11.glScalef(-scale, -scale, scale);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDepthMask(false);
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        int w = fr.getStringWidth(text) / 2;
        Gui.drawRect(-w - 2, -2, w + 2, 9, 0x70000000);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glEnable(GL11.GL_BLEND);
        fr.drawString(text, -w, 0, color);
        GL11.glEnable(GL11.GL_DEPTH_TEST);
        GL11.glDepthMask(true);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        GL11.glPopMatrix();
    }
}
