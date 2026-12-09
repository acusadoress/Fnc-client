package com.fnc.client.compat;

import cpw.mods.fml.client.FMLClientHandler;
import cpw.mods.fml.common.FMLCommonHandler;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.util.ResourceLocation;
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
import net.minecraft.scoreboard.ScorePlayerTeam;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.Vec3;
import net.minecraftforge.common.MinecraftForge;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

/** Camada de compatibilidade - Minecraft 1.7.10 / Forge 10.13.4.1614 */
public final class Compat {
    public static final String MC_VERSION = "1.7.10";
    /** Na 1.7.10 nao temos esses ganchos (e as animacoes ja sao as da 1.7). */
    public static final boolean SUPPORTS_RENDER_HOOKS = false;
    private static final ResourceLocation FNC_TAG = new ResourceLocation("fncclient", "textures/gui/fnc_tag.png");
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

    public static int scaleFactor() {
        return new ScaledResolution(mc, mc.displayWidth, mc.displayHeight).getScaleFactor();
    }

    public static int displayHeight() {
        return mc.displayHeight;
    }

    /** Desenha uma imagem (ResourceLocation) esticada no retangulo. */
    public static void drawTexture(ResourceLocation tex, int x, int y, int w, int h, float alpha) {
        mc.getTextureManager().bindTexture(tex);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glColor4f(1f, 1f, 1f, alpha);
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        t.addVertexWithUV(x, y + h, 0, 0, 1);
        t.addVertexWithUV(x + w, y + h, 0, 1, 1);
        t.addVertexWithUV(x + w, y, 0, 1, 0);
        t.addVertexWithUV(x, y, 0, 0, 0);
        t.draw();
        resetColor();
    }

    public static void connectToServer(GuiScreen parent, String name, String address) {
        FMLClientHandler.instance().connectToServer(parent, new ServerData(name, address));
    }

    public static void setHitboxes(boolean on) {
        RenderManager.debugBoundingBox = on;
    }

    /** Na 1.7.10 o placar personalizado nao e suportado (mantem o HUD do Forge). */
    public static void installIngameGui() {
    }

    /** Linhas 3D (pares de pontos x,y,z relativos a camera). */
    public static void drawLines(double[] pts, int color, float width) {
        GL11.glPushMatrix();
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glDepthMask(false);
        GL11.glLineWidth(width);
        GL11.glColor4f(((color >> 16) & 255) / 255f, ((color >> 8) & 255) / 255f, (color & 255) / 255f, ((color >>> 24) & 255) / 255f);
        GL11.glBegin(GL11.GL_LINES);
        for (int i = 0; i + 2 < pts.length; i += 3) GL11.glVertex3d(pts[i], pts[i + 1], pts[i + 2]);
        GL11.glEnd();
        GL11.glLineWidth(1f);
        GL11.glDepthMask(true);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glColor4f(1f, 1f, 1f, 1f);
        GL11.glPopMatrix();
    }

    public static void registerVersionEvents() {
    }

    public static void disposeMotionBlur() {
    }

    public static String playerName(EntityPlayer p) {
        return p.getCommandSenderName();
    }

    /** Desenha o icone FNC a esquerda do nome do jogador (x,y,z relativos a camera). */
    public static void drawNametagIcon(EntityPlayer p, double x, double y, double z) {
        boolean self = p == mc.thePlayer;
        if (!self) {
            if (p.isInvisibleToPlayer(mc.thePlayer) || p.riddenByEntity != null) return;
            double d = mc.renderViewEntity == null ? 0 : p.getDistanceSqToEntity(mc.renderViewEntity);
            float max = p.isSneaking() ? 32f : 64f;
            if (d >= max * max) return;
        }
        RenderManager rm = RenderManager.instance;
        FontRenderer fr = mc.fontRenderer;
        String name = ScorePlayerTeam.formatPlayerName(p.getTeam(), p.getCommandSenderName());
        int half = fr.getStringWidth(name) / 2;
        float scale = 0.016666668F * 1.6F;
        GL11.glPushMatrix();
        GL11.glTranslatef((float) x, (float) (y + p.height + 0.5F), (float) z);
        GL11.glNormal3f(0.0F, 1.0F, 0.0F);
        GL11.glRotatef(-rm.playerViewY, 0.0F, 1.0F, 0.0F);
        GL11.glRotatef(rm.playerViewX, 1.0F, 0.0F, 0.0F);
        GL11.glScalef(-scale, -scale, scale);
        if (p.isSneaking()) GL11.glTranslatef(0.0F, 9.374999F, 0.0F);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDepthMask(false);
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        int iconW = 16;
        int ix = -half - 2 - iconW;
        Gui.drawRect(ix - 1, -1, -half - 1, 8, 0x40000000);
        if (self) Gui.drawRect(-half - 1, -1, half + 1, 8, 0x40000000);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        drawTexture(FNC_TAG, ix, 0, iconW, 8, p.isSneaking() ? 0.5f : 1f);
        if (self) fr.drawString(name, -half, 0, 0xFFFFFFFF);
        GL11.glEnable(GL11.GL_DEPTH_TEST);
        GL11.glDepthMask(true);
        GL11.glEnable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        GL11.glPopMatrix();
    }

