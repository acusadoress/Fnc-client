package com.fnc.client.compat;

import com.fnc.client.module.ModuleManager;
import com.fnc.client.module.impl.RenderModules;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.ItemRenderer;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.init.Items;
import net.minecraft.item.EnumAction;
import net.minecraft.item.ItemStack;
import net.minecraft.util.BlockPos;
import net.minecraft.util.MathHelper;
import net.minecraftforge.fml.relauncher.ReflectionHelper;

import java.lang.reflect.Field;
import org.lwjgl.opengl.GL11;

/**
 * Animacoes 1.7 na 1.8.9: desenha o item da primeira pessoa com as transformacoes da 1.7
 * (block-hit com o braco balancando, arco e comer com swing). Se algo der errado
 * (campo nao encontrado etc.), desliga sozinho e deixa o Minecraft desenhar normal.
 */
final class OldAnimations189 {
    private static final Minecraft mc = Minecraft.getMinecraft();
    private static Field fItem, fEquip, fPrevEquip;
    private static boolean broken;

    private OldAnimations189() {
    }

    private static boolean init() {
        if (broken) return false;
        if (fItem != null) return true;
        try {
            fItem = ReflectionHelper.findField(ItemRenderer.class, "itemToRender", "field_78453_b");
            fEquip = ReflectionHelper.findField(ItemRenderer.class, "equippedProgress", "field_78454_c");
            fPrevEquip = ReflectionHelper.findField(ItemRenderer.class, "prevEquippedProgress", "field_78451_d");
            fItem.setAccessible(true);
            fEquip.setAccessible(true);
            fPrevEquip.setAccessible(true);
            return true;
        } catch (Throwable t) {
            broken = true;
            System.err.println("[FNC] Animacoes 1.7 desativadas (campos nao encontrados): " + t);
            return false;
        }
    }

    /** @return true se desenhamos o item (e o evento deve ser cancelado). */
    private static java.lang.reflect.Method mFov, mHurt, mBob;
    private static boolean viewTried;

    private static java.lang.reflect.Method method(Class<?> c, Class<?>[] args, String... names) {
        for (String n : names) {
            try {
                java.lang.reflect.Method m = c.getDeclaredMethod(n, args);
                m.setAccessible(true);
                return m;
            } catch (Throwable ignored) {
            }
        }
        return null;
    }

    /**
     * Monta a camera da mao igual o EntityRenderer.renderHand do vanilla. O RenderHandEvent
     * chega ANTES disso, ainda com a camera do mundo: desenhar ali deixava a espada fora do
     * lugar, entrando nos blocos e tremendo junto com a camera (o "blockhit bugado").
     */
    private static void setupHandView(float pt, float stretch) {
        if (!viewTried) {
            viewTried = true;
            Class<?> er = net.minecraft.client.renderer.EntityRenderer.class;
            mFov = method(er, new Class<?>[]{float.class, boolean.class}, "getFOVModifier", "func_78481_a");
            mHurt = method(er, new Class<?>[]{float.class}, "hurtCameraEffect", "func_78482_e");
            mBob = method(er, new Class<?>[]{float.class}, "setupViewBobbing", "func_78475_f");
        }
        GlStateManager.clear(GL11.GL_DEPTH_BUFFER_BIT);
        GlStateManager.matrixMode(GL11.GL_PROJECTION);
        GlStateManager.loadIdentity();
        float fov = 70.0F;
        try {
            if (mFov != null) fov = (Float) mFov.invoke(mc.entityRenderer, pt, false);
        } catch (Throwable ignored) {
        }
        float far = mc.gameSettings.renderDistanceChunks * 16 * 2.0F;
        org.lwjgl.util.glu.Project.gluPerspective(fov, (float) mc.displayWidth / (float) Math.max(1, mc.displayHeight), 0.05F, far);
        if (stretch != 1f) GlStateManager.scale(stretch, 1f, 1f);
        GlStateManager.matrixMode(GL11.GL_MODELVIEW);
        GlStateManager.loadIdentity();
    }

