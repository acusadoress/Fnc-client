package com.fnc.client.module.impl;

import com.fnc.client.FNCMod;
import com.fnc.client.compat.Compat;
import com.fnc.client.module.Category;
import com.fnc.client.module.Module;

/** Zoom estilo OptiFine: segure C, use a rodinha do mouse para ajustar. */
public class Zoom extends Module {
    private boolean zooming;
    private boolean savedSmooth;
    private float currentFactor;

    public Zoom() {
        super("zoom", "Zoom", "Segure C (rodinha ajusta o zoom)", Category.PVP, true);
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
            currentFactor = FNCMod.config.data.zoomFactor;
            savedSmooth = mc.gameSettings.smoothCamera;
            if (FNCMod.config.data.zoomSmoothCamera) mc.gameSettings.smoothCamera = true;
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
        if (!zooming || dwheel == 0) return false;
        if (dwheel > 0) currentFactor = Math.min(10f, currentFactor * 1.25f);
        else currentFactor = Math.max(1.5f, currentFactor / 1.25f);
        return true;
    }
}
