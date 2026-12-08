package com.fnc.client.module;

import com.fnc.client.config.FNCConfig;
import com.fnc.client.module.impl.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ModuleManager {
    // Referencias diretas para os modulos usados nos eventos
    public static NoHurtCam noHurtCam;
    public static Perspective perspective;
    public static Zoom zoom;
    public static ToggleSprint toggleSprint;
    public static ToggleSneak toggleSneak;
    public static ReachDisplay reach;
    public static ComboCounter combo;
    public static TntTimer tntTimer;
    public static AutoGG autoGG;
    public static VisualModules.Fullbright fullbright;
    public static VisualModules.NoFireOverlay noFire;
    public static VisualModules.NoPumpkin noPumpkin;

    private final List<Module> all = new ArrayList<Module>();
    private final List<HudModule> huds = new ArrayList<HudModule>();
    private FNCConfig config;

    public ModuleManager() {
        add(noHurtCam = new NoHurtCam());
        add(perspective = new Perspective());
        add(zoom = new Zoom());
        add(toggleSprint = new ToggleSprint());
        add(toggleSneak = new ToggleSneak());
        add(reach = new ReachDisplay());
        add(combo = new ComboCounter());

        add(new InfoHuds.Fps());
        add(new InfoHuds.Cps());
        add(new InfoHuds.Ping());
        add(new InfoHuds.Coords());
        add(new Keystrokes());
        add(new ArmorStatus());
        add(new PotionStatus());

        add(new BedwarsResources());
        add(tntTimer = new TntTimer());
        add(autoGG = new AutoGG());

        add(new SoupCounter());

        add(fullbright = new VisualModules.Fullbright());
        add(noFire = new VisualModules.NoFireOverlay());
        add(noPumpkin = new VisualModules.NoPumpkin());
        add(new VisualModules.BackgroundFps());
    }

    private void add(Module m) {
        all.add(m);
        if (m instanceof HudModule) huds.add((HudModule) m);
    }

    public List<Module> all() {
        return Collections.unmodifiableList(all);
    }

    public List<HudModule> huds() {
        return Collections.unmodifiableList(huds);
    }

    public List<Module> byCategory(Category c) {
        List<Module> out = new ArrayList<Module>();
        for (Module m : all) if (m.category == c) out.add(m);
        return out;
    }

    public void loadFromConfig(FNCConfig cfg) {
        this.config = cfg;
        for (Module m : all) {
            boolean known = cfg.hasModule(m.id);
            FNCConfig.ModuleData d = cfg.module(m.id);
            if (!known) d.enabled = m.isDefaultEnabled();
            m.setEnabledSilently(d.enabled);
            if (m instanceof HudModule) {
                HudModule h = (HudModule) m;
                h.x = d.x;
                h.y = d.y;
                h.scale = (d.scale >= 0.5f && d.scale <= 3f) ? d.scale : 1f;
            }
        }
        cfg.save();
    }

    /** Aplica efeitos colaterais de modulos ligados ao iniciar (chamado no primeiro tick com mundo). */
    public void applyStartupState() {
        if (fullbright.isEnabled()) fullbright.onTick();
        else VisualModules.Fullbright.restore();
    }

    public void save() {
        if (config == null) return;
        for (Module m : all) {
            FNCConfig.ModuleData d = config.module(m.id);
            d.enabled = m.isEnabled();
            if (m instanceof HudModule) {
                HudModule h = (HudModule) m;
                d.x = h.x;
                d.y = h.y;
                d.scale = h.scale;
            }
        }
        config.save();
    }
}
