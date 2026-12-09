package com.fnc.client.compat;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.GuiIngameForge;
import net.minecraftforge.fml.client.FMLClientHandler;
import org.lwjgl.opengl.GL11;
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
import net.minecraft.scoreboard.Team;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Vec3;
import net.minecraftforge.common.MinecraftForge;

/** Camada de compatibilidade - Minecraft 1.8.9 / Forge 11.15.1.2318 */
public final class Compat {
    public static final String MC_VERSION = "1.8.9";
    /** 1.8.9 tem os ganchos de renderizacao (animacoes 1.7, motion blur, tela esticada). */
    public static final boolean SUPPORTS_RENDER_HOOKS = true;
    static final ResourceLocation FNC_TAG = new ResourceLocation("fncclient", "textures/gui/fnc_tag.png");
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

    public static int scaleFactor() {
        return new ScaledResolution(mc).getScaleFactor();
    }

    public static int displayHeight() {
        return mc.displayHeight;
    }

    /** Desenha uma imagem (ResourceLocation) esticada no retangulo. */
    public static void drawTexture(ResourceLocation tex, int x, int y, int w, int h, float alpha) {
        mc.getTextureManager().bindTexture(tex);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        GlStateManager.enableTexture2D();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.enableAlpha();
        GlStateManager.color(1f, 1f, 1f, alpha);
        Gui.drawModalRectWithCustomSizedTexture(x, y, 0, 0, w, h, w, h);
        resetColor();
    }

    public static void connectToServer(GuiScreen parent, String name, String address) {
        FMLClientHandler.instance().connectToServer(parent, new ServerData(name, address, false));
    }

    public static void setHitboxes(boolean on) {
        RenderManager rm = mc.getRenderManager();
        if (rm != null) rm.setDebugBoundingBox(on);
    }

    /** Troca o HUD do Forge pelo nosso (para personalizar o placar). */
    public static void installIngameGui() {
        if (mc.ingameGUI != null && mc.ingameGUI.getClass() == GuiIngameForge.class) {
            mc.ingameGUI = new FNCIngameGui(mc);
        }
    }

    /** Linhas 3D (pares de pontos x,y,z relativos a camera). */
    public static void drawLines(double[] pts, int color, float width) {
        GlStateManager.pushMatrix();
        GlStateManager.disableTexture2D();
        GlStateManager.disableLighting();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.depthMask(false);
        GL11.glLineWidth(width);
        GlStateManager.color(((color >> 16) & 255) / 255f, ((color >> 8) & 255) / 255f, (color & 255) / 255f, ((color >>> 24) & 255) / 255f);
        GL11.glBegin(GL11.GL_LINES);
        for (int i = 0; i + 2 < pts.length; i += 3) GL11.glVertex3d(pts[i], pts[i + 1], pts[i + 2]);
        GL11.glEnd();
        GL11.glLineWidth(1f);
        GlStateManager.depthMask(true);
        GlStateManager.disableBlend();
        GlStateManager.enableTexture2D();
        GlStateManager.color(1f, 1f, 1f, 1f);
        GlStateManager.popMatrix();
    }

    public static void registerVersionEvents() {
        MinecraftForge.EVENT_BUS.register(new VersionEvents189());
    }

    public static void disposeMotionBlur() {
        VersionEvents189.disposeBlur();
    }

    public static String playerName(EntityPlayer p) {
        return p.getName();
    }

    /** Mesmas regras do Minecraft para mostrar o nome (times, invisivel, distancia). */
    private static boolean nameVisible(EntityPlayer p) {
        if (p == mc.thePlayer) return true;
        if (p.isInvisibleToPlayer(mc.thePlayer) || p.riddenByEntity != null) return false;
        Team t = p.getTeam();
        Team mine = mc.thePlayer.getTeam();
        if (t != null) {
            Team.EnumVisible v = t.getNameTagVisibility();
            if (v == Team.EnumVisible.NEVER) return false;
            if (v == Team.EnumVisible.HIDE_FOR_OTHER_TEAMS && (mine == null || !t.isSameTeam(mine))) return false;
            if (v == Team.EnumVisible.HIDE_FOR_OWN_TEAM && mine != null && t.isSameTeam(mine)) return false;
        }
        Entity view = mc.getRenderViewEntity();
        double d = view == null ? 0 : p.getDistanceSqToEntity(view);
        float max = p.isSneaking() ? 32f : 64f;
        return d < max * max;
    }

