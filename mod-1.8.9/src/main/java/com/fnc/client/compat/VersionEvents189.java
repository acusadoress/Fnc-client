package com.fnc.client.compat;

import com.fnc.client.FNCMod;
import com.fnc.client.module.ModuleManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.shader.ShaderGroup;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.EntityViewRenderEvent;
import net.minecraftforge.client.event.MouseEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.opengl.GL11;

/** Eventos que so existem na 1.8.9: tela esticada, animacoes 1.7 e motion blur. */
public class VersionEvents189 {
    private final Minecraft mc = Minecraft.getMinecraft();

    // ---------------- Tela esticada ----------------

    /** Quanto esticar na horizontal (1 = normal). */
    private float stretch() {
        if (FNCMod.modules == null || !ModuleManager.aspectRatio.isEnabled() || mc.displayHeight <= 0
                || com.fnc.client.util.Platform.isMobile()) return 1f;
        double screen = mc.displayWidth / (double) mc.displayHeight;
        double target = ModuleManager.aspectRatio.target();
        if (target <= 0.5 || Math.abs(screen - target) < 0.001) return 1f;
        return (float) (screen / target);
    }

    private void applyStretch() {
        float sx = stretch();
        if (sx == 1f) return;
        GlStateManager.matrixMode(GL11.GL_PROJECTION);
        GlStateManager.scale(sx, 1f, 1f);
        GlStateManager.matrixMode(GL11.GL_MODELVIEW);
    }

    /**
     * O Minecraft refaz a projecao antes de desenhar o ceu e o mundo (quando a distancia
     * de renderizacao e 4+), o que apagava o efeito. Por isso esticamos de novo no evento
     * de neblina do terreno (fogMode 0), que vem logo depois disso.
     */
    private boolean stretchPending;

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onCamera(EntityViewRenderEvent.CameraSetup e) {
        applyStretch();
        stretchPending = mc.gameSettings.renderDistanceChunks >= 4;
        smoothSneak(e);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onFog(EntityViewRenderEvent.RenderFogEvent e) {
        if (stretchPending && e.fogMode == 0) {
            stretchPending = false;
            applyStretch();
        }
    }

    // ---------------- Agachar suave (animacao 1.7) ----------------
    private float shownEye = -1f;
    private long lastEyeNanos;

    private void smoothSneak(EntityViewRenderEvent.CameraSetup e) {
        com.fnc.client.module.impl.RenderModules.OldAnimations cfg = ModuleManager.oldAnimations;
        if (cfg == null || !cfg.isEnabled() || !cfg.smoothSneak.get() || mc.thePlayer == null
                || e.entity != mc.thePlayer || mc.gameSettings.thirdPersonView != 0) {
            shownEye = -1f;
            return;
        }
        float target = mc.thePlayer.getEyeHeight();
        long now = System.nanoTime();
        float dt = lastEyeNanos == 0 ? 0f : Math.min(0.1f, (now - lastEyeNanos) / 1.0e9f);
        lastEyeNanos = now;
        if (shownEye < 0f || Math.abs(target - shownEye) > 0.5f) shownEye = target;
        // aproxima a altura da camera do valor real em ~0.1 s
        shownEye += (target - shownEye) * Math.min(1f, dt * 14f);
        float offset = target - shownEye;
        if (Math.abs(offset) < 0.0005f) return;
        // aplica as rotacoes aqui e desloca no eixo Y do mundo (o vanilla depois faz translate(0,-eye,0))
        GlStateManager.rotate(e.roll, 0.0F, 0.0F, 1.0F);
        GlStateManager.rotate(e.pitch, 1.0F, 0.0F, 0.0F);
        GlStateManager.rotate(e.yaw, 0.0F, 1.0F, 0.0F);
        GlStateManager.translate(0.0F, offset, 0.0F);
        e.roll = 0f;
        e.pitch = 0f;
        e.yaw = 0f;
    }

    private int savedClouds = -1;

    @SubscribeEvent
    public void onRenderTick(TickEvent.RenderTickEvent e) {
        // As nuvens usam outra projecao e ficariam tortas com a tela esticada: escondemos durante o frame
        if (e.phase == TickEvent.Phase.START) {
            // Defendendo + segurando o ataque mirando num bloco: braco continua batendo (igual 1.7)
            if (FNCMod.modules != null && mc.thePlayer != null && mc.currentScreen == null
                    && mc.gameSettings.keyBindAttack.isKeyDown()) OldAnimations189.localSwing();
            if (stretch() != 1f && mc.gameSettings != null) {
                savedClouds = mc.gameSettings.clouds;
                mc.gameSettings.clouds = 0;
            }
        } else if (savedClouds >= 0) {
            mc.gameSettings.clouds = savedClouds;
            savedClouds = -1;
        }
    }

    // ---------------- Mao (tela esticada + animacoes 1.7) ----------------

    @SubscribeEvent
    public void onRenderHand(RenderHandEvent e) {
        if (FNCMod.modules == null) return;
        if (OldAnimations189.render(e.partialTicks, stretch())) e.setCanceled(true);
    }

    @SubscribeEvent
    public void onMouse(MouseEvent e) {
        if (FNCMod.modules != null && e.button == 0 && e.buttonstate) OldAnimations189.localSwing();
    }

    // ---------------- Motion blur ----------------
    private static ShaderGroup blur;
    private static int blurLevel = -1, blurW, blurH;

    static void disposeBlur() {
        if (blur != null) {
            try {
                blur.deleteShaderGroup();
            } catch (Throwable ignored) {
            }
            blur = null;
        }
        blurLevel = -1;
    }

    @SubscribeEvent
    public void onOverlayPre(RenderGameOverlayEvent.Pre e) {
        if (e.type != RenderGameOverlayEvent.ElementType.ALL || FNCMod.modules == null) return;
        if (!ModuleManager.motionBlur.isEnabled() || com.fnc.client.util.Platform.isMobile()
                || !OpenGlHelper.shadersSupported || !OpenGlHelper.isFramebufferEnabled()) {
            if (blur != null) disposeBlur();
            return;
        }
        try {
            int level = ModuleManager.motionBlur.amount.getInt();
            if (blur == null || level != blurLevel) {
                disposeBlur();
                blur = new ShaderGroup(mc.getTextureManager(), mc.getResourceManager(), mc.getFramebuffer(),
                        new ResourceLocation("fncclient", "shaders/post/motionblur_" + level + ".json"));
                blurLevel = level;
                blurW = blurH = -1;
            }
            if (blurW != mc.displayWidth || blurH != mc.displayHeight) {
                blur.createBindFramebuffers(mc.displayWidth, mc.displayHeight);
                blurW = mc.displayWidth;
                blurH = mc.displayHeight;
            }
            GlStateManager.matrixMode(GL11.GL_TEXTURE);
            GlStateManager.pushMatrix();
            GlStateManager.loadIdentity();
            blur.loadShaderGroup(e.partialTicks);
            GlStateManager.matrixMode(GL11.GL_TEXTURE);
            GlStateManager.popMatrix();
        } catch (Throwable t) {
            System.err.println("[FNC] Motion blur desligado por erro: " + t);
            disposeBlur();
            ModuleManager.motionBlur.setEnabled(false);
        } finally {
            // volta para a tela normal do HUD
            mc.getFramebuffer().bindFramebuffer(true);
            mc.entityRenderer.setupOverlayRendering();
            GlStateManager.enableBlend();
            GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
            GlStateManager.enableAlpha();
            GlStateManager.enableTexture2D();
            GlStateManager.color(1f, 1f, 1f, 1f);
        }
    }
}