    private static void cameraEffects(float pt) {
        try {
            if (mHurt != null) mHurt.invoke(mc.entityRenderer, pt);
            if (mBob != null && mc.gameSettings.viewBobbing) mBob.invoke(mc.entityRenderer, pt);
        } catch (Throwable ignored) {
        }
    }

    static boolean render(float pt, float stretch) {
        RenderModules.OldAnimations cfg = ModuleManager.oldAnimations;
        if (cfg == null || !cfg.isEnabled() || !init()) return false;
        EntityPlayerSP player = mc.thePlayer;
        if (player == null || mc.gameSettings.thirdPersonView != 0 || mc.gameSettings.hideGUI
                || player.isPlayerSleeping() || player.isSpectator()) return false;
        try {
            ItemRenderer ir = mc.getItemRenderer();
            ItemStack item = (ItemStack) fItem.get(ir);
            if (item == null || item.getItem() == Items.filled_map) return false; // braco/mapa: vanilla
            boolean using = player.getItemInUseCount() > 0;
            EnumAction action = item.getItemUseAction();
            // So assumimos o desenho quando muda algo em relacao a 1.8
            boolean changes = using && ((action == EnumAction.BLOCK && cfg.blockHit.get())
                    || (action == EnumAction.BOW && cfg.bow.get())
                    || ((action == EnumAction.EAT || action == EnumAction.DRINK) && cfg.eating.get()));
            if (!changes) return false;

            float equip = 1.0F - (fPrevEquip.getFloat(ir) + (fEquip.getFloat(ir) - fPrevEquip.getFloat(ir)) * pt);
            float swing = player.getSwingProgress(pt);
            float pitch = player.prevRotationPitch + (player.rotationPitch - player.prevRotationPitch) * pt;
            float yaw = player.prevRotationYaw + (player.rotationYaw - player.prevRotationYaw) * pt;

            setupHandView(pt, stretch);
            GlStateManager.pushMatrix();
            cameraEffects(pt);
            mc.entityRenderer.enableLightmap();
            // rotateArroundXAndY
            GlStateManager.pushMatrix();
            GlStateManager.rotate(pitch, 1.0F, 0.0F, 0.0F);
            GlStateManager.rotate(yaw, 0.0F, 1.0F, 0.0F);
            RenderHelper.enableStandardItemLighting();
            GlStateManager.popMatrix();
            // setLightMapFromPlayer
            int light = mc.theWorld.getCombinedLight(new BlockPos(player.posX, player.posY + player.getEyeHeight(), player.posZ), 0);
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, (float) (light & 65535), (float) (light >> 16));
            // rotateWithPlayerRotations
            float armPitch = player.prevRenderArmPitch + (player.renderArmPitch - player.prevRenderArmPitch) * pt;
            float armYaw = player.prevRenderArmYaw + (player.renderArmYaw - player.prevRenderArmYaw) * pt;
            GlStateManager.rotate((player.rotationPitch - armPitch) * 0.1F, 1.0F, 0.0F, 0.0F);
            GlStateManager.rotate((player.rotationYaw - armYaw) * 0.1F, 0.0F, 1.0F, 0.0F);

            GlStateManager.enableRescaleNormal();
            GlStateManager.pushMatrix();
            if (action == EnumAction.BLOCK) {
                transform(equip, swing);          // 1.7: usa o swing mesmo defendendo
                blockTransform();
            } else if (action == EnumAction.BOW) {
                transform(equip, swing);
                bowTransform(pt, player, item);
            } else {
                drinkTransform(pt, player, item);
                transform(equip, swing);
            }
            ir.renderItem(player, item, ItemCameraTransforms.TransformType.FIRST_PERSON);
            GlStateManager.popMatrix();
            GlStateManager.disableRescaleNormal();
            RenderHelper.disableStandardItemLighting();
            mc.entityRenderer.disableLightmap();
            GlStateManager.popMatrix();
            // o resto do renderHand do vanilla: fogo/agua na tela e efeitos de camera
            ir.renderOverlays(pt);
            cameraEffects(pt);
            return true;
        } catch (Throwable t) {
            broken = true;
            System.err.println("[FNC] Animacoes 1.7 desativadas por erro: " + t);
            return false;
        }
    }

    private static void transform(float equip, float swing) {
        GlStateManager.translate(0.56F, -0.52F, -0.71999997F);
        GlStateManager.translate(0.0F, equip * -0.6F, 0.0F);
        GlStateManager.rotate(45.0F, 0.0F, 1.0F, 0.0F);
        float f = MathHelper.sin(swing * swing * (float) Math.PI);
        float f1 = MathHelper.sin(MathHelper.sqrt_float(swing) * (float) Math.PI);
        GlStateManager.rotate(f * -20.0F, 0.0F, 1.0F, 0.0F);
        GlStateManager.rotate(f1 * -20.0F, 0.0F, 0.0F, 1.0F);
        GlStateManager.rotate(f1 * -80.0F, 1.0F, 0.0F, 0.0F);
        GlStateManager.scale(0.4F, 0.4F, 0.4F);
    }

    private static void blockTransform() {
        GlStateManager.translate(-0.5F, 0.2F, 0.0F);
        GlStateManager.rotate(30.0F, 0.0F, 1.0F, 0.0F);
        GlStateManager.rotate(-80.0F, 1.0F, 0.0F, 0.0F);
        GlStateManager.rotate(60.0F, 0.0F, 1.0F, 0.0F);
    }

    private static void bowTransform(float pt, EntityPlayerSP player, ItemStack item) {
        GlStateManager.rotate(-18.0F, 0.0F, 0.0F, 1.0F);
        GlStateManager.rotate(-12.0F, 0.0F, 1.0F, 0.0F);
        GlStateManager.rotate(-8.0F, 1.0F, 0.0F, 0.0F);
        GlStateManager.translate(-0.9F, 0.2F, 0.0F);
        float f = (float) item.getMaxItemUseDuration() - ((float) player.getItemInUseCount() - pt + 1.0F);
        float f1 = f / 20.0F;
        f1 = (f1 * f1 + f1 * 2.0F) / 3.0F;
        if (f1 > 1.0F) f1 = 1.0F;
        if (f1 > 0.1F) {
            float f2 = MathHelper.sin((f - 0.1F) * 1.3F);
            float f3 = f1 - 0.1F;
            GlStateManager.translate(0.0F, f2 * f3 * 0.01F, 0.0F);
        }
        GlStateManager.translate(0.0F, 0.0F, f1 * 0.1F);
        GlStateManager.scale(1.0F, 1.0F, 1.0F + f1 * 0.2F);
    }

    private static void drinkTransform(float pt, EntityPlayerSP player, ItemStack item) {
        float f = (float) player.getItemInUseCount() - pt + 1.0F;
        float f1 = f / (float) item.getMaxItemUseDuration();
        float f2 = MathHelper.abs(MathHelper.cos(f / 4.0F * (float) Math.PI) * 0.1F);
        if (f1 >= 0.8F) f2 = 0.0F;
        GlStateManager.translate(0.0F, f2, 0.0F);
        float f3 = 1.0F - (float) Math.pow((double) f1, 27.0D);
        GlStateManager.translate(f3 * 0.6F, f3 * -0.5F, 0.0F);
        GlStateManager.rotate(f3 * 90.0F, 0.0F, 1.0F, 0.0F);
        GlStateManager.rotate(f3 * 10.0F, 1.0F, 0.0F, 0.0F);
        GlStateManager.rotate(f3 * 30.0F, 0.0F, 0.0F, 1.0F);
    }

    /** "Bater enquanto defende": so a animacao do braco, no seu cliente (nao manda nada ao servidor). */
    static void localSwing() {
        RenderModules.OldAnimations cfg = ModuleManager.oldAnimations;
        EntityPlayerSP p = mc.thePlayer;
        if (cfg == null || !cfg.isEnabled() || !cfg.swingWhileUsing.get() || p == null) return;
        if (p.getItemInUseCount() <= 0) return;
        if (!p.isSwingInProgress || p.swingProgressInt < 0 || p.swingProgressInt >= 3) {
            p.swingProgressInt = -1;
            p.isSwingInProgress = true;
        }
    }
}