    /** Desenha o icone FNC a esquerda do nome do jogador (x,y,z relativos a camera). */
    public static void drawNametagIcon(EntityPlayer p, double x, double y, double z) {
        if (!nameVisible(p)) return;
        boolean self = p == mc.thePlayer;
        RenderManager rm = mc.getRenderManager();
        FontRenderer fr = mc.fontRendererObj;
        String name = p.getDisplayName().getFormattedText();
        int half = fr.getStringWidth(name) / 2;
        float scale = 0.016666668F * 1.6F;
        double yy = y + p.height + 0.5F;
        // Placar "abaixo do nome" empurra o nome para cima
        if (!self && mc.theWorld.getScoreboard().getObjectiveInDisplaySlot(2) != null
                && p.getDistanceSqToEntity(mc.getRenderViewEntity()) < 100) {
            yy += fr.FONT_HEIGHT * 1.15F * scale;
        }
        GlStateManager.pushMatrix();
        GlStateManager.translate((float) x, (float) yy, (float) z);
        GL11.glNormal3f(0.0F, 1.0F, 0.0F);
        GlStateManager.rotate(-rm.playerViewY, 0.0F, 1.0F, 0.0F);
        GlStateManager.rotate(rm.playerViewX, 1.0F, 0.0F, 0.0F);
        GlStateManager.scale(-scale, -scale, scale);
        if (p.isSneaking()) GlStateManager.translate(0.0F, 9.374999F, 0.0F);
        GlStateManager.disableLighting();
        GlStateManager.depthMask(false);
        GlStateManager.disableDepth();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        int iconW = 16;
        int ix = -half - 2 - iconW;
        Gui.drawRect(ix - 1, -1, -half - 1, 8, 0x40000000);
        if (self) Gui.drawRect(-half - 1, -1, half + 1, 8, 0x40000000);
        GlStateManager.enableTexture2D();
        drawTexture(FNC_TAG, ix, 0, iconW, 8, p.isSneaking() ? 0.5f : 1f);
        if (self) fr.drawString(name, -half, 0, 0xFFFFFFFF);
        GlStateManager.enableDepth();
        GlStateManager.depthMask(true);
        GlStateManager.enableLighting();
        GlStateManager.disableBlend();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.popMatrix();
    }

    private static boolean armorInstalled;

    /** Armadura vermelha ao tomar hit (1.7): troca a camada de armadura dos jogadores. */
    public static void installArmorLayers() {
        if (armorInstalled || mc.getRenderManager() == null) return;
        armorInstalled = true;
        try {
            java.lang.reflect.Field f = net.minecraftforge.fml.relauncher.ReflectionHelper.findField(
                    net.minecraft.client.renderer.entity.RendererLivingEntity.class, "layerRenderers", "field_177097_h");
            f.setAccessible(true);
            for (net.minecraft.client.renderer.entity.RenderPlayer rp : mc.getRenderManager().getSkinMap().values()) {
                @SuppressWarnings("unchecked")
                java.util.List<Object> layers = (java.util.List<Object>) f.get(rp);
                for (int i = 0; i < layers.size(); i++) {
                    if (layers.get(i).getClass() == net.minecraft.client.renderer.entity.layers.LayerBipedArmor.class) {
                        layers.set(i, new FNCArmorLayer(rp));
                    }
                }
            }
        } catch (Throwable t) {
            System.err.println("[FNC] Armadura vermelha 1.7 desativada: " + t);
        }
    }
}
