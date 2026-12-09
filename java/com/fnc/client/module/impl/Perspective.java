package com.fnc.client.module.impl;

import net.minecraft.item.ItemStack;
import net.minecraft.init.Items;
import net.minecraft.init.Blocks;
import com.fnc.client.FNCMod;
import com.fnc.client.compat.Compat;
import com.fnc.client.module.Category;
import com.fnc.client.module.Module;
import com.fnc.client.setting.BoolSetting;
import net.minecraft.entity.player.EntityPlayer;

/**
 * Perspective / Freelook: segure a tecla (padrao Alt esquerdo) para girar a camera
 * em 3a pessoa sem mudar para onde o personagem esta olhando/andando.
 *
 * Como funciona (sem mixin): no inicio do frame trocamos a rotacao do jogador pela
 * rotacao da camera; o mouse move essa rotacao; no fim do frame guardamos o resultado
 * como nova rotacao da camera e devolvemos a rotacao real. O alvo do clique
 * (objectMouseOver) e recalculado com a rotacao real, entao nao da vantagem de mira.
 */
public class Perspective extends Module {
    private boolean active;
    private int savedView;
    private float camYaw, camPitch;

    private EntityPlayer patched;
    private float realYaw, realPitch, realPrevYaw, realPrevPitch;

    private final BoolSetting invertPitch;
    private final BoolSetting invertYaw;
    private final BoolSetting toggleMode;
    private boolean toggledOn;

    public Perspective() {
        super("perspective", "Freelook (Perspective)", "Segure Alt esq. para olhar em volta", Category.PVP, true);
        invertPitch = add(new BoolSetting("invert_pitch", "Inverter vertical (cima/baixo)", false));
        invertYaw = add(new BoolSetting("invert_yaw", "Inverter horizontal (esq./dir.)", false));
        toggleMode = add(new BoolSetting("toggle", "Modo alternar (aperta 1x liga, 1x desliga)",
                com.fnc.client.util.Platform.isMobile()));
    }

    public boolean isActive() {
        return active;
    }

    @Override
    public void onTickAlways() {
        boolean want;
        if (toggleMode.get()) {
            while (FNCMod.keyPerspective.isPressed()) toggledOn = !toggledOn;
            want = toggledOn;
        } else {
            toggledOn = false;
            want = Compat.isKeyDown(FNCMod.keyPerspective);
        }
        want = want && isEnabled() && mc.thePlayer != null && mc.currentScreen == null;
        if (!want && mc.currentScreen != null) toggledOn = false;
        if (want && !active) {
            active = true;
            camYaw = mc.thePlayer.rotationYaw;
            camPitch = mc.thePlayer.rotationPitch;
            savedView = mc.gameSettings.thirdPersonView;
            mc.gameSettings.thirdPersonView = 1;
        } else if (!want && active) {
            stop();
        }
    }

    private void stop() {
        active = false;
        mc.gameSettings.thirdPersonView = savedView;
    }

    @Override
    protected void onDisable() {
        if (active) stop();
    }

    public void preRender() {
        if (!active || mc.thePlayer == null) return;
        patched = mc.thePlayer;
        realYaw = patched.rotationYaw;
        realPitch = patched.rotationPitch;
        realPrevYaw = patched.prevRotationYaw;
        realPrevPitch = patched.prevRotationPitch;
        patched.rotationYaw = camYaw;
        patched.rotationPitch = camPitch;
        patched.prevRotationYaw = camYaw;
        patched.prevRotationPitch = camPitch;
    }

    private float camPitchSaved, camPrevPitchSaved;
    private boolean modelPatched;

    /**
     * Antes de desenhar o NOSSO boneco: devolve a inclinacao real da cabeca
     * (senao a cabeca do personagem acompanharia a camera do freelook).
     */
    public void onRenderPlayerPre(EntityPlayer p) {
        if (patched == null || p != patched || modelPatched) return;
        camPitchSaved = p.rotationPitch;
        camPrevPitchSaved = p.prevRotationPitch;
        p.rotationPitch = realPitch;
        p.prevRotationPitch = realPrevPitch;
        modelPatched = true;
    }

    public void onRenderPlayerPost(EntityPlayer p) {
        if (!modelPatched || p != patched) return;
        p.rotationPitch = camPitchSaved;
        p.prevRotationPitch = camPrevPitchSaved;
        modelPatched = false;
    }

    public void postRender(float partialTicks) {
        if (patched == null) return;
        if (modelPatched) onRenderPlayerPost(patched);
        float dYaw = patched.rotationYaw - camYaw;
        float dPitch = patched.rotationPitch - camPitch;
        camYaw += invertYaw.get() ? -dYaw : dYaw;
        camPitch += invertPitch.get() ? -dPitch : dPitch;
        if (camPitch > 90f) camPitch = 90f;
        if (camPitch < -90f) camPitch = -90f;
        patched.rotationYaw = realYaw;
        patched.rotationPitch = realPitch;
        patched.prevRotationYaw = realPrevYaw;
        patched.prevRotationPitch = realPrevPitch;
        patched = null;
        // Mira volta a ser a do personagem (justo para o PvP)
        if (mc.entityRenderer != null && mc.theWorld != null) {
            mc.entityRenderer.getMouseOver(partialTicks);
        }
    }

    @Override
    protected ItemStack createIcon() {
        return new ItemStack(Items.ender_eye);
    }
}