    /** Na 1.7.10 a armadura ja fica vermelha (comportamento original). */
    public static void installArmorLayers() {
    }

    /** Nicks de todos os jogadores da lista do TAB (copia segura para outra thread). */
    public static java.util.List<String> tabNames() {
        java.util.List<String> out = new java.util.ArrayList<String>();
        try {
            NetHandlerPlayClient nh = mc.getNetHandler();
            if (nh == null || nh.playerInfoList == null) return out;
            for (Object o : nh.playerInfoList.toArray()) {
                GuiPlayerInfo info = (GuiPlayerInfo) o;
                if (info.name != null) out.add(EnumChatFormatting.getTextWithoutFormattingCodes(info.name));
            }
        } catch (Throwable ignored) {
        }
        return out;
    }

    private static boolean autoConnectDone;

    public static boolean autoConnect(GuiScreen parent) {
        if (autoConnectDone) return false;
        autoConnectDone = true;
        String srv = System.getProperty("fnc.server", "").trim();
        if (srv.isEmpty()) return false;
        connectToServer(parent, "Servidor", srv);
        return true;
    }

    public static int getClouds() {
        return mc.gameSettings.clouds ? 1 : 0;
    }

    public static void setClouds(int v) {
        mc.gameSettings.clouds = v != 0;
    }

    /** A 1.7.10 nao tem opcao de sombras das entidades. */
    public static boolean getEntityShadows() {
        return true;
    }

    public static void setEntityShadows(boolean v) {
    }

    /** A 1.7.10 nao tem armor stand. */
    public static boolean isArmorStand(Entity e) {
        return false;
    }

    /** Block Overlay: desenha o contorno personalizado. @return true se desenhou (cancela o vanilla). */
    public static boolean drawBlockOverlay(net.minecraft.util.MovingObjectPosition target, EntityPlayer player, float pt,
                                           com.fnc.client.module.impl.QolModules.BlockOverlay cfg) {
        if (target == null || target.typeOfHit != net.minecraft.util.MovingObjectPosition.MovingObjectType.BLOCK) return false;
        int bx = target.blockX, by = target.blockY, bz = target.blockZ;
        net.minecraft.block.Block block = mc.theWorld.getBlock(bx, by, bz);
        if (block.getMaterial() == net.minecraft.block.material.Material.air) return false;
        block.setBlockBoundsBasedOnState(mc.theWorld, bx, by, bz);
        double x = player.lastTickPosX + (player.posX - player.lastTickPosX) * pt;
        double y = player.lastTickPosY + (player.posY - player.lastTickPosY) * pt;
        double z = player.lastTickPosZ + (player.posZ - player.lastTickPosZ) * pt;
        net.minecraft.util.AxisAlignedBB bb = block.getSelectedBoundingBoxFromPool(mc.theWorld, bx, by, bz)
                .expand(0.002D, 0.002D, 0.002D).getOffsetBoundingBox(-x, -y, -z);
        int c = cfg.outlineColor();
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glDepthMask(false);
        if (cfg.fill.get()) {
            GL11.glDisable(GL11.GL_CULL_FACE);
            glColor(c, (float) (cfg.fillAlpha.get() / 100.0));
            filledBox(bb);
            GL11.glEnable(GL11.GL_CULL_FACE);
        }
        GL11.glLineWidth(cfg.width.getFloat());
        glColor(c, 0.9f);
        net.minecraft.client.renderer.RenderGlobal.drawOutlinedBoundingBox(bb, -1);
        GL11.glLineWidth(1f);
        GL11.glDepthMask(true);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glColor4f(1f, 1f, 1f, 1f);
        return true;
    }

