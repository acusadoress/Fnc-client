package com.fnc.client.module.impl;

import net.minecraft.item.ItemStack;
import net.minecraft.init.Items;
import net.minecraft.init.Blocks;
import com.fnc.client.FNCMod;
import com.fnc.client.compat.Compat;
import com.fnc.client.module.Category;
import com.fnc.client.module.Module;
import com.fnc.client.setting.BoolSetting;
import com.fnc.client.setting.SliderSetting;

/** Zoom estilo OptiFine: segure C, use a rodinha do mouse para ajustar. */
public class Zoom extends Module {
    private boolean zooming;
    private boolean savedSmooth;
    private float currentFactor;

    private final SliderSetting factor;
    private final BoolSetting smooth;
    private final BoolSetting scroll;

    public Zoom() {
        super("zoom", "Zoom", "Segure C (rodinha ajusta o zoom)", Category.PVP, true);
        factor = add(new SliderSetting("factor", "Quantidade de zoom", 4, 1.5, 10, 0.5, "x"));
        smooth = add(new BoolSetting("smooth", "Camera suave", true));
        scroll = add(new BoolSetting("scroll", "Ajustar com a rodinha", true));
    }

    public boolean isZooming() {
        return zooming;
    }

    @Override
    public void onTickAlways() {
        boolean want = isEnabled() && mc.thePlayer != null && mc.currentScreen == null
                && Compat.isKeyDown(FNCMod.keyZoom);
        if (want && !zooming) {
            zooming = true;
            currentFactor = factor.getFloat();
            savedSmooth = mc.gameSettings.smoothCamera;
            if (smooth.get()) mc.gameSettings.smoothCamera = true;
        } else if (!want && zooming) {
            stop();
        }
    }

    private void stop() {
        zooming = false;
        mc.gameSettings.smoothCamera = savedSmooth;
    }

    @Override
    protected void onDisable() {
        if (zooming) stop();
    }

    /** Multiplicador de FOV (1.0 = normal). */
    public float getFovMultiplier() {
        return zooming ? 1.0f / currentFactor : 1.0f;
    }

    /** @return true se a rodinha foi usada pelo zoom (e deve ser cancelada). */
    public boolean onScroll(int dwheel) {
        if (!zooming || dwheel == 0 || !scroll.get()) return false;
        if (dwheel > 0) currentFactor = Math.min(10f, currentFactor * 1.25f);
        else currentFactor = Math.max(1.5f, currentFactor / 1.25f);
        return true;
    }

    @Override
    protected ItemStack createIcon() {
        return new ItemStack(Blocks.glass);
    }
}