    private static void filledBox(net.minecraft.util.AxisAlignedBB b) {
        GL11.glBegin(GL11.GL_QUADS);
        // baixo
        GL11.glVertex3d(b.minX, b.minY, b.minZ); GL11.glVertex3d(b.maxX, b.minY, b.minZ); GL11.glVertex3d(b.maxX, b.minY, b.maxZ); GL11.glVertex3d(b.minX, b.minY, b.maxZ);
        // cima
        GL11.glVertex3d(b.minX, b.maxY, b.minZ); GL11.glVertex3d(b.minX, b.maxY, b.maxZ); GL11.glVertex3d(b.maxX, b.maxY, b.maxZ); GL11.glVertex3d(b.maxX, b.maxY, b.minZ);
        // norte
        GL11.glVertex3d(b.minX, b.minY, b.minZ); GL11.glVertex3d(b.minX, b.maxY, b.minZ); GL11.glVertex3d(b.maxX, b.maxY, b.minZ); GL11.glVertex3d(b.maxX, b.minY, b.minZ);
        // sul
        GL11.glVertex3d(b.minX, b.minY, b.maxZ); GL11.glVertex3d(b.maxX, b.minY, b.maxZ); GL11.glVertex3d(b.maxX, b.maxY, b.maxZ); GL11.glVertex3d(b.minX, b.maxY, b.maxZ);
        // oeste
        GL11.glVertex3d(b.minX, b.minY, b.minZ); GL11.glVertex3d(b.minX, b.minY, b.maxZ); GL11.glVertex3d(b.minX, b.maxY, b.maxZ); GL11.glVertex3d(b.minX, b.maxY, b.minZ);
        // leste
        GL11.glVertex3d(b.maxX, b.minY, b.minZ); GL11.glVertex3d(b.maxX, b.maxY, b.minZ); GL11.glVertex3d(b.maxX, b.maxY, b.maxZ); GL11.glVertex3d(b.maxX, b.minY, b.maxZ);
        GL11.glEnd();
    }

    private static void glColor(int c, float alpha) {
        GL11.glColor4f(((c >> 16) & 255) / 255f, ((c >> 8) & 255) / 255f, (c & 255) / 255f, alpha);
    }

    private static java.lang.reflect.Field btnW, btnH;
    private static boolean btnTried;

    private static int buttonField(net.minecraft.client.gui.GuiButton b, boolean w) {
        if (!btnTried) {
            btnTried = true;
            try {
                btnW = cpw.mods.fml.relauncher.ReflectionHelper.findField(net.minecraft.client.gui.GuiButton.class, "width", "field_146120_f");
                btnH = cpw.mods.fml.relauncher.ReflectionHelper.findField(net.minecraft.client.gui.GuiButton.class, "height", "field_146121_g");
                btnW.setAccessible(true);
                btnH.setAccessible(true);
            } catch (Throwable t) {
                btnW = btnH = null;
            }
        }
        try {
            java.lang.reflect.Field f = w ? btnW : btnH;
            if (f != null) return f.getInt(b);
        } catch (Throwable ignored) {
        }
        return w ? 200 : 20;
    }

    /** Largura do botao (o campo e protegido no Minecraft). */
    public static int buttonWidth(net.minecraft.client.gui.GuiButton b) {
        return buttonField(b, true);
    }

    public static int buttonHeight(net.minecraft.client.gui.GuiButton b) {
        return buttonField(b, false);
    }

    /** Na 1.7.10 mantemos a lista original (sem pesquisa). */
    public static boolean installServerList(net.minecraft.client.gui.GuiMultiplayer gui, int top, int bottom) {
        return false;
    }

    public static GuiScreen multiplayerParent(net.minecraft.client.gui.GuiMultiplayer gui) {
        return null;
    }
}
